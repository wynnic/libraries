package placeholder;

import java.util.List;
import java.util.Map;

// Written by "./gradlew types" from descriptions/api.json. Don't change it by hand.

/**
 * What the API answers. Times and days are text, as the API writes them. What can be missing is null.
 * A new field can come with any version, so read these records, but don't make or take apart your own.
 */
public final class Live {
    private Live() {}

    /**
     * @param guild Who holds it, by the name the guild had then. Null when nobody does, or when we don't know: see {@code guildKnown}.
     * @param guildKnown False when we have no record of who held it at that moment.
     * @param acquiredAt When this guild took it. Null when we don't know.
     * @param exact False when the time is the one at which we noticed, because Wynncraft gave none we could use. Can be null.
     * @param location Two opposite corners, in block coordinates. Either one can be the larger.
     * @param links The territories it is connected to.
     */
    public record Territory(
            String name,
            Guild guild,
            boolean guildKnown,
            String acquiredAt,
            Boolean exact,
            TerritoryLocation location,
            List<String> links) {}

    public record TerritoryLocation(
            Corner start,
            Corner end) {}

    public record Corner(
            long x,
            long z) {}

    /**
     * @param uuid Stays the same when the guild is renamed.
     * @param prefix Not unique: two guilds can have the same one.
     * @param color Only in {@code /territories/v1}, and always there: the guild's colour on the map of Wynntils as it is now, also when you ask for a past moment. Null when nobody chose one, when we can't tell whether somebody did or which guild is meant, and when our copy of the list is too old. Credit Wynntils if you use it. {@code /guild-colors/v1} says more.
     */
    public record Guild(
            String uuid,
            String name,
            String prefix,
            String color) {}

    /**
     * @param type What kind of problem it is, for a program to compare. It leads to an explanation. New ones can appear. Now there are {@code /errors#invalid-request}, {@code /errors#unknown-number}, {@code /errors#key-needed}, {@code /errors#key-refused}, {@code /errors#no-access}, {@code /errors#unknown-territory}, {@code /errors#unknown-guild}, {@code /errors#unknown-world}, {@code /errors#day-not-recorded}, {@code /errors#unknown-file}, {@code /errors#unknown-address}, {@code /errors#read-only}, {@code /errors#too-many-requests}, {@code /errors#server-error}, {@code /errors#keys-not-checked}, {@code /errors#adverts-not-known}, {@code /errors#source-silent}, {@code /errors#nothing-recorded}.
     * @param title The same for every problem of this type.
     * @param detail What went wrong this time, for a person to read.
     * @param requestId The same as in {@code X-Request-Id}.
     */
    public record Problem(
            String type,
            String title,
            long status,
            String detail,
            String requestId) {}

    /**
     * @param id Goes up with every change we store. You can send it as {@code since}.
     * @param exact False when the time is the one at which we noticed, because Wynncraft gave none we could use.
     * @param guild Who took it. Null when it now belongs to nobody.
     * @param previousGuild Who lost it. Null when nobody held it, or when we don't know: see {@code previousGuildKnown}.
     * @param previousGuildKnown False when someone else may have held it in between, because that time was not recorded.
     */
    public record TerritoryChange(
            String id,
            String at,
            boolean exact,
            String territory,
            Guild guild,
            Guild previousGuild,
            boolean previousGuildKnown) {}

    /**
     * @param uuid Stays the same when the guild is renamed.
     * @param prefix Not unique: two guilds can have the same one.
     * @param createdAt Only the leaderboards give this date, so it is null for a guild that hasn't been on one since we started recording.
     * @param goneOn The first day it was missing from Wynncraft's list, because it disbanded. Null while it exists.
     */
    public record GuildDetails(
            String uuid,
            String name,
            String prefix,
            String createdAt,
            String goneOn) {}

