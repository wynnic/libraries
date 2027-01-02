package com.wynnic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.LongFunction;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.io.TempDir;

/** Runs the shared cases. Their rules are in cases/README.md. */
class CasesTest {
    private static final Path CASES = Path.of("../cases");
    private static final String LIBRARY = System.getProperty("library");
    private static final Gson GSON = new GsonBuilder().serializeNulls().create();

    private interface Method {
        Object call(Client api, List<JsonElement> with);
    }

    private interface Loop {
        Following begin(Consumer<Object> each, Consumer<Throwable> failed);
    }

    /** Each gives a CompletableFuture, Pages or a Loop. */
    @SuppressWarnings("deprecation")
    private static final Map<String, Method> METHODS = Map.ofEntries(
            Map.entry("territories.now", (api, with) -> api.territories().now()),
            Map.entry("territories.at", (api, with) -> api.territories().at(Instant.parse(with.get(0).getAsString()))),
            Map.entry("territories.changes", (api, with) -> inPages(api.territories().changes(changesIn(optionsAt(0, with))), optionsAt(0, with))),
            Map.entry("territories.states", (api, with) -> inPages(api.territories().states(with.get(0).getAsString(), statesIn(optionsAt(1, with))), optionsAt(1, with))),
            Map.entry("territories.changesSince", (api, with) -> api.territories().changesSince(with.get(0).getAsString(), sinceIn(optionsAt(1, with)))),
            Map.entry("territories.follow", (api, with) -> (Loop) (each, failed) -> api.territories().follow(with.get(0).getAsString(), sinceIn(optionsAt(1, with)), each, failed)),
            Map.entry("guilds.find", (api, with) -> api.guilds().find(searchIn(with.get(0).getAsJsonObject()))),
            Map.entry("guilds.get", (api, with) -> api.guilds().get(with.get(0).getAsString())),
            Map.entry("guilds.days", (api, with) -> inPages(api.guilds().days(with.get(0).getAsString()), optionsAt(1, with))),
            Map.entry("guilds.onDay", (api, with) -> api.guilds().onDay(with.get(0).getAsString())),
            Map.entry("guilds.members", (api, with) -> api.guilds().members(with.get(0).getAsString())),
            Map.entry("players.find", (api, with) -> api.players().find(with.get(0).getAsString())),
            Map.entry("players.get", (api, with) -> api.players().get(with.get(0).getAsString())),
            Map.entry("players.characters", (api, with) -> api.players().characters(with.get(0).getAsString())),
            Map.entry("worlds.now", (api, with) -> api.worlds().now()),
            Map.entry("worlds.hours", (api, with) -> inPages(api.worlds().hours(hoursIn(optionsAt(0, with))), optionsAt(0, with))),
            Map.entry("worlds.runs", (api, with) -> inPages(runsIn(api, optionsAt(0, with)), optionsAt(0, with))),
            Map.entry("worldEvents.all", (api, with) -> api.worldEvents().all()),
            Map.entry("annihilation.next", (api, with) -> api.annihilation().next()),
            Map.entry("weights.all", (api, with) -> api.weights().all()),
            Map.entry("guildColors.all", (api, with) -> api.guildColors().all()),
            Map.entry("sharedItems.read", (api, with) -> api.sharedItems().read(with.get(0).getAsString())),
            Map.entry("itemPictures.shared", (api, with) -> with.size() > 1
                    ? api.itemPictures().shared(with.get(0).getAsString(), with.get(1).getAsString())
                    : api.itemPictures().shared(with.get(0).getAsString())),
            Map.entry("itemPictures.plain", (api, with) -> with.size() > 2
                    ? api.itemPictures().plain(with.get(0).getAsString(), with.get(1).getAsString(), with.get(2).getAsString())
                    : api.itemPictures().plain(with.get(0).getAsString(), with.get(1).getAsString())),
            Map.entry("itemPictures.advert", (api, with) -> draw(api.itemPictures(), with.get(0).getAsJsonObject())),
            Map.entry("playerPictures.get", (api, with) -> api.playerPictures().get(with.get(0).getAsString())),
            Map.entry("adverts.now", (api, with) -> inPages(api.adverts().now(), optionsAt(0, with))),
            Map.entry("adverts.nowWithPlayers", (api, with) -> inPages(api.adverts().nowWithPlayers(), optionsAt(0, with))),
            Map.entry("adverts.all", (api, with) -> inPages(api.adverts().all(), optionsAt(0, with))),
            Map.entry("adverts.withPlayers", (api, with) -> inPages(api.adverts().withPlayers(), optionsAt(0, with))),
            Map.entry("months.all", (api, with) -> api.months().all()),
            Map.entry("months.file", (api, with) -> api.months().file(with.get(0).getAsString(), with.get(1).getAsInt(), with.get(2).getAsString())),
            Map.entry("files.gear", (api, with) -> with.isEmpty() ? api.files().gear() : api.files().gear(versionIn(optionsAt(0, with)))),
            Map.entry("files.tools", (api, with) -> with.isEmpty() ? api.files().tools() : api.files().tools(versionIn(optionsAt(0, with)))),
            Map.entry("files.manifest", (api, with) -> api.files().manifest(with.get(0).getAsString())));

