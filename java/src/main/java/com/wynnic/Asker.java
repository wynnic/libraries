package com.wynnic;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.ToNumberPolicy;
import java.lang.reflect.Type;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.regex.Pattern;

/** Asks one address, keeps answers, waits and tries again. Nothing here holds up the thread that calls it. */
final class Asker {
    private record Kept(Object answer, String tag, long until) {}

    /**
     * A request waits as long as the call that began it may. Who joins it gets the same answer or error at the same time,
     * and what it waited meanwhile counts for them too. `waited` is in milliseconds, for all requests of one call together.
     */
    record Underway<Answer>(CompletableFuture<Answer> answer, AtomicLong waited, AtomicInteger callers) {
        Underway(CompletableFuture<Answer> answer, AtomicLong waited) {
            this(answer, waited, new AtomicInteger());
        }

        <Same> CompletableFuture<Same> join(AtomicLong own) {
            var before = waited.get();
            return own(answer.whenComplete((done, error) -> own.addAndGet(waited.get() - before)));
        }
    }

    /** Either an answer or an error. */
    private record Result(Object answer, RuntimeException error, boolean last, Long seconds) {
        static Result of(Object answer) {
            return new Result(answer, null, true, null);
        }

        static Result last(RuntimeException error) {
            return new Result(null, error, true, null);
        }
    }

    /** Building the first one can take half a second, so it happens at the first request, in the background. */
    private static final class Shared {
        static final HttpClient HTTP = HttpClient.newHttpClient();
    }

    private static final Gson GSON = new GsonBuilder().setObjectToNumberStrategy(ToNumberPolicy.LONG_OR_DOUBLE).create();
    private static final Duration AN_HOUR = Duration.ofHours(1);
    private static final int MOST_KEPT = 100;
    private static final int MOST_REDIRECTS = 5;
    private static final Set<Integer> REDIRECTS = Set.of(301, 302, 303, 307, 308);
    private static final Set<Integer> TRY_AGAIN_AT = Set.of(429, 502, 503, 504);
    /** Milliseconds before the second and the third try, when the answer doesn't say how long. */
    private static final long[] PAUSES = {500, 1000};
    private static final Pattern MAX_AGE = Pattern.compile("(?:^|[\\s,])max-age=(\\d{1,9})", Pattern.CASE_INSENSITIVE);

    private final URI address;
    private final String key;
    private final String userAgent;
    private final long longestWait;
    private final long timeout;
    private final int moreTries;
    private final HttpClient ownHttp;
    private final InstantSource clock;
    private final Map<String, Kept> kept = new LinkedHashMap<>();
    private final Map<String, Underway<Object>> underway = new HashMap<>();

    /** The key is only for the API. */
    static Asker ofApi(Settings settings, InstantSource clock) {
        return new Asker(settings, settings.key, settings.apiAddress, clock);
    }

    static Asker ofData(Settings settings, InstantSource clock) {
        return new Asker(settings, null, settings.dataAddress, clock);
    }

    private Asker(Settings settings, String key, String address, InstantSource clock) {
        var hasKey = key != null && !key.isEmpty();
        var hasProgram = settings.program != null && !settings.program.isEmpty();
        // Java would refuse these too, but its error shows the whole header with the key.
        if (hasKey && !key.matches("[\\x21-\\x7e]+")) throw new IllegalArgumentException("The key has a space, a line break or another character that no key has");
        if (hasProgram && !settings.program.matches("[\\x20-\\x7e]+")) throw new IllegalArgumentException("The name of the program can only have plain ASCII characters");
        if (settings.longestWait.isNegative() || settings.longestWait.compareTo(AN_HOUR) > 0) throw new IllegalArgumentException("longestWait is from 0 to an hour");
        if (settings.timeout.compareTo(Duration.ofMillis(1)) < 0 || settings.timeout.compareTo(AN_HOUR) > 0) throw new IllegalArgumentException("timeout is from a millisecond to an hour");
        if (settings.moreTries < 0 || settings.moreTries > 2) throw new IllegalArgumentException("moreTries is 0, 1 or 2");
        if (hasKey && settings.httpClient != null && settings.httpClient.followRedirects() != HttpClient.Redirect.NEVER)
            throw new IllegalArgumentException("An HttpClient that follows redirects could take the key to another address. Build it with Redirect.NEVER, and we follow them");

        this.address = URI.create(address.replaceFirst("/$", ""));
        this.key = hasKey ? key : null;
        userAgent = hasProgram ? About.LIBRARY + " " + settings.program : About.LIBRARY;
        longestWait = settings.longestWait.toMillis();
        timeout = settings.timeout.toMillis();
        moreTries = settings.moreTries;
        ownHttp = settings.httpClient;
        this.clock = clock;
    }

