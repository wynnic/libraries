// Written by "npm run types" from descriptions/api.json. Don't change it by hand.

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

export type Territory = {
  name: string
  /** Who holds it, by the name the guild had then. Null when nobody does, or when we don't know: see `guildKnown`. */
  guild: GuildOnMap | null
  /** False when we have no record of who held it at that moment. */
  guildKnown: boolean
  /** When this guild took it. Null when we don't know. */
  acquiredAt: string | null
  /** False when the time is the one at which we noticed, because Wynncraft gave none we could use. */
  exact: boolean | null
  /** Whether it is the headquarters of `guild`. Null when we don't know. */
  headquarters: boolean | null
  /** Wynncraft's own rating of its treasury. It is `VERY_LOW`, `LOW`, `MEDIUM`, `HIGH` or `VERY_HIGH`, and new ones can appear. Null when we don't know. */
  treasury: string | null
  /** Wynncraft's own rating of its defences. It is `VERY_LOW`, `LOW`, `MEDIUM`, `HIGH` or `VERY_HIGH`, and new ones can appear. Null when we don't know. */
  defences: string | null
  /** What it makes and has in store. Wynncraft shows this with a delay, so that nobody has an unfair advantage. Null when we don't know. */
  resources: Array<TerritoryResource> | null
  location: TerritoryLocation
  /** The territories it is connected to. */
  links: Array<string>
}

export type GuildOnMap = {
  /** Stays the same when the guild is renamed. */
  uuid: string
  name: string
  /** Not unique: two guilds can have the same one. */
  prefix: string
  /** The guild's colour on the map of Wynntils as it is now, also when you ask for a past moment. Null when nobody chose one, when we can't tell whether somebody did or which guild is meant, and when our copy of the list is too old. Credit Wynntils if you use it. `/guild-colors/v1` says more. */
  color: string | null
}

export type TerritoryResource = {
  /** `EMERALD`, `ORE`, `WOOD`, `FISH` or `CROP`, and new ones can appear. */
  type: string
  /** How much it makes in an hour, with the upgrades of its guild. 0 for what it does not make. What it makes without upgrades is in `territories.json` of our data files. */
  perHour: number
  /** How much is in store. Null when we don't know. */
  stored: number | null
  /** The most that fits in. */
  limit: number
}

/** Two opposite corners, in block coordinates. Either one can be the larger. */
export type TerritoryLocation = {
  start: Corner
  end: Corner
}

export type Corner = {
  x: number
  z: number
}

export type Problem = {
  /** What kind of problem it is, for a program to compare. It leads to an explanation. New ones can appear. Now there are `/errors#invalid-request`, `/errors#unknown-number`, `/errors#broken-item`, `/errors#newer-format`, `/errors#unsupported-item`, `/errors#key-needed`, `/errors#key-refused`, `/errors#no-access`, `/errors#secret-key-needed`, `/errors#rules-not-accepted`, `/errors#unknown-territory`, `/errors#unknown-guild`, `/errors#unknown-player`, `/errors#unknown-item`, `/errors#unknown-world`, `/errors#day-not-recorded`, `/errors#unknown-file`, `/errors#unknown-address`, `/errors#read-only`, `/errors#request-unfinished`, `/errors#too-many-requests`, `/errors#request-too-long`, `/errors#server-error`, `/errors#keys-not-checked`, `/errors#adverts-not-known`, `/errors#source-silent`, `/errors#wynncraft-silent`, `/errors#lookups-used-up`, `/errors#players-not-ready`, `/errors#items-not-ready`, `/errors#pictures-busy`, `/errors#nothing-recorded`. */
  type: string
  /** The same for every problem of this type. */
  title: string
  status: number
  /** What went wrong this time, for a person to read. */
  detail: string
  /** The same as in `X-Request-Id`. */
  requestId: string
}