    private static final Map<String, Class<? extends Exception>> ERRORS =
            Map.of("api", ApiException.class, "limit", LimitException.class, "no-answer", NoAnswerException.class, "busy", BusyException.class, "no-key", IllegalStateException.class);

    @TempDir
    static Path folders;

    @TestFactory
    Stream<DynamicTest> cases() throws IOException {
        var tests = new ArrayList<DynamicTest>();
        try (var files = Files.newDirectoryStream(CASES, "*.json")) {
            for (var file : files) {
                var text = Files.readString(file);
                var one = JsonParser.parseString(text).getAsJsonObject();
                tests.add(DynamicTest.dynamicTest(file.getFileName() + ": " + one.get("about").getAsString(), () -> {
                    allowOnlyKnown(one);
                    var reason = one.has("notIn") ? one.getAsJsonObject("notIn").get("java") : null;
                    assumeTrue(reason == null, () -> reason.getAsString());
                    assertFalse(one.has("in"), "Java only runs as an ordinary program");
                    run(text, Files.createTempDirectory(folders, "case-"));
                }));
            }
        }
        assertFalse(tests.isEmpty());
        return tests.stream();
    }

    private static void run(String text, Path folder) throws Exception {
        try (var server = new StandIn()) {
            var filled = text.replace("{library}", LIBRARY).replace("{api}", server.api).replace("{data}", server.data).replace("{elsewhere}", server.elsewhere);
            var one = JsonParser.parseString(filled).getAsJsonObject();
            var client = one.has("client") ? one.getAsJsonObject("client") : new JsonObject();
            var key = client.has("key") ? client.get("key").getAsString() : null;
            var clock = new AtomicReference<>(Instant.now());

            if (one.has("refused")) {
                assertSafe(assertThrows(IllegalArgumentException.class, () -> new Client(settingsIn(client, folder), clock::get)), key);
                return;
            }
            List<StandIn.Request> requests = one.has("requests")
                    ? GSON.fromJson(one.get("requests"), new TypeToken<List<StandIn.Request>>() {}.getType())
                    : List.of();
            server.expect(requests);

            // Only a loop that follows captures pauses like this. The clock moves instead.
            var pauses = new ConcurrentHashMap<Integer, Double>();
            LongFunction<CompletableFuture<Void>> pause = (milliseconds) -> {
                pauses.put(server.came.size(), milliseconds / 1000.0);
                clock.updateAndGet((now) -> now.plusMillis(milliseconds));
                return CompletableFuture.completedFuture(null);
            };
            Supplier<Client> start = () -> new Client(settingsIn(client, folder).apiAddress(server.api).dataAddress(server.data), clock::get, pause);
            var api = start.get();
            assertSafe(api.toString(), key);
            for (var step : one.getAsJsonArray("calls")) {
                if (step.isJsonObject() && step.getAsJsonObject().has("pass")) {
                    var seconds = step.getAsJsonObject().get("pass").getAsLong();
                    clock.updateAndGet((now) -> now.plusSeconds(seconds));
                } else if (step.isJsonObject() && step.getAsJsonObject().has("restart")) {
                    api = start.get();
                } else {
                    callAll(api, atOnce(step), key);
                }
            }

            var expected = requests.stream()
                    .map((request) -> List.of(request.to() == null ? "api" : request.to(), request.path(), orEmpty(request.query()), orEmpty(request.headers())))
                    .toList();
            assertEquals(expected, server.came.stream().map((came) -> List.of(came.to(), came.path(), came.query(), came.headers())).toList());
            for (var index = 0; index < requests.size(); index++) {
                var after = requests.get(index).after();
                if (after != null) assertTrue(server.came.get(index).secondsAfter() >= after, "Request " + (index + 1) + " came too early");
                var allowed = requests.get(index).pause() == null ? List.of(0.0, 0.0) : requests.get(index).pause();
                var wanted = pauses.getOrDefault(index, 0.0);
                assertTrue(allowed.get(0) <= wanted && wanted <= allowed.get(1), "The library wanted to wait " + wanted + " seconds before request " + (index + 1));
            }
        }
    }

