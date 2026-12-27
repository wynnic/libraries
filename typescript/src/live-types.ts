// Written by "npm run types" from descriptions/api.json. Don't change it by hand.

export type Territory = {
  name: string
  /** Who holds it, by the name the guild had then. Null when nobody does, or when we don't know: see `guildKnown`. */
  guild: Guild | null
  /** False when we have no record of who held it at that moment. */
  guildKnown: boolean
  /** When this guild took it. Null when we don't know. */
  acquiredAt: string | null
  /** False when the time is the one at which we noticed, because Wynncraft gave none we could use. */
  exact: boolean | null
  /** Two opposite corners, in block coordinates. Either one can be the larger. */
  location: {
    start: {
      x: number
      z: number
    }
    end: {
      x: number
      z: number
    }
  }
  /** The territories it is connected to. */
  links: Array<string>
}

export type Guild = {
  /** Stays the same when the guild is renamed. */
  uuid: string
  name: string
  /** Not unique: two guilds can have the same one. */
  prefix: string
  /** Only in `/territories/v1`, and always there: the guild's colour on the map of Wynntils as it is now, also when you ask for a past moment. Null when nobody chose one, when we can't tell whether somebody did or which guild is meant, and when our copy of the list is too old. Credit Wynntils if you use it. `/guild-colors/v1` says more. */
  color?: string | null
}

export type Problem = {
  /** What kind of problem it is, for a program to compare. It leads to an explanation. New ones can appear. Now there are `/errors#invalid-request`, `/errors#unknown-number`, `/errors#key-needed`, `/errors#key-refused`, `/errors#no-access`, `/errors#unknown-territory`, `/errors#unknown-guild`, `/errors#unknown-world`, `/errors#day-not-recorded`, `/errors#unknown-file`, `/errors#unknown-address`, `/errors#read-only`, `/errors#too-many-requests`, `/errors#server-error`, `/errors#keys-not-checked`, `/errors#adverts-not-known`, `/errors#source-silent`, `/errors#nothing-recorded`. */
  type: string
  /** The same for every problem of this type. */
  title: string
  status: number
  /** What went wrong this time, for a person to read. */
  detail: string
  /** The same as in `X-Request-Id`. */
  requestId: string
}

export type TerritoryChange = {
  /** Goes up with every change we store. You can send it as `since`. */
  id: string
  at: string
  /** False when the time is the one at which we noticed, because Wynncraft gave none we could use. */
  exact: boolean
  territory: string
  /** Who took it. Null when it now belongs to nobody. */
  guild: Guild | null
  /** Who lost it. Null when nobody held it, or when we don't know: see `previousGuildKnown`. */
  previousGuild: Guild | null
  /** False when someone else may have held it in between, because that time was not recorded. */
  previousGuildKnown: boolean
}

export type GuildDetails = {
  /** Stays the same when the guild is renamed. */
  uuid: string
  name: string
  /** Not unique: two guilds can have the same one. */
  prefix: string
  /** Only the leaderboards give this date, so it is null for a guild that hasn't been on one since we started recording. */
  createdAt: string | null
  /** The first day it was missing from Wynncraft's list, because it disbanded. Null while it exists. */
  goneOn: string | null
}

export type GuildWithNames = {
  /** Stays the same when the guild is renamed. */
  uuid: string
  name: string
  /** Not unique: two guilds can have the same one. */
  prefix: string
  /** Only the leaderboards give this date, so it is null for a guild that hasn't been on one since we started recording. */
  createdAt: string | null
  /** The first day it was missing from Wynncraft's list, because it disbanded. Null while it exists. */
  goneOn: string | null
  /** Every name we have recorded, newest first. A rename can be recorded up to a day late. */
  names: Array<{
    name: string
    prefix: string
    firstSeenAt: string
  }>
}

