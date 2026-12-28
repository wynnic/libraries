/** Asks the real API and the real files a few times, without a key. It runs once a day and is no part of the checks. */
import assert from 'node:assert/strict'
import { test } from 'node:test'
import { Client } from '../src/index.ts'

const api = new Client()

test('the territories, and a guild that holds one', async () => {
  const { data, since } = await api.territories.now()
  assert.ok(since)
  const { name, guild } = data.find((territory) => territory.guild)!
  assert.ok(name)
  assert.equal((await api.guilds.get(guild!.uuid)).uuid, guild!.uuid)
})

test('two captures', async () => {
  const captures = []
  for await (const { at, territory } of api.territories.changes({ limit: 2 })) captures.push(at, territory)
  assert.equal(captures.filter(Boolean).length, 4)
})

test('the worlds', async () => {
  const { data } = await api.worlds.now()
  assert.equal(typeof data[0]!.name, 'string')
  assert.equal(typeof data[0]!.visible, 'number')
})

test('a data file that fits its manifest', async () => {
  const [speed] = await api.files.attackSpeeds()
  assert.equal(typeof speed!.id, 'string')
  assert.equal(typeof speed!.hitsPerSecond, 'number')
})
