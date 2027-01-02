# Written by scripts/write_types.py from descriptions/api.json. Don't change it by hand.

from __future__ import annotations

from typing import TypedDict


class GuildOnMap(TypedDict):
    uuid: str
    """Stays the same when the guild is renamed."""
    name: str
    prefix: str
    """Not unique: two guilds can have the same one."""
    color: str | None
    """The guild's colour on the map of Wynntils as it is now, also when you ask for a past moment. Null when nobody chose one, when we can't tell whether somebody did or which guild is meant, and when our copy of the list is too old. Credit Wynntils if you use it. `/guild-colors/v1` says more."""


class TerritoryResource(TypedDict):
    type: str
    """`EMERALD`, `ORE`, `WOOD`, `FISH` or `CROP`, and new ones can appear."""
    perHour: int
    """How much it makes in an hour, with the upgrades of its guild. 0 for what it does not make. What it makes without upgrades is in `territories.json` of our data files."""
    stored: int | None
    """How much is in store. Null when we don't know."""
    limit: int
    """The most that fits in."""


class Corner(TypedDict):
    x: int
    z: int


class Problem(TypedDict):
    type: str
    """What kind of problem it is, for a program to compare. It leads to an explanation. New ones can appear. Now there are `/errors#invalid-request`, `/errors#unknown-number`, `/errors#broken-item`, `/errors#newer-format`, `/errors#unsupported-item`, `/errors#key-needed`, `/errors#key-refused`, `/errors#no-access`, `/errors#secret-key-needed`, `/errors#rules-not-accepted`, `/errors#unknown-territory`, `/errors#unknown-guild`, `/errors#unknown-player`, `/errors#unknown-item`, `/errors#unknown-world`, `/errors#day-not-recorded`, `/errors#unknown-file`, `/errors#unknown-address`, `/errors#read-only`, `/errors#request-unfinished`, `/errors#too-many-requests`, `/errors#request-too-long`, `/errors#server-error`, `/errors#keys-not-checked`, `/errors#adverts-not-known`, `/errors#source-silent`, `/errors#wynncraft-silent`, `/errors#lookups-used-up`, `/errors#players-not-ready`, `/errors#items-not-ready`, `/errors#pictures-busy`, `/errors#nothing-recorded`."""
    title: str
    """The same for every problem of this type."""
    status: int
    detail: str
    """What went wrong this time, for a person to read."""
    requestId: str
    """The same as in `X-Request-Id`."""


class Guild(TypedDict):
    uuid: str
    """Stays the same when the guild is renamed."""
    name: str
    prefix: str
    """Not unique: two guilds can have the same one."""


class Period(TypedDict):
    startedAt: str
    endedAt: str


class TerritoryState(TypedDict):
    at: str
    """The time of Wynncraft's list that said this. It goes for the time until the next entry, or until the end of the period in `recorded`."""
    headquarters: bool | None
    """Whether it was the headquarters of the guild that held it. Null when we don't know."""
    treasury: str | None
    """Wynncraft's own rating of its treasury. It is `VERY_LOW`, `LOW`, `MEDIUM`, `HIGH` or `VERY_HIGH`, and new ones can appear. Null when we don't know."""
    defences: str | None
    """Wynncraft's own rating of its defences. It is `VERY_LOW`, `LOW`, `MEDIUM`, `HIGH` or `VERY_HIGH`, and new ones can appear. Null when we don't know."""
    resources: list[TerritoryResource] | None
    """What it makes and has in store. Wynncraft shows this with a delay, so that nobody has an unfair advantage. Null when we don't know."""


class GuildDetails(TypedDict):
    uuid: str
    """Stays the same when the guild is renamed."""
    name: str
    prefix: str
    """Not unique: two guilds can have the same one."""
    createdAt: str | None
    """Only the leaderboards give this date, so it is null for a guild that hasn't been on one since we started recording."""
    goneOn: str | None
    """The first day it was missing from Wynncraft's list, because it disbanded. Null while it exists."""


class GuildName(TypedDict):
    name: str
    prefix: str
    firstSeenAt: str


class RaidTotals(TypedDict):
    completions: int
    """How often it was completed."""
    gambits: int
    """How many gambits were used."""
    score: int
    """What Wynncraft ranks by: 200 for a completion, and 10, 20 or 30 more for each gambit."""


class TimesByRaid(TypedDict):
    """When we read each raid's ranking, normally seconds after `readAt`. Null when we didn't read it, or didn't note when, as in the first days. `raidsRead` says which."""

    grootslang: str | None
    orphion: str | None
    colossus: str | None
    nameless: str | None
    fruma: str | None