    /**
     * @param uuid Stays the same when the guild is renamed.
     * @param prefix Not unique: two guilds can have the same one.
     * @param createdAt Only the leaderboards give this date, so it is null for a guild that hasn't been on one since we started recording.
     * @param goneOn The first day it was missing from Wynncraft's list, because it disbanded. Null while it exists.
     * @param names Every name we have recorded, newest first. A rename can be recorded up to a day late.
     */
    public record GuildWithNames(
            String uuid,
            String name,
            String prefix,
            String createdAt,
            String goneOn,
            List<GuildName> names) {}

    public record GuildName(
            String name,
            String prefix,
            String firstSeenAt) {}

    /**
     * @param day In UTC. A day that is missing was not recorded.
     * @param readAt When we read the totals, normally just after midnight.
     * @param level Null when the guild was on neither the level nor the war leaderboard.
     * @param xp As Wynncraft gives it. It looks like progress within the current level, not a total. Can be null.
     * @param wars Null when the guild was on neither the level nor the war leaderboard.
     * @param raids Guild raids completed. Null when the guild wasn't on the raid leaderboard.
     * @param raidTotals Each guild raid on its own.
     * @param raidsRead The raids whose ranking we read on this day. Any other was not recorded, and is null in {@code raidTotals} for every guild.
     * @param raidsReadAt When we read each raid's ranking, normally seconds after {@code readAt}. Null when we didn't read it, or didn't note when, as in the first days. {@code raidsRead} says which.
     * @param season The season that was running. Null between seasons.
     * @param seasonRating In that season. Null when the guild wasn't on its leaderboard.
     */
    public record GuildDay(
            String day,
            String readAt,
            Long level,
            Long xp,
            Long wars,
            Long raids,
            TotalsByRaid raidTotals,
            List<String> raidsRead,
            TimesByRaid raidsReadAt,
            Long season,
            Long seasonRating) {}

    /**
     * @param grootslang Nest of the Grootslangs. Null when the guild wasn't in this ranking, which doesn't mean zero, or when we didn't read it. {@code raidsRead} says which.
     * @param orphion Orphion's Nexus of Light. Null when the guild wasn't in this ranking, which doesn't mean zero, or when we didn't read it. {@code raidsRead} says which.
     * @param colossus The Canyon Colossus. Null when the guild wasn't in this ranking, which doesn't mean zero, or when we didn't read it. {@code raidsRead} says which.
     * @param nameless The Nameless Anomaly. Null when the guild wasn't in this ranking, which doesn't mean zero, or when we didn't read it. {@code raidsRead} says which.
     * @param fruma The Wartorn Palace. Null when the guild wasn't in this ranking, which doesn't mean zero, or when we didn't read it. {@code raidsRead} says which.
     */
    public record TotalsByRaid(
            RaidTotals grootslang,
            RaidTotals orphion,
            RaidTotals colossus,
            RaidTotals nameless,
            RaidTotals fruma) {}

    /**
     * @param grootslang Can be null.
     * @param orphion Can be null.
     * @param colossus Can be null.
     * @param nameless Can be null.
     * @param fruma Can be null.
     */
    public record TimesByRaid(
            String grootslang,
            String orphion,
            String colossus,
            String nameless,
            String fruma) {}

    /**
     * @param completions How often it was completed.
     * @param gambits How many gambits were used.
     * @param score What Wynncraft ranks by: 200 for a completion, and 10, 20 or 30 more for each gambit.
     */
    public record RaidTotals(
            long completions,
            long gambits,
            long score) {}

    /**
     * @param level Null when the guild was on neither the level nor the war leaderboard.
     * @param xp As Wynncraft gives it. It looks like progress within the current level, not a total. Can be null.
     * @param wars Null when the guild was on neither the level nor the war leaderboard.
     * @param raids Guild raids completed. Null when the guild wasn't on the raid leaderboard.
     * @param raidTotals Each guild raid on its own.
     * @param seasonRating In that season. Null when the guild wasn't on its leaderboard.
     */
    public record GuildTotals(
            Guild guild,
            Long level,
            Long xp,
            Long wars,
            Long raids,
            TotalsByRaid raidTotals,
            Long seasonRating) {}

