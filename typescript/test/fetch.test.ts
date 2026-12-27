import assert from 'node:assert/strict'
import { test } from 'node:test'
import { Client } from '../src/index.ts'

test('a fetch of your own sends every request, and a time can be a Date', async () => {
  const sent: string[] = []
  const api = new Client({
    apiAddress: 'https://api.example',
    fetch: async (url) => {
      sent.push(url)
      return url.endsWith('.csv') ? new Response('dataset\n') : Response.json({ data: [], next: null })
    },
  })
  const time = new Date('2026-12-25T18:00:00Z')

  await api.territories.at(time)
  for await (const _ of api.territories.changes({ from: time })) assert.fail()
  await api.months.file('2026-12', 1, 'coverage.csv')

  assert.deepEqual(sent, [
    'https://api.example/territories/v1?at=2026-12-25T18%3A00%3A00.000Z',
    'https://api.example/territories/v1/changes?from=2026-12-25T18%3A00%3A00.000Z&limit=1000',
    'https://api.example/months/v1/2026-12/1/coverage.csv',
  ])
})
