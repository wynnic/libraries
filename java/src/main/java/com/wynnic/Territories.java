package com.wynnic;

import java.time.Instant;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.LongFunction;

public final class Territories {
    private static final Pages.Kind<Live.TerritoryChange, Live.TerritoryChangePage> CHANGES =
            new Pages.Kind<>(Live.TerritoryChangePage.class, Live.TerritoryChangePage::data, Live.TerritoryChangePage::next, 1000);
    private static final Pages.Kind<Live.TerritoryState, Live.TerritoryStatePage> STATES =
            new Pages.Kind<>(Live.TerritoryStatePage.class, Live.TerritoryStatePage::data, Live.TerritoryStatePage::next, 1000);

    private final Asker asker;
    private final LongFunction<CompletableFuture<Void>> pauses;

    Territories(Asker asker, LongFunction<CompletableFuture<Void>> pauses) {
        this.asker = asker;
        this.pauses = pauses;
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
     * What Wynncraft's list said about one territory, newest first: whether it was a headquarters, its treasury and defences, and what it made and had in store. Recorded since 2 January 2027.
     * {@code territory} is its exact name. A day has about 1,440 entries, so ask for a time or a limit. Each page also says which times were {@code recorded}.
     */
    public Pages<Live.TerritoryState, Live.TerritoryStatePage> states(String territory) {
        return states(territory, new StateSearch());
    }

    public Pages<Live.TerritoryState, Live.TerritoryStatePage> states(String territory, StateSearch only) {
        return new Pages<>(asker, STATES, "/territories/v1/states",
                "territory", Objects.requireNonNull(territory), "from", Asker.time(only.from), "to", Asker.time(only.to));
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
        return asker.get("/territories/v1/changes", Live.TerritoryChangePage.class, Function.identity(), since(place, only));
    }

    /**
     * Gives your function every page that came after a place, and then each new one, until you close what you get. It asks and waits as {@link #changesSince} says, so a page can be empty.
     * Save the {@code next} of a page once you are done with it, and go on from there after a restart. If your program ends before that, the same page comes again.
     * An error ends the loop, also one that your function throws, and {@code failed} gets it. Begin a new one then, from your place, or from the map now if we don't know that place any more.
     * Both functions run on another thread, for one page at a time. Run one loop on your server, and not one for each visitor of a web page.
     */
    public Following follow(String place, Consumer<? super Live.TerritoryChangePage> each, Consumer<? super Throwable> failed) {
        return follow(place, new SinceSearch(), each, failed);
    }

    /** The same for one territory or one guild. The {@code limit} is for each page. */
    public Following follow(String place, SinceSearch only, Consumer<? super Live.TerritoryChangePage> each, Consumer<? super Throwable> failed) {
        return new Following(asker, pauses, "/territories/v1/changes", since(Objects.requireNonNull(place), only), Objects.requireNonNull(each), Objects.requireNonNull(failed));
    }

    private static String[] since(String place, SinceSearch only) {
        return new String[] {"since", place, "territory", only.territory, "guild", only.guild, "limit", only.limit == null ? null : only.limit.toString()};
    }
}
