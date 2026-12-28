import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { test } from 'node:test'
import { answered } from './shared-cases.ts'

type Operation = { operationId: string; security?: object[]; parameters?: { in: string; name: string }[] }
const { paths }: { paths: Record<string, Record<string, Operation>> } = JSON.parse(readFileSync(new URL('../../descriptions/api.json', import.meta.url), 'utf8'))

// The runner makes every request in a case with a method of the library. So a dataset that is in a case has a method.
for (const [path, operations] of Object.entries(paths))
  for (const { operationId, security, parameters = [] } of Object.values(operations)) {
    // What needs a key is only named so far, and doesn't fail. Take `todo` away to make it fail.
    const todo = security && 'needs a key, and has no method yet'
    test(`${path} has a method, and a case with all that it can be asked for`, { todo }, () => {
      const asked = answered.filter((request) => operationOf(request.path) === operationId)
      assert.ok(asked.length, 'No case reads it')
      const used = new Set(asked.flatMap(({ query = {} }) => Object.keys(query)))
      assert.deepEqual(parameters.filter((one) => one.in === 'query' && !used.has(one.name)).map(({ name }) => name), [])
    })
  }

/** An address without a part to fill in wins, as at the API. */
function operationOf(asked: string) {
  const fitting = Object.keys(paths).filter((path) => new RegExp(`^${path.replaceAll(/\{\w+\}/g, '[^/]+')}$`).test(asked))
  const best = fitting.sort((one, other) => one.split('{').length - other.split('{').length)[0]
  return best && paths[best]?.get?.operationId
}
