package com.wynnic;

import com.google.gson.annotations.SerializedName;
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
     * @param guild Who holds it, by the name the guild had then. Null when nobody does, or when we don't know: see {@code guildKnown}.
     * @param guildKnown False when we have no record of who held it at that moment.
     * @param acquiredAt When this guild took it. Null when we don't know.
     * @param exact False when the time is the one at which we noticed, because Wynncraft gave none we could use. Can be null.
     * @param headquarters Whether it is the headquarters of {@code guild}. Null when we don't know.
     * @param treasury Wynncraft's own rating of its treasury. It is {@code VERY_LOW}, {@code LOW}, {@code MEDIUM}, {@code HIGH} or {@code VERY_HIGH}, and new ones can appear. Null when we don't know.
     * @param defences Wynncraft's own rating of its defences. It is {@code VERY_LOW}, {@code LOW}, {@code MEDIUM}, {@code HIGH} or {@code VERY_HIGH}, and new ones can appear. Null when we don't know.
     * @param resources What it makes and has in store. Wynncraft shows this with a delay, so that nobody has an unfair advantage. Null when we don't know.
     * @param links The territories it is connected to.
     */
    public record Territory(
            String name,
            GuildOnMap guild,
            boolean guildKnown,
            String acquiredAt,
            Boolean exact,
            Boolean headquarters,
            String treasury,
            String defences,
            List<TerritoryResource> resources,
            TerritoryLocation location,
            List<String> links) {}

    /**
     * @param uuid Stays the same when the guild is renamed.
     * @param prefix Not unique: two guilds can have the same one.
     * @param color The guild's colour on the map of Wynntils as it is now, also when you ask for a past moment. Null when nobody chose one, when we can't tell whether somebody did or which guild is meant, and when our copy of the list is too old. Credit Wynntils if you use it. {@code /guild-colors/v1} says more.
     */
    public record GuildOnMap(
            String uuid,
            String name,
            String prefix,
            String color) {}

    /**
     * @param type {@code EMERALD}, {@code ORE}, {@code WOOD}, {@code FISH} or {@code CROP}, and new ones can appear.
     * @param perHour How much it makes in an hour, with the upgrades of its guild. 0 for what it does not make. What it makes without upgrades is in {@code territories.json} of our data files.
     * @param stored How much is in store. Null when we don't know.
     * @param limit The most that fits in.
     */
    public record TerritoryResource(
            String type,
            long perHour,
            Long stored,
            long limit) {}

    /**
     * Two opposite corners, in block coordinates. Either one can be the larger.
     */
    public record TerritoryLocation(
            Corner start,
            Corner end) {}

    public record Corner(
            long x,
            long z) {}

    /**
     * @param type What kind of problem it is, for a program to compare. It leads to an explanation. New ones can appear. Now there are {@code /errors#invalid-request}, {@code /errors#unknown-number}, {@code /errors#broken-item}, {@code /errors#newer-format}, {@code /errors#unsupported-item}, {@code /errors#key-needed}, {@code /errors#key-refused}, {@code /errors#no-access}, {@code /errors#secret-key-needed}, {@code /errors#rules-not-accepted}, {@code /errors#unknown-territory}, {@code /errors#unknown-guild}, {@code /errors#unknown-player}, {@code /errors#unknown-item}, {@code /errors#unknown-world}, {@code /errors#day-not-recorded}, {@code /errors#unknown-file}, {@code /errors#unknown-address}, {@code /errors#read-only}, {@code /errors#request-unfinished}, {@code /errors#too-many-requests}, {@code /errors#request-too-long}, {@code /errors#server-error}, {@code /errors#keys-not-checked}, {@code /errors#adverts-not-known}, {@code /errors#source-silent}, {@code /errors#wynncraft-silent}, {@code /errors#lookups-used-up}, {@code /errors#players-not-ready}, {@code /errors#items-not-ready}, {@code /errors#pictures-busy}, {@code /errors#nothing-recorded}.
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
     * @param next Send this as {@code after} to get the next page. Null on the last one. If you asked with {@code since}, send it as {@code since} next time: it is never null then.
     * @param recorded The recorded times within the period you asked for. With {@code since}, they start at the change you sent. The last minute or two is never in them yet. Anything outside these times was not recorded, and changes there may be missing. If you ask for one territory, the times when it wasn't in Wynncraft's list are left out too.
     * @param recordingStartedAt When our recording began. From before then, we only know the last capture of each territory. Null when nothing has been recorded yet.
     */
    public record TerritoryChangePage(
            List<TerritoryChange> data,
            String next,
            List<Period> recorded,
            String recordingStartedAt) {}

    /**
     * @param id Goes up with every change we store. You can send it as {@code since}.
     * @param exact False when the time is the one at which we noticed, because Wynncraft gave none we could use.
     * @param guild Who took it. Null when it now belongs to nobody.
     * @param previousGuild Who lost it. Null when nobody held it, or when we don't know: see {@code previousGuildKnown}.
     * @param previousGuildKnown False when someone else may have held it in between, because that time was not recorded.
     * @param wasHeadquarters Whether it was the headquarters of {@code previousGuild}, by the last list that still gave it to them. Null when we don't know: we had no list in the minute before, or weren't recording headquarters yet.
     * @param previousDefences How strong its defences were while {@code previousGuild} held it: Wynncraft's own rating, by the last list that still gave it to them. It is {@code VERY_LOW}, {@code LOW}, {@code MEDIUM}, {@code HIGH} or {@code VERY_HIGH}, and new ones can appear. Null when we don't know: we had no list in the minute before, or weren't recording defences yet.
     */
    public record TerritoryChange(
            String id,
            String at,
            boolean exact,
            String territory,
            Guild guild,
            Guild previousGuild,
            boolean previousGuildKnown,
            Boolean wasHeadquarters,
            String previousDefences) {}

    /**
     * @param uuid Stays the same when the guild is renamed.
     * @param prefix Not unique: two guilds can have the same one.
     */
    public record Guild(
            String uuid,
            String name,
            String prefix) {}

    public record Period(
            String startedAt,
            String endedAt) {}

    /**
     * @param next Send this as {@code after} to get the next page. Null on the last one.
     * @param recorded The times within the period you asked for in which we read the list at least once a minute. Anything outside these times was not recorded. This can have more gaps than {@code recorded} in {@code /territories/v1/changes}, because these values change much faster.
     * @param recordingStartedAt When our recording began. There is nothing from before then. Null when nothing has been recorded yet.
     */
    public record TerritoryStatePage(
            List<TerritoryState> data,
            String next,
            List<Period> recorded,
            String recordingStartedAt) {}

    /**
     * @param at The time of Wynncraft's list that said this. It goes for the time until the next entry, or until the end of the period in {@code recorded}.
     * @param headquarters Whether it was the headquarters of the guild that held it. Null when we don't know.
     * @param treasury Wynncraft's own rating of its treasury. It is {@code VERY_LOW}, {@code LOW}, {@code MEDIUM}, {@code HIGH} or {@code VERY_HIGH}, and new ones can appear. Null when we don't know.
     * @param defences Wynncraft's own rating of its defences. It is {@code VERY_LOW}, {@code LOW}, {@code MEDIUM}, {@code HIGH} or {@code VERY_HIGH}, and new ones can appear. Null when we don't know.
     * @param resources What it makes and has in store. Wynncraft shows this with a delay, so that nobody has an unfair advantage. Null when we don't know.
     */
    public record TerritoryState(
            String at,
            Boolean headquarters,
            String treasury,
            String defences,
            List<TerritoryResource> resources) {}

    public record GuildList(
            List<GuildDetails> data) {}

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

    public record GuildAnswer(
            GuildWithNames data) {}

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
     * @param next Send this as {@code after} to get the next page. Null on the last one.
     */
    public record GuildDayPage(
            List<GuildDay> data,
            String next) {}

    /**
     * @param day In UTC. A day that is missing was not recorded.
     * @param readAt When we read the totals, normally just after midnight.
     * @param level Null when the guild was on neither the level nor the war leaderboard.
     * @param xp The progress within the current level, as Wynncraft gives it. It starts again with each level, so it isn't a total. Can be null.
     * @param xpNeeded All the XP that this level needs, from its start to the next level. It isn't what is still missing. We calculate it, because Wynncraft doesn't give it: {@code 20000 / 0.15 × (1.15^min(level, 130) − 1)}, rounded to a whole number. Every day, we compare it with the percentage that Wynncraft shows for a few guilds. Null when {@code level} is null.
     * @param wars Null when the guild was on neither the level nor the war leaderboard.
     * @param raids Guild raids completed. Null when the guild wasn't on the raid leaderboard.
     * @param raidsRead The raids whose ranking we read on this day. Any other was not recorded, and is null in {@code raidTotals} for every guild. New raids can appear.
     * @param season The season that was running. Null between seasons.
     * @param seasonRating In that season. Null when the guild wasn't on its leaderboard.
     */
    public record GuildDay(
            String day,
            String readAt,
            Long level,
            Long xp,
            Long xpNeeded,
            Long wars,
            Long raids,
            TotalsByRaid raidTotals,
            List<String> raidsRead,
            TimesByRaid raidsReadAt,
            Long season,
            Long seasonRating) {}

    /**
     * Each guild raid on its own.
     *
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
     * @param completions How often it was completed.
     * @param gambits How many gambits were used.
     * @param score What Wynncraft ranks by: 200 for a completion, and 10, 20 or 30 more for each gambit.
     */
    public record RaidTotals(
            long completions,
            long gambits,
            long score) {}

    /**
     * When we read each raid's ranking, normally seconds after {@code readAt}. Null when we didn't read it, or didn't note when, as in the first days. {@code raidsRead} says which.
     *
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
     * @param day In UTC. A day that is missing was not recorded.
     * @param readAt When we read the totals, normally just after midnight.
     * @param raidsRead The raids whose ranking we read on this day. Any other was not recorded, and is null in {@code raidTotals} for every guild. New raids can appear.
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
     * @param level Null when the guild was on neither the level nor the war leaderboard.
     * @param xp The progress within the current level, as Wynncraft gives it. It starts again with each level, so it isn't a total. Can be null.
     * @param xpNeeded All the XP that this level needs, from its start to the next level. It isn't what is still missing. We calculate it, because Wynncraft doesn't give it: {@code 20000 / 0.15 × (1.15^min(level, 130) − 1)}, rounded to a whole number. Every day, we compare it with the percentage that Wynncraft shows for a few guilds. Null when {@code level} is null.
     * @param wars Null when the guild was on neither the level nor the war leaderboard.
     * @param raids Guild raids completed. Null when the guild wasn't on the raid leaderboard.
     * @param seasonRating In that season. Null when the guild wasn't on its leaderboard.
     */
    public record GuildTotals(
            Guild guild,
            Long level,
            Long xp,
            Long xpNeeded,
            Long wars,
            Long raids,
            TotalsByRaid raidTotals,
            Long seasonRating) {}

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
     * @param next Send this as {@code after} to get the next page. Null on the last one.
     * @param recorded The recorded times within the period you asked for. Anything outside these times was not recorded.
     */
    public record WorldHourPage(
            List<WorldHour> data,
            String next,
            List<Period> recorded) {}

    /**
     * @param hour When the hour starts. An hour that is missing was not recorded.
     * @param looks How often we looked, which is about 60 times in a full hour. With fewer, a part of the hour was not recorded, or it is still going on.
     * @param worlds Players on each world. Players can hide from the list, so this is lower than the real number.
     */
    public record WorldHour(
            String hour,
            long looks,
            WorldHourTotal total,
            List<WorldHourWorld> worlds) {}

    /**
     * All players, as Wynncraft counts them. This is complete, because hidden players are in it too.
     *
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
     * @param next Send this as {@code after} to get the next page. Null on the last one.
     */
    public record WorldRunPage(
            List<WorldRun> data,
            String next) {}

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

    public record WorldEventList(
            Source source,
            List<WorldEvent> data) {}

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

    public record AnnihilationAnswer(
            Source source,
            Annihilation data) {}

    /**
     * @param startsAt It can be up to 6 hours past, when the event is later than the guess.
     * @param guess True for Wynnpool's guess, false for Wynncraft's own time.
     * @param workedOutAt When Wynnpool last worked this out.
     */
    public record Annihilation(
            String startsAt,
            boolean guess,
            String workedOutAt) {}

    public record WeightList(
            Source source,
            List<Weight> data) {}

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

    public record GuildColorList(
            Source source,
            List<GuildColor> data) {}

    /**
     * @param color As {@code #rrggbb}. Null when the guild has none.
     * @param setByHand True when somebody chose the colour. False when there is none, or when it is one of the 161 reds that Wynntils' server makes up for a guild without one.
     */
    public record GuildColor(
            NamedGuild guild,
            String color,
            boolean setByHand) {}

    /**
     * @param uuid Null when we can't be sure which guild is meant: when we don't know the name with this prefix, when the guild has another name now, or when two guilds have had this name.
     */
    public record NamedGuild(
            String uuid,
            String name,
            String prefix) {}

    /**
     * @param identified Whether the item is identified. An item whose bonuses never vary always is.
     * @param rolls Its rolls, in the order of our item files. A bonus that is the same on every copy isn't in here. Empty when the item isn't identified.
     * @param overall The average of all {@code percent}, with one decimal. Null when there are no rolls.
     * @param powderSpecial What its powders do together. Null when they do nothing special, or when the item was shared in version 1, 2 or 3 of the format, which don't say.
     * @param rerolls How often it was rerolled.
     * @param shiny The counter of a shiny item. Null for any other.
     * @param changed True when what was shared no longer fits the item in our files, such as after a game update. {@code rolls} still has the numbers that were shared. A roll is only left out when the item no longer has that bonus, or when we can't tell how good the roll was. {@code powders} only has what still fits.
     * @param format The version of Wynntils' format that it was shared in, from 1 to 4 today.
     * @param itemFiles The version of our item files that we read it with.
     */
    public record SharedItem(
            GameItem item,
            boolean identified,
            List<ItemRoll> rolls,
            Double overall,
            List<SharedPowder> powders,
            PowderSpecial powderSpecial,
            long rerolls,
            ShinyCounter shiny,
            boolean changed,
            long format,
            String itemFiles) {}

    /**
     * @param kind Which of game-data's files it is in, such as {@code gear}. New ones can appear.
     * @param id Its ID in that file.
     * @param name As the game shows it. Several items can have the same one.
     */
    public record GameItem(
            String kind,
            String id,
            String name) {}

    /**
     * @param bonus The bonus, by its ID in game-data's {@code bonuses.json}.
     * @param value As the player shared it.
     * @param percent How good the roll is, from 0 to 100, with one decimal.
     */
    public record ItemRoll(
            String bonus,
            double value,
            double percent) {}

    /**
     * @param element {@code earth}, {@code thunder}, {@code water}, {@code fire} or {@code air}. New ones can appear.
     */
    public record SharedPowder(
            String element,
            long tier) {}

    /**
     * @param id {@code quake}, {@code chainLightning}, {@code curse}, {@code courage} or {@code windPrison} on a weapon, and {@code rage}, {@code killStreak}, {@code concentration}, {@code endurance} or {@code dodge} on armour. New ones can appear, and until we know one, this is null.
     */
    public record PowderSpecial(
            String id,
            long tier) {}

    /**
     * @param stat What it counts, by its ID in game-data's {@code shiny-stats.json}. Null when that file doesn't have it yet.
     * @param rerolls How often what it counts was rerolled. Null for version 1 of the format, which doesn't say.
     */
    public record ShinyCounter(
            String stat,
            long amount,
            Long rerolls) {}

    public record MonthList(
            List<Month> data) {}

    /**
     * @param revision Goes up when we make the files again to correct something. This list only has the newest.
     * @param change What was wrong in the revision before, and is different now. Null for the first.
     * @param startedAt When the files start: with the month, or in the first month when we started recording.
     * @param endedAt When the month ended.
     * @param whole True when nothing of the month is missing. If it is false, {@code notRecorded} says how much is.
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
     * What is missing, counted from the first of the month.
     *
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
     * @param readAt When Wynncraft made this answer. Normally that is 2 minutes ago at most, and up to 10 when Wynncraft doesn't answer us or we have used up our requests to it.
     * @param leftOut How many members aren't in {@code data}, because they asked us to leave them out.
     */
    public record GuildMemberList(
            String readAt,
            GuildNow guild,
            long leftOut,
            List<GuildMember> data) {}

    /**
     * @param xpPercent How much of the next level it has, from 0 to 100.
     * @param raids Guild raids completed.
     */
    public record GuildNow(
            String uuid,
            String name,
            String prefix,
            long level,
            double xpPercent,
            long territories,
            long wars,
            long raids,
            String createdAt) {}

    /**
     * @param rank Their rank in the guild. New ones can appear.
     * @param serverRank Their rank on the server, such as {@code Player} or a rank of the staff. It has nothing to do with the guild. Can be null.
     * @param supportRank The rank that they bought: {@code vip}, {@code vipplus}, {@code hero}, {@code heroplus} or {@code champion}. New ones can appear. Null when there is none.
     * @param joinedAt When they joined the guild. Can be null.
     * @param xpGiven XP that they gave to the guild. Null when they hide their totals.
     * @param online Null when the player hides it.
     * @param world The world that they are on, such as {@code EU3}. Null when they are offline, and when they hide it: {@code online} says which.
     * @param lastSeenAt When they last joined. Null when they hide it, and when Wynncraft doesn't say.
     * @param totals What they have done in the game. All of it is null when they hide it. A single null means that Wynncraft doesn't say, and never 0.
     * @param hides What the player hides at Wynncraft. If Wynncraft doesn't say that something is shown, it counts as hidden. {@code totals}: everything in {@code totals}. {@code lastSeen}: whether they are online, where, and when they last were. New values can appear.
     */
    public record GuildMember(
            Player player,
            String rank,
            String serverRank,
            String supportRank,
            String joinedAt,
            Long xpGiven,
            Boolean online,
            String world,
            String lastSeenAt,
            MemberTotals totals,
            List<String> hides) {}

    /**
     * @param uuid Stays the same when the player changes their name. Store this one.
     * @param name The name that Wynncraft knows. After a change it can be the old one until the player joins again.
     */
    public record Player(
            String uuid,
            String name) {}

    /**
     * @param hoursPlayed Can be null.
     * @param totalLevel The levels of all their characters and professions together. Can be null.
     * @param wars Wars that they fought in, with every guild that they were ever in. The newest ones can be missing until they leave the server. Can be null.
     * @param quests Quests completed. Can be null.
     * @param dungeons Dungeons completed. Can be null.
     * @param raids Raids completed, alone or in any group. Guild raids are in here too, so take away {@code raidsWithAnyGuild} for those without. {@code total} can be higher than the sum when the game has a new raid. A single raid is null when Wynncraft's own total is higher than what it lists.
     * @param raidsWithAnyGuild Guild raids completed, with every guild that they were ever in. {@code total} can be higher than the sum when the game has a new raid. A single raid is null when Wynncraft's own total is higher than what it lists.
     * @param worldEvents Different world events completed, added up over all characters. Doing the same one again with a character doesn't count. Can be null.
     * @param lootruns Lootrun camps finished at least once, added up over all characters. It isn't how many lootruns they did: doing the same camp again with a character doesn't count. Can be null.
     * @param caves Different caves completed, added up over all characters. Doing the same one again with a character doesn't count. Can be null.
     * @param contentCompletion Wynncraft's own count of the content that they completed. Can be null.
     * @param mobsKilled Mobs killed. Can be null.
     * @param chestsFound Chests found. Can be null.
     * @param raidsWithThisGuild Guild raids completed with this guild. {@code total} can be higher than the sum when the game has a new raid. A single raid is null when Wynncraft's own total is higher than what it lists.
     */
    public record MemberTotals(
            Double hoursPlayed,
            Long totalLevel,
            Long wars,
            Long quests,
            Long dungeons,
            RaidCounts raids,
            RaidCounts raidsWithAnyGuild,
            Long worldEvents,
            Long lootruns,
            Long caves,
            Long contentCompletion,
            Long mobsKilled,
            Long chestsFound,
            RaidCounts raidsWithThisGuild) {}

    /**
     * @param grootslang Nest of the Grootslangs Can be null.
     * @param orphion Orphion's Nexus of Light Can be null.
     * @param colossus The Canyon Colossus Can be null.
     * @param nameless The Nameless Anomaly Can be null.
     * @param fruma The Wartorn Palace Can be null.
     */
    public record RaidCounts(
            long total,
            Long grootslang,
            Long orphion,
            Long colossus,
            Long nameless,
            Long fruma) {}

    /**
     * @param readAt When Wynncraft made this answer. Normally that is 2 minutes ago at most, and up to 10 when Wynncraft doesn't answer us or we have used up our requests to it.
     */
    public record PlayerList(
            String readAt,
            List<Player> data) {}

    /**
     * @param readAt When Wynncraft made this answer. Normally that is 2 minutes ago at most, and up to 10 when Wynncraft doesn't answer us or we have used up our requests to it.
     */
    public record PlayerAnswer(
            String readAt,
            PlayerDetails data) {}

    /**
     * @param uuid Stays the same when the player changes their name. Store this one.
     * @param name The name that Wynncraft knows. After a change it can be the old one until the player joins again.
     * @param serverRank Their rank on the server, such as {@code Player} or a rank of the staff. It has nothing to do with the guild. Can be null.
     * @param supportRank The rank that they bought: {@code vip}, {@code vipplus}, {@code hero}, {@code heroplus} or {@code champion}. New ones can appear. Null when there is none.
     * @param guild Null when they are in none. Wynncraft can be about 12 hours behind here when the player is offline.
     * @param online Null when the player hides it.
     * @param world The world that they are on, such as {@code EU3}. Null when they are offline, and when they hide it: {@code online} says which.
     * @param lastSeenAt When they last joined. Null when they hide it, and when Wynncraft doesn't say.
     * @param firstSeenAt When they first joined Wynncraft. Null when they hide their totals.
     * @param totals What they have done in the game, with all their characters. All of it is null when they hide it. A single null means that Wynncraft doesn't say, and never 0.
     * @param hides What the player hides at Wynncraft. If Wynncraft doesn't say that something is shown, it counts as hidden. {@code totals}: everything in {@code totals}. {@code lastSeen}: whether they are online, where, and when they last were. New values can appear. {@code characters}: which characters they have. {@code characterDetails}: what the characters have done. {@code huntedCharacters}: those in the game mode Hunted, which is what Wynncraft does unless the player changes it.
     */
    public record PlayerDetails(
            String uuid,
            String name,
            String serverRank,
            String supportRank,
            PlayerGuild guild,
            Boolean online,
            String world,
            String lastSeenAt,
            String firstSeenAt,
            PlayerTotals totals,
            List<String> hides) {}

    /**
     * @param rank Their rank in the guild. New ones can appear. Can be null.
     */
    public record PlayerGuild(
            String uuid,
            String name,
            String prefix,
            String rank) {}

    /**
     * @param hoursPlayed Can be null.
     * @param totalLevel The levels of all their characters and professions together. Can be null.
     * @param wars Wars that they fought in, with every guild that they were ever in. The newest ones can be missing until they leave the server. Can be null.
     * @param quests Quests completed. Can be null.
     * @param dungeons Dungeons completed. Can be null.
     * @param raids Raids completed, alone or in any group. Guild raids are in here too, so take away {@code raidsWithAnyGuild} for those without. {@code total} can be higher than the sum when the game has a new raid. A single raid is null when Wynncraft's own total is higher than what it lists.
     * @param raidsWithAnyGuild Guild raids completed, with every guild that they were ever in. {@code total} can be higher than the sum when the game has a new raid. A single raid is null when Wynncraft's own total is higher than what it lists.
     * @param worldEvents Different world events completed, added up over all characters. Doing the same one again with a character doesn't count. Can be null.
     * @param lootruns Lootrun camps finished at least once, added up over all characters. It isn't how many lootruns they did: doing the same camp again with a character doesn't count. Can be null.
     * @param caves Different caves completed, added up over all characters. Doing the same one again with a character doesn't count. Can be null.
     * @param contentCompletion Wynncraft's own count of the content that they completed. Can be null.
     * @param mobsKilled Mobs killed. Can be null.
     * @param chestsFound Chests found. Can be null.
     */
    public record PlayerTotals(
            Double hoursPlayed,
            Long totalLevel,
            Long wars,
            Long quests,
            Long dungeons,
            RaidCounts raids,
            RaidCounts raidsWithAnyGuild,
            Long worldEvents,
            Long lootruns,
            Long caves,
            Long contentCompletion,
            Long mobsKilled,
            Long chestsFound) {}

    /**
     * @param readAt When Wynncraft made this answer. Normally that is 2 minutes ago at most, and up to 10 when Wynncraft doesn't answer us or we have used up our requests to it.
     * @param hides What the player hides at Wynncraft. If Wynncraft doesn't say that something is shown, it counts as hidden. {@code totals}: everything in {@code totals}. {@code lastSeen}: whether they are online, where, and when they last were. New values can appear. {@code characters}: which characters they have. {@code characterDetails}: what the characters have done. {@code huntedCharacters}: those in the game mode Hunted, which is what Wynncraft does unless the player changes it.
     * @param data Null when the player hides their characters, or Wynncraft doesn't say.
     */
    public record CharacterList(
            String readAt,
            Player player,
            List<String> hides,
            List<Character> data) {}

    /**
     * @param playerClass {@code archer}, {@code assassin}, {@code mage}, {@code shaman} or {@code warrior}. New ones can appear. Can be null.
     * @param level Their combat level. Can be null.
     * @param gameModes Such as {@code ironman}, {@code hardcore} or {@code hunted}. Empty for a normal character. Can be null.
     * @param professions By Wynncraft's name for them, such as {@code fishing}. Can be null.
     * @param dungeons Dungeons completed, by the name in the game. Can be null.
     * @param raids Raids completed. {@code total} can be higher than the sum when the game has a new raid. A single raid is null when Wynncraft's own total is higher than what it lists.
     * @param quests The quests that they have completed, by the name in the game. Can be null.
     * @param hides Which of the fields here are null because the player hides them. Any other null means that Wynncraft doesn't say. New values can appear.
     */
    public record Character(
            String uuid,
            @SerializedName("class") String playerClass,
            Long level,
            List<String> gameModes,
            Map<String, Profession> professions,
            DungeonCounts dungeons,
            RaidCounts raids,
            List<String> quests,
            List<String> hides) {}

    public record Profession(
            long level,
            double xpPercent) {}

    public record DungeonCounts(
            long total,
            Map<String, Long> byName) {}

    /**
     * @param next Send this as {@code after} to get the next page. Null on the last one.
     */
    public record AdvertV2Page(
            List<AdvertV2> data,
            String next) {}

    /**
     * @param id Made up for this advert, and the same until it closes. It says nothing about who posted it, or which other adverts are theirs.
     * @param type Whether the player wants to sell this item or buy one. New values can appear.
     * @param identified Whether the item for sale is identified. Null when someone wants to buy, for an ingredient, and when the item has gone from the game since.
     * @param rolls The rolls of the item for sale. A bonus that is the same on every copy isn't in here. Null in the same cases.
     * @param changed True when the item for sale no longer fits the one in our files, such as after a game update. A roll can then be missing, or be one that the item no longer has. Null in the same cases.
     * @param sharedItem The item for sale as Wynntils wrote it, in characters that look like empty boxes. [Shared items](/docs#tag/shared-items) reads its powders, rerolls and shiny counter from them. Null when the player picked the item by its name, and when someone wants to buy.
     * @param priceKind Whether the price is {@code fixed}, {@code negotiable}, or {@code open} to offers. New values can appear.
     * @param price In emeralds. 64 are an emerald block, and 4096 a liquid emerald. {@code priceFor} says how many it is for. Null when {@code priceKind} is {@code open}.
     * @param priceFor {@code one} when the price is for one of them, and {@code all} when it is for all of {@code amount} together. Null without a price. New values can appear.
     * @param amount How many there are now, with the reserved ones. What is sold already isn't in it.
     * @param split Whether somebody can take a part of them. Only what is for sale can be split.
     * @param reserved How many of them are promised to somebody. That lasts for 24 hours at most.
     * @param postedAt When it was posted, to the minute.
     */
    public record AdvertV2(
            String id,
            String type,
            AdvertItem item,
            Boolean identified,
            List<ItemRoll> rolls,
            Boolean changed,
            String sharedItem,
            String priceKind,
            Long price,
            String priceFor,
            long amount,
            boolean split,
            long reserved,
            String postedAt) {}

    /**
     * @param kind Which of game-data's files it is in, such as {@code gear}. New ones can appear.
     * @param id Its ID in that file.
     */
    public record AdvertItem(
            String kind,
            String id,
            String name) {}

    /**
     * @param next Send this as {@code after} to get the next page. Null on the last one.
     */
    public record AdvertV2WithPlayerPage(
            List<AdvertV2WithPlayer> data,
            String next) {}

    /**
     * @param id Made up for this advert, and the same until it closes. It says nothing about who posted it, or which other adverts are theirs.
     * @param type Whether the player wants to sell this item or buy one. New values can appear.
     * @param identified Whether the item for sale is identified. Null when someone wants to buy, for an ingredient, and when the item has gone from the game since.
     * @param rolls The rolls of the item for sale. A bonus that is the same on every copy isn't in here. Null in the same cases.
     * @param changed True when the item for sale no longer fits the one in our files, such as after a game update. A roll can then be missing, or be one that the item no longer has. Null in the same cases.
     * @param sharedItem The item for sale as Wynntils wrote it, in characters that look like empty boxes. [Shared items](/docs#tag/shared-items) reads its powders, rerolls and shiny counter from them. Null when the player picked the item by its name, and when someone wants to buy.
     * @param priceKind Whether the price is {@code fixed}, {@code negotiable}, or {@code open} to offers. New values can appear.
     * @param price In emeralds. 64 are an emerald block, and 4096 a liquid emerald. {@code priceFor} says how many it is for. Null when {@code priceKind} is {@code open}.
     * @param priceFor {@code one} when the price is for one of them, and {@code all} when it is for all of {@code amount} together. Null without a price. New values can appear.
     * @param amount How many there are now, with the reserved ones. What is sold already isn't in it.
     * @param split Whether somebody can take a part of them. Only what is for sale can be split.
     * @param reserved How many of them are promised to somebody. That lasts for 24 hours at most.
     * @param postedAt When it was posted, to the minute.
     */
    public record AdvertV2WithPlayer(
            String id,
            String type,
            AdvertItem item,
            Boolean identified,
            List<ItemRoll> rolls,
            Boolean changed,
            String sharedItem,
            String priceKind,
            Long price,
            String priceFor,
            long amount,
            boolean split,
            long reserved,
            String postedAt,
            AdvertPlayer player) {}

    /**
     * Who posted it. The name is from when they did.
     */
    public record AdvertPlayer(
            String uuid,
            String name) {}

    /**
     * @param next Send this as {@code after} to get the next page. Null on the last one.
     */
    public record AdvertPage(
            List<Advert> data,
            String next) {}

    /**
     * @param id Made up for this advert, and the same until it closes. It says nothing about who posted it, or which other adverts are theirs.
     * @param type Whether the player wants to sell this item or buy one. New values can appear.
     * @param identified Whether the item for sale is identified. Null when someone wants to buy, or when the item has gone from the game since.
     * @param rolls The rolls of the item for sale. A bonus that is the same on every copy isn't in here. Null in the same cases.
     * @param changed True when the item for sale no longer fits the one in our files, such as after a game update. A roll can then be missing, or be one that the item no longer has. Null in the same cases.
     * @param price For one, in emeralds. 64 are an emerald block, and 4096 a liquid emerald.
     * @param postedAt When it was posted, to the minute.
     */
    public record Advert(
            String id,
            String type,
            AdvertItem item,
            Boolean identified,
            List<ItemRoll> rolls,
            Boolean changed,
            long price,
            String postedAt) {}

    /**
     * @param next Send this as {@code after} to get the next page. Null on the last one.
     */
    public record AdvertWithPlayerPage(
            List<AdvertWithPlayer> data,
            String next) {}

    /**
     * @param id Made up for this advert, and the same until it closes. It says nothing about who posted it, or which other adverts are theirs.
     * @param type Whether the player wants to sell this item or buy one. New values can appear.
     * @param identified Whether the item for sale is identified. Null when someone wants to buy, or when the item has gone from the game since.
     * @param rolls The rolls of the item for sale. A bonus that is the same on every copy isn't in here. Null in the same cases.
     * @param changed True when the item for sale no longer fits the one in our files, such as after a game update. A roll can then be missing, or be one that the item no longer has. Null in the same cases.
     * @param price For one, in emeralds. 64 are an emerald block, and 4096 a liquid emerald.
     * @param postedAt When it was posted, to the minute.
     */
    public record AdvertWithPlayer(
            String id,
            String type,
            AdvertItem item,
            Boolean identified,
            List<ItemRoll> rolls,
            Boolean changed,
            long price,
            String postedAt,
            AdvertPlayer player) {}
}
