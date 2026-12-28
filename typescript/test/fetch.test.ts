import assert from 'node:assert/strict'
import { createHash } from 'node:crypto'
import { test } from 'node:test'
import { Client } from '../src/index.ts'

const sha256 = (text: string) => createHash('sha256').update(text).digest('hex')

test('a fetch of your own sends every request, and a time can be a Date', async () => {
  const sent: string[] = []
  const api = new Client({
    apiAddress: 'https://api.example',
    dataAddress: 'https://data.example',
    fetch: async (url) => {
      sent.push(url)
      if (url.endsWith('.csv')) return new Response('dataset\n')
      return Response.json(url.endsWith('manifest.json') ? { files: [{ path: '/months/v1/2026-12/1/coverage.csv', sha256: sha256('dataset\n') }] } : { data: [], next: null })
    },
  })
  const time = new Date('2026-12-25T18:00:00Z')

  await api.territories.at(time)
  for await (const _ of api.territories.changes({ from: time })) assert.fail()
  await api.months.file('2026-12', 1, 'coverage.csv')
  await api.files.corrections()

  assert.deepEqual(sent, [
    'https://api.example/territories/v1?at=2026-12-25T18%3A00%3A00.000Z',
    'https://api.example/territories/v1/changes?from=2026-12-25T18%3A00%3A00.000Z&limit=1000',
    'https://data.example/months/v1/2026-12/1/manifest.json',
    'https://data.example/months/v1/2026-12/1/coverage.csv',
    'https://data.example/corrections.json',
  ])
})

test('in a web page, the browser stores nothing that was asked with a key', async (t) => {
  Object.assign(globalThis, { document: {} })
  t.after(() => { Reflect.deleteProperty(globalThis, 'document') })
  const stores: unknown[] = []
  const fetch = async (_: string, request: RequestInit) => (stores.push(request.cache), Response.json({ data: {} }))

  await new Client({ fetch, key: 'platform_public_only-for-this-test' }).players.get('one')
  await new Client({ fetch }).guilds.get('one')

  assert.deepEqual(stores, ['no-store', 'no-cache'])
})
