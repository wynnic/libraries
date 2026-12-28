package placeholder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.jar.JarFile;
import org.junit.jupiter.api.Test;

class JarTest {
    @Test
    void theJarHasWhatTheGameNeedsToPickOneOfSeveral() throws IOException {
        try (var jar = new JarFile(System.getProperty("jar"))) {
            var text = new String(jar.getInputStream(jar.getEntry("fabric.mod.json")).readAllBytes(), StandardCharsets.UTF_8);
            var mod = JsonParser.parseString(text).getAsJsonObject();
            assertEquals(About.LIBRARY, mod.get("id").getAsString() + "-java/" + mod.get("version").getAsString());
            assertEquals(Client.class.getPackageName(), jar.getManifest().getMainAttributes().getValue("Automatic-Module-Name"));
            // Without this, NeoForge before 1.21.9 takes a library with fabric.mod.json on its class path for a Fabric mod and leaves it out.
            assertEquals("LIBRARY", jar.getManifest().getMainAttributes().getValue("FMLModType"));
            assertNotNull(jar.getEntry("META-INF/LICENSE"));
            assertTrue(jar.stream().filter((entry) -> entry.getName().endsWith(".class")).allMatch((entry) -> entry.getName().startsWith(Client.class.getPackageName().replace('.', '/') + "/")));
        }
    }
}