class World(TypedDict):
    name: str
    visible: int
    """Players on it. Players can hide from the list, so this is lower than the real number."""
    firstSeenAt: str
    """When it appeared in the list. Its age is the time since then."""
    startKnown: bool
    """False when the world may be older, because we weren't watching just before, or because most of the list appeared at once."""


class WorldHourTotal(TypedDict):
    """All players, as Wynncraft counts them. This is complete, because hidden players are in it too."""

    least: int
    most: int
    average: float
    """Of all looks that count, with one decimal."""


class WorldHourWorld(TypedDict):
    name: str
    looks: int
    """In how many of the looks the world was in the list. Only these count here."""
    least: int
    most: int
    average: float
    """Of all looks that count, with one decimal."""


class WorldRun(TypedDict):
    world: str
    firstSeenAt: str
    """When it appeared in the list. Its age is the time since then."""
    startKnown: bool
    """False when the world may be older, because we weren't watching just before, or because most of the list appeared at once."""
    lastSeenAt: str
    """When it was last in the list."""
    endKnown: bool
    """False while the world is still there, and when we stopped watching before it went."""


class Source(TypedDict):
    name: str
    """Whose data this is. Show it with a link when you use the data."""
    url: str
    licence: str
    """The licence under which you get it here."""
    licenceUrl: str | None
    """Where its text is, at the address of this API. Keep that text with the data. Null when there is none."""
    readAt: str
    """When the source last gave us this. If it is broken or away, we keep serving the last good copy for a while, and this gets old."""
    changedAt: str
    """Since when the data is as it is now, as far as we saw."""


class WorldEventPlace(TypedDict):
    x: float
    y: float
    z: float


class Annihilation(TypedDict):
    startsAt: str
    """It can be up to 6 hours past, when the event is later than the guess."""
    guess: bool
    """True for Wynnpool's guess, false for Wynncraft's own time."""
    workedOutAt: str
    """When Wynnpool last worked this out."""


class Weight(TypedDict):
    item: str
    """Wynncraft's `internalName` of the item, which is also its ID in our data files."""
    name: str
    """What the weight is for. An item can have several."""
    changedAt: str
    """When someone at Wynnpool last saved it."""
    bonuses: dict[str, float]
    """How much each bonus counts, by the name that Wynncraft's API and our data files have for it. Without their minus signs, the numbers add up to 1."""


class NamedGuild(TypedDict):
    uuid: str | None
    """Null when we can't be sure which guild is meant: when we don't know the name with this prefix, when the guild has another name now, or when two guilds have had this name."""
    name: str
    prefix: str


class GameItem(TypedDict):
    kind: str
    """Which of game-data's files it is in, such as `gear`. New ones can appear."""
    id: str
    """Its ID in that file."""
    name: str
    """As the game shows it. Several items can have the same one."""


class ItemRoll(TypedDict):
    bonus: str
    """The bonus, by its ID in game-data's `bonuses.json`."""
    value: float
    """As the player shared it."""
    percent: float
    """How good the roll is, from 0 to 100, with one decimal."""


class SharedPowder(TypedDict):
    element: str
    """`earth`, `thunder`, `water`, `fire` or `air`. New ones can appear."""
    tier: int


class PowderSpecial(TypedDict):
    id: str | None
    """`quake`, `chainLightning`, `curse`, `courage` or `windPrison` on a weapon, and `rage`, `killStreak`, `concentration`, `endurance` or `dodge` on armour. New ones can appear, and until we know one, this is null."""
    tier: int


class ShinyCounter(TypedDict):
    stat: str | None
    """What it counts, by its ID in game-data's `shiny-stats.json`. Null when that file doesn't have it yet."""
    amount: int
    rerolls: int | None
    """How often what it counts was rerolled. Null for version 1 of the format, which doesn't say."""


class MonthNotRecorded(TypedDict):
    """What is missing, counted from the first of the month."""

    territoryMinutes: int
    """Minutes in which we may have missed captures."""
    guildDays: int
    """Days without guild totals."""
    raidRankings: int
    """Rankings of a single raid that we have no numbers of. There are five a day."""
    worldMinutes: int
    """Minutes in which we didn't count the players."""


class MonthFile(TypedDict):
    path: str
    """Where to get it, after our address."""
    size: int
    """In bytes."""
    sha256: str
    """Of the file as you download it, before you unpack it."""
    rows: int
    """Without the line that names the columns."""


class GuildNow(TypedDict):
    uuid: str
    name: str
    prefix: str
    level: int
    xpPercent: float
    """How much of the next level it has, from 0 to 100."""
    territories: int
    wars: int
    raids: int
    """Guild raids completed."""
    createdAt: str