    private static void callAll(Client api, List<JsonObject> calls, String key) {
        var from = System.nanoTime();
        var started = new ArrayList<Runnable>();
        for (var call : calls) {
            var name = call.get("call").getAsString();
            var result = resultOf(METHODS.get(name).call(api, call.getAsJsonArray("with").asList()), call);
            var seconds = new AtomicReference<Double>();
            var outcome = result.handle((answer, error) -> {
                seconds.set((System.nanoTime() - from) / 1e9);
                return error == null ? answer : error;
            });
            started.add(() -> {
                check(call, outcome.join(), key);
                if (call.has("within")) assertTrue(seconds.get() < call.get("within").getAsDouble(), name + " took " + seconds.get() + " seconds");
            });
        }
        started.forEach(Runnable::run);
    }

    private static CompletableFuture<?> resultOf(Object given, JsonObject call) {
        var take = call.has("take") ? call.get("take").getAsInt() : 0;
        var byPage = call.has("byPage") && call.get("byPage").getAsBoolean();
        if (given instanceof Loop loop) {
            var pages = new ArrayList<Object>();
            var result = new CompletableFuture<List<Object>>();
            var following = new CompletableFuture<Following>();
            following.complete(loop.begin((page) -> {
                pages.add(page);
                if (pages.size() < take || take == 0) return;
                following.join().close();
                result.complete(pages);
            }, result::completeExceptionally));
            return result;
        }
        if (!(given instanceof Pages<?, ?> pages)) {
            assertTrue(take == 0 && !byPage, "This call has no pages");
            return assertInstanceOf(CompletableFuture.class, given);
        }
        if (take == 0 && !byPage) return pages.toList();
        var taken = new ArrayList<Object>();
        if (byPage) return pages.forEachPage(taken::add).thenApply((nothing) -> taken);
        return pages.forEachWhile((one) -> taken.add(one) && taken.size() < take).thenApply((nothing) -> taken);
    }

    private static void check(JsonObject call, Object outcome, String key) {
        if (call.has("gives")) {
            if (outcome instanceof Throwable error) throw new AssertionError("The call failed", error);
            assertSame(call.get("gives"), GSON.toJsonTree(outcome instanceof byte[] bytes ? Base64.getEncoder().encodeToString(bytes) : outcome), "");
            return;
        }
        var fails = call.getAsJsonObject("fails").deepCopy();
        var error = assertInstanceOf(ERRORS.get(fails.remove("error").getAsString()), outcome);
        if (error instanceof ApiException no) {
            var fields = new HashMap<String, Object>();
            fields.put("type", no.type());
            fields.put("status", no.status());
            fields.put("detail", no.detail());
            fields.put("requestId", no.requestId());
            fields.put("seconds", no.seconds());
            assertSame(fails, GSON.toJsonTree(fields), "");
        } else if (error instanceof BusyException busy) {
            var fields = new HashMap<String, Object>();
            fields.put("seconds", busy.seconds());
            fields.put("address", busy.address().toString());
            assertSame(fails, GSON.toJsonTree(fields), "");
        } else {
            if (error instanceof IllegalStateException) assertTrue(error.getMessage().contains("needs a key"), error.getMessage());
            assertEquals(Set.of(), fails.keySet());
        }
        assertSafe(error, key);
        var item = sharedItemIn(call.get("call").getAsString(), call.getAsJsonArray("with"));
        if (item != null) {
            for (var shown : List.of(item, Asker.encoded(item))) assertFalse(printed(error).contains(shown), "The error shows the item");
        }
    }

    /** The characters of a shared item that a call was given. They may not be in an error. */
    private static String sharedItemIn(String call, JsonArray with) {
        if (Set.of("sharedItems.read", "itemPictures.shared").contains(call)) return with.get(0).getAsString();
        var item = call.equals("itemPictures.advert") ? with.get(0).getAsJsonObject().get("sharedItem") : null;
        return item == null || item.isJsonNull() ? null : item.getAsString();
    }

