package placeholder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Asks the real API and the real files a few times, without a key. It runs once a day and is no part of the checks. */
@Tag("real")
class RealTest {
    private static final Client API = new Client();

    @Test
    void theTerritoriesAndAGuildThatHoldsOne() {
        var territories = API.territories().now().join();
        assertNotNull(territories.since());
        var held = territories.data().stream().filter((territory) -> territory.guild() != null).findFirst().orElseThrow();
        assertNotNull(held.name());
        assertEquals(held.guild().uuid(), API.guilds().get(held.guild().uuid()).join().uuid());
    }

    @Test
    void twoCaptures() {
        var changes = API.territories().changes().limit(2).toList().join();
        assertEquals(2, changes.size());
        for (var change : changes) {
            assertNotNull(change.at());
            assertNotNull(change.territory());
        }
    }

    @Test
    void theWorlds() {
        var worlds = API.worlds().now().join().data();
        assertFalse(worlds.isEmpty());
        assertNotNull(worlds.get(0).name());
    }

    @Test
    void aDataFileThatFitsItsManifest() {
        var speed = API.files().attackSpeeds().join().get(0);
        assertNotNull(speed.id());
        assertTrue(speed.hitsPerSecond() > 0);
    }
}
