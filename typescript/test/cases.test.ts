import assert from 'node:assert/strict'
import { mkdtempSync, readFileSync, rmSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { test } from 'node:test'
import { inspect } from 'node:util'
import { ApiError, Client, LimitError, NoAnswerError, type Settings } from '../src/index.ts'
import { caseFiles } from './shared-cases.ts'
import { standIn, type ExpectedRequest } from './stand-in.ts'

type Failure = { error: keyof typeof ERRORS; type?: string; status?: number; detail?: string; requestId?: string; seconds?: number }
type Call = { call: string; with: unknown[]; gives?: unknown; fails?: Failure; within?: number; take?: number; byPage?: true }
type Step = Call | Call[] | { pass: number } | { restart: true }
type Case = {
  about: string
  in?: 'browser'
  notIn?: Record<string, string>
  client?: Pick<Settings, 'key' | 'program' | 'longestWait' | 'timeout' | 'moreTries'> & { folder?: true }
  refused?: true
  requests?: ExpectedRequest[]
  calls?: Step[]
}

// A lookup without a key is a mistake in the program, so it is no error of the library's own.
const ERRORS = { api: ApiError, limit: LimitError, 'no-answer': NoAnswerError, 'no-key': TypeError }
const { name, version } = JSON.parse(readFileSync(new URL('../package.json', import.meta.url), 'utf8'))
const LIBRARY = `${name}-typescript/${version}`

for (const { file, text } of caseFiles) {
  const one: Case = JSON.parse(text)
  const { about, notIn } = one
  if (!notIn?.typescript) known(one)
  test(`${file}: ${about}`, { skip: notIn?.typescript }, async (t) => {
    const server = await standIn()
    t.after(server.close)
    const filled = text.replaceAll('{library}', LIBRARY).replaceAll('{api}', server.api).replaceAll('{data}', server.data).replaceAll('{elsewhere}', server.elsewhere)
    const { in: place, client = {}, refused, requests = [], calls = [] }: Case = JSON.parse(filled)
    server.expect(requests)
    if (place === 'browser') {
      Object.assign(globalThis, { document: {} })
      t.after(() => { Reflect.deleteProperty(globalThis, 'document') })
    }

    const { folder: wanted, ...settings } = client
    const folder = wanted && mkdtempSync(join(tmpdir(), 'case-'))
    if (folder) t.after(() => rmSync(folder, { recursive: true }))
    const start = () => new Client({ ...settings, folder, apiAddress: server.api, dataAddress: server.data })
    if (refused) return assert.throws(start, (error) => isSafe(error, client.key))
    t.mock.timers.enable({ apis: ['Date'], now: Date.now() })
    // Only a loop that follows captures waits this long. The clock moves instead.
    const pauses: number[] = []
    const { setTimeout } = globalThis
    t.mock.method(globalThis, 'setTimeout', (done: () => void, time: number) => {
      if (time >= 10_000) {
        pauses[server.came.length] = time / 1000
        t.mock.timers.tick(time)
      }
      return setTimeout(done, time < 10_000 ? time : 0)
    })
    let api = start()
    isSafe(api, client.key)
    for (const step of calls) {
      if ('pass' in step) t.mock.timers.tick(step.pass * 1000)
      else if ('restart' in step) api = start()
      else await Promise.all([step].flat().map((call) => check(api, call, client.key)))
    }

    assert.deepEqual(server.came, requests.map(({ answer, after, pause, ...request }) => ({ to: 'api', query: {}, headers: {}, ...request })))
    requests.forEach(({ after = 0 }, index) => assert.ok(server.waits[index]! >= after, `Request ${index + 1} came too early`))
    requests.forEach(({ pause: [from, to] = [0, 0] }, index) => {
      const { [index]: pause = 0 } = pauses
      assert.ok(pause >= from && pause <= to, `The library wanted to wait ${pause} seconds before request ${index + 1}`)
    })
  })
}

async function check(api: Client, { call, with: given, gives, fails, within = Infinity, take, byPage }: Call, key?: string) {
  const [subject, method] = call.split('.') as [string, string]
  const from = performance.now()
  const result = (api as any)[subject][method](...given)
  const answer: Promise<unknown> = Symbol.asyncIterator in result ? listOf(byPage ? result.pages() : result, take) : result
  const inTime = () => assert.ok(performance.now() - from < within * 1000, `${call} took too long`)
  if (!fails) {
    const got = await answer
    assert.deepEqual(onlyNamedIn(gives, got instanceof Uint8Array ? Buffer.from(got).toString('base64') : got), gives)
    return inTime()
  }
  const { error: kind, ...fields } = fails
  await assert.rejects(answer, (error) => {
    assert.ok(error instanceof ERRORS[kind], `Expected the error "${kind}", got ${inspect(error)}`)
    assert.deepEqual(onlyNamedIn(fields, error), fields)
    if (kind === 'no-key') assert.match((error as Error).message, /needs a key/)
    const shared = sharedIn(call, given[0])
    if (shared) for (const item of [shared, encodeURIComponent(shared)]) assert.ok(!inspect(error, { depth: Infinity }).includes(item), 'The error shows the item')
    return isSafe(error, key)
  })
  inTime()
}

/** The characters of a shared item that a call was given. They may not be in an error. */
function sharedIn(call: string, given: any): string | null | undefined {
  return ['sharedItems.read', 'itemPictures.shared'].includes(call) ? given : call === 'itemPictures.advert' ? given.sharedItem : undefined
}

async function listOf(results: AsyncIterable<unknown>, take = Infinity) {
  const list: unknown[] = []
  for await (const one of results) if (list.push(one) >= take) break
  return list
}

function isSafe(error: unknown, key?: string) {
  const everything = inspect(error, { depth: Infinity, showHidden: true })
  for (const secret of [key?.trim(), 'authorization', LIBRARY])
    if (secret) assert.ok(!everything.toLowerCase().includes(secret.toLowerCase()), 'The error or the client shows the key or the headers')
  return true
}

/** Leaves out the fields that the case doesn't name. Lists keep their length. */
function onlyNamedIn(expected: any, actual: any): unknown {
  if (!isObject(expected) || !isObject(actual)) return actual
  if (Array.isArray(actual)) return actual.map((item, index) => onlyNamedIn(expected[index], item))
  return Object.fromEntries(Object.keys(expected).map((field) => [field, onlyNamedIn(expected[field], actual[field])]))
}

function isObject(value: unknown): boolean {
  return typeof value === 'object' && value !== null
}

/** A case with a part that this runner doesn't know must not pass by accident. */
function known(one: Case) {
  const only = (part: object, ...names: string[]) => {
    for (const name of Object.keys(part)) assert.ok(names.includes(name), `This runner doesn't know "${name}" in a case`)
  }
  only(one, 'about', 'in', 'notIn', 'client', 'refused', 'requests', 'calls')
  assert.ok([undefined, 'browser'].includes(one.in))
  only(one.client ?? {}, 'key', 'program', 'longestWait', 'timeout', 'moreTries', 'folder')
  for (const request of one.requests ?? []) {
    only(request, 'to', 'path', 'query', 'headers', 'after', 'pause', 'answer')
    assert.ok([undefined, 'api', 'data', 'elsewhere'].includes(request.to))
    only(request.answer, 'status', 'headers', 'body', 'text', 'base64', 'delay', 'drop')
  }
  for (const call of (one.calls ?? []).flat()) {
    if ('pass' in call) { only(call, 'pass'); continue }
    if ('restart' in call) { only(call, 'restart'); continue }
    only(call, 'call', 'with', 'gives', 'fails', 'within', 'take', 'byPage')
    assert.ok('gives' in call !== 'fails' in call, 'A call either gives something or fails')
    if (!call.fails) continue
    only(call.fails, 'error', 'type', 'status', 'detail', 'requestId', 'seconds')
    assert.ok(call.fails.error in ERRORS)
  }
}
