package placeholder;

import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

public final class Annihilation {
    private final Asker asker;

    Annihilation(Asker asker) {
        this.asker = asker;
    }

    /** When Prelude to Annihilation starts. If {@code guess} is true, say so when you show it. */
    public CompletableFuture<Live.AnnihilationAnswer> next() {
        return asker.get("/annihilation/v1", Live.AnnihilationAnswer.class, Function.identity());
    }
}