class Player(TypedDict):
    uuid: str
    """Stays the same when the player changes their name. Store this one."""
    name: str
    """The name that Wynncraft knows. After a change it can be the old one until the player joins again."""


class RaidCounts(TypedDict):
    total: int
    grootslang: int | None
    """Nest of the Grootslangs"""
    orphion: int | None
    """Orphion's Nexus of Light"""
    colossus: int | None
    """The Canyon Colossus"""
    nameless: int | None
    """The Nameless Anomaly"""
    fruma: int | None
    """The Wartorn Palace"""


class PlayerList(TypedDict):
    readAt: str
    """When Wynncraft made this answer. Normally that is 2 minutes ago at most, and up to 10 when Wynncraft doesn't answer us or we have used up our requests to it."""
    data: list[Player]


class PlayerGuild(TypedDict):
    uuid: str
    name: str
    prefix: str
    rank: str | None
    """Their rank in the guild. New ones can appear."""


class PlayerTotals(TypedDict):
    hoursPlayed: float | None
    totalLevel: int | None
    """The levels of all their characters and professions together."""
    wars: int | None
    """Wars that they fought in, with every guild that they were ever in. The newest ones can be missing until they leave the server."""
    quests: int | None
    """Quests completed."""
    dungeons: int | None
    """Dungeons completed."""
    raids: RaidCounts | None
    """Raids completed, alone or in any group. Guild raids are in here too, so take away `raidsWithAnyGuild` for those without. `total` can be higher than the sum when the game has a new raid. A single raid is null when Wynncraft's own total is higher than what it lists."""
    raidsWithAnyGuild: RaidCounts | None
    """Guild raids completed, with every guild that they were ever in. `total` can be higher than the sum when the game has a new raid. A single raid is null when Wynncraft's own total is higher than what it lists."""
    worldEvents: int | None
    """Different world events completed, added up over all characters. Doing the same one again with a character doesn't count."""
    lootruns: int | None
    """Lootrun camps finished at least once, added up over all characters. It isn't how many lootruns they did: doing the same camp again with a character doesn't count."""
    caves: int | None
    """Different caves completed, added up over all characters. Doing the same one again with a character doesn't count."""
    contentCompletion: int | None
    """Wynncraft's own count of the content that they completed."""
    mobsKilled: int | None
    """Mobs killed."""
    chestsFound: int | None
    """Chests found."""


class Profession(TypedDict):
    level: int
    xpPercent: float


class DungeonCounts(TypedDict):
    total: int
    byName: dict[str, int]


class AdvertItem(TypedDict):
    kind: str
    """Which of game-data's files it is in, such as `gear`. New ones can appear."""
    id: str
    """Its ID in that file."""
    name: str


class AdvertPlayer(TypedDict):
    """Who posted it. The name is from when they did."""

    uuid: str
    name: str


class Advert(TypedDict):
    id: str
    """Made up for this advert, and the same until it closes. It says nothing about who posted it, or which other adverts are theirs."""
    type: str
    """Whether the player wants to sell this item or buy one. New values can appear."""
    item: AdvertItem
    identified: bool | None
    """Whether the item for sale is identified. Null when someone wants to buy, or when the item has gone from the game since."""
    rolls: list[ItemRoll] | None
    """The rolls of the item for sale. A bonus that is the same on every copy isn't in here. Null in the same cases."""
    changed: bool | None
    """True when the item for sale no longer fits the one in our files, such as after a game update. A roll can then be missing, or be one that the item no longer has. Null in the same cases."""
    price: int
    """For one, in emeralds. 64 are an emerald block, and 4096 a liquid emerald."""
    postedAt: str
    """When it was posted, to the minute."""


class AdvertWithPlayer(TypedDict):
    id: str
    """Made up for this advert, and the same until it closes. It says nothing about who posted it, or which other adverts are theirs."""
    type: str
    """Whether the player wants to sell this item or buy one. New values can appear."""
    item: AdvertItem
    identified: bool | None
    """Whether the item for sale is identified. Null when someone wants to buy, or when the item has gone from the game since."""
    rolls: list[ItemRoll] | None
    """The rolls of the item for sale. A bonus that is the same on every copy isn't in here. Null in the same cases."""
    changed: bool | None
    """True when the item for sale no longer fits the one in our files, such as after a game update. A roll can then be missing, or be one that the item no longer has. Null in the same cases."""
    price: int
    """For one, in emeralds. 64 are an emerald block, and 4096 a liquid emerald."""
    postedAt: str
    """When it was posted, to the minute."""
    player: AdvertPlayer