    /** Compares only the fields that the case names. Lists have the same length. */
    private static void assertSame(JsonElement expected, JsonElement actual, String where) {
        if (expected.isJsonObject() && actual.isJsonObject()) {
            expected.getAsJsonObject().asMap().forEach((name, value) -> {
                var field = actual.getAsJsonObject().get(name);
                assertSame(value, field == null ? new JsonObject() : field, where + "." + name);
            });
        } else if (expected.isJsonArray() && actual.isJsonArray()) {
            assertEquals(expected.getAsJsonArray().size(), actual.getAsJsonArray().size(), where);
            for (var index = 0; index < expected.getAsJsonArray().size(); index++) {
                assertSame(expected.getAsJsonArray().get(index), actual.getAsJsonArray().get(index), where + "[" + index + "]");
            }
        } else if (isNumber(expected) && isNumber(actual)) {
            assertEquals(0, expected.getAsBigDecimal().compareTo(actual.getAsBigDecimal()), () -> where + ": expected " + expected + ", got " + actual);
        } else {
            assertEquals(expected, actual, where);
        }
    }

    private static boolean isNumber(JsonElement value) {
        return value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber();
    }

    static void assertSafe(Throwable error, String key) {
        assertSafe(printed(error), key);
    }

    private static String printed(Throwable error) {
        var printed = new StringWriter();
        error.printStackTrace(new PrintWriter(printed));
        return printed + error.toString();
    }

    private static void assertSafe(String printed, String key) {
        var everything = printed.toLowerCase();
        assertFalse(key != null && everything.contains(key.strip().toLowerCase()), "The error or the client shows the key");
        assertFalse(everything.contains("authorization") || everything.contains(LIBRARY.toLowerCase()), "The error or the client shows the headers");
    }

    private static Settings settingsIn(JsonObject client, Path folder) {
        var settings = new Settings();
        if (client.has("key")) settings.key(client.get("key").getAsString());
        if (client.has("program")) settings.program(client.get("program").getAsString());
        if (client.has("longestWait")) settings.longestWait(secondsIn(client.get("longestWait")));
        if (client.has("timeout")) settings.timeout(secondsIn(client.get("timeout")));
        if (client.has("moreTries")) settings.moreTries(client.get("moreTries").getAsInt());
        if (client.has("folder")) settings.folder(folder);
        return settings;
    }

    private static Duration secondsIn(JsonElement number) {
        return Duration.ofMillis((long) (number.getAsDouble() * 1000));
    }

    /** An advert from the API has an ID, and one of our own doesn't. */
    private static CompletableFuture<byte[]> draw(ItemPictures pictures, JsonObject advert) {
        if (advert.has("player")) return pictures.advert(GSON.fromJson(advert, Live.AdvertV2WithPlayer.class));
        if (advert.has("id")) return pictures.advert(GSON.fromJson(advert, Live.AdvertV2.class));
        allowOnly(advert, "item", "sharedItem", "type", "priceKind", "price", "amount", "split", "reserved", "done");
        var own = new AdvertToDraw().type(advert.get("type").getAsString());
        if (advert.has("item")) own.item(advert.getAsJsonObject("item").get("kind").getAsString(), advert.getAsJsonObject("item").get("id").getAsString());
        if (advert.has("sharedItem")) own.sharedItem(advert.get("sharedItem").getAsString());
        if (advert.has("priceKind")) own.priceKind(advert.get("priceKind").getAsString());
        if (advert.has("price")) own.price(advert.get("price").getAsLong());
        if (advert.has("amount")) own.amount(advert.get("amount").getAsLong());
        if (advert.has("split")) own.split(advert.get("split").getAsBoolean());
        if (advert.has("reserved")) own.reserved(advert.get("reserved").getAsLong());
        if (advert.has("done")) own.done();
        return pictures.advert(own);
    }

    private static GuildSearch searchIn(JsonObject by) {
        allowOnly(by, "prefix", "name");
        var search = new GuildSearch();
        if (by.has("prefix")) search.prefix(by.get("prefix").getAsString());
        if (by.has("name")) search.name(by.get("name").getAsString());
        return search;
    }

    private static ChangeSearch changesIn(JsonObject by) {
        allowOnly(by, "from", "to", "territory", "guild", "limit", "after");
        var search = new ChangeSearch();
        if (by.has("from")) search.from(Instant.parse(by.get("from").getAsString()));
        if (by.has("to")) search.to(Instant.parse(by.get("to").getAsString()));
        if (by.has("territory")) search.territory(by.get("territory").getAsString());
        if (by.has("guild")) search.guild(by.get("guild").getAsString());
        return search;
    }

