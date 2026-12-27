package placeholder;

import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

public final class Worlds {
    private static final Pages.Kind<Live.WorldHour, Live.WorldHourPage> HOURS =
            new Pages.Kind<>(Live.WorldHourPage.class, Live.WorldHourPage::data, Live.WorldHourPage::next, 168);
    private static final Pages.Kind<Live.WorldRun, Live.WorldRunPage> RUNS =
            new Pages.Kind<>(Live.WorldRunPage.class, Live.WorldRunPage::data, Live.WorldRunPage::next, 1000);

    private final Asker asker;

    Worlds(Asker asker) {
        this.asker = asker;
    }

    /** The worlds now, with their age and how many players can be seen. Only {@code total} counts everybody. */
    public CompletableFuture<Live.WorldList> now() {
        return asker.get("/worlds/v1", Live.WorldList.class, Function.identity());
    }

    /** Players in each hour, in total and on each world, newest first. Each page also says which times were {@code recorded}. */
    public Pages<Live.WorldHour, Live.WorldHourPage> hours() {
        return hours(new HourSearch());
    }

    public Pages<Live.WorldHour, Live.WorldHourPage> hours(HourSearch only) {
        return new Pages<>(asker, HOURS, "/worlds/v1/hours", "from", Asker.time(only.from), "to", Asker.time(only.to), "world", only.world);
    }

    /** When each world was first and last seen, newest first. */
    public Pages<Live.WorldRun, Live.WorldRunPage> runs() {
        return runs(null);
    }

    /** The same for one world, by its exact name, such as {@code EU3}. */
    public Pages<Live.WorldRun, Live.WorldRunPage> runs(String world) {
        return new Pages<>(asker, RUNS, "/worlds/v1/runs", "world", world);
    }
}