export type GuildDay = {
  /** In UTC. A day that is missing was not recorded. */
  day: string
  /** When we read the totals, normally just after midnight. */
  readAt: string
  /** Null when the guild was on neither the level nor the war leaderboard. */
  level: number | null
  /** As Wynncraft gives it. It looks like progress within the current level, not a total. */
  xp: number | null
  /** Null when the guild was on neither the level nor the war leaderboard. */
  wars: number | null
  /** Guild raids completed. Null when the guild wasn't on the raid leaderboard. */
  raids: number | null
  /** Each guild raid on its own. */
  raidTotals: {
    /** Nest of the Grootslangs. Null when the guild wasn't in this ranking, which doesn't mean zero, or when we didn't read it. `raidsRead` says which. */
    grootslang: RaidTotals | null
    /** Orphion's Nexus of Light. Null when the guild wasn't in this ranking, which doesn't mean zero, or when we didn't read it. `raidsRead` says which. */
    orphion: RaidTotals | null
    /** The Canyon Colossus. Null when the guild wasn't in this ranking, which doesn't mean zero, or when we didn't read it. `raidsRead` says which. */
    colossus: RaidTotals | null
    /** The Nameless Anomaly. Null when the guild wasn't in this ranking, which doesn't mean zero, or when we didn't read it. `raidsRead` says which. */
    nameless: RaidTotals | null
    /** The Wartorn Palace. Null when the guild wasn't in this ranking, which doesn't mean zero, or when we didn't read it. `raidsRead` says which. */
    fruma: RaidTotals | null
  }
  /** The raids whose ranking we read on this day. Any other was not recorded, and is null in `raidTotals` for every guild. */
  raidsRead: Array<string>
  /** When we read each raid's ranking, normally seconds after `readAt`. Null when we didn't read it, or didn't note when, as in the first days. `raidsRead` says which. */
  raidsReadAt: {
    grootslang: string | null
    orphion: string | null
    colossus: string | null
    nameless: string | null
    fruma: string | null
  }
  /** The season that was running. Null between seasons. */
  season: number | null
  /** In that season. Null when the guild wasn't on its leaderboard. */
  seasonRating: number | null
}

export type RaidTotals = {
  /** How often it was completed. */
  completions: number
  /** How many gambits were used. */
  gambits: number
  /** What Wynncraft ranks by: 200 for a completion, and 10, 20 or 30 more for each gambit. */
  score: number
}

export type GuildTotals = {
  guild: Guild
  /** Null when the guild was on neither the level nor the war leaderboard. */
  level: number | null
  /** As Wynncraft gives it. It looks like progress within the current level, not a total. */
  xp: number | null
  /** Null when the guild was on neither the level nor the war leaderboard. */
  wars: number | null
  /** Guild raids completed. Null when the guild wasn't on the raid leaderboard. */
  raids: number | null
  /** Each guild raid on its own. */
  raidTotals: {
    /** Nest of the Grootslangs. Null when the guild wasn't in this ranking, which doesn't mean zero, or when we didn't read it. `raidsRead` says which. */
    grootslang: RaidTotals | null
    /** Orphion's Nexus of Light. Null when the guild wasn't in this ranking, which doesn't mean zero, or when we didn't read it. `raidsRead` says which. */
    orphion: RaidTotals | null
    /** The Canyon Colossus. Null when the guild wasn't in this ranking, which doesn't mean zero, or when we didn't read it. `raidsRead` says which. */
    colossus: RaidTotals | null
    /** The Nameless Anomaly. Null when the guild wasn't in this ranking, which doesn't mean zero, or when we didn't read it. `raidsRead` says which. */
    nameless: RaidTotals | null
    /** The Wartorn Palace. Null when the guild wasn't in this ranking, which doesn't mean zero, or when we didn't read it. `raidsRead` says which. */
    fruma: RaidTotals | null
  }
  /** In that season. Null when the guild wasn't on its leaderboard. */
  seasonRating: number | null
}

export type World = {
  name: string
  /** Players on it. Players can hide from the list, so this is lower than the real number. */
  visible: number
  /** When it appeared in the list. Its age is the time since then. */
  firstSeenAt: string
  /** False when the world may be older, because we weren't watching just before, or because most of the list appeared at once. */
  startKnown: boolean
}

export type WorldHour = {
  /** When the hour starts. An hour that is missing was not recorded. */
  hour: string
  /** How often we looked, which is about 60 times in a full hour. With fewer, a part of the hour was not recorded, or it is still going on. */
  looks: number
  /** All players, as Wynncraft counts them. This is complete, because hidden players are in it too. */
  total: {
    least: number
    most: number
    /** Of all looks that count, with one decimal. */
    average: number
  }
  /** Players on each world. Players can hide from the list, so this is lower than the real number. */
  worlds: Array<{
    name: string
    /** In how many of the looks the world was in the list. Only these count here. */
    looks: number
    least: number
    most: number
    /** Of all looks that count, with one decimal. */
    average: number
  }>
}

export type WorldRun = {
  world: string
  /** When it appeared in the list. Its age is the time since then. */
  firstSeenAt: string
  /** False when the world may be older, because we weren't watching just before, or because most of the list appeared at once. */
  startKnown: boolean
  /** When it was last in the list. */
  lastSeenAt: string
  /** False while the world is still there, and when we stopped watching before it went. */
  endKnown: boolean
}

