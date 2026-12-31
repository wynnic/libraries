import assert from 'node:assert/strict'
import { createHash } from 'node:crypto'
import { test, type TestContext } from 'node:test'
import { setTimeout as sleep } from 'node:timers/promises'
import { Client, LimitError, type Settings } from '../src/index.ts'
import { standIn, type Answer } from './stand-in.ts'

const VERSION = '1.0-aaaaaaaa'
const GUILD = { body: { data: { name: 'Aequitas' } } }
const AT_A_LIMIT = { status: 429, headers: { 'Retry-After': '30' } }
const MANIFEST = { headers: { 'Cache-Control': 'max-age=300' }, body: { current: VERSION, files: [{ path: `${VERSION}/gear.json`, sha256: createHash('sha256').update('[]').digest('hex') }] } }
const timers = () => process.getActiveResourcesInfo().filter((one) => one === 'Timeout').length

async function start(t: TestContext, answers: Answer[], settings: Settings = {}) {
  const server = await standIn()
  t.after(server.close)
  server.expect(answers.map((answer) => ({ path: '', answer })))
  const api = new Client({ apiAddress: server.api, dataAddress: server.data, ...settings })
  const came = async (count: number) => { while (server.came.length < count) await sleep(5) }
  return { server, api, came }
}

/** Stops the call once so many requests have come. It has to end at once and with this reason. */
async function stops(call: (api: Client) => Promise<unknown>, api: Client, came: Promise<void>) {
  const stopping = new AbortController()
  const reason = new Error('enough')
  const ended = call(api.with({ signal: stopping.signal })).then(() => assert.fail('It went on'), (error) => error)
  await came
  await sleep(20)
  const from = performance.now()
  stopping.abort(reason)
  assert.equal(await ended, reason)
  assert.ok(performance.now() - from < 200, 'It went on for too long')
}

test('a signal stops a call that waits for an answer, and the request with it', async (t) => {
  const { server, api, came } = await start(t, [{ ...GUILD, delay: 1 }, GUILD])
  let wasStopped = false
  const watched = new Client({ apiAddress: server.api, fetch: (url, request) => {
    request.signal!.addEventListener('abort', () => { wasStopped = true })
    return fetch(url, request)
  } })
  await stops((api) => api.guilds.get('one'), watched, came(1))
  assert.ok(wasStopped)
  assert.equal((await api.guilds.get('one')).name, 'Aequitas')
})

test('a signal stops a call that waits at a limit, and leaves no timer behind', async (t) => {
  const { server, api, came } = await start(t, [AT_A_LIMIT, GUILD])
  const before = timers()
  await stops((api) => api.guilds.get('one'), api, came(1))
  await sleep(20)
  assert.ok(timers() <= before)
  assert.equal(server.came.length, 1)
  assert.equal((await api.guilds.get('one')).name, 'Aequitas', 'A later call begins again')
})

test('a signal stops a loop over pages', async (t) => {
  const page = { body: { data: [{ id: '2' }], next: '2' } }
  const { server, api, came } = await start(t, [page, AT_A_LIMIT])
  const found: string[] = []
  await stops(async (api) => { for await (const { id } of api.territories.changes()) found.push(id) }, api, came(2))
  assert.deepEqual(found, ['2'])
  assert.equal(server.came.length, 2)
})

for (const [when, answers, asked, pages] of [
  ['waits after an empty page', [{ body: { data: [], next: '2' } }], 1, 1],
  ['asks', [{ body: { data: [{}], next: '2' } }, { body: {}, delay: 1 }], 2, 1],
  ['asks for the first page', [{ body: {}, delay: 1 }], 1, 0],
] as const)
  test(`a signal stops a loop that follows captures while it ${when}, and nothing goes on`, async (t) => {
    const { server, api, came } = await start(t, [...answers])
    const before = timers()
    const places: string[] = []
    await stops(async (api) => { for await (const { next } of api.territories.follow('latest')) places.push(next) }, api, came(asked))
    await sleep(20)
    // The stand-in has a timer of its own for a slow answer.
    assert.ok(timers() - before <= answers.filter((one) => 'delay' in one).length)
    assert.equal(places.length, pages)
    assert.equal(server.came.length, asked)
  })

test('a signal stops a data file, and nothing older is given or remembered instead', async (t) => {
  const file = { text: '[]' }
  for (const [answers, asked] of [[[AT_A_LIMIT, MANIFEST, file], 1], [[MANIFEST, AT_A_LIMIT, file], 2]] as const) {
    const { server, api, came } = await start(t, [...answers])
    await stops((api) => api.files.gear(), api, came(asked))
    assert.deepEqual(await api.files.gear(), [])
    assert.equal(server.came.length, 3)
  }
})

test('what was read before is not given to a call that was stopped, and the next call asks again', async (t) => {
  const file = { text: '[]' }
  const { server, api, came } = await start(t, [MANIFEST, file, file, AT_A_LIMIT, AT_A_LIMIT, MANIFEST, file])
  t.mock.timers.enable({ apis: ['Date'], now: Date.now() })
  await api.files.gear()
  await api.files.corrections()
  t.mock.timers.tick(301_000)
  await stops((api) => api.files.gear(), api, came(4))
  await stops((api) => api.files.corrections(), api, came(5))
  await api.files.gear()
  await api.files.corrections()
  assert.equal(server.came.length, 7)
})