class TerritoryLocation(TypedDict):
    """Two opposite corners, in block coordinates. Either one can be the larger."""

    start: Corner
    end: Corner


class TerritoryChange(TypedDict):
    id: str
    """Goes up with every change we store. You can send it as `since`."""
    at: str
    exact: bool
    """False when the time is the one at which we noticed, because Wynncraft gave none we could use."""
    territory: str
    guild: Guild | None
    """Who took it. Null when it now belongs to nobody."""
    previousGuild: Guild | None
    """Who lost it. Null when nobody held it, or when we don't know: see `previousGuildKnown`."""
    previousGuildKnown: bool
    """False when someone else may have held it in between, because that time was not recorded."""
    wasHeadquarters: bool | None
    """Whether it was the headquarters of `previousGuild`, by the last list that still gave it to them. Null when we don't know: we had no list in the minute before, or weren't recording headquarters yet."""
    previousDefences: str | None
    """How strong its defences were while `previousGuild` held it: Wynncraft's own rating, by the last list that still gave it to them. It is `VERY_LOW`, `LOW`, `MEDIUM`, `HIGH` or `VERY_HIGH`, and new ones can appear. Null when we don't know: we had no list in the minute before, or weren't recording defences yet."""


class TerritoryStatePage(TypedDict):
    data: list[TerritoryState]
    next: str | None
    """Send this as `after` to get the next page. Null on the last one."""
    recorded: list[Period]
    """The times within the period you asked for in which we read the list at least once a minute. Anything outside these times was not recorded. This can have more gaps than `recorded` in `/territories/v1/changes`, because these values change much faster."""
    recordingStartedAt: str | None
    """When our recording began. There is nothing from before then. Null when nothing has been recorded yet."""


class GuildList(TypedDict):
    data: list[GuildDetails]


class GuildWithNames(TypedDict):
    uuid: str
    """Stays the same when the guild is renamed."""
    name: str
    prefix: str
    """Not unique: two guilds can have the same one."""
    createdAt: str | None
    """Only the leaderboards give this date, so it is null for a guild that hasn't been on one since we started recording."""
    goneOn: str | None
    """The first day it was missing from Wynncraft's list, because it disbanded. Null while it exists."""
    names: list[GuildName]
    """Every name we have recorded, newest first. A rename can be recorded up to a day late."""


class TotalsByRaid(TypedDict):
    """Each guild raid on its own."""

    grootslang: RaidTotals | None
    """Nest of the Grootslangs. Null when the guild wasn't in this ranking, which doesn't mean zero, or when we didn't read it. `raidsRead` says which."""
    orphion: RaidTotals | None
    """Orphion's Nexus of Light. Null when the guild wasn't in this ranking, which doesn't mean zero, or when we didn't read it. `raidsRead` says which."""
    colossus: RaidTotals | None
    """The Canyon Colossus. Null when the guild wasn't in this ranking, which doesn't mean zero, or when we didn't read it. `raidsRead` says which."""
    nameless: RaidTotals | None
    """The Nameless Anomaly. Null when the guild wasn't in this ranking, which doesn't mean zero, or when we didn't read it. `raidsRead` says which."""
    fruma: RaidTotals | None
    """The Wartorn Palace. Null when the guild wasn't in this ranking, which doesn't mean zero, or when we didn't read it. `raidsRead` says which."""


class GuildTotals(TypedDict):
    guild: Guild
    level: int | None
    """Null when the guild was on neither the level nor the war leaderboard."""
    xp: int | None
    """The progress within the current level, as Wynncraft gives it. It starts again with each level, so it isn't a total."""
    xpNeeded: int | None
    """All the XP that this level needs, from its start to the next level. It isn't what is still missing. We calculate it, because Wynncraft doesn't give it: `20000 / 0.15 × (1.15^min(level, 130) − 1)`, rounded to a whole number. Every day, we compare it with the percentage that Wynncraft shows for a few guilds. Null when `level` is null."""
    wars: int | None
    """Null when the guild was on neither the level nor the war leaderboard."""
    raids: int | None
    """Guild raids completed. Null when the guild wasn't on the raid leaderboard."""
    raidTotals: TotalsByRaid
    seasonRating: int | None
    """In that season. Null when the guild wasn't on its leaderboard."""


class WorldList(TypedDict):
    at: str
    """When Wynncraft made the list that this comes from."""
    recorded: bool
    """False when we haven't had a new list for two and a half minutes. The answer is then the last we know."""
    total: int
    """All players, as Wynncraft counts them, hidden ones included."""
    data: list[World]