export type Source = {
  /** Whose data this is. Show it with a link when you use the data. */
  name: string
  url: string
  /** The licence under which you get it here. */
  licence: string
  /** Where its text is, at the address of this API. Keep that text with the data. Null when there is none. */
  licenceUrl: string | null
  /** When the source last gave us this. If it is broken or away, we keep serving the last good copy for a while, and this gets old. */
  readAt: string
  /** Since when the data is as it is now, as far as we saw. */
  changedAt: string
}

export type WorldEvent = {
  /** Wynncraft's `internalName`, which is also its ID in our data files. */
  id: string
  name: string
  /** As Wynncraft writes it, such as `EASY`, `MEDIUM` or `HARD`. */
  difficulty: string | null
  /** As Wynncraft writes it, such as `SHORT`, `MEDIUM` or `LONG`. */
  length: string | null
  level: number | null
  /** The middle of each place where it can happen, in block coordinates. */
  places: Array<{
    x: number
    y: number
    z: number
  }>
  /** The next start. Null while Wynncraft has not announced one. */
  startsAt: string | null
}

export type Annihilation = {
  /** It can be up to 6 hours past, when the event is later than the guess. */
  startsAt: string
  /** True for Wynnpool's guess, false for Wynncraft's own time. */
  guess: boolean
  /** When Wynnpool last worked this out. */
  workedOutAt: string
}

export type Weight = {
  /** Wynncraft's `internalName` of the item, which is also its ID in our data files. */
  item: string
  /** What the weight is for. An item can have several. */
  name: string
  /** When someone at Wynnpool last saved it. */
  changedAt: string
  /** How much each bonus counts, by the name that Wynncraft's API and our data files have for it. Without their minus signs, the numbers add up to 1. */
  bonuses: Record<string, number>
}

export type GuildColor = {
  guild: {
    /** Null when we can't be sure which guild is meant: when we don't know the name with this prefix, when the guild has another name now, or when two guilds have had this name. */
    uuid: string | null
    name: string
    prefix: string
  }
  /** As `#rrggbb`. Null when the guild has none. */
  color: string | null
  /** True when somebody chose the colour. False when there is none, or when it is one of the 161 reds that Wynntils' server makes up for a guild without one. */
  setByHand: boolean
}

export type Month = {
  month: string
  /** Goes up when we make the files again to correct something. This list only has the newest. */
  revision: number
  /** What was wrong in the revision before, and is different now. Null for the first. */
  change: string | null
  madeAt: string
  /** When the files start: with the month, or in the first month when we started recording. */
  startedAt: string
  /** When the month ended. */
  endedAt: string
  /** True when nothing of the month is missing. If it is false, `notRecorded` says how much is. */
  whole: boolean
  /** What is missing, counted from the first of the month. */
  notRecorded: {
    /** Minutes in which we may have missed captures. */
    territoryMinutes: number
    /** Days without guild totals. */
    guildDays: number
    /** Rankings of a single raid that we have no numbers of. There are five a day. */
    raidRankings: number
    /** Minutes in which we didn't count the players. */
    worldMinutes: number
  }
  /** Its text is at `/LICENSE.txt`. */
  license: string
  notice: string
  files: Array<{
    /** Where to get it, after our address. */
    path: string
    /** In bytes. */
    size: number
    /** Of the file as you download it, before you unpack it. */
    sha256: string
    /** Without the line that names the columns. */
    rows: number
  }>
}

export type Advert = {
  /** Made up for this advert, and the same until it closes. It says nothing about who posted it, or which other adverts are theirs. */
  id: string
  /** Whether the player wants to sell this item or buy one. */
  type: string
  item: {
    /** Which of game-data's files it is in, such as `gear`. */
    kind: string
    /** Its ID in that file. */
    id: string
    name: string
  }
  /** Whether the item for sale is identified. Null when someone wants to buy, or when the item has gone from the game since. */
  identified: boolean | null
  /** The rolls of the item for sale. A bonus that is the same on every copy isn't in here. Null in the same cases. */
  rolls: Array<{
    /** The bonus, by its ID in game-data's `bonuses.json`. */
    bonus: string
    value: number
    /** How good the roll is, from 0 to 100, with one decimal. */
    percent: number
  }> | null
  /** For one, in emeralds. 64 are an emerald block, and 4096 a liquid emerald. */
  price: number
  /** When it was posted, to the minute. */
  postedAt: string
}

