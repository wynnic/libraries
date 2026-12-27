package placeholder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.sun.management.ThreadMXBean;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import java.util.zip.GZIPOutputStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** What the shared cases don't show about files. */
class DataFilesTest {
    private static final String VERSION = "1.0-aaaaaaaa";
    private static final Map<String, String> KEPT = Map.of("Cache-Control", "max-age=300");
    private static final Map<String, String> METHODS = Map.of("pools", "lootPools", "history-before-wynn-2", "historyBeforeWynn2");

    @TempDir
    Path folder;

    private StandIn server;

    @BeforeEach
    void start() throws IOException {
        server = new StandIn();
    }

    @AfterEach
    void stop() {
        server.close();
    }

    @Test
    void everyPublishedDataFileHasAMethod() throws Exception {
        var paths = JsonParser.parseString(Files.readString(Path.of("../descriptions/data.json"))).getAsJsonObject().getAsJsonObject("paths").keySet();
        var published = paths.stream().filter((path) -> !path.matches(".*/manifest\\.json|/index\\.json|/months/.*")).toList();
        assertFalse(published.isEmpty());
        for (var path : published) {
            var dataset = path.split("/")[1];
            var file = path.substring(path.lastIndexOf('/') + 1).replace(".json", "");
            var method = METHODS.getOrDefault(file, Pattern.compile("-(\\w)").matcher(file).replaceAll((found) -> found.group(1).toUpperCase()));
            var content = file.startsWith("history") || file.equals("changelog") ? "{}" : "[]";
            var arguments = new ArrayList<Object>();
            if (file.equals("changelog")) arguments.add(dataset);

            assertEquals(path.replace("{version}", VERSION), lastAskedBy(method, arguments, file, content));
            if (!path.contains("{version}")) continue;
            arguments.add("0.9-bbbbbbbb");
            assertEquals(path.replace("{version}", "0.9-bbbbbbbb"), lastAskedBy(method, arguments, file, content));
        }
    }

    private String lastAskedBy(String method, List<Object> arguments, String file, String content) throws Exception {
        try (var own = new StandIn()) {
            var answer = new StandIn.Request(null, "", null, null, null, StandIn.answer(200, KEPT, content));
            var versioned = !file.startsWith("history") && !file.equals("corrections");
            own.expect(versioned ? List.of(manifest(file, content), answer) : List.of(answer));
            var files = new Client(new Settings().dataAddress(own.data)).files();
            var types = arguments.stream().map(Object::getClass).toArray(Class<?>[]::new);
            ((CompletableFuture<?>) DataFiles.class.getMethod(method, types).invoke(files, arguments.toArray())).join();
            return own.came.get(own.came.size() - 1).path();
        }
    }

    @Test
    void twoProgramsCanShareAFolderAndADamagedFileInItIsFetchedAgain() throws IOException {
        var file = new StandIn.Request(null, "", null, null, null, StandIn.answer(200, KEPT, "[]"));
        server.expect(List.of(manifest("gear", "[]"), file, manifest("gear", "[]"), manifest("gear", "[]"), file));
        assertEquals(List.of(), clientHere().files().gear().join());
        assertEquals(List.of(), clientHere().files().gear().join());
        assertEquals(3, server.came.size());
        try (var left = Files.walk(folder)) {
            assertFalse(left.anyMatch((path) -> path.toString().contains("unfinished")));
        }

        Files.writeString(folder.resolve("items/v1/" + VERSION + "/gear.json"), "[{\"id\":");
        assertEquals(List.of(), clientHere().files().gear().join());
        assertEquals(5, server.came.size());
    }

    @Test
    void aFolderIsEnoughWhenNobodyListensAtTheAddress() {
        var file = new StandIn.Request(null, "", null, null, null, StandIn.answer(200, KEPT, "[{\"id\":\"Az\",\"class\":\"mage\"}]"));
        server.expect(List.of(manifest("gear", "[{\"id\":\"Az\",\"class\":\"mage\"}]"), file));
        clientHere().files().gear().join();
        server.close();
        assertEquals("mage", clientHere().files().gear().join().get(0).playerClass());
        assertEquals("Az", clientHere().files().gear(VERSION).join().get(0).id());
    }

