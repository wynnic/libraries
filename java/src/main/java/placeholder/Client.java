package placeholder;

import java.time.Instant;
import java.time.InstantSource;

/**
 * Everything the library can ask, grouped by subject. Make one and use it everywhere.
 *
 * <p>No call holds up your thread. It gives a {@link java.util.concurrent.CompletableFuture} that fails with an {@link ApiException} or a
 * {@link NoAnswerException}. What you add to it usually runs on another thread, so go back to your own before you touch the game.
 * If you cancel it, the request can still go on.
 *
 * <p>Answers are kept as long as the API says, and everybody who asks gets the same objects. Don't change a list that you get.
 *
 * <p>There is nothing to close, and nothing here keeps your program running.
 */
public final class Client {
    private final Territories territories;
    private final Guilds guilds;

    public Client() {
        this(new Settings());
    }

    public Client(Settings settings) {
        this(settings, Instant::now);
    }

    Client(Settings settings, InstantSource clock) {
        var asker = new Asker(settings, clock);
        territories = new Territories(asker);
        guilds = new Guilds(asker);
    }

    public Territories territories() {
        return territories;
    }

    public Guilds guilds() {
        return guilds;
    }
}
