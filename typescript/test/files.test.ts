import assert from 'node:assert/strict'
import { createHash } from 'node:crypto'
import { mkdtemp, readdir, readFile, rm, writeFile } from 'node:fs/promises'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { test, type TestContext } from 'node:test'
import { Client } from '../src/index.ts'
import { standIn } from './stand-in.ts'

const DESCRIPTION = new URL('../../descriptions/data.json', import.meta.url)
const VERSION = '1.0-aaaaaaaa'
const sha256 = (text: string) => createHash('sha256').update(text).digest('hex')
const manifest = (...files: string[]) => ({
  headers: { 'Cache-Control': 'max-age=300' },
  body: { current: VERSION, files: files.map((file) => ({ path: `${VERSION}/${file}`, sha256: sha256('[]') })) },
})

async function start(t: TestContext) {
  const server = await standIn()
  const folder = await mkdtemp(join(tmpdir(), 'files-'))
  t.after(async () => {
    server.close()
    await rm(folder, { recursive: true })
  })
  return { server, folder, client: () => new Client({ dataAddress: server.data, folder }) }
}

test('every published data file has a method', async (t) => {
  const { paths } = JSON.parse(await readFile(DESCRIPTION, 'utf8'))
  const published = Object.keys(paths).filter((path) => !/\/manifest\.json$|^\/index\.json$|^\/months\//.test(path))
  const named: Record<string, string> = { pools: 'lootPools', 'history-before-wynn-2': 'historyBeforeWynn2' }
  const server = await standIn()
  t.after(server.close)

  for (const path of published) {
    const [, dataset] = path.split('/') as [string, string]
    const file = path.split('/').at(-1)!.replace('.json', '')
    const method = (named[file] ?? file.replace(/-(\w)/g, (_, first: string) => first.toUpperCase()))
    const asked = path.replace('{version}', VERSION)
    const requests = [...(path.includes('{version}') ? [{ path: `/${dataset}/v1/manifest.json`, answer: manifest(`${file}.json`) }] : []), { path: asked, answer: { text: '[]' } }]
    server.expect([...server.came.map(() => ({ path: '', answer: {} })), ...requests])
    const files = new Client({ dataAddress: server.data }).files as any
    assert.ok(files[method], `${path} has no method`)
    assert.deepEqual(await files[method](...(method === 'changelog' ? [dataset] : [])), [], path)
    assert.equal(server.came.at(-1)!.path, asked)
  }
})

test('two programs can share a folder, and a damaged file in it is fetched again', async (t) => {
  const { server, folder, client } = await start(t)
  const answers = [
    { path: '/items/v1/manifest.json', answer: manifest('gear.json') },
    { path: `/items/v1/${VERSION}/gear.json`, answer: { text: '[]', delay: 0.05 } },
  ]
  server.expect([answers[0]!, answers[0]!, answers[1]!, answers[1]!, ...answers])
  assert.deepEqual(await Promise.all([client().files.gear(), client().files.gear()]), [[], []])

  const left = await readdir(folder, { recursive: true })
  assert.deepEqual(left.filter((name) => name.includes('unfinished')), [])
  await writeFile(join(folder, 'items/v1', VERSION, 'gear.json'), '[{"id":')

  assert.deepEqual(await client().files.gear(), [])
  assert.equal(server.came.length, 6)
})

test('a version that is no version is refused before anything is asked', async () => {
  await assert.rejects(new Client().files.gear({ version: '../..' }), TypeError)
})