    static String encoded(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8).replace("+", "%20");
    }

    /** As our API writes names and UUIDs when it asks Wynncraft. */
    static String encodedSmall(String text) {
        return encoded(text.toLowerCase(Locale.ROOT));
    }

    static String time(Instant time) {
        return time == null ? null : time.truncatedTo(ChronoUnit.MILLIS).toString();
    }

    /**
     * `query` has names, each with its value after it. A value that is null is left out.
     * What `part` gives is kept, so every call for one address must have the same one.
     */
    <Whole, Part> CompletableFuture<Part> get(String path, Class<Whole> type, Function<Whole, Part> part, String... query) {
        return ask(url(path, query), (body) -> part.apply(json(body, type)), new AtomicLong(), true);
    }

    /** Like `get`, for a picture. Each caller gets bytes of its own, so that a change doesn't reach the kept ones. */
    CompletableFuture<byte[]> picture(String path, String... query) {
        return picture(url(path, query), true);
    }

    private CompletableFuture<byte[]> picture(String url, boolean keeps) {
        return own(this.<byte[]>ask(url, Bytes::png, new AtomicLong(), keeps).thenApply(byte[]::clone));
    }

    private String url(String path, String... query) {
        var url = new StringBuilder(address + path);
        var separator = '?';
        for (var index = 0; index < query.length; index += 2) {
            if (query[index + 1] == null) continue;
            url.append(separator).append(query[index]).append('=').append(encoded(query[index + 1]));
            separator = '&';
        }
        return url.toString();
    }

    /** Like `get`, for what needs a key. Without one it fails here, so that nothing is sent. */
    <Whole, Part> CompletableFuture<Part> getWithKey(String path, Class<Whole> type, Function<Whole, Part> part, String... query) {
        return withKey(() -> get(path, type, part, query));
    }

    private <Answer> CompletableFuture<Answer> withKey(Supplier<CompletableFuture<Answer>> call) {
        if (key == null) return CompletableFuture.failedFuture(new IllegalStateException("This needs a key of your project: new Settings().key(...). Create one in the developer panel, in your project's Data tab."));
        return call.get();
    }

    /** Like `getWithKey`, for what Wynncraft can answer too. `atWynncraft` is where: we only pass it on. */
    <Whole, Part> CompletableFuture<Part> lookUp(String atWynncraft, String path, Class<Whole> type, Function<Whole, Part> part, String... query) {
        return orBusy(getWithKey(path, type, part, query), atWynncraft);
    }

    /** Like `lookUp`, for a picture. It isn't kept here. */
    CompletableFuture<byte[]> lookUpPicture(String atWynncraft, String path) {
        return orBusy(withKey(() -> picture(url(path), false)), atWynncraft);
    }

    private static <Answer> CompletableFuture<Answer> orBusy(CompletableFuture<Answer> call, String atWynncraft) {
        var result = new CompletableFuture<Answer>();
        call.whenComplete((answer, error) -> finish(result, answer, BusyException.orSame(error, atWynncraft)));
        return result;
    }

    /**
     * `read` never runs on the thread that calls this. If it throws, the answer is not kept.
     * With `keeps` false it isn't kept here either way, for a caller that keeps it itself or an answer that nobody may keep.
     */
    <Answer> CompletableFuture<Answer> bytes(String path, Function<byte[], Answer> read, AtomicLong waited, boolean keeps) {
        return ask(address + path, read, waited, keeps);
    }

    static <Answer> Answer json(byte[] body, Type type) {
        Answer answer = GSON.fromJson(Bytes.text(body), type);
        if (answer == null) throw new JsonParseException("The answer is empty");
        return answer;
    }

    private <Answer> CompletableFuture<Answer> ask(String url, Function<byte[], Answer> read, AtomicLong waited, boolean keeps) {
        synchronized (this) {
            var before = kept.get(url);
            if (before != null && clock.millis() < before.until) return CompletableFuture.completedFuture(as(before.answer));
            var asking = underway.get(url);
            if (asking != null) return counted(url, asking, asking.join(waited));
            var mine = new Underway<>(new CompletableFuture<Object>(), waited);
            underway.put(url, mine);
            CompletableFuture.supplyAsync(() -> askUntilAnswered(url, read, before, 1, mine))
                    .thenCompose(Function.identity())
                    .whenComplete((answer, error) -> {
                        synchronized (this) {
                            underway.remove(url, mine);
                            if (!keeps) kept.remove(url);
                            else if (kept.size() > MOST_KEPT) kept.remove(kept.keySet().iterator().next());
                        }
                        finish(mine.answer, answer, error);
                    });
            return counted(url, mine, own(mine.answer));
        }
    }

    /** Once every caller has cancelled, the request stops too. */
    private <Answer> CompletableFuture<Answer> counted(String url, Underway<Object> asking, CompletableFuture<Answer> own) {
        asking.callers.incrementAndGet();
        own.whenComplete((answer, error) -> {
            synchronized (this) {
                if (asking.callers.decrementAndGet() > 0) return;
                underway.remove(url, asking);
            }
            asking.answer.cancel(false);
        });
        return own;
    }

    /** For how many more milliseconds the answer is given from memory. */
    synchronized long keptFor(String path, String... query) {
        var before = kept.get(url(path, query));
        return before == null ? 0 : before.until - clock.millis();
    }

    /** A future for each caller, so that nobody can cancel or hold up the others. */
    static <Answer> CompletableFuture<Answer> own(CompletableFuture<?> shared) {
        var own = new CompletableFuture<Answer>();
        if (shared.isDone()) shared.whenComplete((answer, error) -> finish(own, as(answer), error));
        else shared.whenCompleteAsync((answer, error) -> finish(own, as(answer), error));
        return own;
    }

    private CompletableFuture<Object> askUntilAnswered(String url, Function<byte[], ?> read, Kept before, int tries, Underway<Object> mine) {
        if (mine.answer.isDone()) return mine.answer;
        return askOnce(url, read, before, mine.answer).thenCompose((result) -> {
            if (result.error == null) return CompletableFuture.completedFuture(result.answer);
            var left = Math.max(longestWait - mine.waited.get(), 0);
            var wait = result.seconds != null ? result.seconds * 1000 : tries > PAUSES.length ? 0 : Math.min(PAUSES[tries - 1], left);
            if (result.last || tries > moreTries || wait > left) return CompletableFuture.failedFuture(result.error);
            var pause = pause(wait);
            mine.answer.whenComplete((answer, error) -> pause.complete(null));
            return pause.thenComposeAsync((nothing) -> {
                mine.waited.addAndGet(wait);
                return askUntilAnswered(url, read, before, tries + 1, mine);
            });
        });
    }

    /** Complete it to end it early. Before Java 21, cancelling it would leave its timer running. */
    static CompletableFuture<Void> pause(long milliseconds) {
        return new CompletableFuture<Void>().completeOnTimeout(null, milliseconds, TimeUnit.MILLISECONDS);
    }

    private CompletableFuture<Result> askOnce(String url, Function<byte[], ?> read, Kept before, CompletableFuture<Object> mine) {
        var http = ownHttp != null ? ownHttp : Shared.HTTP;
        var from = clock.millis();
        var host = URI.create(url).getHost();
        // The timeout of a request ends when the headers arrive, so this one is for the whole answer.
        var whole = new CompletableFuture<HttpResponse<byte[]>>().orTimeout(timeout, TimeUnit.MILLISECONDS);
        mine.whenComplete((answer, error) -> whole.cancel(true));
        send(http, URI.create(url), before == null ? null : before.tag, whole, MOST_REDIRECTS);
        return whole.handle((response, error) -> {
            if (error instanceof TimeoutException) return Result.last(new NoAnswerException("No answer from " + host + " within " + timeout + " ms", error));
            if (error != null) return new Result(null, new NoAnswerException("No answer from " + host, error), javaTriedAgain(error), null);
            var status = response.statusCode();
            if (status == 304 && before != null) return Result.of(keep(url, before.answer, response.headers(), from, before.tag));
            if (status >= 200 && status < 300) {
                try {
                    return Result.of(keep(url, read.apply(unpacked(response)), response.headers(), from, null));
                } catch (RuntimeException unreadable) {
                    return Result.last(new NoAnswerException("We can't read the answer from " + host, unreadable));
                }
            }
            var seconds = secondsIn(response.headers(), "Retry-After");
            return new Result(null, problemIn(response, seconds), !TRY_AGAIN_AT.contains(status), seconds);
        });
    }

    /** When a connection closes without a single byte, Java's own client asks up to 4 more times by itself, and that can't be turned off. */
    private static boolean javaTriedAgain(Throwable error) {
        return String.valueOf(error.getMessage()).contains("received no bytes");
    }

    private void send(HttpClient http, URI to, String tag, CompletableFuture<HttpResponse<byte[]>> whole, int redirectsLeft) {
        try {
            var request = HttpRequest.newBuilder(to).header("User-Agent", userAgent).header("Accept-Encoding", "gzip");
            if (tag != null) request.header("If-None-Match", tag);
            if (key != null && isOurs(to)) request.header("Authorization", "Bearer " + key);
            var sending = http.sendAsync(request.build(), BodyHandlers.ofByteArray());
            whole.whenComplete((response, error) -> sending.cancel(true));
            sending.whenComplete((response, error) -> {
                if (error != null) {
                    finish(whole, null, error);
                    return;
                }
                var next = redirectsLeft > 0 ? redirectIn(response) : null;
                if (next == null) whole.complete(response);
                else send(http, next, tag, whole, redirectsLeft - 1);
            });
        } catch (RuntimeException error) {
            whole.completeExceptionally(error);
        }
    }

    private boolean isOurs(URI to) {
        return address.getScheme().equalsIgnoreCase(to.getScheme()) && address.getAuthority().equalsIgnoreCase(to.getAuthority());
    }

    /** Never from https to http. */
    private static URI redirectIn(HttpResponse<?> response) {
        var location = response.headers().firstValue("Location").orElse(null);
        if (location == null || !REDIRECTS.contains(response.statusCode())) return null;
        try {
            var next = response.uri().resolve(location);
            return "https".equalsIgnoreCase(next.getScheme()) || response.uri().getScheme().equalsIgnoreCase(next.getScheme()) ? next : null;
        } catch (IllegalArgumentException noAddress) {
            return null;
        }
    }

    private synchronized Object keep(String url, Object answer, HttpHeaders headers, long from, String oldTag) {
        var rules = String.join(", ", headers.allValues("Cache-Control"));
        var found = MAX_AGE.matcher(rules);
        var maxAge = found.find() ? Long.parseLong(found.group(1)) : 0;
        var age = secondsIn(headers, "Age");
        var fresh = maxAge - (age == null ? 0 : age);
        var tag = headers.firstValue("ETag").orElse(oldTag);
        kept.remove(url);
        if (rules.toLowerCase().contains("no-store") || (tag == null && fresh <= 0)) return answer;
        kept.put(url, new Kept(answer, tag, from + fresh * 1000));
        return answer;
    }

    private static Long secondsIn(HttpHeaders headers, String name) {
        return headers.firstValue(name).filter((value) -> value.matches("\\d{1,12}")).map(Long::valueOf).orElse(null);
    }

    private static ApiException problemIn(HttpResponse<byte[]> response, Long seconds) {
        Live.Problem problem = null;
        try {
            problem = GSON.fromJson(Bytes.text(unpacked(response)), Live.Problem.class);
        } catch (RuntimeException notOurs) {
            // Something in front of the API answered, with a page of its own.
        }
        var status = response.statusCode();
        var type = problem == null || problem.type() == null ? "about:blank" : problem.type();
        var detail = problem == null || problem.detail() == null ? "The API answered with status " + status + "." : problem.detail();
        var requestId = problem == null || problem.requestId() == null ? response.headers().firstValue("X-Request-Id").orElse(null) : problem.requestId();
        return status == 429 ? new LimitException(type, status, detail, requestId, seconds) : new ApiException(type, status, detail, requestId, seconds);
    }

    private static byte[] unpacked(HttpResponse<byte[]> response) {
        if (!response.headers().firstValue("Content-Encoding").orElse("").equalsIgnoreCase("gzip")) return response.body();
        return Bytes.unpacked(response.body());
    }

    static <Answer> void finish(CompletableFuture<Answer> future, Answer answer, Throwable error) {
        if (error == null) future.complete(answer);
        else future.completeExceptionally(error instanceof CompletionException && error.getCause() != null ? error.getCause() : error);
    }

    /** One address always gives the same type. */
    @SuppressWarnings("unchecked")
    static <Answer> Answer as(Object answer) {
        return (Answer) answer;
    }
}
