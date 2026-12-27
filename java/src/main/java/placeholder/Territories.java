package placeholder;

import java.time.Instant;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

public final class Territories {
    private static final Pages.Kind<Live.TerritoryChange, Live.TerritoryChangePage> CHANGES =
            new Pages.Kind<>(Live.TerritoryChangePage.class, Live.TerritoryChangePage::data, Live.TerritoryChangePage::next, 1000);

    private final Asker asker;

    Territories(Asker asker) {
        this.asker = asker;
    }

    /** Every territory with the guild that holds it now. Its {@code since} is a place for {@link #changesSince}. */
    public CompletableFuture<Live.TerritoryMap> now() {
        return asker.get("/territories/v1", Live.TerritoryMap.class, Function.identity());
    }

    /** Every territory with the guild that held it at that moment. */
    public CompletableFuture<Live.TerritoryMap> at(Instant time) {
        return asker.get("/territories/v1", Live.TerritoryMap.class, Function.identity(), "at", Asker.time(time));
    }

    /** Captures and losses, newest first. Each page also says which times were {@code recorded}. */
    public Pages<Live.TerritoryChange, Live.TerritoryChangePage> changes() {
        return changes(new ChangeSearch());
    }

    public Pages<Live.TerritoryChange, Live.TerritoryChangePage> changes(ChangeSearch only) {
        return new Pages<>(asker, CHANGES, "/territories/v1/changes",
                "from", Asker.time(only.from), "to", Asker.time(only.to), "territory", only.territory, "guild", only.guild);
    }

    /**
     * One page of what came after a place, oldest first. Its {@code next} is your new place: save it, and go on from there whenever you like.
     * Begin with {@code latest}, or with the {@code since} of the map now. After a page with changes, ask again at once. After an empty one, wait 10 seconds.
     * If we don't know the place any more, you get an {@link ApiException} with the type {@code /errors#unknown-number}. Begin again then. Captures may be missing in between.
     */
    public CompletableFuture<Live.TerritoryChangePage> changesSince(String place) {
        return changesSince(place, new SinceSearch());
    }

    public CompletableFuture<Live.TerritoryChangePage> changesSince(String place, SinceSearch only) {
        return asker.get("/territories/v1/changes", Live.TerritoryChangePage.class, Function.identity(),
                "since", place, "territory", only.territory, "guild", only.guild, "limit", only.limit == null ? null : only.limit.toString());
    }
}
