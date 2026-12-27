package placeholder;

import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

public final class Weights {
    private final Asker asker;

    Weights(Asker asker) {
        this.asker = asker;
    }

    /** How much each bonus of an item counts, in the opinion of Wynnpool's team. */
    public CompletableFuture<Live.WeightList> all() {
        return asker.get("/weights/v1", Live.WeightList.class, Function.identity());
    }
}
