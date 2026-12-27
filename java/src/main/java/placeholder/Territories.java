package placeholder;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

public final class Territories {
    private final Asker asker;

    Territories(Asker asker) {
        this.asker = asker;
    }

    /** Every territory with the guild that holds it now. */
    public CompletableFuture<Live.TerritoryMap> now() {
        return asker.get("/territories/v1", Live.TerritoryMap.class, Function.identity());
    }

    /** Every territory with the guild that held it at that moment. */
    public CompletableFuture<Live.TerritoryMap> at(Instant time) {
        return asker.get("/territories/v1", Live.TerritoryMap.class, Function.identity(), "at", time.truncatedTo(ChronoUnit.MILLIS).toString());
    }
}
