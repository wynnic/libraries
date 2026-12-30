import { DATA_ADDRESS } from './about.ts'
import { pngOf, sha256, textOf } from './bytes.ts'
import { Files } from './files.ts'
import type {
  Advert, AdvertPage, AdvertWithPlayer, AdvertWithPlayerPage, AllGuildsDay, AnnihilationAnswer, CharacterList, GuildAnswer, GuildColorList, GuildDay,
  GuildDayPage, GuildDetails, GuildList, GuildMemberList, GuildWithNames, Month, MonthList, Player, PlayerAnswer, PlayerList, SharedItem,
  TerritoryChange, TerritoryChangePage, TerritoryMap, WeightList, WorldEventList, WorldHour, WorldHourPage, WorldList, WorldRun, WorldRunPage,
} from './live-types.ts'
import { Pages, type Some } from './pages.ts'
import { requests, type Get, type Query, type Settings } from './request.ts'

const NO_KEY = "This needs a key of your project: new Client({ key }). Create one in the developer panel, in your project's Data tab."

type Period = {
  /** From this time on, such as `2026-12-25T00:00:00Z`. */
  from?: Date | string
  /** Before this time. */
  to?: Date | string
}

type Captures = {
  /** Only this territory, by its exact name. */
  territory?: string
  /** Only what this guild took or lost, by its UUID. */
  guild?: string
}

type OneWorld = {
  /** Only this world, by its exact name, such as `EU3`. */
  world?: string
}

/** Everything the library can ask, grouped by subject. Make one and use it everywhere. */
export class Client {
  readonly territories: Territories
  readonly guilds: Guilds
  readonly players: Players
  readonly worlds: Worlds
  readonly worldEvents: WorldEvents
  readonly annihilation: Annihilations
  readonly weights: Weights
  readonly guildColors: GuildColors
  readonly sharedItems: SharedItems
  readonly itemPictures: ItemPictures
  readonly adverts: Adverts
  readonly months: Months
  readonly files: Files

  constructor(settings: Settings = {}) {
    const get = requests(settings)
    // A lookup without a key fails here, so that nothing is sent.
    const withKey: Get = settings.key ? get : () => Promise.reject(new TypeError(NO_KEY))
    this.territories = new Territories(get)
    this.guilds = new Guilds(get, withKey)
    this.players = new Players(withKey)
    this.worlds = new Worlds(get)
    this.worldEvents = new WorldEvents(get)
    this.annihilation = new Annihilations(get)
    this.weights = new Weights(get)
    this.guildColors = new GuildColors(get)
    this.sharedItems = new SharedItems(get)
    this.itemPictures = new ItemPictures(get)
    this.adverts = new Adverts(get, withKey)
    // The files of a month never change, and their address has no limit. The key is only for the API.
    this.months = new Months(get, requests({ ...settings, key: undefined, apiAddress: settings.dataAddress ?? DATA_ADDRESS }))
    this.files = new Files(settings)
  }
}

