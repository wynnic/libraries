import assert from 'node:assert/strict'
import { execFileSync } from 'node:child_process'
import { mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs'
import { after, test } from 'node:test'
import { fileURLToPath } from 'node:url'
import { Client } from '../src/index.ts'

const readme = readFileSync(new URL('../README.md', import.meta.url), 'utf8')
const examples = [...readme.matchAll(/```ts\n(.+?)```(?:\n\n```text\n(.+?)```)?/gs)].map(([, code = '', output]) => ({ code, output }))

// Inside the package, so that its own name leads to what "npm run build" made.
const build = fileURLToPath(new URL('../build/', import.meta.url))
mkdirSync(build, { recursive: true })
const folder = mkdtempSync(`${build}readme-`)
after(() => rmSync(folder, { recursive: true }))
const run = (...options: string[]) => execFileSync(process.execPath, options, { cwd: folder, encoding: 'utf8' })

test('the README has examples and fewer than 100 lines', () => {
  assert.ok(examples.length)
  assert.ok(readme.trimEnd().split('\n').length < 100)
})

for (const [index, { code, output }] of examples.entries())
  test(`example ${index + 1} of the README has the right types and output`, () => {
    const file = `example-${index + 1}.ts`
    writeFileSync(`${folder}/${file}`, code)
    run(fileURLToPath(new URL('../node_modules/typescript/bin/tsc', import.meta.url)), '--ignoreConfig', '--noEmit', '--strict', '--module', 'nodenext', '--target', 'es2022', '--types', 'node', file)

    const program = ['--import', new URL('answer-from-cases.ts', import.meta.url).href, file]
    run(...program)
    // Run again, because one example goes on where it stopped.
    const printed = run(...program)
    if (output) assert.equal(printed, output)
  })

test('the README lists every method', () => {
  const missing = Object.entries(new Client()).flatMap(([subject, methods]) =>
    Object.getOwnPropertyNames(Object.getPrototypeOf(methods))
      .filter((method) => method !== 'constructor' && !readme.includes(`\`${subject}.${method}(`))
      .map((method) => `${subject}.${method}`))
  assert.deepEqual(missing, [])
})
