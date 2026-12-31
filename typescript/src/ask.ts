import { ApiError, LimitError, NoAnswerError } from './errors.ts'
import type { Problem } from './live-types.ts'

export type Sending = {
  /** The most seconds that one call waits in all, at a limit or before it tries again. 60 unless you change it. With 0 it never waits. */
  longestWait?: number
  /** After how many seconds without a whole answer one try ends. 30 unless you change it. */
  timeout?: number
  /** How often it asks again after a lost connection, 429, 502, 503 or 504. 2 unless you choose 1 or 0. */
  moreTries?: number
  /** Sends every request in place of the built-in `fetch`, for example through a proxy. */
  fetch?: (url: string, request: RequestInit) => Promise<Response>
}

/** Reads what came. If it throws, the answer is not kept. */
type Read<Answer> = (body: ArrayBuffer) => Answer | Promise<Answer>
/** One call, which can need several requests. */
export type Call = {
  /** How long it has waited so far. */
  seconds: number
  /** Ends it, wherever it waits. */
  signal?: AbortSignal
  /** Until when its answer is given from memory, once it has one that is kept. */
  keptUntil?: number
}
/** `keeps: false` leaves the answer out of memory here, for a caller that keeps it itself or an answer that nobody may keep. */
export type Ask = <Answer>(url: string, read: Read<Answer>, call?: Call, keeps?: boolean) => Promise<Answer>

type Kept = { answer: unknown; tag: string | null; until: number }

const MOST_KEPT = 100
const TRY_AGAIN_AT = [429, 502, 503, 504]
/** Seconds before the second and the third try, when the answer doesn't say how long. */
const PAUSES = [0.5, 1]

export const inBrowser = () => 'document' in globalThis || 'importScripts' in globalThis

/**
 * Work that several calls want at the same time is done once. It waits as long as the call that began it may.
 * Who joins it gets the same answer or error at the same time, and what it waited meanwhile counts for them too.
 * A call that is stopped leaves the others alone. The work only stops when nobody is left.
 */
export class Underway<Answer> {
  readonly #stopping = new AbortController()
  readonly #answer: Promise<Answer>
  readonly #call: Call
  #callers = 0
  #isDone = false

  constructor(work: (call: Call) => Promise<Answer>, { seconds }: Call) {
    this.#call = { seconds, signal: this.#stopping.signal }
    this.#answer = work(this.#call).finally(() => { this.#isDone = true })
    // Once everybody has left, nobody else would catch it.
    this.#answer.catch(() => undefined)
  }

