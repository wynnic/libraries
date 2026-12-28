import { DATA_ADDRESS } from './about.ts'
import { asker, join, type Ask, type Underway, type Waited } from './ask.ts'
import { sha256 } from './bytes.ts'
import type * as data from './data-types.ts'
import { NoAnswerError } from './errors.ts'
import { folderAt, type Folder } from './folder.ts'
import { headersFor, type Settings } from './request.ts'

export type Version = {
  /** One fixed version, such as `current` of an earlier manifest. Without it you get the newest one. */
  version?: string
}
type Copy = { content: unknown; sum: string }
type Dataset = 'items' | 'abilities' | 'map' | 'loot' | 'wynntils' | 'noncommercial'

const BETWEEN_ASKING = 300_000

/**
 * The data files. A file is fetched once for each version, checked against the manifest and kept.
 * Everybody who asks gets the same object.
 */
export class Files {
  readonly #ask: Ask
  readonly #base: string
  readonly #folder?: Folder
  readonly #held = new Map<string, Underway<Copy>>()
  readonly #newest = new Map<string, string>()
  readonly #fixed = new Set<string>()
  readonly #lately = new Map<string, { answer: unknown; until: number }>()

  constructor(settings: Settings) {
    const { program, dataAddress = DATA_ADDRESS, folder } = settings
    this.#ask = asker(headersFor(undefined, program), settings)
    this.#base = dataAddress.replace(/\/$/, '')
    this.#folder = folder === undefined ? undefined : folderAt(folder)
  }