class WorldHour(TypedDict):
    hour: str
    """When the hour starts. An hour that is missing was not recorded."""
    looks: int
    """How often we looked, which is about 60 times in a full hour. With fewer, a part of the hour was not recorded, or it is still going on."""
    total: WorldHourTotal
    worlds: list[WorldHourWorld]
    """Players on each world. Players can hide from the list, so this is lower than the real number."""


class WorldRunPage(TypedDict):
    data: list[WorldRun]
    next: str | None
    """Send this as `after` to get the next page. Null on the last one."""


class WorldEvent(TypedDict):
    id: str
    """Wynncraft's `internalName`, which is also its ID in our data files."""
    name: str
    difficulty: str | None
    """As Wynncraft writes it, such as `EASY`, `MEDIUM` or `HARD`."""
    length: str | None
    """As Wynncraft writes it, such as `SHORT`, `MEDIUM` or `LONG`."""
    level: int | None
    places: list[WorldEventPlace]
    """The middle of each place where it can happen, in block coordinates."""
    startsAt: str | None
    """The next start. Null while Wynncraft has not announced one."""


class AnnihilationAnswer(TypedDict):
    source: Source
    data: Annihilation


class WeightList(TypedDict):
    source: Source
    data: list[Weight]


class GuildColor(TypedDict):
    guild: NamedGuild
    color: str | None
    """As `#rrggbb`. Null when the guild has none."""
    setByHand: bool
    """True when somebody chose the colour. False when there is none, or when it is one of the 161 reds that Wynntils' server makes up for a guild without one."""


class SharedItem(TypedDict):
    item: GameItem
    identified: bool
    """Whether the item is identified. An item whose bonuses never vary always is."""
    rolls: list[ItemRoll]
    """Its rolls, in the order of our item files. A bonus that is the same on every copy isn't in here. Empty when the item isn't identified."""
    overall: float | None
    """The average of all `percent`, with one decimal. Null when there are no rolls."""
    powders: list[SharedPowder]
    powderSpecial: PowderSpecial | None
    """What its powders do together. Null when they do nothing special, or when the item was shared in version 1, 2 or 3 of the format, which don't say."""
    rerolls: int
    """How often it was rerolled."""
    shiny: ShinyCounter | None
    """The counter of a shiny item. Null for any other."""
    changed: bool
    """True when what was shared no longer fits the item in our files, such as after a game update. `rolls` still has the numbers that were shared. A roll is only left out when the item no longer has that bonus, or when we can't tell how good the roll was. `powders` only has what still fits."""
    format: int
    """The version of Wynntils' format that it was shared in, from 1 to 4 today."""
    itemFiles: str
    """The version of our item files that we read it with."""


class Month(TypedDict):
    month: str
    revision: int
    """Goes up when we make the files again to correct something. This list only has the newest."""
    change: str | None
    """What was wrong in the revision before, and is different now. Null for the first."""
    madeAt: str
    startedAt: str
    """When the files start: with the month, or in the first month when we started recording."""
    endedAt: str
    """When the month ended."""
    whole: bool
    """True when nothing of the month is missing. If it is false, `notRecorded` says how much is."""
    notRecorded: MonthNotRecorded
    license: str
    """Its text is at `/LICENSE.txt`."""
    notice: str
    files: list[MonthFile]


class MemberTotals(TypedDict):
    hoursPlayed: float | None
    totalLevel: int | None
    """The levels of all their characters and professions together."""
    wars: int | None
    """Wars that they fought in, with every guild that they were ever in. The newest ones can be missing until they leave the server."""
    quests: int | None
    """Quests completed."""
    dungeons: int | None
    """Dungeons completed."""
    raids: RaidCounts | None
    """Raids completed, alone or in any group. Guild raids are in here too, so take away `raidsWithAnyGuild` for those without. `total` can be higher than the sum when the game has a new raid. A single raid is null when Wynncraft's own total is higher than what it lists."""
    raidsWithAnyGuild: RaidCounts | None
    """Guild raids completed, with every guild that they were ever in. `total` can be higher than the sum when the game has a new raid. A single raid is null when Wynncraft's own total is higher than what it lists."""
    worldEvents: int | None
    """Different world events completed, added up over all characters. Doing the same one again with a character doesn't count."""
    lootruns: int | None
    """Lootrun camps finished at least once, added up over all characters. It isn't how many lootruns they did: doing the same camp again with a character doesn't count."""
    caves: int | None
    """Different caves completed, added up over all characters. Doing the same one again with a character doesn't count."""
    contentCompletion: int | None
    """Wynncraft's own count of the content that they completed."""
    mobsKilled: int | None
    """Mobs killed."""
    chestsFound: int | None
    """Chests found."""
    raidsWithThisGuild: RaidCounts | None
    """Guild raids completed with this guild. `total` can be higher than the sum when the game has a new raid. A single raid is null when Wynncraft's own total is higher than what it lists."""