test('a fetch of your own that ignores the signal holds up nobody', async () => {
  const asked: string[] = []
  const answers = [undefined, GUILD.body, MANIFEST.body, undefined, []]
  const api = new Client({ apiAddress: 'https://api.example', dataAddress: 'https://data.example', fetch: async (url) => {
    const answer = answers[asked.push(url) - 1]
    return answer ? Response.json(answer) : new Promise(() => undefined)
  } })
  const came = async (count: number) => { while (asked.length < count) await sleep(5) }
  await stops((api) => api.guilds.get('one'), api, came(1))
  assert.equal((await api.guilds.get('one')).name, 'Aequitas')
  await stops((api) => api.files.gear(), api, came(4))
  assert.deepEqual(await api.files.gear(), [])
  assert.equal(asked.length, 5)
})

test('a signal stops a file of a month', async (t) => {
  const { api, came } = await start(t, [AT_A_LIMIT])
  await stops((api) => api.months.file('2026-12', 1, 'coverage.csv'), api, came(1))
})

for (const [what, call, answers] of [
  ['answer', (api: Client) => api.guilds.get('one'), [{ ...GUILD, delay: 0.2 }]],
  ['answer after a limit', (api: Client) => api.guilds.get('one'), [{ ...AT_A_LIMIT, headers: { 'Retry-After': '1' } }, GUILD]],
  ['file', (api: Client) => api.files.gear(), [MANIFEST, { text: '[]', delay: 0.2 }]],
  ['fixed version', (api: Client) => api.files.gear({ version: VERSION }), [MANIFEST, { text: '[]', delay: 0.2 }]],
] as const)
  test(`of several callers for one ${what}, only the one that stopped gets the error`, async (t) => {
    const { server, api, came } = await start(t, [...answers])
    let others: Promise<unknown>[] = []
    // The first one begins the request, and the others join it.
    await stops((stoppable) => {
      const first = call(stoppable)
      others = [call(api), call(api.with({ signal: new AbortController().signal }))]
      return first
    }, api, came(1))
    const [one, other] = await Promise.all(others)
    assert.ok(one)
    assert.equal(one, other)
    assert.equal(server.came.length, answers.length)
  })

test('a client with a signal has the same settings, and shares what is kept', async (t) => {
  const { server, api } = await start(t, [{ ...GUILD, headers: { 'Cache-Control': 'max-age=300' } }, AT_A_LIMIT], { longestWait: 0, key: 'platform_secret_only-for-this-test' })
  const { signal } = new AbortController()
  const guild = await api.with({ signal }).guilds.get('one')
  assert.equal(await api.guilds.get('one'), guild)
  assert.equal(await api.with({ signal }).with({ signal }).guilds.get('one'), guild)
  assert.equal(server.came.length, 1)
  await assert.rejects(api.with({ signal }).players.get('one'), LimitError)
})

test('a signal still counts for a client that got another one', async (t) => {
  const { api, came } = await start(t, [AT_A_LIMIT])
  const other = new AbortController()
  await stops((api) => api.with({ signal: other.signal }).guilds.get('one'), api, came(1))
})

test('a browser that has no AbortSignal.any can ask and stop too', async (t) => {
  const { any } = AbortSignal
  t.after(() => { AbortSignal.any = any })
  Reflect.deleteProperty(AbortSignal, 'any')
  const { api, came } = await start(t, [GUILD, AT_A_LIMIT])
  await api.guilds.get('one')
  await stops((api) => api.guilds.get('two'), api, came(2))
})

test('a loop that follows captures needs a place', async (t) => {
  const { server, api } = await start(t, [])
  await assert.rejects(api.territories.follow(undefined!).next(), TypeError)
  assert.equal(server.came.length, 0)
})

test('with a signal that is already aborted nothing is asked, and nothing kept is given', async (t) => {
  const { server, api } = await start(t, [{ ...GUILD, headers: { 'Cache-Control': 'max-age=300' } }, MANIFEST, { text: '[]' }, { text: '[]' }])
  await api.guilds.get('one')
  await api.files.gear()
  await api.files.corrections()
  const reason = new Error('enough')
  const stopped = api.with({ signal: AbortSignal.abort(reason) })
  for (const call of [stopped.guilds.get('one'), stopped.guilds.get('two'), stopped.files.gear(), stopped.files.gear({ version: VERSION }), stopped.files.corrections()])
    await assert.rejects(call, reason)
  assert.equal(server.came.length, 4)
})

test('many calls can share one signal without a warning', async (t) => {
  const { api } = await start(t, Array.from({ length: 50 }, () => GUILD))
  const warnings: Error[] = []
  const warn = (warning: Error) => warnings.push(warning)
  process.on('warning', warn)
  t.after(() => process.off('warning', warn))
  const stoppable = api.with({ signal: new AbortController().signal })
  await Promise.all(Array.from({ length: 50 }, (_, guild) => stoppable.guilds.get(`${guild}`)))
  await sleep(5)
  assert.deepEqual(warnings, [])
})