export type AdvertWithPlayer = {
  /** Made up for this advert, and the same until it closes. It says nothing about who posted it, or which other adverts are theirs. */
  id: string
  /** Whether the player wants to sell this item or buy one. */
  type: string
  item: {
    /** Which of game-data's files it is in, such as `gear`. */
    kind: string
    /** Its ID in that file. */
    id: string
    name: string
  }
  /** Whether the item for sale is identified. Null when someone wants to buy, or when the item has gone from the game since. */
  identified: boolean | null
  /** The rolls of the item for sale. A bonus that is the same on every copy isn't in here. Null in the same cases. */
  rolls: Array<{
    /** The bonus, by its ID in game-data's `bonuses.json`. */
    bonus: string
    value: number
    /** How good the roll is, from 0 to 100, with one decimal. */
    percent: number
  }> | null
  /** For one, in emeralds. 64 are an emerald block, and 4096 a liquid emerald. */
  price: number
  /** When it was posted, to the minute. */
  postedAt: string
  /** Who posted it. The name is from when they did. */
  player: {
    uuid: string
    name: string
  }
}

export type TerritoryMap = {
  /** The moment this map shows. For the map now, this is when Wynncraft's list was last read, so it also says how old the answer is. */
  at: string
  /** False when that moment was not recorded, or when we haven't read the list for 10 minutes. The map then shows the last we know, and captures may be missing. The last minute or two always counts as not recorded when you ask for it with `at`. */
  recorded: boolean
  /** When our recording began. A map from before then is empty. Null when nothing has been recorded yet. */
  recordingStartedAt: string | null
  /** Send this as `since` to `/territories/v1/changes` to get everything that came after this map. Null for a past moment. */
  since: string | null
  data: Array<Territory>
}

export type TerritoryChangePage = {
  data: Array<TerritoryChange>
  /** Send this as `after` to get the next page. Null on the last one. If you asked with `since`, send it as `since` next time: it is never null then. */
  next: string | null
  /** The recorded times within the period you asked for. With `since`, they start at the change you sent. The last minute or two is never in them yet. Anything outside these times was not recorded, and changes there may be missing. If you ask for one territory, the times when it wasn't in Wynncraft's list are left out too. */
  recorded: Array<{
    startedAt: string
    endedAt: string
  }>
  /** When our recording began. From before then, we only know the last capture of each territory. Null when nothing has been recorded yet. */
  recordingStartedAt: string | null
}

export type GuildList = {
  data: Array<GuildDetails>
}

export type GuildAnswer = {
  data: GuildWithNames
}

export type GuildDayPage = {
  data: Array<GuildDay>
  /** Send this as `after` to get the next page. Null on the last one. */
  next: string | null
}

export type AllGuildsDay = {
  /** In UTC. A day that is missing was not recorded. */
  day: string
  /** When we read the totals, normally just after midnight. */
  readAt: string
  /** The raids whose ranking we read on this day. Any other was not recorded, and is null in `raidTotals` for every guild. */
  raidsRead: Array<string>
  /** When we read each raid's ranking, normally seconds after `readAt`. Null when we didn't read it, or didn't note when, as in the first days. `raidsRead` says which. */
  raidsReadAt: {
    grootslang: string | null
    orphion: string | null
    colossus: string | null
    nameless: string | null
    fruma: string | null
  }
  /** The season that was running. Null between seasons. */
  season: number | null
  data: Array<GuildTotals>
}

export type WorldList = {
  /** When Wynncraft made the list that this comes from. */
  at: string
  /** False when we haven't had a new list for two and a half minutes. The answer is then the last we know. */
  recorded: boolean
  /** All players, as Wynncraft counts them, hidden ones included. */
  total: number
  data: Array<World>
}

export type WorldHourPage = {
  data: Array<WorldHour>
  /** Send this as `after` to get the next page. Null on the last one. */
  next: string | null
  /** The recorded times within the period you asked for. Anything outside these times was not recorded. */
  recorded: Array<{
    startedAt: string
    endedAt: string
  }>
}

export type WorldRunPage = {
  data: Array<WorldRun>
  /** Send this as `after` to get the next page. Null on the last one. */
  next: string | null
}

export type WorldEventList = {
  source: Source
  data: Array<WorldEvent>
}

export type AnnihilationAnswer = {
  source: Source
  data: Annihilation
}

export type WeightList = {
  source: Source
  data: Array<Weight>
}

export type GuildColorList = {
  source: Source
  data: Array<GuildColor>
}

export type MonthList = {
  data: Array<Month>
}

export type AdvertPage = {
  data: Array<Advert>
  /** Send this as `after` to get the next page. Null on the last one. */
  next: string | null
}

export type AdvertWithPlayerPage = {
  data: Array<AdvertWithPlayer>
  /** Send this as `after` to get the next page. Null on the last one. */
  next: string | null
}