class PlayerDetails(TypedDict):
    uuid: str
    """Stays the same when the player changes their name. Store this one."""
    name: str
    """The name that Wynncraft knows. After a change it can be the old one until the player joins again."""
    serverRank: str | None
    """Their rank on the server, such as `Player` or a rank of the staff. It has nothing to do with the guild."""
    supportRank: str | None
    """The rank that they bought: `vip`, `vipplus`, `hero`, `heroplus` or `champion`. New ones can appear. Null when there is none."""
    guild: PlayerGuild | None
    """Null when they are in none. Wynncraft can be about 12 hours behind here when the player is offline."""
    online: bool | None
    """Null when the player hides it."""
    world: str | None
    """The world that they are on, such as `EU3`. Null when they are offline, and when they hide it: `online` says which."""
    lastSeenAt: str | None
    """When they last joined. Null when they hide it, and when Wynncraft doesn't say."""
    firstSeenAt: str | None
    """When they first joined Wynncraft. Null when they hide their totals."""
    totals: PlayerTotals | None
    """What they have done in the game, with all their characters. All of it is null when they hide it. A single null means that Wynncraft doesn't say, and never 0."""
    hides: list[str]
    """What the player hides at Wynncraft. If Wynncraft doesn't say that something is shown, it counts as hidden. `totals`: everything in `totals`. `lastSeen`: whether they are online, where, and when they last were. New values can appear. `characters`: which characters they have. `characterDetails`: what the characters have done. `huntedCharacters`: those in the game mode Hunted, which is what Wynncraft does unless the player changes it."""


Character = TypedDict(
    'Character',
    {
        'uuid': str,
        'class': str | None,
        'level': int | None,
        'gameModes': list[str] | None,
        'professions': dict[str, Profession] | None,
        'dungeons': DungeonCounts | None,
        'raids': RaidCounts | None,
        'quests': list[str] | None,
        'hides': list[str],
    },
)


class AdvertV2(TypedDict):
    id: str
    """Made up for this advert, and the same until it closes. It says nothing about who posted it, or which other adverts are theirs."""
    type: str
    """Whether the player wants to sell this item or buy one. New values can appear."""
    item: AdvertItem
    identified: bool | None
    """Whether the item for sale is identified. Null when someone wants to buy, for an ingredient, and when the item has gone from the game since."""
    rolls: list[ItemRoll] | None
    """The rolls of the item for sale. A bonus that is the same on every copy isn't in here. Null in the same cases."""
    changed: bool | None
    """True when the item for sale no longer fits the one in our files, such as after a game update. A roll can then be missing, or be one that the item no longer has. Null in the same cases."""
    sharedItem: str | None
    """The item for sale as Wynntils wrote it, in characters that look like empty boxes. [Shared items](/docs#tag/shared-items) reads its powders, rerolls and shiny counter from them. Null when the player picked the item by its name, and when someone wants to buy."""
    priceKind: str
    """Whether the price is `fixed`, `negotiable`, or `open` to offers. New values can appear."""
    price: int | None
    """In emeralds. 64 are an emerald block, and 4096 a liquid emerald. `priceFor` says how many it is for. Null when `priceKind` is `open`."""
    priceFor: str | None
    """`one` when the price is for one of them, and `all` when it is for all of `amount` together. Null without a price. New values can appear."""
    amount: int
    """How many there are now, with the reserved ones. What is sold already isn't in it."""
    split: bool
    """Whether somebody can take a part of them. Only what is for sale can be split."""
    reserved: int
    """How many of them are promised to somebody. That lasts for 24 hours at most."""
    postedAt: str
    """When it was posted, to the minute."""