    /**
     * @param visible Players on it. Players can hide from the list, so this is lower than the real number.
     * @param firstSeenAt When it appeared in the list. Its age is the time since then.
     * @param startKnown False when the world may be older, because we weren't watching just before, or because most of the list appeared at once.
     */
    public record World(
            String name,
            long visible,
            String firstSeenAt,
            boolean startKnown) {}

    /**
     * @param hour When the hour starts. An hour that is missing was not recorded.
     * @param looks How often we looked, which is about 60 times in a full hour. With fewer, a part of the hour was not recorded, or it is still going on.
     * @param total All players, as Wynncraft counts them. This is complete, because hidden players are in it too.
     * @param worlds Players on each world. Players can hide from the list, so this is lower than the real number.
     */
    public record WorldHour(
            String hour,
            long looks,
            WorldHourTotal total,
            List<WorldHourWorld> worlds) {}

    /**
     * @param average Of all looks that count, with one decimal.
     */
    public record WorldHourTotal(
            long least,
            long most,
            double average) {}

    /**
     * @param looks In how many of the looks the world was in the list. Only these count here.
     * @param average Of all looks that count, with one decimal.
     */
    public record WorldHourWorld(
            String name,
            long looks,
            long least,
            long most,
            double average) {}

    /**
     * @param firstSeenAt When it appeared in the list. Its age is the time since then.
     * @param startKnown False when the world may be older, because we weren't watching just before, or because most of the list appeared at once.
     * @param lastSeenAt When it was last in the list.
     * @param endKnown False while the world is still there, and when we stopped watching before it went.
     */
    public record WorldRun(
            String world,
            String firstSeenAt,
            boolean startKnown,
            String lastSeenAt,
            boolean endKnown) {}

    /**
     * @param name Whose data this is. Show it with a link when you use the data.
     * @param licence The licence under which you get it here.
     * @param licenceUrl Where its text is, at the address of this API. Keep that text with the data. Null when there is none.
     * @param readAt When the source last gave us this. If it is broken or away, we keep serving the last good copy for a while, and this gets old.
     * @param changedAt Since when the data is as it is now, as far as we saw.
     */
    public record Source(
            String name,
            String url,
            String licence,
            String licenceUrl,
            String readAt,
            String changedAt) {}

    /**
     * @param id Wynncraft's {@code internalName}, which is also its ID in our data files.
     * @param difficulty As Wynncraft writes it, such as {@code EASY}, {@code MEDIUM} or {@code HARD}. Can be null.
     * @param length As Wynncraft writes it, such as {@code SHORT}, {@code MEDIUM} or {@code LONG}. Can be null.
     * @param level Can be null.
     * @param places The middle of each place where it can happen, in block coordinates.
     * @param startsAt The next start. Null while Wynncraft has not announced one.
     */
    public record WorldEvent(
            String id,
            String name,
            String difficulty,
            String length,
            Long level,
            List<WorldEventPlace> places,
            String startsAt) {}

    public record WorldEventPlace(
            double x,
            double y,
            double z) {}

    /**
     * @param startsAt It can be up to 6 hours past, when the event is later than the guess.
     * @param guess True for Wynnpool's guess, false for Wynncraft's own time.
     * @param workedOutAt When Wynnpool last worked this out.
     */
    public record Annihilation(
            String startsAt,
            boolean guess,
            String workedOutAt) {}

    /**
     * @param item Wynncraft's {@code internalName} of the item, which is also its ID in our data files.
     * @param name What the weight is for. An item can have several.
     * @param changedAt When someone at Wynnpool last saved it.
     * @param bonuses How much each bonus counts, by the name that Wynncraft's API and our data files have for it. Without their minus signs, the numbers add up to 1.
     */
    public record Weight(
            String item,
            String name,
            String changedAt,
            Map<String, Double> bonuses) {}

