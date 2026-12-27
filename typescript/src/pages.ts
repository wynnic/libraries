import type { Get, Query } from './request.ts'

export type Some = {
  /** The most results to get in all. Without it you get everything, and the library loads one page after the other. */
  limit?: number
  /** Go on after this page: the `next` that it had. */
  after?: string
}

type Page = { data: unknown[]; next: string | null }

/** Results that come in pages. `for await` gives them one by one, and loads the next page when it needs it. */
export class Pages<Item, Of extends Page & { data: Item[] }> implements AsyncIterable<Item> {
  readonly #get: Get
  readonly #path: string
  readonly #query: Query & Some
  readonly #largest: number

  /** `largest` is how many results the API gives in one page at most. */
  constructor(get: Get, path: string, query: Query & Some, largest = 1000) {
    this.#get = get
    this.#path = path
    this.#query = query
    this.#largest = largest
  }

  /** The same results page by page, for what a page says besides its results. */
  async *pages(): AsyncGenerator<Of, void, undefined> {
    let { limit: left = Infinity, after } = this.#query
    do {
      const page = await this.#get<Of>(this.#path, { ...this.#query, limit: Math.min(left, this.#largest), after })
      yield page
      left -= page.data.length
      after = page.next ?? undefined
    } while (after && left > 0)
  }

  async *[Symbol.asyncIterator](): AsyncGenerator<Item, void, undefined> {
    for await (const page of this.pages()) yield* page.data
  }
}