class Territories {
  readonly #get: Get
  constructor(get: Get) { this.#get = get }

  /** Every territory with the guild that holds it now. Its `since` is a place for `changesSince`. */
  now(): Promise<TerritoryMap & { since: string }> {
    return this.#get('/territories/v1')
  }

  /** Every territory with the guild that held it at that moment, such as `2026-12-25T18:00:00Z`. */
  at(time: Date | string): Promise<TerritoryMap> {
    return this.#get('/territories/v1', { at: time })
  }

  /** Captures and losses, newest first. Each page also says which times were `recorded`. */
  changes(only: Period & Captures & Some = {}): Pages<TerritoryChange, TerritoryChangePage> {
    return new Pages(this.#get, '/territories/v1/changes', only)
  }

  /**
   * One page of what came after a place, oldest first. Its `next` is your new place: save it, and go on from there whenever you like.
   * Begin with `latest`, or with the `since` of the map now. After a page with changes, ask again at once. After an empty one, wait 10 seconds.
   * If we don't know the place any more, you get an `ApiError` with the type `/errors#unknown-number`. Begin again then. Captures may be missing in between.
   */
  changesSince(place: string, only: Captures & Pick<Some, 'limit'> = {}): Promise<TerritoryChangePage & { next: string }> {
    return this.#get('/territories/v1/changes', { ...only, since: place })
  }
}

class Guilds {
  readonly #get: Get
  readonly #withKey: Get
  constructor(get: Get, withKey: Get) {
    this.#get = get
    this.#withKey = withKey
  }

  /** Every guild with this prefix or this whole name. Always a list, because prefixes aren't unique and names get used again. Capitals don't matter. */
  async find(by: { prefix: string; name?: string } | { prefix?: string; name: string }): Promise<GuildDetails[]> {
    return (await this.#get<GuildList>('/guilds/v1', { prefix: by.prefix, name: by.name })).data
  }

  /** One guild, with the names it had before. */
  async get(uuid: string): Promise<GuildWithNames> {
    return (await this.#get<GuildAnswer>(`/guilds/v1/${encodeURIComponent(uuid)}`)).data
  }

  /** A guild's totals for each day, newest first. Subtract two days to know what it gained. The wars of a single day are only a rough number, because Wynncraft updates its ranking late. */
  days(uuid: string, only: Some = {}): Pages<GuildDay, GuildDayPage> {
    return new Pages(this.#get, `/guilds/v1/${encodeURIComponent(uuid)}/days`, only)
  }

  /** The totals of all guilds on one day in UTC, such as `2026-12-26`. A day that we didn't record is an `ApiError` with the type `/errors#day-not-recorded`. */
  onDay(day: string): Promise<AllGuildsDay> {
    return this.#get(`/guilds/v1/days/${encodeURIComponent(day)}`)
  }

  /**
   * The guild's totals and its members now. `leftOut` is how many asked us to leave them out. Needs a key.
   * This is data about players: see the API's `/rules#players`. Where a player hides something it is null, and `hides` names it.
   */
  members(uuid: string): Promise<GuildMemberList> {
    return this.#withKey(`/guilds/v1/${encodeURIComponent(uuid)}/members`)
  }
}

/** Data about players, with rules: see the API's `/rules#players`. Every method needs a key. `readAt` says how old an answer is. */
class Players {
  readonly #get: Get
  constructor(withKey: Get) { this.#get = withKey }

  /** Everyone who had this name when they last played. Always a list, because there can be several. Capitals don't matter. Store the UUID. */
  async find(name: string): Promise<Player[]> {
    return (await this.#get<PlayerList>('/players/v1', { name })).data
  }

  /** One player. What they hide is null, and `hides` names it. Never show that as zero. */
  get(uuid: string): Promise<PlayerAnswer> {
    return this.#get(`/players/v1/${encodeURIComponent(uuid)}`)
  }

  /** A player's characters. `data` is null, not empty, when we can't tell which there are, normally because `hides` has `characters`. */
  characters(uuid: string): Promise<CharacterList> {
    return this.#get(`/players/v1/${encodeURIComponent(uuid)}/characters`)
  }
}

class Worlds {
  readonly #get: Get
  constructor(get: Get) { this.#get = get }

  /** The worlds now, with their age and how many players can be seen. Only `total` counts everybody. */
  now(): Promise<WorldList> {
    return this.#get('/worlds/v1')
  }

  /** Players in each hour, in total and on each world, newest first. Each page also says which times were `recorded`. */
  hours(only: Period & OneWorld & Some = {}): Pages<WorldHour, WorldHourPage> {
    return new Pages(this.#get, '/worlds/v1/hours', only, 168)
  }

  /** When each world was first and last seen, newest first. */
  runs(only: OneWorld & Some = {}): Pages<WorldRun, WorldRunPage> {
    return new Pages(this.#get, '/worlds/v1/runs', only)
  }
}

class WorldEvents {
  readonly #get: Get
  constructor(get: Get) { this.#get = get }

  /** Every world event, with its places and its next start. Most starts are known only 5 minutes ahead. */
  all(): Promise<WorldEventList> {
    return this.#get('/world-events/v1')
  }
}

class Annihilations {
  readonly #get: Get
  constructor(get: Get) { this.#get = get }

  /** When Prelude to Annihilation starts. If `guess` is true, say so when you show it. */
  next(): Promise<AnnihilationAnswer> {
    return this.#get('/annihilation/v1')
  }
}

class Weights {
  readonly #get: Get
  constructor(get: Get) { this.#get = get }

  /** How much each bonus of an item counts, in the opinion of Wynnpool's team. */
  all(): Promise<WeightList> {
    return this.#get('/weights/v1')
  }
}

class GuildColors {
  readonly #get: Get
  constructor(get: Get) { this.#get = get }

  /** The colours of guilds on the map of Wynntils. Credit Wynntils if you use them. */
  all(): Promise<GuildColorList> {
    return this.#get('/guild-colors/v1')
  }
}

class SharedItems {
  readonly #get: Get
  constructor(get: Get) { this.#get = get }

  /**
   * An item that a player shared in the chat with the mod Wynntils, with its rolls. Give it only the characters of the item, never the rest of the message, which can be private.
   * The pattern that finds them in a message is in the API's docs, at `/docs#tag/shared-items`.
   * One that can't be read is an `ApiError`, with a type such as `/errors#broken-item`, `/errors#newer-format` or `/errors#unsupported-item`.
   */
  read(characters: string): Promise<SharedItem> {
    return this.#get('/shared-items/v1', { item: characters })
  }
}

/**
 * Pictures that the API draws of items, as the bytes of a PNG. `design` is `card`, `bars` or `strip`, and a Card without one.
 * The art in a picture belongs to Wynncraft, and our licence doesn't cover it.
 */
class ItemPictures {
  readonly #get: Get
  constructor(get: Get) { this.#get = get }

  /** An item that a player shared from Wynntils, with its rolls. Give it only the characters of the item, as for `sharedItems.read`, and one that can't be drawn is the same error. */
  shared(characters: string, design?: string): Promise<Uint8Array<ArrayBuffer>> {
    return this.#picture('/item-pictures/v1/shared', { item: characters, design })
  }

  /** An item of the game without rolls. `kind` is `gear`, `tomes` or `charms`, and `id` is the item's ID in the item files. */
  plain(kind: string, id: string, design?: string): Promise<Uint8Array<ArrayBuffer>> {
    return this.#picture(`/item-pictures/v1/${encodeURIComponent(kind)}/${encodeURIComponent(id)}`, { design })
  }

  /** Each caller gets bytes of its own, so that a change doesn't reach the kept ones. */
  async #picture(path: string, query: Query): Promise<Uint8Array<ArrayBuffer>> {
    return (await this.#get(path, query, pngOf)).slice()
  }
}

class Adverts {
  readonly #get: Get
  readonly #withKey: Get
  constructor(get: Get, withKey: Get) {
    this.#get = get
    this.#withKey = withKey
  }

  /** Items that players want to sell or buy now, newest first. Stop showing what isn't in it any more. */
  all(only: Some = {}): Pages<Advert, AdvertPage> {
    return new Pages(this.#get, '/adverts/v1', only)
  }

  /**
   * The same with the players who posted them. Needs a secret key. This is data about players: see the API's `/rules#players`.
   * Delete a name as soon as its advert is gone from here.
   */
  withPlayers(only: Some = {}): Pages<AdvertWithPlayer, AdvertWithPlayerPage> {
    return new Pages(this.#withKey, '/adverts/v1/with-players', only)
  }
}

class Months {
  readonly #get: Get
  readonly #data: Get
  constructor(get: Get, data: Get) {
    this.#get = get
    this.#data = data
  }

  /** Every finished month with the names of its files, newest first. */
  async all(): Promise<Month[]> {
    return (await this.#get<MonthList>('/months/v1')).data
  }

  /**
   * One file of a month as text, already unpacked: CSV, or JSON if its name ends with that. For example `file('2026-12', 1, 'changes.csv.gz')`.
   * It is compared with the SHA-256 in the manifest of the month.
   */
  async file(month: string, revision: number, name: string): Promise<string> {
    const waited = { seconds: 0 }
    const folder = `/months/v1/${encodeURIComponent(month)}/${revision}`
    const manifest = await this.#data(`${folder}/manifest.json`, {}, async (body) => {
      JSON.parse(await textOf('manifest.json', body))
      return body
    }, waited)
    if (name === 'manifest.json') return textOf(name, manifest)
    const { files }: Month = JSON.parse(await textOf('manifest.json', manifest))
    const listed = files.find(({ path }) => path.endsWith(`/${name}`))
    const bytes = await this.#data(`${folder}/${encodeURIComponent(name)}`, {}, async (body) => {
      if ((await sha256(body)) !== listed?.sha256) throw new Error(`${name} doesn't match its SHA-256`)
      return body
    }, waited)
    return textOf(name, bytes)
  }
}
