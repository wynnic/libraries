import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { test } from 'node:test'
import { DATA_TYPES, dataTypes, LIVE_TYPES, liveTypes, typesOf } from '../scripts/write-types.ts'

const describing = (Thing: object) => ({ paths: {}, components: { schemas: { Thing } } })

test('the committed types are what the description gives. If not, run "npm run types"', () => {
  assert.equal(readFileSync(LIVE_TYPES, 'utf8'), liveTypes())
  assert.equal(readFileSync(DATA_TYPES, 'utf8'), dataTypes())
})

test('a value that can be anything is unknown in the data files', () => {
  assert.match(typesOf(describing({ description: 'Anything' }), true), /export type Thing = unknown\n/)
})

test('values that can grow are plain text', () => {
  assert.match(typesOf(describing({ type: 'string', enum: ['sell', 'buy'], 'x-extensible-enum': true })), /export type Thing = string\n/)
  assert.match(typesOf(describing({ type: ['string', 'null'], enum: ['sell', null] })), /export type Thing = string \| null\n/)
})

for (const [what, schema] of Object.entries({
  'a type': { type: 'tuple' },
  'no type': { description: 'Anything' },
  'a keyword': { type: 'object', properties: { inside: { oneOf: [{ type: 'string' }] } } },
  'a mixture': { anyOf: [{ type: 'string' }], properties: {} },
  'a reference to elsewhere': { $ref: 'https://example.com/schema.json' },
}))
  test(`the writer stops at ${what} that it doesn't know`, () => {
    assert.throws(() => typesOf(describing(schema)), /Thing/)
  })

test('the writer stops at an answer without a name', () => {
  const answer = { content: { 'application/json': { schema: { type: 'object', properties: {} } } } }
  const description = { paths: { '/new/v1': { get: { operationId: 'getNew', responses: { 200: answer } } } }, components: { schemas: {} } }
  assert.throws(() => typesOf(description), /getNew/)
})
