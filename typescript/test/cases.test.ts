import assert from 'node:assert/strict'
import { readdirSync, readFileSync } from 'node:fs'
import { test } from 'node:test'
import { inspect } from 'node:util'
import { ApiError, Client, NoAnswerError, type Settings } from '../src/index.ts'
import { standIn, type ExpectedRequest } from './stand-in.ts'

type Failure = { error: keyof typeof ERRORS; type?: string; status?: number; detail?: string; requestId?: string }
type Call = { call: string; with: unknown[]; gives?: unknown; fails?: Failure }
type Case = {
  about: string
  in?: 'browser'
  notIn?: Record<string, string>
  client?: Pick<Settings, 'key' | 'program'>
  refused?: true
  requests?: ExpectedRequest[]
  calls?: Call[]
}

const ERRORS = { api: ApiError, 'no-answer': NoAnswerError }
const CASES = new URL('../../cases/', import.meta.url)
const { name, version } = JSON.parse(readFileSync(new URL('../package.json', import.meta.url), 'utf8'))
const LIBRARY = `${name}-typescript/${version}`

for (const file of readdirSync(CASES).filter((file) => file.endsWith('.json'))) {
  const text = readFileSync(new URL(file, CASES), 'utf8')
  const { about, notIn } = known(JSON.parse(text))
  test(`${file}: ${about}`, { skip: notIn?.typescript }, async (t) => {
    const server = await standIn()
    t.after(server.close)
    const filled = text.replaceAll('{library}', LIBRARY).replaceAll('{api}', server.api).replaceAll('{elsewhere}', server.elsewhere)
    const { in: place, client = {}, refused, requests = [], calls = [] }: Case = JSON.parse(filled)
    server.expect(requests)
    if (place === 'browser') {
      Object.assign(globalThis, { document: {} })
      t.after(() => { Reflect.deleteProperty(globalThis, 'document') })
    }

    const start = () => new Client({ ...client, apiAddress: server.api })
    if (refused) return assert.throws(start, (error) => isSafe(error, client.key))
    const api = start()
    for (const call of calls) await check(api, call, client.key)

    assert.deepEqual(server.came, requests.map(({ answer, ...request }) => ({ to: 'api', query: {}, headers: {}, ...request })))
  })
}

async function check(api: Client, { call, with: given, gives, fails }: Call, key?: string) {
  const [subject, method] = call.split('.') as [string, string]
  const answer: Promise<unknown> = (api as any)[subject][method](...given)
  if (!fails) return assert.deepEqual(onlyNamedIn(gives, await answer), gives)
  const { error: kind, ...fields } = fails
  await assert.rejects(answer, (error) => {
    assert.ok(error instanceof ERRORS[kind], `Expected the error "${kind}", got ${inspect(error)}`)
    assert.deepEqual(onlyNamedIn(fields, error), fields)
    return isSafe(error, key)
  })
}

function isSafe(error: unknown, key?: string) {
  const everything = inspect(error, { depth: Infinity, showHidden: true })
  for (const secret of [key?.trim(), 'authorization', LIBRARY])
    if (secret) assert.ok(!everything.toLowerCase().includes(secret.toLowerCase()), 'The error shows the key or the headers')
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
  only(one.client ?? {}, 'key', 'program')
  for (const request of one.requests ?? []) {
    only(request, 'to', 'path', 'query', 'headers', 'answer')
    assert.ok([undefined, 'api', 'elsewhere'].includes(request.to))
    only(request.answer, 'status', 'headers', 'body', 'text', 'drop')
  }
  for (const call of one.calls ?? []) {
    only(call, 'call', 'with', 'gives', 'fails')
    assert.ok('gives' in call !== 'fails' in call, 'A call either gives something or fails')
    if (!call.fails) continue
    only(call.fails, 'error', 'type', 'status', 'detail', 'requestId')
    assert.ok(call.fails.error in ERRORS)
  }
  return one
}