class AdvertV2WithPlayer(TypedDict):
    id: str
    """Made up for this advert, and the same until it closes. It says nothing about who posted it, or which other adverts are theirs."""
    type: str
    """Whether the player wants to sell this item or buy one. New values can appear."""
    item: AdvertItem
    identified: bool | None
    """Whether the item for sale is identified. Null when someone wants to buy, for an ingredient, and when the item has gone from the game since."""
    rolls: list[ItemRoll] | None
    """The rolls of the item for sale. A bonus that is the same on every copy isn't in here. Null in the same cases."""
    changed: bool | None
    """True when the item for sale no longer fits the one in our files, such as after a game update. A roll can then be missing, or be one that the item no longer has. Null in the same cases."""
    sharedItem: str | None
    """The item for sale as Wynntils wrote it, in characters that look like empty boxes. [Shared items](/docs#tag/shared-items) reads its powders, rerolls and shiny counter from them. Null when the player picked the item by its name, and when someone wants to buy."""
    priceKind: str
    """Whether the price is `fixed`, `negotiable`, or `open` to offers. New values can appear."""
    price: int | None
    """In emeralds. 64 are an emerald block, and 4096 a liquid emerald. `priceFor` says how many it is for. Null when `priceKind` is `open`."""
    priceFor: str | None
    """`one` when the price is for one of them, and `all` when it is for all of `amount` together. Null without a price. New values can appear."""
    amount: int
    """How many there are now, with the reserved ones. What is sold already isn't in it."""
    split: bool
    """Whether somebody can take a part of them. Only what is for sale can be split."""
    reserved: int
    """How many of them are promised to somebody. That lasts for 24 hours at most."""
    postedAt: str
    """When it was posted, to the minute."""
    player: AdvertPlayer


class AdvertPage(TypedDict):
    data: list[Advert]
    next: str | None
    """Send this as `after` to get the next page. Null on the last one."""


class AdvertWithPlayerPage(TypedDict):
    data: list[AdvertWithPlayer]
    next: str | None
    """Send this as `after` to get the next page. Null on the last one."""


class Territory(TypedDict):
    name: str
    guild: GuildOnMap | None
    """Who holds it, by the name the guild had then. Null when nobody does, or when we don't know: see `guildKnown`."""
    guildKnown: bool
    """False when we have no record of who held it at that moment."""
    acquiredAt: str | None
    """When this guild took it. Null when we don't know."""
    exact: bool | None
    """False when the time is the one at which we noticed, because Wynncraft gave none we could use."""
    headquarters: bool | None
    """Whether it is the headquarters of `guild`. Null when we don't know."""
    treasury: str | None
    """Wynncraft's own rating of its treasury. It is `VERY_LOW`, `LOW`, `MEDIUM`, `HIGH` or `VERY_HIGH`, and new ones can appear. Null when we don't know."""
    defences: str | None
    """Wynncraft's own rating of its defences. It is `VERY_LOW`, `LOW`, `MEDIUM`, `HIGH` or `VERY_HIGH`, and new ones can appear. Null when we don't know."""
    resources: list[TerritoryResource] | None
    """What it makes and has in store. Wynncraft shows this with a delay, so that nobody has an unfair advantage. Null when we don't know."""
    location: TerritoryLocation
    links: list[str]
    """The territories it is connected to."""


class TerritoryChangePage(TypedDict):
    data: list[TerritoryChange]
    next: str | None
    """Send this as `after` to get the next page. Null on the last one. If you asked with `since`, send it as `since` next time: it is never null then."""
    recorded: list[Period]
    """The recorded times within the period you asked for. With `since`, they start at the change you sent. The last minute or two is never in them yet. Anything outside these times was not recorded, and changes there may be missing. If you ask for one territory, the times when it wasn't in Wynncraft's list are left out too."""
    recordingStartedAt: str | None
    """When our recording began. From before then, we only know the last capture of each territory. Null when nothing has been recorded yet."""


class GuildAnswer(TypedDict):
    data: GuildWithNames


class GuildDay(TypedDict):
    day: str
    """In UTC. A day that is missing was not recorded."""
    readAt: str
    """When we read the totals, normally just after midnight."""
    level: int | None
    """Null when the guild was on neither the level nor the war leaderboard."""
    xp: int | None
    """The progress within the current level, as Wynncraft gives it. It starts again with each level, so it isn't a total."""
    xpNeeded: int | None
    """All the XP that this level needs, from its start to the next level. It isn't what is still missing. We calculate it, because Wynncraft doesn't give it: `20000 / 0.15 × (1.15^min(level, 130) − 1)`, rounded to a whole number. Every day, we compare it with the percentage that Wynncraft shows for a few guilds. Null when `level` is null."""
    wars: int | None
    """Null when the guild was on neither the level nor the war leaderboard."""
    raids: int | None
    """Guild raids completed. Null when the guild wasn't on the raid leaderboard."""
    raidTotals: TotalsByRaid
    raidsRead: list[str]
    """The raids whose ranking we read on this day. Any other was not recorded, and is null in `raidTotals` for every guild. New raids can appear."""
    raidsReadAt: TimesByRaid
    season: int | None
    """The season that was running. Null between seasons."""
    seasonRating: int | None
    """In that season. Null when the guild wasn't on its leaderboard."""