    @Test
    void cancellingOneCallDoesNotStopAnEqualOne() {
        server.expect(List.of(manifest("gear", "[]"), new StandIn.Request(null, "", null, null, null, new StandIn.Answer(200, KEPT, null, "[]", null, 0.2, null))));
        var api = clientHere();
        var cancelled = api.files().gear();
        var other = api.files().gear();
        cancelled.cancel(true);
        assertEquals(List.of(), other.join());
    }

    /** Whoever reads, unpacks or checks a file of some megabytes also reserves at least as much memory. */
    @Test
    void filesAreNotReadOrCheckedOnTheThreadOfTheCaller() throws IOException {
        var large = "[" + "{\"id\":\"Az\"},".repeat(300_000) + "{\"id\":\"Az\"}]";
        var path = folder.resolve("items/v1/" + VERSION + "/gear.json");
        Files.createDirectories(path.getParent());
        Files.writeString(path, large);
        Files.writeString(path.resolveSibling("gear.json.sha256"), Bytes.sha256(large.getBytes(StandardCharsets.UTF_8)));
        clientHere().files().tools(VERSION);
        var api = clientHere();
        assertEquals(300_001, awayFromHere(() -> api.files().gear(VERSION)).size());

        var packed = new ByteArrayOutputStream();
        try (var gzip = new GZIPOutputStream(packed)) {
            gzip.write(large.getBytes(StandardCharsets.UTF_8));
        }
        var listed = "{\"files\":[{\"path\":\"/months/v1/2026-12/1/a.csv.gz\",\"sha256\":\"" + Bytes.sha256(packed.toByteArray()) + "\"}]}";
        try (var months = new StandIn()) {
            months.expect(List.of(
                    new StandIn.Request(null, "", null, null, null, StandIn.answer(200, KEPT, listed)),
                    new StandIn.Request(null, "", null, null, null, new StandIn.Answer(200, KEPT, null, null, Base64.getEncoder().encodeToString(packed.toByteArray()), null, null))));
            var reader = new Client(new Settings().dataAddress(months.data));
            assertEquals(large, awayFromHere(() -> reader.months().file("2026-12", 1, "a.csv.gz")));
            assertEquals(large, awayFromHere(() -> reader.months().file("2026-12", 1, "a.csv.gz")));
            assertEquals(listed, reader.months().file("2026-12", 1, "manifest.json").join());
            assertEquals(2, months.came.size());
        }
    }

    private static <Answer> Answer awayFromHere(Supplier<CompletableFuture<Answer>> call) {
        var threads = (ThreadMXBean) ManagementFactory.getThreadMXBean();
        var here = Thread.currentThread().getId();
        var before = threads.getThreadAllocatedBytes(here);
        var answer = call.get();
        var used = threads.getThreadAllocatedBytes(here) - before;
        assertTrue(used < 1_000_000, used + " bytes on the thread of the caller");
        return answer.join();
    }

    @Test
    void aVersionOrDatasetThatIsNoneIsRefusedBeforeAnythingIsAsked() {
        assertThrows(IllegalArgumentException.class, () -> clientHere().files().gear("../.."));
        assertThrows(IllegalArgumentException.class, () -> clientHere().files().changelog("../items"));
        assertEquals(0, server.came.size());
    }

    @Test
    void valuesOfAnyTypeKeepWholeNumbersWhole() {
        var content = "[{\"id\":\"camp\",\"requirements\":[{\"type\":\"COMBAT_LEVEL\",\"value\":100},{\"type\":\"QUEST\",\"value\":\"Ice Nations\"}]}]";
        server.expect(List.of(manifest("camps", content), new StandIn.Request(null, "", null, null, null, StandIn.answer(200, KEPT, content))));
        var requirements = clientHere().files().camps().join().get(0).requirements();
        assertEquals(List.of(100L, "Ice Nations"), requirements.stream().map(Data.Requirement::value).toList());
    }

    private Client clientHere() {
        return new Client(new Settings().dataAddress(server.data).folder(folder));
    }

    private static StandIn.Request manifest(String file, String content) {
        var sum = Bytes.sha256(content.getBytes(StandardCharsets.UTF_8));
        var text = "{\"current\":\"" + VERSION + "\",\"files\":[{\"path\":\"" + VERSION + "/" + file + ".json\",\"sha256\":\"" + sum + "\"}]}";
        return new StandIn.Request(null, "", null, null, null, StandIn.answer(200, KEPT, text));
    }
}
