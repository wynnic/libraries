package placeholder;

import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

public final class WorldEvents {
    private final Asker asker;

    WorldEvents(Asker asker) {
        this.asker = asker;
    }

    /** Every world event, with its places and its next start. Most starts are known only 5 minutes ahead. */
    public CompletableFuture<Live.WorldEventList> all() {
        return asker.get("/world-events/v1", Live.WorldEventList.class, Function.identity());
    }
}