    /**
     * @param color As {@code #rrggbb}. Null when the guild has none.
     * @param setByHand True when somebody chose the colour. False when there is none, or when it is one of the 161 reds that Wynntils' server makes up for a guild without one.
     */
    public record GuildColor(
            GuildColorGuild guild,
            String color,
            boolean setByHand) {}

    /**
     * @param uuid Null when we can't be sure which guild is meant: when we don't know the name with this prefix, when the guild has another name now, or when two guilds have had this name.
     */
    public record GuildColorGuild(
            String uuid,
            String name,
            String prefix) {}

    /**
     * @param revision Goes up when we make the files again to correct something. This list only has the newest.
     * @param change What was wrong in the revision before, and is different now. Null for the first.
     * @param startedAt When the files start: with the month, or in the first month when we started recording.
     * @param endedAt When the month ended.
     * @param whole True when nothing of the month is missing. If it is false, {@code notRecorded} says how much is.
     * @param notRecorded What is missing, counted from the first of the month.
     * @param license Its text is at {@code /LICENSE.txt}.
     */
    public record Month(
            String month,
            long revision,
            String change,
            String madeAt,
            String startedAt,
            String endedAt,
            boolean whole,
            MonthNotRecorded notRecorded,
            String license,
            String notice,
            List<MonthFile> files) {}

    /**
     * @param territoryMinutes Minutes in which we may have missed captures.
     * @param guildDays Days without guild totals.
     * @param raidRankings Rankings of a single raid that we have no numbers of. There are five a day.
     * @param worldMinutes Minutes in which we didn't count the players.
     */
    public record MonthNotRecorded(
            long territoryMinutes,
            long guildDays,
            long raidRankings,
            long worldMinutes) {}

    /**
     * @param path Where to get it, after our address.
     * @param size In bytes.
     * @param sha256 Of the file as you download it, before you unpack it.
     * @param rows Without the line that names the columns.
     */
    public record MonthFile(
            String path,
            long size,
            String sha256,
            long rows) {}

    /**
     * @param id Made up for this advert, and the same until it closes. It says nothing about who posted it, or which other adverts are theirs.
     * @param type Whether the player wants to sell this item or buy one.
     * @param identified Whether the item for sale is identified. Null when someone wants to buy, or when the item has gone from the game since.
     * @param rolls The rolls of the item for sale. A bonus that is the same on every copy isn't in here. Null in the same cases.
     * @param price For one, in emeralds. 64 are an emerald block, and 4096 a liquid emerald.
     * @param postedAt When it was posted, to the minute.
     */
    public record Advert(
            String id,
            String type,
            AdvertItem item,
            Boolean identified,
            List<AdvertRoll> rolls,
            long price,
            String postedAt) {}

    /**
     * @param kind Which of game-data's files it is in, such as {@code gear}.
     * @param id Its ID in that file.
     */
    public record AdvertItem(
            String kind,
            String id,
            String name) {}

    /**
     * @param bonus The bonus, by its ID in game-data's {@code bonuses.json}.
     * @param percent How good the roll is, from 0 to 100, with one decimal.
     */
    public record AdvertRoll(
            String bonus,
            double value,
            double percent) {}

    /**
     * @param id Made up for this advert, and the same until it closes. It says nothing about who posted it, or which other adverts are theirs.
     * @param type Whether the player wants to sell this item or buy one.
     * @param identified Whether the item for sale is identified. Null when someone wants to buy, or when the item has gone from the game since.
     * @param rolls The rolls of the item for sale. A bonus that is the same on every copy isn't in here. Null in the same cases.
     * @param price For one, in emeralds. 64 are an emerald block, and 4096 a liquid emerald.
     * @param postedAt When it was posted, to the minute.
     * @param player Who posted it. The name is from when they did.
     */
    public record AdvertWithPlayer(
            String id,
            String type,
            AdvertItem item,
            Boolean identified,
            List<AdvertRoll> rolls,
            long price,
            String postedAt,
            AdvertPlayer player) {}

