package placeholder;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.InstantSource;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;

/** Asks one address, keeps answers, waits and tries again. Nothing here holds up the thread that calls it. */
final class Asker {
    private record Kept(Object answer, String tag, long until) {}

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

    private static final Gson GSON = new Gson();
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
    private final HttpClient ownHttp;
    private final InstantSource clock;
    private final Map<String, Kept> kept = new LinkedHashMap<>();
    private final Map<String, CompletableFuture<Object>> underway = new HashMap<>();

    Asker(Settings settings, InstantSource clock) {
        var hasKey = settings.key != null && !settings.key.isEmpty();
        var hasProgram = settings.program != null && !settings.program.isEmpty();
        // Java would refuse these too, but its error shows the whole header with the key.
        if (hasKey && !settings.key.matches("[\\x21-\\x7e]+")) throw new IllegalArgumentException("The key has a space, a line break or another character that no key has");
        if (hasProgram && !settings.program.matches("[\\x20-\\x7e]+")) throw new IllegalArgumentException("The name of the program can only have plain ASCII characters");
        if (settings.longestWait.isNegative() || settings.longestWait.compareTo(AN_HOUR) > 0) throw new IllegalArgumentException("longestWait is from 0 to an hour");
        if (settings.timeout.compareTo(Duration.ofMillis(1)) < 0 || settings.timeout.compareTo(AN_HOUR) > 0) throw new IllegalArgumentException("timeout is from a millisecond to an hour");
        if (hasKey && settings.httpClient != null && settings.httpClient.followRedirects() != HttpClient.Redirect.NEVER)
            throw new IllegalArgumentException("An HttpClient that follows redirects could take the key to another address. Build it with Redirect.NEVER, and we follow them");

        address = URI.create(settings.apiAddress.replaceFirst("/$", ""));
        key = hasKey ? settings.key : null;
        userAgent = hasProgram ? About.LIBRARY + " " + settings.program : About.LIBRARY;
        longestWait = settings.longestWait.toMillis();
        timeout = settings.timeout.toMillis();
        ownHttp = settings.httpClient;
        this.clock = clock;
    }

    static String encoded(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8).replace("+", "%20");
    }

    /** `query` has names, each with its value after it. A value that is null is left out. */
    <Whole, Part> CompletableFuture<Part> get(String path, Class<Whole> type, Function<Whole, Part> part, String... query) {
        var url = new StringBuilder(address + path);
        var separator = '?';
        for (var index = 0; index < query.length; index += 2) {
            if (query[index + 1] == null) continue;
            url.append(separator).append(query[index]).append('=').append(encoded(query[index + 1]));
            separator = '&';
        }
        return ask(url.toString(), (body) -> {
            var answer = GSON.fromJson(new String(body, StandardCharsets.UTF_8), type);
            if (answer == null) throw new JsonParseException("The answer is empty");
            return part.apply(answer);
        });
    }

    /** If `read` throws, the answer is not kept. */
    private <Answer> CompletableFuture<Answer> ask(String url, Function<byte[], Answer> read) {
        CompletableFuture<Object> asking;
        synchronized (this) {
            var before = kept.get(url);
            if (before != null && clock.millis() < before.until) return CompletableFuture.completedFuture(as(before.answer));
            asking = underway.get(url);
            if (asking == null) {
                asking = new CompletableFuture<>();
                underway.put(url, asking);
                var mine = asking;
                CompletableFuture.supplyAsync(() -> askUntilAnswered(url, read, before, 1, longestWait))
                        .thenCompose(Function.identity())
                        .whenComplete((answer, error) -> {
                            synchronized (this) {
                                underway.remove(url);
                            }
                            finish(mine, answer, error);
                        });
            }
        }
        // A future for each caller, so that nobody can cancel or hold up the others.
        var own = new CompletableFuture<Answer>();
        asking.whenCompleteAsync((answer, error) -> finish(own, as(answer), error));
        return own;
    }

    private CompletableFuture<Object> askUntilAnswered(String url, Function<byte[], ?> read, Kept before, int tries, long left) {
        return askOnce(url, read, before).thenCompose((result) -> {
            if (result.error == null) return CompletableFuture.completedFuture(result.answer);
            var wait = result.seconds != null ? result.seconds * 1000 : tries > PAUSES.length ? 0 : Math.min(PAUSES[tries - 1], left);
            if (result.last || tries > PAUSES.length || wait > left) return CompletableFuture.failedFuture(result.error);
            return CompletableFuture.supplyAsync(
                            () -> askUntilAnswered(url, read, before, tries + 1, left - wait),
                            CompletableFuture.delayedExecutor(wait, TimeUnit.MILLISECONDS))
                    .thenCompose(Function.identity());
        });
    }

    private CompletableFuture<Result> askOnce(String url, Function<byte[], ?> read, Kept before) {
        var http = ownHttp != null ? ownHttp : Shared.HTTP;
        var from = clock.millis();
        // The timeout of a request ends when the headers arrive, so this one is for the whole answer.
        var whole = new CompletableFuture<HttpResponse<byte[]>>().orTimeout(timeout, TimeUnit.MILLISECONDS);
        send(http, URI.create(url), before == null ? null : before.tag, whole, MOST_REDIRECTS);
        return whole.handle((response, error) -> {
            if (error instanceof TimeoutException) return Result.last(new NoAnswerException("No answer from " + url + " within " + timeout + " ms", error));
            if (error != null) return new Result(null, new NoAnswerException("No answer from " + url, error), javaTriedAgain(error), null);
            var status = response.statusCode();
            if (status == 304 && before != null) return Result.of(keep(url, before.answer, response.headers(), from, before.tag));
            if (status >= 200 && status < 300) {
                try {
                    return Result.of(keep(url, read.apply(unpacked(response)), response.headers(), from, null));
                } catch (RuntimeException unreadable) {
                    return Result.last(new NoAnswerException("We can't read the answer from " + url, unreadable));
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
        if (kept.size() > MOST_KEPT) kept.remove(kept.keySet().iterator().next());
        return answer;
    }

    private static Long secondsIn(HttpHeaders headers, String name) {
        return headers.firstValue(name).filter((value) -> value.matches("\\d{1,12}")).map(Long::valueOf).orElse(null);
    }

    private static ApiException problemIn(HttpResponse<byte[]> response, Long seconds) {
        Live.Problem problem = null;
        try {
            problem = GSON.fromJson(new String(unpacked(response), StandardCharsets.UTF_8), Live.Problem.class);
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
        try (var gzip = new GZIPInputStream(new ByteArrayInputStream(response.body()))) {
            return gzip.readAllBytes();
        } catch (IOException broken) {
            throw new UncheckedIOException(broken);
        }
    }

    private static <Answer> void finish(CompletableFuture<Answer> future, Answer answer, Throwable error) {
        if (error == null) future.complete(answer);
        else future.completeExceptionally(error instanceof CompletionException && error.getCause() != null ? error.getCause() : error);
    }

    /** One address always gives the same type. */
    @SuppressWarnings("unchecked")
    private static <Answer> Answer as(Object answer) {
        return (Answer) answer;
    }
}
