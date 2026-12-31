package com.wynnic;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

public final class Guilds {
    private static final Pages.Kind<Live.GuildDay, Live.GuildDayPage> DAYS =
            new Pages.Kind<>(Live.GuildDayPage.class, Live.GuildDayPage::data, Live.GuildDayPage::next, 1000);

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

    /**
     * A guild now, with its members. It needs a key. {@code leftOut} says how many members asked us to leave them out.
     * When our API is full or can't be reached, the call fails with a {@link BusyException}.
     */
    public CompletableFuture<Live.GuildMemberList> members(String uuid) {
        return asker.lookUp("guild/uuid/" + Asker.encodedSmall(uuid) + "?identifier=uuid", "/guilds/v1/" + Asker.encoded(uuid) + "/members", Live.GuildMemberList.class, Function.identity());
    }

    /** A guild's totals for each day, newest first. Subtract two days to know what it gained. Only {@code xp} is different, because it starts again with each level. After a level-up, the guild gained {@code xpNeeded} minus {@code xp} of the first day, plus {@code xpNeeded} of each level in between, plus {@code xp} of the last day. The wars of a single day are only a rough number, because Wynncraft updates its ranking late. */
    public Pages<Live.GuildDay, Live.GuildDayPage> days(String uuid) {
        return new Pages<>(asker, DAYS, "/guilds/v1/" + Asker.encoded(uuid) + "/days");
    }

    /** The totals of all guilds on one day in UTC, such as {@code 2026-12-26}. A day that we didn't record is an {@link ApiException} with the type {@code /errors#day-not-recorded}. */
    public CompletableFuture<Live.AllGuildsDay> onDay(String day) {
        return asker.get("/guilds/v1/days/" + Asker.encoded(day), Live.AllGuildsDay.class, Function.identity());
    }
}
