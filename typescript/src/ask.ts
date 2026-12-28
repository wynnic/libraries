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
/** How long one call has waited so far, for a call that needs several requests. */
export type Waited = { seconds: number }
/** `keeps: false` leaves the answer out of memory here, for a caller that keeps it itself. */
export type Ask = <Answer>(url: string, read: Read<Answer>, waited?: Waited, keeps?: boolean) => Promise<Answer>
export type Underway<Answer> = { answer: Promise<Answer>; waited: Waited }

type Kept = { answer: unknown; tag: string | null; until: number }

const MOST_KEPT = 100
const TRY_AGAIN_AT = [429, 502, 503, 504]
/** Seconds before the second and the third try, when the answer doesn't say how long. */
const PAUSES = [0.5, 1]

export const inBrowser = () => 'document' in globalThis || 'importScripts' in globalThis

/**
 * A request waits as long as the call that began it may. Who joins it gets the same answer or error at the same time,
 * and what it waited meanwhile counts for them too.
 */
export async function join<Answer>(underway: Underway<Answer>, waited: Waited): Promise<Answer> {
  const before = underway.waited.seconds
  try {
    return await underway.answer
  } finally {
    waited.seconds += underway.waited.seconds - before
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

  return async <Answer>(url: string, read: Read<Answer>, waited = { seconds: 0 }, keeps = true) => {
    const before = kept.get(url)
    if (before && Date.now() < before.until) return before.answer as Answer
    const asking = underway.get(url)
    if (asking) return join(asking as Underway<Answer>, waited)
    const answer = askUntilAnswered(url, read, waited, before).then((answer) => (keeps || kept.delete(url), answer)).finally(() => underway.delete(url))
    underway.set(url, { answer, waited })
    return answer as Promise<Answer>
  }

  async function askUntilAnswered(url: string, read: Read<unknown>, waited: Waited, before?: Kept): Promise<unknown> {
    for (let tries = 1; ; tries++) {
      const result = await askOnce(url, read, before)
      if ('answer' in result) return result.answer
      const { error, final, seconds } = result
      const left = Math.max(longestWait - waited.seconds, 0)
      const wait = seconds ?? Math.min(PAUSES[tries - 1] ?? 0, left)
      if (final || tries > moreTries || wait > left) throw error
      if (wait) await new Promise((done) => setTimeout(done, wait * 1000))
      waited.seconds += wait
    }
  }

  async function askOnce(url: string, read: Read<unknown>, before?: Kept): Promise<{ answer: unknown } | { error: Error; final: boolean; seconds?: number | null }> {
    const from = Date.now()
    let response: Response
    let body: ArrayBuffer
    try {
      // When an address redirects to another one, fetch leaves out the key by itself.
      response = await fetch(url, { ...askingFor(before), signal: AbortSignal.timeout(timeout * 1000) })
      body = await response.arrayBuffer()
    } catch (cause) {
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
    if (kept.size > MOST_KEPT) kept.delete(kept.keys().next().value!)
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