export type TerritoryChangePage = {
  data: Array<TerritoryChange>
  /** Send this as `after` to get the next page. Null on the last one. If you asked with `since`, send it as `since` next time: it is never null then. */
  next: string | null
  /** The recorded times within the period you asked for. With `since`, they start at the change you sent. The last minute or two is never in them yet. Anything outside these times was not recorded, and changes there may be missing. If you ask for one territory, the times when it wasn't in Wynncraft's list are left out too. */
  recorded: Array<Period>
  /** When our recording began. From before then, we only know the last capture of each territory. Null when nothing has been recorded yet. */
  recordingStartedAt: string | null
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
  /** Whether it was the headquarters of `previousGuild`, by the last list that still gave it to them. Null when we don't know: we had no list in the minute before, or weren't recording headquarters yet. */
  wasHeadquarters: boolean | null
  /** How strong its defences were while `previousGuild` held it: Wynncraft's own rating, by the last list that still gave it to them. It is `VERY_LOW`, `LOW`, `MEDIUM`, `HIGH` or `VERY_HIGH`, and new ones can appear. Null when we don't know: we had no list in the minute before, or weren't recording defences yet. */
  previousDefences: string | null
}

export type Guild = {
  /** Stays the same when the guild is renamed. */
  uuid: string
  name: string
  /** Not unique: two guilds can have the same one. */
  prefix: string
}

export type Period = {
  startedAt: string
  endedAt: string
}

export type TerritoryStatePage = {
  data: Array<TerritoryState>
  /** Send this as `after` to get the next page. Null on the last one. */
  next: string | null
  /** The times within the period you asked for in which we read the list at least once a minute. Anything outside these times was not recorded. This can have more gaps than `recorded` in `/territories/v1/changes`, because these values change much faster. */
  recorded: Array<Period>
  /** When our recording began. There is nothing from before then. Null when nothing has been recorded yet. */
  recordingStartedAt: string | null
}

export type TerritoryState = {
  /** The time of Wynncraft's list that said this. It goes for the time until the next entry, or until the end of the period in `recorded`. */
  at: string
  /** Whether it was the headquarters of the guild that held it. Null when we don't know. */
  headquarters: boolean | null
  /** Wynncraft's own rating of its treasury. It is `VERY_LOW`, `LOW`, `MEDIUM`, `HIGH` or `VERY_HIGH`, and new ones can appear. Null when we don't know. */
  treasury: string | null
  /** Wynncraft's own rating of its defences. It is `VERY_LOW`, `LOW`, `MEDIUM`, `HIGH` or `VERY_HIGH`, and new ones can appear. Null when we don't know. */
  defences: string | null
  /** What it makes and has in store. Wynncraft shows this with a delay, so that nobody has an unfair advantage. Null when we don't know. */
  resources: Array<TerritoryResource> | null
}