    public record AdvertPlayer(
            String uuid,
            String name) {}

    /**
     * @param at The moment this map shows. For the map now, this is when Wynncraft's list was last read, so it also says how old the answer is.
     * @param recorded False when that moment was not recorded, or when we haven't read the list for 10 minutes. The map then shows the last we know, and captures may be missing. The last minute or two always counts as not recorded when you ask for it with {@code at}.
     * @param recordingStartedAt When our recording began. A map from before then is empty. Null when nothing has been recorded yet.
     * @param since Send this as {@code since} to {@code /territories/v1/changes} to get everything that came after this map. Null for a past moment.
     */
    public record TerritoryMap(
            String at,
            boolean recorded,
            String recordingStartedAt,
            String since,
            List<Territory> data) {}

    /**
     * @param next Send this as {@code after} to get the next page. Null on the last one. If you asked with {@code since}, send it as {@code since} next time: it is never null then.
     * @param recorded The recorded times within the period you asked for. With {@code since}, they start at the change you sent. The last minute or two is never in them yet. Anything outside these times was not recorded, and changes there may be missing. If you ask for one territory, the times when it wasn't in Wynncraft's list are left out too.
     * @param recordingStartedAt When our recording began. From before then, we only know the last capture of each territory. Null when nothing has been recorded yet.
     */
    public record TerritoryChangePage(
            List<TerritoryChange> data,
            String next,
            List<Period> recorded,
            String recordingStartedAt) {}

    public record Period(
            String startedAt,
            String endedAt) {}

    public record GuildList(
            List<GuildDetails> data) {}

    public record GuildAnswer(
            GuildWithNames data) {}

    /**
     * @param next Send this as {@code after} to get the next page. Null on the last one.
     */
    public record GuildDayPage(
            List<GuildDay> data,
            String next) {}

    /**
     * @param day In UTC. A day that is missing was not recorded.
     * @param readAt When we read the totals, normally just after midnight.
     * @param raidsRead The raids whose ranking we read on this day. Any other was not recorded, and is null in {@code raidTotals} for every guild.
     * @param raidsReadAt When we read each raid's ranking, normally seconds after {@code readAt}. Null when we didn't read it, or didn't note when, as in the first days. {@code raidsRead} says which.
     * @param season The season that was running. Null between seasons.
     */
    public record AllGuildsDay(
            String day,
            String readAt,
            List<String> raidsRead,
            TimesByRaid raidsReadAt,
            Long season,
            List<GuildTotals> data) {}

    /**
     * @param at When Wynncraft made the list that this comes from.
     * @param recorded False when we haven't had a new list for two and a half minutes. The answer is then the last we know.
     * @param total All players, as Wynncraft counts them, hidden ones included.
     */
    public record WorldList(
            String at,
            boolean recorded,
            long total,
            List<World> data) {}

    /**
     * @param next Send this as {@code after} to get the next page. Null on the last one.
     * @param recorded The recorded times within the period you asked for. Anything outside these times was not recorded.
     */
    public record WorldHourPage(
            List<WorldHour> data,
            String next,
            List<Period> recorded) {}

    /**
     * @param next Send this as {@code after} to get the next page. Null on the last one.
     */
    public record WorldRunPage(
            List<WorldRun> data,
            String next) {}

    public record WorldEventList(
            Source source,
            List<WorldEvent> data) {}

    public record AnnihilationAnswer(
            Source source,
            Annihilation data) {}

    public record WeightList(
            Source source,
            List<Weight> data) {}

    public record GuildColorList(
            Source source,
            List<GuildColor> data) {}

    public record MonthList(
            List<Month> data) {}

    /**
     * @param next Send this as {@code after} to get the next page. Null on the last one.
     */
    public record AdvertPage(
            List<Advert> data,
            String next) {}

    /**
     * @param next Send this as {@code after} to get the next page. Null on the last one.
     */
    public record AdvertWithPlayerPage(
            List<AdvertWithPlayer> data,
            String next) {}
}