  /** Then nobody can join it any more. */
  get isStopped() { return this.#stopping.signal.aborted }

  async join(call: Call): Promise<Answer> {
    const before = this.#call.seconds
    this.#callers++
    try {
      return await unlessStopped(this.#answer, call.signal)
    } finally {
      call.seconds += this.#call.seconds - before
      this.#callers--
      if (!this.#callers && !this.#isDone) this.#stopping.abort(call.signal?.reason)
    }
  }
}

/** Fails with the reason of the signal as soon as there is one. */
function unlessStopped<Answer>(answer: Promise<Answer>, signal?: AbortSignal): Promise<Answer> {
  if (!signal) return answer
  return new Promise((resolve, reject) => {
    const stop = () => reject(signal.reason)
    if (signal.aborted) return stop()
    signal.addEventListener('abort', stop)
    answer.then(resolve, reject).finally(() => signal.removeEventListener('abort', stop))
  })
}

export async function pause(seconds: number, signal?: AbortSignal) {
  let timer: ReturnType<typeof setTimeout> | undefined
  try {
    await unlessStopped(new Promise<void>((done) => { timer = setTimeout(done, seconds * 1000) }), signal)
  } finally {
    clearTimeout(timer)
  }
}

/**
 * Asks any address with these headers, keeps answers, waits and tries again.
 * What one asker keeps can depend on its key, so it is never shared with another one.
 */
export function asker(headers: Record<string, string>, { longestWait = 60, timeout = 30, moreTries = 2, fetch = globalThis.fetch }: Sending): Ask {
  if (!(longestWait >= 0 && longestWait <= 3600)) throw new RangeError('longestWait is in seconds, from 0 to 3600')
  if (![0, 1, 2].includes(moreTries)) throw new RangeError('moreTries is 0, 1 or 2')
  if (!(timeout > 0 && timeout <= 3600)) throw new RangeError('timeout is in seconds, more than 0 and at most 3600')
  const kept = new Map<string, Kept>()
  const underway = new Map<string, Underway<unknown>>()

  return async <Answer>(url: string, read: Read<Answer>, call: Call = { seconds: 0 }, keeps = true) => {
    call.signal?.throwIfAborted()
    const before = kept.get(url)
    const answer = before && Date.now() < before.until ? before.answer : await requestFor(url, read, call, keeps, before).join(call)
    call.keptUntil = kept.get(url)?.until
    return answer as Answer
  }

  /** The one that is underway, or a new one. */
  function requestFor(url: string, read: Read<unknown>, call: Call, keeps: boolean, before?: Kept): Underway<unknown> {
    const asking = underway.get(url)
    if (asking && !asking.isStopped) return asking
    const mine: Underway<unknown> = new Underway((call) => askUntilAnswered(url, read, call, before)
      .then((answer) => {
        if (!keeps) kept.delete(url)
        else if (kept.size > MOST_KEPT) kept.delete(kept.keys().next().value!)
        return answer
      })
      .finally(() => { if (underway.get(url) === mine) underway.delete(url) }), call)
    underway.set(url, mine)
    return mine
  }

  async function askUntilAnswered(url: string, read: Read<unknown>, call: Call, before?: Kept): Promise<unknown> {
    for (let tries = 1; ; tries++) {
      const result = await askOnce(url, read, call.signal!, before)
      if ('answer' in result) return result.answer
      const { error, final, seconds } = result
      const left = Math.max(longestWait - call.seconds, 0)
      const wait = seconds ?? Math.min(PAUSES[tries - 1] ?? 0, left)
      if (final || tries > moreTries || wait > left) throw error
      if (wait) await pause(wait, call.signal)
      call.signal!.throwIfAborted()
      call.seconds += wait
    }
  }

  async function askOnce(url: string, read: Read<unknown>, stopping: AbortSignal, before?: Kept): Promise<{ answer: unknown } | { error: Error; final: boolean; seconds?: number | null }> {
    const from = Date.now()
    // Browsers have AbortSignal.any only since 2024, and before 22.18 Node.js could lose a timeout in it.
    const ending = new AbortController()
    for (const signal of [stopping, AbortSignal.timeout(timeout * 1000)]) signal.addEventListener('abort', () => ending.abort(signal.reason))
    let response: Response
    let body: ArrayBuffer
    try {
      // When an address redirects to another one, fetch leaves out the key by itself.
      response = await fetch(url, { ...askingFor(before), signal: ending.signal })
      body = await response.arrayBuffer()
    } catch (cause) {
      stopping.throwIfAborted()
      const late = cause instanceof Error && cause.name === 'TimeoutError'
      return { error: new NoAnswerError(late ? `No answer from ${new URL(url).host} within ${timeout} seconds` : `No answer from ${new URL(url).host}`, { cause }), final: late }
    }
    if (response.status === 304 && before) return { answer: keep(url, before.answer, response, from, before.tag) }
    if (response.ok) return { answer: keep(url, await read(body), response, from) }
    const seconds = secondsIn(response.headers.get('Retry-After'))
    return { error: problemIn(response, body, seconds), final: !TRY_AGAIN_AT.includes(response.status), seconds }
  }

  function askingFor(before?: Kept): RequestInit {
    // The browser has a store of its own and asks with the tag from there. A header of ours would need a permission that not every address gives.
    // With a key, the browser must not have a store: what it keeps is on a disk, and can reach a page with another key.
    if (inBrowser()) return { headers, cache: headers.Authorization ? 'no-store' : 'no-cache' }
    return { headers: before?.tag ? { ...headers, 'If-None-Match': before.tag } : headers }
  }

  function keep(url: string, answer: unknown, response: Response, from: number, oldTag: string | null = null) {
    const rules = response.headers.get('Cache-Control') ?? ''
    const maxAge = Number(/(?:^|[\s,])max-age=(\d+)/i.exec(rules)?.[1] ?? 0)
    // Web pages can't always read Age. Then the answer counts as new.
    const age = secondsIn(response.headers.get('Age')) ?? 0
    const tag = response.headers.get('ETag') ?? oldTag
    kept.delete(url)
    if (/no-store/i.test(rules) || (!tag && maxAge <= age)) return answer
    kept.set(url, { answer, tag, until: from + (maxAge - age) * 1000 })
    return answer
  }
}

const secondsIn = (header: string | null) => (header && /^\d+$/.test(header) ? Number(header) : null)

function problemIn(response: Response, body: ArrayBuffer, seconds: number | null): ApiError {
  let problem: Partial<Problem> | null = null
  try {
    problem = JSON.parse(new TextDecoder().decode(body))
  } catch {
    // Something in front of the API answered, with a page of its own.
  }
  const about = {
    type: problem?.type ?? 'about:blank',
    status: response.status,
    detail: problem?.detail ?? `The API answered with status ${response.status}.`,
    requestId: problem?.requestId ?? response.headers.get('X-Request-Id'),
    seconds,
  }
  const isLimit = response.status === 429 || about.type === '/errors#lookups-used-up'
  return isLimit ? new LimitError(about) : new ApiError(about)
}
