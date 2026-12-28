package placeholder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.lang.reflect.Modifier;
import java.net.URI;
import java.net.URLClassLoader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import javax.tools.ToolProvider;
import net.minecraft.client.Minecraft;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ReadmeTest {
    private static final Pattern EXAMPLE = Pattern.compile("```java\n(.+?)```", Pattern.DOTALL);
    private static final String IMPORTS = "import java.time.*;\nimport placeholder.*;\n";
    private static final String GUILD = "0dd24dcc-370c-4e27-a1b4-2dfa92e76667";

    @TempDir
    Path folder;

    private final String readme = Files.readString(Path.of("README.md"));
    private final List<String> examples = EXAMPLE.matcher(readme).results().map((found) -> found.group(1)).toList();

    ReadmeTest() throws IOException {}

    @Test
    void itHasFewerThanAHundredLines() {
        assertTrue(readme.lines().count() < 100);
    }

    @Test
    void theFirstExamplePrintsWhatTheReadmeSays() throws Exception {
        var printed = readme.split("```text\n")[1].split("```")[0];
        assertEquals(printed, run("Example", examples.get(0), "Example.main(new String[0]);"));
    }

    @Test
    void theExampleForAModGoesBackToTheThreadOfTheGame() throws Exception {
        assertEquals("ExamplePlayer\n", runInAMod(StandIn.answer(200, null, "{\"data\":[{\"player\":{\"name\":\"ExamplePlayer\"}}]}")));
        assertEquals("The API can't answer now. Try again in 20 s. Or ask https://api.wynncraft.com/v3/guild/uuid/" + GUILD + "?identifier=uuid\n",
                runInAMod(StandIn.answer(503, Map.of("Retry-After", "20"), "")));
        assertFalse(runInAMod(StandIn.answer(404, null, "")).contains("wynncraft"));
    }

    private String runInAMod(StandIn.Answer answer) throws Exception {
        Minecraft.start();
        var statements = "MyMod.showMembers(\"" + GUILD + "\"); net.minecraft.client.Minecraft.awaitTask();";
        return run("MyMod", examples.get(1), statements, List.of(new StandIn.Request(null, "/guilds/v1/" + GUILD + "/members", null, null, null, answer)));
    }

    @Test
    void theExampleWithPagesReadsThem() throws Exception {
        var printed = run("None", "", examples.get(2));
        assertTrue(printed.lines().count() > 0 && printed.lines().allMatch((line) -> line.endsWith("Z Ragni")), printed);
    }

    @Test
    void theExampleWithAnErrorPrintsTheDetail() throws Exception {
        assertFalse(run("None", "", examples.get(3)).isBlank());
        assertEquals(4, examples.size());
    }

    @Test
    void itListsEveryMethod() {
        var missing = new ArrayList<String>();
        for (var subject : Client.class.getDeclaredMethods()) {
            if (!Modifier.isPublic(subject.getModifiers())) continue;
            for (var method : subject.getReturnType().getDeclaredMethods()) {
                var name = subject.getName() + "()." + method.getName() + "(";
                if (Modifier.isPublic(method.getModifiers()) && !readme.contains("`" + name)) missing.add(name);
            }
        }
        assertEquals(List.of(), missing);
    }

    @Test
    void theSentenceForAModNamesTheAddressesThatAreAsked() {
        var sentence = readme.lines().filter((line) -> line.startsWith("> ")).collect(Collectors.joining());
        for (var address : List.of(About.API_ADDRESS, About.DATA_ADDRESS)) assertTrue(sentence.contains(URI.create(address).getHost()), address);
    }

    private String run(String name, String example, String statements) throws Exception {
        return run(name, example, statements, answersInCases());
    }

    /** Compiles an example and runs it. Only the addresses are changed. */
    private String run(String name, String example, String statements, List<StandIn.Request> answers) throws Exception {
        try (var server = new StandIn()) {
            server.answerFrom(answers);
            var here = "new Settings().apiAddress(\"" + server.api + "\").dataAddress(\"" + server.data + "\")";
            var run = IMPORTS + "public class Run { public static void run() throws Exception {\n" + statements + "\n} }";
            var files = new ArrayList<String>(List.of("-Xlint:all", "-Werror", "--release", "17", "-proc:none", "-d", folder.toString(), "-cp", System.getProperty("java.class.path")));
            for (var source : List.of(List.of("Run", run), List.of(name, example))) {
                var file = folder.resolve(source.get(0) + ".java");
                var code = source.get(1).replace("new Client()", "new Client(new Settings())").replace("new Settings()", here);
                files.add(Files.writeString(file, code).toString());
            }
            var problems = new ByteArrayOutputStream();
            assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, problems, problems, files.toArray(String[]::new)), problems::toString);

            var before = System.out;
            var printed = new ByteArrayOutputStream();
            try (var loader = new URLClassLoader(new URL[] {folder.toUri().toURL()})) {
                System.setOut(new PrintStream(printed, true, StandardCharsets.UTF_8));
                loader.loadClass("Run").getMethod("run").invoke(null);
            } finally {
                System.setOut(before);
            }
            return printed.toString(StandardCharsets.UTF_8).replace("\r\n", "\n");
        }
    }

    /** Cases in which nothing fails come first, and ordinary answers before others. */
    private static List<StandIn.Request> answersInCases() throws IOException {
        var cases = new ArrayList<JsonElement>();
        try (var files = Files.newDirectoryStream(Path.of("../cases"), "*.json")) {
            var sorted = new TreeSet<Path>();
            files.forEach(sorted::add);
            for (var file : sorted) cases.add(JsonParser.parseString(Files.readString(file)));
        }
        cases.sort(Comparator.comparing((one) -> one.toString().contains("\"fails\"")));
        var all = new ArrayList<StandIn.Request>();
        for (var one : cases) {
            var requests = one.getAsJsonObject().get("requests");
            if (requests != null) all.addAll(new Gson().fromJson(requests, new TypeToken<List<StandIn.Request>>() {}));
        }
        all.sort(Comparator.comparing((one) -> one.answer().status() != null && one.answer().status() != 200));
        return all;
    }
}