    private static StateSearch statesIn(JsonObject by) {
        allowOnly(by, "from", "to", "limit", "after");
        var search = new StateSearch();
        if (by.has("from")) search.from(Instant.parse(by.get("from").getAsString()));
        if (by.has("to")) search.to(Instant.parse(by.get("to").getAsString()));
        return search;
    }

    private static SinceSearch sinceIn(JsonObject by) {
        allowOnly(by, "territory", "guild", "limit");
        var search = new SinceSearch();
        if (by.has("territory")) search.territory(by.get("territory").getAsString());
        if (by.has("guild")) search.guild(by.get("guild").getAsString());
        if (by.has("limit")) search.limit(by.get("limit").getAsInt());
        return search;
    }

    private static HourSearch hoursIn(JsonObject by) {
        allowOnly(by, "from", "to", "world", "limit", "after");
        var search = new HourSearch();
        if (by.has("from")) search.from(Instant.parse(by.get("from").getAsString()));
        if (by.has("to")) search.to(Instant.parse(by.get("to").getAsString()));
        if (by.has("world")) search.world(by.get("world").getAsString());
        return search;
    }

    private static Pages<Live.WorldRun, Live.WorldRunPage> runsIn(Client api, JsonObject by) {
        allowOnly(by, "world", "limit", "after");
        return by.has("world") ? api.worlds().runs(by.get("world").getAsString()) : api.worlds().runs();
    }

    private static String versionIn(JsonObject options) {
        allowOnly(options, "version");
        return options.get("version").getAsString();
    }

    private static <Item, Page> Pages<Item, Page> inPages(Pages<Item, Page> pages, JsonObject options) {
        allowOnly(options, "from", "to", "territory", "guild", "world", "limit", "after");
        if (options.has("limit")) pages = pages.limit(options.get("limit").getAsLong());
        return options.has("after") ? pages.after(options.get("after").getAsString()) : pages;
    }

    private static JsonObject optionsAt(int place, List<JsonElement> with) {
        return with.size() > place ? with.get(place).getAsJsonObject() : new JsonObject();
    }

    private static Map<String, String> orEmpty(Map<String, String> some) {
        return some == null ? Map.of() : new TreeMap<>(some);
    }

    private static List<JsonObject> atOnce(JsonElement step) {
        if (step.isJsonObject()) return List.of(step.getAsJsonObject());
        return step.getAsJsonArray().asList().stream().map(JsonElement::getAsJsonObject).toList();
    }

    /** A case with a part that this runner doesn't know must not pass by accident. */
    private static void allowOnlyKnown(JsonObject one) {
        allowOnly(one, "about", "in", "notIn", "client", "refused", "requests", "calls");
        if (one.has("client")) allowOnly(one.getAsJsonObject("client"), "key", "program", "longestWait", "timeout", "moreTries", "folder");
        for (var element : one.has("requests") ? one.getAsJsonArray("requests") : new JsonArray()) {
            var request = element.getAsJsonObject();
            allowOnly(request, "to", "path", "query", "headers", "after", "pause", "answer");
            if (request.has("to")) assertTrue(Set.of("api", "data", "elsewhere").contains(request.get("to").getAsString()));
            allowOnly(request.getAsJsonObject("answer"), "status", "headers", "body", "text", "base64", "delay", "drop");
        }
        for (var element : one.has("calls") ? one.getAsJsonArray("calls") : new JsonArray()) {
            for (var step : atOnce(element)) {
                if (step.has("pass")) allowOnly(step, "pass");
                else if (step.has("restart")) allowOnly(step, "restart");
                else {
                    allowOnly(step, "call", "with", "gives", "fails", "within", "take", "byPage");
                    var name = step.get("call").getAsString();
                    assertTrue(METHODS.containsKey(name), "This runner doesn't know the call " + name);
                    assertTrue(step.has("gives") != step.has("fails"), "A call either gives something or fails");
                    if (step.has("fails")) allowOnly(step.getAsJsonObject("fails"), "error", "type", "status", "detail", "requestId", "seconds", "address");
                }
            }
        }
    }

    private static void allowOnly(JsonObject part, String... names) {
        for (var name : part.keySet()) assertTrue(Set.of(names).contains(name), "This runner doesn't know \"" + name + "\" in a case");
    }
}