export type GuildList = {
  data: Array<GuildDetails>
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

export type GuildAnswer = {
  data: GuildWithNames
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
  names: Array<GuildName>
}

export type GuildName = {
  name: string
  prefix: string
  firstSeenAt: string
}

export type GuildDayPage = {
  data: Array<GuildDay>
  /** Send this as `after` to get the next page. Null on the last one. */
  next: string | null
}

export type GuildDay = {
  /** In UTC. A day that is missing was not recorded. */
  day: string
  /** When we read the totals, normally just after midnight. */
  readAt: string
  /** Null when the guild was on neither the level nor the war leaderboard. */
  level: number | null
  /** The progress within the current level, as Wynncraft gives it. It starts again with each level, so it isn't a total. */
  xp: number | null
  /** All the XP that this level needs, from its start to the next level. It isn't what is still missing. We calculate it, because Wynncraft doesn't give it: `20000 / 0.15 × (1.15^min(level, 130) − 1)`, rounded to a whole number. Every day, we compare it with the percentage that Wynncraft shows for a few guilds. Null when `level` is null. */
  xpNeeded: number | null
  /** Null when the guild was on neither the level nor the war leaderboard. */
  wars: number | null
  /** Guild raids completed. Null when the guild wasn't on the raid leaderboard. */
  raids: number | null
  raidTotals: TotalsByRaid
  /** The raids whose ranking we read on this day. Any other was not recorded, and is null in `raidTotals` for every guild. New raids can appear. */
  raidsRead: Array<string>
  raidsReadAt: TimesByRaid
  /** The season that was running. Null between seasons. */
  season: number | null
  /** In that season. Null when the guild wasn't on its leaderboard. */
  seasonRating: number | null
}

/** Each guild raid on its own. */
export type TotalsByRaid = {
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

export type RaidTotals = {
  /** How often it was completed. */
  completions: number
  /** How many gambits were used. */
  gambits: number
  /** What Wynncraft ranks by: 200 for a completion, and 10, 20 or 30 more for each gambit. */
  score: number
}

/** When we read each raid's ranking, normally seconds after `readAt`. Null when we didn't read it, or didn't note when, as in the first days. `raidsRead` says which. */
export type TimesByRaid = {
  grootslang: string | null
  orphion: string | null
  colossus: string | null
  nameless: string | null
  fruma: string | null
}

export type AllGuildsDay = {
  /** In UTC. A day that is missing was not recorded. */
  day: string
  /** When we read the totals, normally just after midnight. */
  readAt: string
  /** The raids whose ranking we read on this day. Any other was not recorded, and is null in `raidTotals` for every guild. New raids can appear. */
  raidsRead: Array<string>
  raidsReadAt: TimesByRaid
  /** The season that was running. Null between seasons. */
  season: number | null
  data: Array<GuildTotals>
}

export type GuildTotals = {
  guild: Guild
  /** Null when the guild was on neither the level nor the war leaderboard. */
  level: number | null
  /** The progress within the current level, as Wynncraft gives it. It starts again with each level, so it isn't a total. */
  xp: number | null
  /** All the XP that this level needs, from its start to the next level. It isn't what is still missing. We calculate it, because Wynncraft doesn't give it: `20000 / 0.15 × (1.15^min(level, 130) − 1)`, rounded to a whole number. Every day, we compare it with the percentage that Wynncraft shows for a few guilds. Null when `level` is null. */
  xpNeeded: number | null
  /** Null when the guild was on neither the level nor the war leaderboard. */
  wars: number | null
  /** Guild raids completed. Null when the guild wasn't on the raid leaderboard. */
  raids: number | null
  raidTotals: TotalsByRaid
  /** In that season. Null when the guild wasn't on its leaderboard. */
  seasonRating: number | null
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

export type World = {
  name: string
  /** Players on it. Players can hide from the list, so this is lower than the real number. */
  visible: number
  /** When it appeared in the list. Its age is the time since then. */
  firstSeenAt: string
  /** False when the world may be older, because we weren't watching just before, or because most of the list appeared at once. */
  startKnown: boolean
}

export type WorldHourPage = {
  data: Array<WorldHour>
  /** Send this as `after` to get the next page. Null on the last one. */
  next: string | null
  /** The recorded times within the period you asked for. Anything outside these times was not recorded. */
  recorded: Array<Period>
}

export type WorldHour = {
  /** When the hour starts. An hour that is missing was not recorded. */
  hour: string
  /** How often we looked, which is about 60 times in a full hour. With fewer, a part of the hour was not recorded, or it is still going on. */
  looks: number
  total: WorldHourTotal
  /** Players on each world. Players can hide from the list, so this is lower than the real number. */
  worlds: Array<WorldHourWorld>
}

/** All players, as Wynncraft counts them. This is complete, because hidden players are in it too. */
export type WorldHourTotal = {
  least: number
  most: number
  /** Of all looks that count, with one decimal. */
  average: number
}

export type WorldHourWorld = {
  name: string
  /** In how many of the looks the world was in the list. Only these count here. */
  looks: number
  least: number
  most: number
  /** Of all looks that count, with one decimal. */
  average: number
}

export type WorldRunPage = {
  data: Array<WorldRun>
  /** Send this as `after` to get the next page. Null on the last one. */
  next: string | null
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

export type WorldEventList = {
  source: Source
  data: Array<WorldEvent>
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
  places: Array<WorldEventPlace>
  /** The next start. Null while Wynncraft has not announced one. */
  startsAt: string | null
}

export type WorldEventPlace = {
  x: number
  y: number
  z: number
}

export type AnnihilationAnswer = {
  source: Source
  data: Annihilation
}

export type Annihilation = {
  /** It can be up to 6 hours past, when the event is later than the guess. */
  startsAt: string
  /** True for Wynnpool's guess, false for Wynncraft's own time. */
  guess: boolean
  /** When Wynnpool last worked this out. */
  workedOutAt: string
}

export type WeightList = {
  source: Source
  data: Array<Weight>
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

export type GuildColorList = {
  source: Source
  data: Array<GuildColor>
}

export type GuildColor = {
  guild: NamedGuild
  /** As `#rrggbb`. Null when the guild has none. */
  color: string | null
  /** True when somebody chose the colour. False when there is none, or when it is one of the 161 reds that Wynntils' server makes up for a guild without one. */
  setByHand: boolean
}

export type NamedGuild = {
  /** Null when we can't be sure which guild is meant: when we don't know the name with this prefix, when the guild has another name now, or when two guilds have had this name. */
  uuid: string | null
  name: string
  prefix: string
}

export type SharedItem = {
  item: GameItem
  /** Whether the item is identified. An item whose bonuses never vary always is. */
  identified: boolean
  /** Its rolls, in the order of our item files. A bonus that is the same on every copy isn't in here. Empty when the item isn't identified. */
  rolls: Array<ItemRoll>
  /** The average of all `percent`, with one decimal. Null when there are no rolls. */
  overall: number | null
  powders: Array<SharedPowder>
  /** What its powders do together. Null when they do nothing special, or when the item was shared in version 1, 2 or 3 of the format, which don't say. */
  powderSpecial: PowderSpecial | null
  /** How often it was rerolled. */
  rerolls: number
  /** The counter of a shiny item. Null for any other. */
  shiny: ShinyCounter | null
  /** True when what was shared no longer fits the item in our files, such as after a game update. `rolls` still has the numbers that were shared. A roll is only left out when the item no longer has that bonus, or when we can't tell how good the roll was. `powders` only has what still fits. */
  changed: boolean
  /** The version of Wynntils' format that it was shared in, from 1 to 4 today. */
  format: number
  /** The version of our item files that we read it with. */
  itemFiles: string
}

export type GameItem = {
  /** Which of game-data's files it is in, such as `gear`. New ones can appear. */
  kind: string
  /** Its ID in that file. */
  id: string
  /** As the game shows it. Several items can have the same one. */
  name: string
}

export type ItemRoll = {
  /** The bonus, by its ID in game-data's `bonuses.json`. */
  bonus: string
  /** As the player shared it. */
  value: number
  /** How good the roll is, from 0 to 100, with one decimal. */
  percent: number
}

export type SharedPowder = {
  /** `earth`, `thunder`, `water`, `fire` or `air`. New ones can appear. */
  element: string
  tier: number
}

export type PowderSpecial = {
  /** `quake`, `chainLightning`, `curse`, `courage` or `windPrison` on a weapon, and `rage`, `killStreak`, `concentration`, `endurance` or `dodge` on armour. New ones can appear, and until we know one, this is null. */
  id: string | null
  tier: number
}

export type ShinyCounter = {
  /** What it counts, by its ID in game-data's `shiny-stats.json`. Null when that file doesn't have it yet. */
  stat: string | null
  amount: number
  /** How often what it counts was rerolled. Null for version 1 of the format, which doesn't say. */
  rerolls: number | null
}

export type MonthList = {
  data: Array<Month>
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
  notRecorded: MonthNotRecorded
  /** Its text is at `/LICENSE.txt`. */
  license: string
  notice: string
  files: Array<MonthFile>
}

/** What is missing, counted from the first of the month. */
export type MonthNotRecorded = {
  /** Minutes in which we may have missed captures. */
  territoryMinutes: number
  /** Days without guild totals. */
  guildDays: number
  /** Rankings of a single raid that we have no numbers of. There are five a day. */
  raidRankings: number
  /** Minutes in which we didn't count the players. */
  worldMinutes: number
}

export type MonthFile = {
  /** Where to get it, after our address. */
  path: string
  /** In bytes. */
  size: number
  /** Of the file as you download it, before you unpack it. */
  sha256: string
  /** Without the line that names the columns. */
  rows: number
}

export type GuildMemberList = {
  /** When Wynncraft made this answer. Normally that is 2 minutes ago at most, and up to 10 when Wynncraft doesn't answer us or we have used up our requests to it. */
  readAt: string
  guild: GuildNow
  /** How many members aren't in `data`, because they asked us to leave them out. */
  leftOut: number
  data: Array<GuildMember>
}

export type GuildNow = {
  uuid: string
  name: string
  prefix: string
  level: number
  /** How much of the next level it has, from 0 to 100. */
  xpPercent: number
  territories: number
  wars: number
  /** Guild raids completed. */
  raids: number
  createdAt: string
}

export type GuildMember = {
  player: Player
  /** Their rank in the guild. New ones can appear. */
  rank: string
  /** Their rank on the server, such as `Player` or a rank of the staff. It has nothing to do with the guild. */
  serverRank: string | null
  /** The rank that they bought: `vip`, `vipplus`, `hero`, `heroplus` or `champion`. New ones can appear. Null when there is none. */
  supportRank: string | null
  /** When they joined the guild. */
  joinedAt: string | null
  /** XP that they gave to the guild. Null when they hide their totals. */
  xpGiven: number | null
  /** Null when the player hides it. */
  online: boolean | null
  /** The world that they are on, such as `EU3`. Null when they are offline, and when they hide it: `online` says which. */
  world: string | null
  /** When they last joined. Null when they hide it, and when Wynncraft doesn't say. */
  lastSeenAt: string | null
  /** What they have done in the game. All of it is null when they hide it. A single null means that Wynncraft doesn't say, and never 0. */
  totals: MemberTotals | null
  /** What the player hides at Wynncraft. If Wynncraft doesn't say that something is shown, it counts as hidden. `totals`: everything in `totals`. `lastSeen`: whether they are online, where, and when they last were. New values can appear. */
  hides: Array<string>
}

export type Player = {
  /** Stays the same when the player changes their name. Store this one. */
  uuid: string
  /** The name that Wynncraft knows. After a change it can be the old one until the player joins again. */
  name: string
}

export type MemberTotals = {
  hoursPlayed: number | null
  /** The levels of all their characters and professions together. */
  totalLevel: number | null
  /** Wars that they fought in, with every guild that they were ever in. The newest ones can be missing until they leave the server. */
  wars: number | null
  /** Quests completed. */
  quests: number | null
  /** Dungeons completed. */
  dungeons: number | null
  /** Raids completed, alone or in any group. Guild raids are in here too, so take away `raidsWithAnyGuild` for those without. `total` can be higher than the sum when the game has a new raid. A single raid is null when Wynncraft's own total is higher than what it lists. */
  raids: RaidCounts | null
  /** Guild raids completed, with every guild that they were ever in. `total` can be higher than the sum when the game has a new raid. A single raid is null when Wynncraft's own total is higher than what it lists. */
  raidsWithAnyGuild: RaidCounts | null
  /** Different world events completed, added up over all characters. Doing the same one again with a character doesn't count. */
  worldEvents: number | null
  /** Lootrun camps finished at least once, added up over all characters. It isn't how many lootruns they did: doing the same camp again with a character doesn't count. */
  lootruns: number | null
  /** Different caves completed, added up over all characters. Doing the same one again with a character doesn't count. */
  caves: number | null
  /** Wynncraft's own count of the content that they completed. */
  contentCompletion: number | null
  /** Mobs killed. */
  mobsKilled: number | null
  /** Chests found. */
  chestsFound: number | null
  /** Guild raids completed with this guild. `total` can be higher than the sum when the game has a new raid. A single raid is null when Wynncraft's own total is higher than what it lists. */
  raidsWithThisGuild: RaidCounts | null
}

export type RaidCounts = {
  total: number
  /** Nest of the Grootslangs */
  grootslang: number | null
  /** Orphion's Nexus of Light */
  orphion: number | null
  /** The Canyon Colossus */
  colossus: number | null
  /** The Nameless Anomaly */
  nameless: number | null
  /** The Wartorn Palace */
  fruma: number | null
}

export type PlayerList = {
  /** When Wynncraft made this answer. Normally that is 2 minutes ago at most, and up to 10 when Wynncraft doesn't answer us or we have used up our requests to it. */
  readAt: string
  data: Array<Player>
}

export type PlayerAnswer = {
  /** When Wynncraft made this answer. Normally that is 2 minutes ago at most, and up to 10 when Wynncraft doesn't answer us or we have used up our requests to it. */
  readAt: string
  data: PlayerDetails
}

export type PlayerDetails = {
  /** Stays the same when the player changes their name. Store this one. */
  uuid: string
  /** The name that Wynncraft knows. After a change it can be the old one until the player joins again. */
  name: string
  /** Their rank on the server, such as `Player` or a rank of the staff. It has nothing to do with the guild. */
  serverRank: string | null
  /** The rank that they bought: `vip`, `vipplus`, `hero`, `heroplus` or `champion`. New ones can appear. Null when there is none. */
  supportRank: string | null
  /** Null when they are in none. Wynncraft can be about 12 hours behind here when the player is offline. */
  guild: PlayerGuild | null
  /** Null when the player hides it. */
  online: boolean | null
  /** The world that they are on, such as `EU3`. Null when they are offline, and when they hide it: `online` says which. */
  world: string | null
  /** When they last joined. Null when they hide it, and when Wynncraft doesn't say. */
  lastSeenAt: string | null
  /** When they first joined Wynncraft. Null when they hide their totals. */
  firstSeenAt: string | null
  /** What they have done in the game, with all their characters. All of it is null when they hide it. A single null means that Wynncraft doesn't say, and never 0. */
  totals: PlayerTotals | null
  /** What the player hides at Wynncraft. If Wynncraft doesn't say that something is shown, it counts as hidden. `totals`: everything in `totals`. `lastSeen`: whether they are online, where, and when they last were. New values can appear. `characters`: which characters they have. `characterDetails`: what the characters have done. `huntedCharacters`: those in the game mode Hunted, which is what Wynncraft does unless the player changes it. */
  hides: Array<string>
}

export type PlayerGuild = {
  uuid: string
  name: string
  prefix: string
  /** Their rank in the guild. New ones can appear. */
  rank: string | null
}

export type PlayerTotals = {
  hoursPlayed: number | null
  /** The levels of all their characters and professions together. */
  totalLevel: number | null
  /** Wars that they fought in, with every guild that they were ever in. The newest ones can be missing until they leave the server. */
  wars: number | null
  /** Quests completed. */
  quests: number | null
  /** Dungeons completed. */
  dungeons: number | null
  /** Raids completed, alone or in any group. Guild raids are in here too, so take away `raidsWithAnyGuild` for those without. `total` can be higher than the sum when the game has a new raid. A single raid is null when Wynncraft's own total is higher than what it lists. */
  raids: RaidCounts | null
  /** Guild raids completed, with every guild that they were ever in. `total` can be higher than the sum when the game has a new raid. A single raid is null when Wynncraft's own total is higher than what it lists. */
  raidsWithAnyGuild: RaidCounts | null
  /** Different world events completed, added up over all characters. Doing the same one again with a character doesn't count. */
  worldEvents: number | null
  /** Lootrun camps finished at least once, added up over all characters. It isn't how many lootruns they did: doing the same camp again with a character doesn't count. */
  lootruns: number | null
  /** Different caves completed, added up over all characters. Doing the same one again with a character doesn't count. */
  caves: number | null
  /** Wynncraft's own count of the content that they completed. */
  contentCompletion: number | null
  /** Mobs killed. */
  mobsKilled: number | null
  /** Chests found. */
  chestsFound: number | null
}

export type CharacterList = {
  /** When Wynncraft made this answer. Normally that is 2 minutes ago at most, and up to 10 when Wynncraft doesn't answer us or we have used up our requests to it. */
  readAt: string
  player: Player
  /** What the player hides at Wynncraft. If Wynncraft doesn't say that something is shown, it counts as hidden. `totals`: everything in `totals`. `lastSeen`: whether they are online, where, and when they last were. New values can appear. `characters`: which characters they have. `characterDetails`: what the characters have done. `huntedCharacters`: those in the game mode Hunted, which is what Wynncraft does unless the player changes it. */
  hides: Array<string>
  /** Null when the player hides their characters, or Wynncraft doesn't say. */
  data: Array<Character> | null
}

export type Character = {
  uuid: string
  /** `archer`, `assassin`, `mage`, `shaman` or `warrior`. New ones can appear. */
  class: string | null
  /** Their combat level. */
  level: number | null
  /** Such as `ironman`, `hardcore` or `hunted`. Empty for a normal character. */
  gameModes: Array<string> | null
  /** By Wynncraft's name for them, such as `fishing`. */
  professions: Record<string, Profession> | null
  /** Dungeons completed, by the name in the game. */
  dungeons: DungeonCounts | null
  /** Raids completed. `total` can be higher than the sum when the game has a new raid. A single raid is null when Wynncraft's own total is higher than what it lists. */
  raids: RaidCounts | null
  /** The quests that they have completed, by the name in the game. */
  quests: Array<string> | null
  /** Which of the fields here are null because the player hides them. Any other null means that Wynncraft doesn't say. New values can appear. */
  hides: Array<string>
}

export type Profession = {
  level: number
  xpPercent: number
}

export type DungeonCounts = {
  total: number
  byName: Record<string, number>
}

export type AdvertV2Page = {
  data: Array<AdvertV2>
  /** Send this as `after` to get the next page. Null on the last one. */
  next: string | null
}

export type AdvertV2 = {
  /** Made up for this advert, and the same until it closes. It says nothing about who posted it, or which other adverts are theirs. */
  id: string
  /** Whether the player wants to sell this item or buy one. New values can appear. */
  type: string
  item: AdvertItem
  /** Whether the item for sale is identified. Null when someone wants to buy, for an ingredient, and when the item has gone from the game since. */
  identified: boolean | null
  /** The rolls of the item for sale. A bonus that is the same on every copy isn't in here. Null in the same cases. */
  rolls: Array<ItemRoll> | null
  /** True when the item for sale no longer fits the one in our files, such as after a game update. A roll can then be missing, or be one that the item no longer has. Null in the same cases. */
  changed: boolean | null
  /** The item for sale as Wynntils wrote it, in characters that look like empty boxes. [Shared items](/docs#tag/shared-items) reads its powders, rerolls and shiny counter from them. Null when the player picked the item by its name, and when someone wants to buy. */
  sharedItem: string | null
  /** Whether the price is `fixed`, `negotiable`, or `open` to offers. New values can appear. */
  priceKind: string
  /** In emeralds. 64 are an emerald block, and 4096 a liquid emerald. `priceFor` says how many it is for. Null when `priceKind` is `open`. */
  price: number | null
  /** `one` when the price is for one of them, and `all` when it is for all of `amount` together. Null without a price. New values can appear. */
  priceFor: string | null
  /** How many there are now, with the reserved ones. What is sold already isn't in it. */
  amount: number
  /** Whether somebody can take a part of them. Only what is for sale can be split. */
  split: boolean
  /** How many of them are promised to somebody. That lasts for 24 hours at most. */
  reserved: number
  /** When it was posted, to the minute. */
  postedAt: string
}

export type AdvertItem = {
  /** Which of game-data's files it is in, such as `gear`. New ones can appear. */
  kind: string
  /** Its ID in that file. */
  id: string
  name: string
}

export type AdvertV2WithPlayerPage = {
  data: Array<AdvertV2WithPlayer>
  /** Send this as `after` to get the next page. Null on the last one. */
  next: string | null
}

export type AdvertV2WithPlayer = {
  /** Made up for this advert, and the same until it closes. It says nothing about who posted it, or which other adverts are theirs. */
  id: string
  /** Whether the player wants to sell this item or buy one. New values can appear. */
  type: string
  item: AdvertItem
  /** Whether the item for sale is identified. Null when someone wants to buy, for an ingredient, and when the item has gone from the game since. */
  identified: boolean | null
  /** The rolls of the item for sale. A bonus that is the same on every copy isn't in here. Null in the same cases. */
  rolls: Array<ItemRoll> | null
  /** True when the item for sale no longer fits the one in our files, such as after a game update. A roll can then be missing, or be one that the item no longer has. Null in the same cases. */
  changed: boolean | null
  /** The item for sale as Wynntils wrote it, in characters that look like empty boxes. [Shared items](/docs#tag/shared-items) reads its powders, rerolls and shiny counter from them. Null when the player picked the item by its name, and when someone wants to buy. */
  sharedItem: string | null
  /** Whether the price is `fixed`, `negotiable`, or `open` to offers. New values can appear. */
  priceKind: string
  /** In emeralds. 64 are an emerald block, and 4096 a liquid emerald. `priceFor` says how many it is for. Null when `priceKind` is `open`. */
  price: number | null
  /** `one` when the price is for one of them, and `all` when it is for all of `amount` together. Null without a price. New values can appear. */
  priceFor: string | null
  /** How many there are now, with the reserved ones. What is sold already isn't in it. */
  amount: number
  /** Whether somebody can take a part of them. Only what is for sale can be split. */
  split: boolean
  /** How many of them are promised to somebody. That lasts for 24 hours at most. */
  reserved: number
  /** When it was posted, to the minute. */
  postedAt: string
  player: AdvertPlayer
}

/** Who posted it. The name is from when they did. */
export type AdvertPlayer = {
  uuid: string
  name: string
}

export type AdvertPage = {
  data: Array<Advert>
  /** Send this as `after` to get the next page. Null on the last one. */
  next: string | null
}

export type Advert = {
  /** Made up for this advert, and the same until it closes. It says nothing about who posted it, or which other adverts are theirs. */
  id: string
  /** Whether the player wants to sell this item or buy one. New values can appear. */
  type: string
  item: AdvertItem
  /** Whether the item for sale is identified. Null when someone wants to buy, or when the item has gone from the game since. */
  identified: boolean | null
  /** The rolls of the item for sale. A bonus that is the same on every copy isn't in here. Null in the same cases. */
  rolls: Array<ItemRoll> | null
  /** True when the item for sale no longer fits the one in our files, such as after a game update. A roll can then be missing, or be one that the item no longer has. Null in the same cases. */
  changed: boolean | null
  /** For one, in emeralds. 64 are an emerald block, and 4096 a liquid emerald. */
  price: number
  /** When it was posted, to the minute. */
  postedAt: string
}

export type AdvertWithPlayerPage = {
  data: Array<AdvertWithPlayer>
  /** Send this as `after` to get the next page. Null on the last one. */
  next: string | null
}

export type AdvertWithPlayer = {
  /** Made up for this advert, and the same until it closes. It says nothing about who posted it, or which other adverts are theirs. */
  id: string
  /** Whether the player wants to sell this item or buy one. New values can appear. */
  type: string
  item: AdvertItem
  /** Whether the item for sale is identified. Null when someone wants to buy, or when the item has gone from the game since. */
  identified: boolean | null
  /** The rolls of the item for sale. A bonus that is the same on every copy isn't in here. Null in the same cases. */
  rolls: Array<ItemRoll> | null
  /** True when the item for sale no longer fits the one in our files, such as after a game update. A roll can then be missing, or be one that the item no longer has. Null in the same cases. */
  changed: boolean | null
  /** For one, in emeralds. 64 are an emerald block, and 4096 a liquid emerald. */
  price: number
  /** When it was posted, to the minute. */
  postedAt: string
  player: AdvertPlayer
}
