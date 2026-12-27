import { Files } from './files.ts'
import type { GuildAnswer, GuildDetails, GuildList, GuildWithNames, TerritoryMap } from './live-types.ts'
import { requests, type Get, type Settings } from './request.ts'

/** Everything the library can ask, grouped by subject. Make one and use it everywhere. */
export class Client {
  readonly territories: Territories
  readonly guilds: Guilds
  readonly files: Files

  constructor(settings: Settings = {}) {
    const get = requests(settings)
    this.territories = new Territories(get)
    this.guilds = new Guilds(get)
    this.files = new Files(settings)
  }
}

class Territories {
  readonly #get: Get
  constructor(get: Get) { this.#get = get }

  /** Every territory with the guild that holds it now. */
  now(): Promise<TerritoryMap> {
    return this.#get('/territories/v1')
  }

  /** Every territory with the guild that held it at that moment, such as `2026-12-25T18:00:00Z`. */
  at(time: Date | string): Promise<TerritoryMap> {
    return this.#get('/territories/v1', { at: typeof time === 'string' ? time : time.toISOString() })
  }
}

class Guilds {
  readonly #get: Get
  constructor(get: Get) { this.#get = get }

  /** Every guild with this prefix or this whole name. Always a list, because prefixes aren't unique and names get used again. Capitals don't matter. */
  async find(by: { prefix: string; name?: string } | { prefix?: string; name: string }): Promise<GuildDetails[]> {
    return (await this.#get<GuildList>('/guilds/v1', { prefix: by.prefix, name: by.name })).data
  }

  /** One guild, with the names it had before. */
  async get(uuid: string): Promise<GuildWithNames> {
    return (await this.#get<GuildAnswer>(`/guilds/v1/${encodeURIComponent(uuid)}`)).data
  }
}
