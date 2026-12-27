package placeholder;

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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiFunction;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

/** Runs the shared cases. Their rules are in cases/README.md. */
class CasesTest {
    private static final Path CASES = Path.of("../cases");
    private static final String LIBRARY = System.getProperty("library");
    private static final Gson GSON = new GsonBuilder().serializeNulls().create();

    private static final Map<String, BiFunction<Client, JsonArray, CompletableFuture<?>>> METHODS = Map.of(
            "territories.now", (api, with) -> api.territories().now(),
            "territories.at", (api, with) -> api.territories().at(Instant.parse(with.get(0).getAsString())),
            "guilds.find", (api, with) -> api.guilds().find(searchIn(with.get(0).getAsJsonObject())),
            "guilds.get", (api, with) -> api.guilds().get(with.get(0).getAsString()),
            "guilds.onDay", (api, with) -> api.guilds().onDay(with.get(0).getAsString()));

    private static final Set<String> NOT_BUILT_YET = Set.of(
            "territories.changes", "territories.changesSince", "guilds.days", "worlds.now", "worlds.hours", "worlds.runs", "worldEvents.all",
            "annihilation.next", "weights.all", "guildColors.all", "adverts.all", "months.all", "months.file");

    private static final Map<String, Class<? extends Exception>> ERRORS =
            Map.of("api", ApiException.class, "limit", LimitException.class, "no-answer", NoAnswerException.class);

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
                    var missing = callsIn(one).map((call) -> call.get("call").getAsString()).filter(NOT_BUILT_YET::contains).findFirst();
                    assumeTrue(missing.isEmpty(), () -> "Not built yet in Java: " + missing.get());
                    run(text);
                }));
            }
        }
        assertFalse(tests.isEmpty());
        return tests.stream();
    }

    private static void run(String text) throws Exception {
        try (var server = new StandIn()) {
            var filled = text.replace("{library}", LIBRARY).replace("{api}", server.api).replace("{elsewhere}", server.elsewhere);
            var one = JsonParser.parseString(filled).getAsJsonObject();
            var client = one.has("client") ? one.getAsJsonObject("client") : new JsonObject();
            var key = client.has("key") ? client.get("key").getAsString() : null;
            var clock = new AtomicReference<>(Instant.now());

            if (one.has("refused")) {
                assertSafe(assertThrows(IllegalArgumentException.class, () -> new Client(settingsIn(client), clock::get)), key);
                return;
            }
            List<StandIn.Request> requests = one.has("requests")
                    ? GSON.fromJson(one.get("requests"), new TypeToken<List<StandIn.Request>>() {}.getType())
                    : List.of();
            server.expect(requests);

            var api = new Client(settingsIn(client).apiAddress(server.api), clock::get);
            for (var step : one.getAsJsonArray("calls")) {
                if (step.isJsonObject() && step.getAsJsonObject().has("pass")) {
                    var seconds = step.getAsJsonObject().get("pass").getAsLong();
                    clock.updateAndGet((now) -> now.plusSeconds(seconds));
                } else if (step.isJsonObject() && step.getAsJsonObject().has("restart")) {
                    api = new Client(settingsIn(client).apiAddress(server.api), clock::get);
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
            }
        }
    }

    private static void callAll(Client api, List<JsonObject> calls, String key) {
        var from = System.nanoTime();
        var started = new ArrayList<Runnable>();
        for (var call : calls) {
            var name = call.get("call").getAsString();
            var result = METHODS.get(name).apply(api, call.getAsJsonArray("with"));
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

    private static void check(JsonObject call, Object outcome, String key) {
        if (call.has("gives")) {
            if (outcome instanceof Throwable error) throw new AssertionError("The call failed", error);
            assertSame(call.get("gives"), GSON.toJsonTree(outcome), "");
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
        } else {
            assertEquals(Set.of(), fails.keySet());
        }
        assertSafe(error, key);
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
        var printed = new StringWriter();
        error.printStackTrace(new PrintWriter(printed));
        var everything = (printed + error.toString()).toLowerCase();
        assertFalse(key != null && everything.contains(key.strip().toLowerCase()), "The error shows the key");
        assertFalse(everything.contains("authorization") || everything.contains(LIBRARY.toLowerCase()), "The error shows the headers");
    }

    private static Settings settingsIn(JsonObject client) {
        var settings = new Settings();
        if (client.has("key")) settings.key(client.get("key").getAsString());
        if (client.has("program")) settings.program(client.get("program").getAsString());
        if (client.has("longestWait")) settings.longestWait(secondsIn(client.get("longestWait")));
        if (client.has("timeout")) settings.timeout(secondsIn(client.get("timeout")));
        return settings;
    }

    private static Duration secondsIn(JsonElement number) {
        return Duration.ofMillis((long) (number.getAsDouble() * 1000));
    }

    private static GuildSearch searchIn(JsonObject by) {
        allowOnly(by, "prefix", "name");
        var search = new GuildSearch();
        if (by.has("prefix")) search.prefix(by.get("prefix").getAsString());
        if (by.has("name")) search.name(by.get("name").getAsString());
        return search;
    }

    private static Map<String, String> orEmpty(Map<String, String> some) {
        return some == null ? Map.of() : new TreeMap<>(some);
    }

    private static List<JsonObject> atOnce(JsonElement step) {
        if (step.isJsonObject()) return List.of(step.getAsJsonObject());
        return step.getAsJsonArray().asList().stream().map(JsonElement::getAsJsonObject).toList();
    }

    private static Stream<JsonObject> callsIn(JsonObject one) {
        if (!one.has("calls")) return Stream.empty();
        return one.getAsJsonArray("calls").asList().stream().flatMap((step) -> atOnce(step).stream()).filter((step) -> !step.has("pass") && !step.has("restart"));
    }

    /** A case with a part that this runner doesn't know must not pass by accident. */
    private static void allowOnlyKnown(JsonObject one) {
        allowOnly(one, "about", "in", "notIn", "client", "refused", "requests", "calls");
        if (one.has("client")) allowOnly(one.getAsJsonObject("client"), "key", "program", "longestWait", "timeout");
        for (var element : one.has("requests") ? one.getAsJsonArray("requests") : new JsonArray()) {
            var request = element.getAsJsonObject();
            allowOnly(request, "to", "path", "query", "headers", "after", "answer");
            if (request.has("to")) assertTrue(Set.of("api", "elsewhere").contains(request.get("to").getAsString()));
            allowOnly(request.getAsJsonObject("answer"), "status", "headers", "body", "text", "base64", "delay", "drop");
        }
        for (var element : one.has("calls") ? one.getAsJsonArray("calls") : new JsonArray()) {
            for (var step : atOnce(element)) {
                if (step.has("pass")) allowOnly(step, "pass");
                else if (step.has("restart")) allowOnly(step, "restart");
                else {
                    allowOnly(step, "call", "with", "gives", "fails", "within", "take", "byPage");
                    var name = step.get("call").getAsString();
                    assertTrue(METHODS.containsKey(name) || NOT_BUILT_YET.contains(name), "This runner doesn't know the call " + name);
                    assertTrue(step.has("gives") != step.has("fails"), "A call either gives something or fails");
                    if (step.has("fails")) allowOnly(step.getAsJsonObject("fails"), "error", "type", "status", "detail", "requestId", "seconds");
                }
            }
        }
    }

    private static void allowOnly(JsonObject part, String... names) {
        for (var name : part.keySet()) assertTrue(Set.of(names).contains(name), "This runner doesn't know \"" + name + "\" in a case");
    }
}