  /** Weapons, armour and accessories. */
  gear(options?: Version) { return this.#file<data.Gear[]>('items', 'gear', options) }
  /** Gathering tools. */
  tools(options?: Version) { return this.#file<data.Tool[]>('items', 'tools', options) }
  /** Crafting ingredients. */
  ingredients(options?: Version) { return this.#file<data.Ingredient[]>('items', 'ingredients', options) }
  /** Crafting materials. */
  materials(options?: Version) { return this.#file<data.Material[]>('items', 'materials', options) }
  /** Crafting recipes. */
  recipes(options?: Version) { return this.#file<data.Recipe[]>('items', 'recipes', options) }
  /** Item sets and their bonuses. */
  sets(options?: Version) { return this.#file<data.ItemSet[]>('items', 'sets', options) }
  tomes(options?: Version) { return this.#file<data.Tome[]>('items', 'tomes', options) }
  charms(options?: Version) { return this.#file<data.Charm[]>('items', 'charms', options) }
  majorIds(options?: Version) { return this.#file<data.MajorId[]>('items', 'major-ids', options) }
  /** The names and units of bonuses. */
  bonuses(options?: Version) { return this.#file<data.Bonus[]>('items', 'bonuses', options) }
  /** Hits per second of each attack speed. */
  attackSpeeds(options?: Version) { return this.#file<data.AttackSpeed[]>('items', 'attack-speeds', options) }
  /** How gear, tomes, charms and ingredients changed since August 2024. */
  history() { return this.#latest<data.History>('items/v1/history.json') }
  /** How they changed before that. */
  historyBeforeWynn2() { return this.#latest<data.History>('items/v1/history-before-wynn-2.json') }

  abilities(options?: Version) { return this.#file<data.Ability[]>('abilities', 'abilities', options) }
  archetypes(options?: Version) { return this.#file<data.Archetype[]>('abilities', 'archetypes', options) }
  aspects(options?: Version) { return this.#file<data.Aspect[]>('abilities', 'aspects', options) }

  markers(options?: Version) { return this.#file<data.Marker[]>('map', 'markers', options) }
  gatheringNodes(options?: Version) { return this.#file<data.GatheringNode[]>('map', 'gathering-nodes', options) }
  worldEvents(options?: Version) { return this.#file<data.WorldEvent[]>('map', 'world-events', options) }
  timeTrials(options?: Version) { return this.#file<data.TimeTrial[]>('map', 'time-trials', options) }
  camps(options?: Version) { return this.#file<data.Camp[]>('map', 'camps', options) }
  raids(options?: Version) { return this.#file<data.Raid[]>('map', 'raids', options) }
  /** Where each territory is, what it makes and its neighbours. Who holds it is in `territories.now()`. */
  territories(options?: Version) { return this.#file<data.Territory[]>('map', 'territories', options) }

  lootPools(options?: Version) { return this.#file<data.LootPool[]>('loot', 'pools', options) }

  /** How much a material gives a mount. From Wynntils. */
  mountFood(options?: Version) { return this.#file<data.MountFood[]>('wynntils', 'mount-food', options) }
  mountColours(options?: Version) { return this.#file<data.MountColour[]>('wynntils', 'mount-colours', options) }
  shinyStats(options?: Version) { return this.#file<data.ShinyStat[]>('wynntils', 'shiny-stats', options) }
  seaskipperDestinations(options?: Version) { return this.#file<data.SeaskipperDestination[]>('wynntils', 'seaskipper-destinations', options) }

  /** Where items come from. Not for commercial use: CC BY-NC-SA 4.0. */
  itemSources(options?: Version) { return this.#file<data.ItemSources[]>('noncommercial', 'item-sources', options) }
  /** Not for commercial use: CC BY-NC-SA 4.0. */
  lootrunTasks(options?: Version) { return this.#file<data.LootrunTask[]>('noncommercial', 'lootrun-tasks', options) }

  /** What was added, removed and changed in a dataset since the version before. */
  changelog(dataset: Dataset, options?: Version) { return this.#file<data.Changelog>(dataset, 'changelog', options) }

  /** Every mistake of Wynncraft's that is right in the files. */
  corrections() { return this.#latest<data.Correction[]>('corrections.json') }

  async #file<Content>(dataset: Dataset, file: string, { version }: Version = {}): Promise<Content> {
    const waited = { seconds: 0 }
    const folder = `${dataset}/v1`
    const path = (version: string) => {
      if (!/^\w[\w.+-]*$/.test(version)) throw new TypeError(`"${version}" is no version of a data file`)
      return `${folder}/${version}/${file}.json`
    }
    if (version !== undefined) {
      this.#fixed.add(path(version))
      return this.#copy(path(version), async () => checksumIn(await this.#manifest(folder, waited), version, file), waited)
    }

    const name = `${folder}/${file}`
    const resting = this.#lately.get(name)
    if (resting && Date.now() < resting.until) return resting.answer as Content
    try {
      const manifest = await this.#manifest(folder, waited)
      const newest = path(manifest.current)
      const content = await this.#copy<Content>(newest, checksumIn(manifest, manifest.current, file)!, waited)
      const before = this.#newest.get(name)
      if (before !== manifest.current) {
        if (before !== undefined && !this.#fixed.has(path(before))) this.#held.delete(path(before))
        this.#newest.set(name, manifest.current)
        await this.#folder?.write(`${name}.newest`, new TextEncoder().encode(manifest.current))
      }
      return content
    } catch (error) {
      const stored = await this.#folder?.read(`${name}.newest`)
      const before = this.#newest.get(name) ?? (stored && new TextDecoder().decode(stored))
      if (before === undefined) throw error
      const content = await this.#copy<Content>(path(before), () => Promise.reject(error), waited)
      // A broken new version must not be downloaded again for every call.
      this.#lately.set(name, { answer: content, until: Date.now() + BETWEEN_ASKING })
      return content
    }
  }

  /**
   * A version never changes, so what is held or in the folder needs no asking. `wanted` is its SHA-256.
   * What came before the manifest listed it can be wrong. Then it is fetched again.
   */
  async #copy<Content>(path: string, wanted: string | (() => Promise<string | undefined>), waited: Waited): Promise<Content> {
    const held = this.#held.get(path)
    if (held) {
      const { content, sum } = await join(held, waited)
      if (typeof wanted !== 'string' || wanted === sum) return content as Content
      if (this.#held.get(path) === held) this.#held.delete(path)
      return this.#copy(path, wanted, waited)
    }
    const answer = this.#load(path, wanted, waited)
    this.#held.set(path, { answer, waited })
    answer.catch(() => this.#held.delete(path))
    return (await answer).content as Content
  }

  async #load(path: string, wanted: string | (() => Promise<string | undefined>), waited: Waited): Promise<Copy> {
    const stored = await this.#folder?.read(path)
    if (stored) {
      const sum = await this.#folder!.read(`${path}.sha256`)
      const actual = await sha256(stored)
      if (sum && new TextDecoder().decode(sum) === actual && (typeof wanted !== 'string' || wanted === actual))
        return { content: parse(stored, path), sum: actual }
    }
    // Only the newest version has a SHA-256 in the manifest, so an older fixed one can't be compared.
    const expected = typeof wanted === 'string' ? wanted : await wanted()
    const bytes = await this.#ask(`${this.#base}/${path}`, (body) => body, waited, false)
    const actual = await sha256(bytes)
    if (expected !== undefined && actual !== expected)
      throw new NoAnswerError(`The file ${this.#base}/${path} doesn't match its SHA-256`)
    const content = parse(bytes, path)
    await this.#folder?.write(path, new Uint8Array(bytes))
    await this.#folder?.write(`${path}.sha256`, new TextEncoder().encode(actual))
    return { content, sum: actual }
  }

  #manifest(folder: string, waited: Waited) {
    return this.#latest<data.Manifest>(`${folder}/manifest.json`, waited)
  }

  /**
   * For addresses whose content changes. Asked at most every five minutes. When asking fails, what was read before is given.
   * Apart from the manifests these are files without a version or a SHA-256.
   */
  async #latest<Content>(path: string, waited?: Waited): Promise<Content> {
    const last = this.#lately.get(path)
    if (last && Date.now() < last.until) return last.answer as Content
    let content: Content
    try {
      const read = await this.#ask(`${this.#base}/${path}`, (bytes) => ({ bytes, content: parse<Content>(bytes, path) }), waited)
      await this.#folder?.write(path, new Uint8Array(read.bytes))
      content = read.content
    } catch (error) {
      const stored = last ? undefined : await this.#folder?.read(path)
      if (!last && !stored) throw error
      content = last ? (last.answer as Content) : parse<Content>(stored!, path)
    }
    this.#lately.set(path, { answer: content, until: Date.now() + BETWEEN_ASKING })
    return content
  }
}

function checksumIn(manifest: data.Manifest, version: string, file: string) {
  if (manifest.current !== version) return undefined
  const listed = manifest.files.find(({ path }) => path === `${version}/${file}.json`)
  if (!listed) throw new NoAnswerError(`The manifest of ${manifest.dataset} doesn't list ${file}.json`)
  return listed.sha256
}

function parse<Content>(bytes: ArrayBuffer | Uint8Array, path: string): Content {
  try {
    return JSON.parse(new TextDecoder().decode(bytes)) as Content
  } catch (cause) {
    throw new NoAnswerError(`The file ${path} is not JSON`, { cause })
  }
}
