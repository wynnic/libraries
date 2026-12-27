# Written by scripts/write_types.py from descriptions/api.json. Don't change it by hand.

from __future__ import annotations

from typing import NotRequired, TypedDict


class TerritoryLocationStart(TypedDict):
    x: int
    z: int


class TerritoryLocationEnd(TypedDict):
    x: int
    z: int


class TerritoryLocation(TypedDict):
    """Two opposite corners, in block coordinates. Either one can be the larger."""

    start: TerritoryLocationStart
    end: TerritoryLocationEnd


class Guild(TypedDict):
    uuid: str
    """Stays the same when the guild is renamed."""
    name: str
    prefix: str
    """Not unique: two guilds can have the same one."""
    color: NotRequired[str | None]
    """Only in `/territories/v1`, and always there: the guild's colour on the map of Wynntils as it is now, also when you ask for a past moment. Null when nobody chose one, when we can't tell whether somebody did or which guild is meant, and when our copy of the list is too old. Credit Wynntils if you use it. `/guild-colors/v1` says more."""


class Problem(TypedDict):
    type: str
    """What kind of problem it is, for a program to compare. It leads to an explanation. New ones can appear. Now there are `/errors#invalid-request`, `/errors#unknown-number`, `/errors#key-needed`, `/errors#key-refused`, `/errors#no-access`, `/errors#unknown-territory`, `/errors#unknown-guild`, `/errors#unknown-world`, `/errors#day-not-recorded`, `/errors#unknown-file`, `/errors#unknown-address`, `/errors#read-only`, `/errors#too-many-requests`, `/errors#server-error`, `/errors#keys-not-checked`, `/errors#adverts-not-known`, `/errors#source-silent`, `/errors#nothing-recorded`."""
    title: str
    """The same for every problem of this type."""
    status: int
    detail: str
    """What went wrong this time, for a person to read."""
    requestId: str
    """The same as in `X-Request-Id`."""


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


class GuildWithNamesName(TypedDict):
    name: str
    prefix: str
    firstSeenAt: str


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
    names: list[GuildWithNamesName]
    """Every name we have recorded, newest first. A rename can be recorded up to a day late."""


class GuildDayRaidsReadAt(TypedDict):
    """When we read each raid's ranking, normally seconds after `readAt`. Null when we didn't read it, or didn't note when, as in the first days. `raidsRead` says which."""

    grootslang: str | None
    orphion: str | None
    colossus: str | None
    nameless: str | None
    fruma: str | None


class RaidTotals(TypedDict):
    completions: int
    """How often it was completed."""
    gambits: int
    """How many gambits were used."""
    score: int
    """What Wynncraft ranks by: 200 for a completion, and 10, 20 or 30 more for each gambit."""


class GuildTotalsRaidTotals(TypedDict):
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
    """As Wynncraft gives it. It looks like progress within the current level, not a total."""
    wars: int | None
    """Null when the guild was on neither the level nor the war leaderboard."""
    raids: int | None
    """Guild raids completed. Null when the guild wasn't on the raid leaderboard."""
    raidTotals: GuildTotalsRaidTotals
    """Each guild raid on its own."""
    seasonRating: int | None
    """In that season. Null when the guild wasn't on its leaderboard."""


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


class WorldHour(TypedDict):
    hour: str
    """When the hour starts. An hour that is missing was not recorded."""
    looks: int
    """How often we looked, which is about 60 times in a full hour. With fewer, a part of the hour was not recorded, or it is still going on."""
    total: WorldHourTotal
    """All players, as Wynncraft counts them. This is complete, because hidden players are in it too."""
    worlds: list[WorldHourWorld]
    """Players on each world. Players can hide from the list, so this is lower than the real number."""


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


class GuildColorGuild(TypedDict):
    uuid: str | None
    """Null when we can't be sure which guild is meant: when we don't know the name with this prefix, when the guild has another name now, or when two guilds have had this name."""
    name: str
    prefix: str


class GuildColor(TypedDict):
    guild: GuildColorGuild
    color: str | None
    """As `#rrggbb`. Null when the guild has none."""
    setByHand: bool
    """True when somebody chose the colour. False when there is none, or when it is one of the 161 reds that Wynntils' server makes up for a guild without one."""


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
    """What is missing, counted from the first of the month."""
    license: str
    """Its text is at `/LICENSE.txt`."""
    notice: str
    files: list[MonthFile]


class AdvertItem(TypedDict):
    kind: str
    """Which of game-data's files it is in, such as `gear`."""
    id: str
    """Its ID in that file."""
    name: str


class AdvertRoll(TypedDict):
    bonus: str
    """The bonus, by its ID in game-data's `bonuses.json`."""
    value: float
    percent: float
    """How good the roll is, from 0 to 100, with one decimal."""


class Advert(TypedDict):
    id: str
    """Made up for this advert, and the same until it closes. It says nothing about who posted it, or which other adverts are theirs."""
    type: str
    """Whether the player wants to sell this item or buy one."""
    item: AdvertItem
    identified: bool | None
    """Whether the item for sale is identified. Null when someone wants to buy, or when the item has gone from the game since."""
    rolls: list[AdvertRoll] | None
    """The rolls of the item for sale. A bonus that is the same on every copy isn't in here. Null in the same cases."""
    price: int
    """For one, in emeralds. 64 are an emerald block, and 4096 a liquid emerald."""
    postedAt: str
    """When it was posted, to the minute."""


class AdvertWithPlayerItem(TypedDict):
    kind: str
    """Which of game-data's files it is in, such as `gear`."""
    id: str
    """Its ID in that file."""
    name: str


class AdvertWithPlayerRoll(TypedDict):
    bonus: str
    """The bonus, by its ID in game-data's `bonuses.json`."""
    value: float
    percent: float
    """How good the roll is, from 0 to 100, with one decimal."""


