package placeholder;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

public final class Guilds {
    private final Asker asker;

    Guilds(Asker asker) {
        this.asker = asker;
    }

    /** Every guild with this prefix or this whole name. Always a list, because prefixes aren't unique and names get used again. Capitals don't matter. */
    public CompletableFuture<List<Live.GuildDetails>> find(GuildSearch by) {
        return asker.get("/guilds/v1", Live.GuildList.class, Live.GuildList::data, "prefix", by.prefix, "name", by.name);
    }

    /** One guild, with the names it had before. */
    public CompletableFuture<Live.GuildWithNames> get(String uuid) {
        return asker.get("/guilds/v1/" + Asker.encoded(uuid), Live.GuildAnswer.class, Live.GuildAnswer::data);
    }

    /** The totals of all guilds on one day in UTC, such as {@code 2026-12-26}. A day that we didn't record is an {@link ApiException} with the type {@code /errors#day-not-recorded}. */
    public CompletableFuture<Live.AllGuildsDay> onDay(String day) {
        return asker.get("/guilds/v1/days/" + Asker.encoded(day), Live.AllGuildsDay.class, Function.identity());
    }
}
