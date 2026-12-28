package libtest;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.AlertScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import placeholder.Client;
import placeholder.GuildSearch;
import placeholder.Settings;

public final class Shown {
    private static final Logger LOG = LoggerFactory.getLogger("libtest");
    private static final String ADDRESS = System.getProperty("libtest.address");
    private static final long QUIT_AFTER = Long.getLong("libtest.quitAfter", 0);

    private static long asked, lastTick, longestGap, ticksWaited;
    private static boolean answered;
    private static int titleTicks, shownTicks, allTicks;
    private static Class<?> seen;
    private static Component answer;

    public static void tick() {
        var game = Minecraft.getInstance();
        if (Screens.current(game) != null && Screens.current(game).getClass() != seen) {
            seen = Screens.current(game).getClass();
            LOG.info("screen: {}", seen.getSimpleName());
        }
        // A screen that waits for a click must not leave the game running.
        if (QUIT_AFTER > 0 && asked == 0 && ++allTicks > 1200) game.stop();
        var there = game.level != null || Screens.current(game) instanceof TitleScreen || Screens.current(game) instanceof AlertScreen;
        if (!there) return;
        var now = System.nanoTime() / 1_000_000;
        // The first seconds of a title screen stutter on their own.
        if (++titleTicks < 100) return;
        if (asked == 0) ask(now);
        else if (!answered) {
            ticksWaited++;
            if (now - lastTick > 100) LOG.info("tick gap of {} ms, {} ms after asking", now - lastTick, now - asked);
            longestGap = Math.max(longestGap, now - lastTick);
        }
        lastTick = now;
        if (answer != null && !(Screens.current(game) instanceof AlertScreen)) {
            var back = Screens.current(game);
            Screens.show(game, new AlertScreen(() -> Screens.show(game, back), Component.literal("Library test"), answer));
            answer = null;
            LOG.info("shown in the game");
            shownTicks = titleTicks;
        }
        if (shownTicks > 0 && titleTicks == shownTicks + 40) Screens.shoot(game);
        if (QUIT_AFTER > 0 && now - asked >= QUIT_AFTER * 1000) {
            LOG.info("closing the game, answered: {}", answered);
            game.stop();
        }
    }

    private static void ask(long now) {
        asked = now;
        var settings = new Settings().program("libtest/1.0").timeout(java.time.Duration.ofMinutes(2));
        if (ADDRESS != null) settings.apiAddress(ADDRESS).dataAddress(ADDRESS);
        var api = new Client(settings);
        var guilds = api.guilds().find(new GuildSearch().prefix("Aeq"));
        var gear = api.files().gear();
        LOG.info("asked, holding the game's thread for {} ms; library from {}", System.nanoTime() / 1_000_000 - now,
                Client.class.getProtectionDomain().getCodeSource().getLocation());
        guilds.thenCombine(gear, (found, items) -> "Guild: " + found.get(0).name() + "\nItems in the gear file: " + items.size())
                .whenComplete((text, error) -> Minecraft.getInstance().execute(() -> {
                    answered = true;
                    LOG.info("answered after {} ms, {} ticks meanwhile, longest gap {} ms", System.nanoTime() / 1_000_000 - asked, ticksWaited, longestGap);
                    if (error != null) LOG.error("failed", error);
                    else LOG.info("{}", text.replace('\n', ';'));
                    answer = Component.literal(error == null ? text : error.toString());
                }));
    }
}