class AllGuildsDay(TypedDict):
    day: str
    """In UTC. A day that is missing was not recorded."""
    readAt: str
    """When we read the totals, normally just after midnight."""
    raidsRead: list[str]
    """The raids whose ranking we read on this day. Any other was not recorded, and is null in `raidTotals` for every guild. New raids can appear."""
    raidsReadAt: TimesByRaid
    season: int | None
    """The season that was running. Null between seasons."""
    data: list[GuildTotals]


class WorldHourPage(TypedDict):
    data: list[WorldHour]
    next: str | None
    """Send this as `after` to get the next page. Null on the last one."""
    recorded: list[Period]
    """The recorded times within the period you asked for. Anything outside these times was not recorded."""


class WorldEventList(TypedDict):
    source: Source
    data: list[WorldEvent]


class GuildColorList(TypedDict):
    source: Source
    data: list[GuildColor]


class MonthList(TypedDict):
    data: list[Month]


class GuildMember(TypedDict):
    player: Player
    rank: str
    """Their rank in the guild. New ones can appear."""
    serverRank: str | None
    """Their rank on the server, such as `Player` or a rank of the staff. It has nothing to do with the guild."""
    supportRank: str | None
    """The rank that they bought: `vip`, `vipplus`, `hero`, `heroplus` or `champion`. New ones can appear. Null when there is none."""
    joinedAt: str | None
    """When they joined the guild."""
    xpGiven: int | None
    """XP that they gave to the guild. Null when they hide their totals."""
    online: bool | None
    """Null when the player hides it."""
    world: str | None
    """The world that they are on, such as `EU3`. Null when they are offline, and when they hide it: `online` says which."""
    lastSeenAt: str | None
    """When they last joined. Null when they hide it, and when Wynncraft doesn't say."""
    totals: MemberTotals | None
    """What they have done in the game. All of it is null when they hide it. A single null means that Wynncraft doesn't say, and never 0."""
    hides: list[str]
    """What the player hides at Wynncraft. If Wynncraft doesn't say that something is shown, it counts as hidden. `totals`: everything in `totals`. `lastSeen`: whether they are online, where, and when they last were. New values can appear."""


class PlayerAnswer(TypedDict):
    readAt: str
    """When Wynncraft made this answer. Normally that is 2 minutes ago at most, and up to 10 when Wynncraft doesn't answer us or we have used up our requests to it."""
    data: PlayerDetails


class CharacterList(TypedDict):
    readAt: str
    """When Wynncraft made this answer. Normally that is 2 minutes ago at most, and up to 10 when Wynncraft doesn't answer us or we have used up our requests to it."""
    player: Player
    hides: list[str]
    """What the player hides at Wynncraft. If Wynncraft doesn't say that something is shown, it counts as hidden. `totals`: everything in `totals`. `lastSeen`: whether they are online, where, and when they last were. New values can appear. `characters`: which characters they have. `characterDetails`: what the characters have done. `huntedCharacters`: those in the game mode Hunted, which is what Wynncraft does unless the player changes it."""
    data: list[Character] | None
    """Null when the player hides their characters, or Wynncraft doesn't say."""


class AdvertV2Page(TypedDict):
    data: list[AdvertV2]
    next: str | None
    """Send this as `after` to get the next page. Null on the last one."""


class AdvertV2WithPlayerPage(TypedDict):
    data: list[AdvertV2WithPlayer]
    next: str | None
    """Send this as `after` to get the next page. Null on the last one."""


class TerritoryMap(TypedDict):
    at: str
    """The moment this map shows. For the map now, this is when Wynncraft's list was last read, so it also says how old the answer is."""
    recorded: bool
    """False when that moment was not recorded, or when we haven't read the list for 10 minutes. The map then shows the last we know, and captures may be missing. The last minute or two always counts as not recorded when you ask for it with `at`."""
    recordingStartedAt: str | None
    """When our recording began. A map from before then is empty. Null when nothing has been recorded yet."""
    since: str | None
    """Send this as `since` to `/territories/v1/changes` to get everything that came after this map. Null for a past moment."""
    data: list[Territory]


class GuildDayPage(TypedDict):
    data: list[GuildDay]
    next: str | None
    """Send this as `after` to get the next page. Null on the last one."""


class GuildMemberList(TypedDict):
    readAt: str
    """When Wynncraft made this answer. Normally that is 2 minutes ago at most, and up to 10 when Wynncraft doesn't answer us or we have used up our requests to it."""
    guild: GuildNow
    leftOut: int
    """How many members aren't in `data`, because they asked us to leave them out."""
    data: list[GuildMember]