class AdvertWithPlayerPlayer(TypedDict):
    """Who posted it. The name is from when they did."""

    uuid: str
    name: str


class AdvertWithPlayer(TypedDict):
    id: str
    """Made up for this advert, and the same until it closes. It says nothing about who posted it, or which other adverts are theirs."""
    type: str
    """Whether the player wants to sell this item or buy one."""
    item: AdvertWithPlayerItem
    identified: bool | None
    """Whether the item for sale is identified. Null when someone wants to buy, or when the item has gone from the game since."""
    rolls: list[AdvertWithPlayerRoll] | None
    """The rolls of the item for sale. A bonus that is the same on every copy isn't in here. Null in the same cases."""
    price: int
    """For one, in emeralds. 64 are an emerald block, and 4096 a liquid emerald."""
    postedAt: str
    """When it was posted, to the minute."""
    player: AdvertWithPlayerPlayer
    """Who posted it. The name is from when they did."""


class TerritoryChangePageRecordedItem(TypedDict):
    startedAt: str
    endedAt: str


class TerritoryChangePage(TypedDict):
    data: list[TerritoryChange]
    next: str | None
    """Send this as `after` to get the next page. Null on the last one. If you asked with `since`, send it as `since` next time: it is never null then."""
    recorded: list[TerritoryChangePageRecordedItem]
    """The recorded times within the period you asked for. With `since`, they start at the change you sent. The last minute or two is never in them yet. Anything outside these times was not recorded, and changes there may be missing. If you ask for one territory, the times when it wasn't in Wynncraft's list are left out too."""
    recordingStartedAt: str | None
    """When our recording began. From before then, we only know the last capture of each territory. Null when nothing has been recorded yet."""


class GuildList(TypedDict):
    data: list[GuildDetails]


class GuildAnswer(TypedDict):
    data: GuildWithNames


class AllGuildsDayRaidsReadAt(TypedDict):
    """When we read each raid's ranking, normally seconds after `readAt`. Null when we didn't read it, or didn't note when, as in the first days. `raidsRead` says which."""

    grootslang: str | None
    orphion: str | None
    colossus: str | None
    nameless: str | None
    fruma: str | None


class AllGuildsDay(TypedDict):
    day: str
    """In UTC. A day that is missing was not recorded."""
    readAt: str
    """When we read the totals, normally just after midnight."""
    raidsRead: list[str]
    """The raids whose ranking we read on this day. Any other was not recorded, and is null in `raidTotals` for every guild."""
    raidsReadAt: AllGuildsDayRaidsReadAt
    """When we read each raid's ranking, normally seconds after `readAt`. Null when we didn't read it, or didn't note when, as in the first days. `raidsRead` says which."""
    season: int | None
    """The season that was running. Null between seasons."""
    data: list[GuildTotals]


class WorldList(TypedDict):
    at: str
    """When Wynncraft made the list that this comes from."""
    recorded: bool
    """False when we haven't had a new list for two and a half minutes. The answer is then the last we know."""
    total: int
    """All players, as Wynncraft counts them, hidden ones included."""
    data: list[World]


class WorldHourPageRecordedItem(TypedDict):
    startedAt: str
    endedAt: str


class WorldHourPage(TypedDict):
    data: list[WorldHour]
    next: str | None
    """Send this as `after` to get the next page. Null on the last one."""
    recorded: list[WorldHourPageRecordedItem]
    """The recorded times within the period you asked for. Anything outside these times was not recorded."""


class WorldRunPage(TypedDict):
    data: list[WorldRun]
    next: str | None
    """Send this as `after` to get the next page. Null on the last one."""


class WorldEventList(TypedDict):
    source: Source
    data: list[WorldEvent]


class AnnihilationAnswer(TypedDict):
    source: Source
    data: Annihilation


class WeightList(TypedDict):
    source: Source
    data: list[Weight]


class GuildColorList(TypedDict):
    source: Source
    data: list[GuildColor]


class MonthList(TypedDict):
    data: list[Month]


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
    guild: Guild | None
    """Who holds it, by the name the guild had then. Null when nobody does, or when we don't know: see `guildKnown`."""
    guildKnown: bool
    """False when we have no record of who held it at that moment."""
    acquiredAt: str | None
    """When this guild took it. Null when we don't know."""
    exact: bool | None
    location: TerritoryLocation
    """Two opposite corners, in block coordinates. Either one can be the larger."""
    links: list[str]
    """The territories it is connected to."""


class GuildDayRaidTotals(TypedDict):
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


class GuildDay(TypedDict):
    day: str
    """In UTC. A day that is missing was not recorded."""
    readAt: str
    """When we read the totals, normally just after midnight."""
    level: int | None
    """Null when the guild was on neither the level nor the war leaderboard."""
    xp: int | None
    """As Wynncraft gives it. It looks like progress within the current level, not a total."""
    wars: int | None
    """Null when the guild was on neither the level nor the war leaderboard."""
    raids: int | None
    """Guild raids completed. Null when the guild wasn't on the raid leaderboard."""
    raidTotals: GuildDayRaidTotals
    """Each guild raid on its own."""
    raidsRead: list[str]
    """The raids whose ranking we read on this day. Any other was not recorded, and is null in `raidTotals` for every guild."""
    raidsReadAt: GuildDayRaidsReadAt
    """When we read each raid's ranking, normally seconds after `readAt`. Null when we didn't read it, or didn't note when, as in the first days. `raidsRead` says which."""
    season: int | None
    """The season that was running. Null between seasons."""
    seasonRating: int | None
    """In that season. Null when the guild wasn't on its leaderboard."""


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
