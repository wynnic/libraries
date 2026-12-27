package placeholder;

import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

public final class GuildColors {
    private final Asker asker;

    GuildColors(Asker asker) {
        this.asker = asker;
    }

    /** The colours of guilds on the map of Wynntils. Credit Wynntils if you use them. */
    public CompletableFuture<Live.GuildColorList> all() {
        return asker.get("/guild-colors/v1", Live.GuildColorList.class, Function.identity());
    }
}
