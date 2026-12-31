import assert from 'node:assert/strict'
import { test } from 'node:test'
import { Client } from '../src/index.ts'
import { standIn } from './stand-in.ts'

test('100 answers are kept. One more pushes out the oldest', async (t) => {
  const server = await standIn()
  t.after(server.close)
  const answer = { headers: { 'Cache-Control': 'max-age=300' }, body: { data: {} } }
  server.expect(Array.from({ length: 102 }, () => ({ path: '', answer })))
  const api = new Client({ apiAddress: server.api })

  for (let guild = 1; guild <= 101; guild++) await api.guilds.get(`${guild}`)
  await api.guilds.get('2')
  assert.equal(server.came.length, 101)
  await api.guilds.get('1')
  assert.equal(server.came.length, 102)
})

test('a picture of a player is not kept, and pushes out nothing', async (t) => {
  const server = await standIn()
  t.after(server.close)
  const headers = { 'Cache-Control': 'max-age=300' }
  const picture = { headers, base64: 'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAIAAACQd1PeAAAADElEQVR4nGP438AAAAQBAYDFKhhdAAAAAElFTkSuQmCC' }
  server.expect([...Array.from({ length: 100 }, () => ({ path: '', answer: { headers, body: { data: {} } } })), { path: '', answer: picture }])
  const api = new Client({ apiAddress: server.api, key: 'platform_secret_only-for-this-test' })

  for (let guild = 1; guild <= 100; guild++) await api.guilds.get(`${guild}`)
  await api.playerPictures.get('one')
  await api.guilds.get('1')
  assert.equal(server.came.length, 101)
})

test('a time that is no number of seconds, or looks like milliseconds, is refused', () => {
  for (const settings of [{ longestWait: -1 }, { longestWait: NaN }, { longestWait: 60_000 }, { timeout: 0 }, { moreTries: 3 }, { moreTries: 0.5 }, { timeout: 30_000 }])
    assert.throws(() => new Client(settings), RangeError)
})
