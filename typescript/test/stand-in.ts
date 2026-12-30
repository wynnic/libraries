import { createServer, type IncomingMessage, type ServerResponse } from 'node:http'
import type { AddressInfo } from 'node:net'

export type Place = 'api' | 'data' | 'elsewhere'
export type Answer = { status?: number; headers?: Record<string, string>; body?: unknown; text?: string; base64?: string; delay?: number; drop?: true }
export type ExpectedRequest = {
  to?: Place
  path: string
  query?: Record<string, string>
  headers?: Record<string, string | null>
  after?: number
  pause?: [from: number, to: number]
  answer: Answer
}

/** What Node sends when the library gives no name. */
const NAMELESS = 'node'

/** Listens at three addresses and answers the first request with the first answer, and so on. */
export async function standIn() {
  let expected: ExpectedRequest[] = []
  const came: Omit<ExpectedRequest, 'answer' | 'after' | 'pause'>[] = []
  /** Seconds between each request and the one before it. */
  const waits: number[] = []
  let last = performance.now()

  const listen = async (to: Place) => {
    const server = createServer((request, response) => {
      const next = expected[came.length]
      waits.push((performance.now() - last) / 1000)
      last = performance.now()
      came.push(describe(to, request, Object.keys(next?.headers ?? {})))
      const answer = next?.answer ?? { status: 500, text: 'The case has no answer for this request.' }
      setTimeout(() => give(response, answer), (answer.delay ?? 0) * 1000)
    })
    await new Promise<void>((done) => server.listen(0, '127.0.0.1', done))
    return { server, address: `http://127.0.0.1:${(server.address() as AddressInfo).port}` }
  }
  const api = await listen('api')
  const data = await listen('data')
  const elsewhere = await listen('elsewhere')

  return {
    api: api.address,
    data: data.address,
    elsewhere: elsewhere.address,
    came,
    waits,
    expect: (requests: ExpectedRequest[]) => { expected = requests },
    close: () => {
      for (const { server } of [api, data, elsewhere]) {
        server.close()
        server.closeAllConnections()
      }
    },
  }
}

function describe(to: Place, request: IncomingMessage, names: string[]) {
  const url = new URL(request.url ?? '/', 'http://stand-in')
  const header = (name: string) => {
    const value = request.headers[name.toLowerCase()] ?? null
    return name.toLowerCase() === 'user-agent' && value === NAMELESS ? null : value as string | null
  }
  return {
    to,
    path: url.pathname,
    query: Object.fromEntries(url.searchParams),
    headers: Object.fromEntries(names.map((name) => [name, header(name)])),
  }
}

function give(response: ServerResponse, { status = 200, headers, body, text, base64, drop }: Answer) {
  if (drop) return void response.destroy()
  response.writeHead(status, { ...(body !== undefined && { 'Content-Type': 'application/json' }), ...headers })
  response.end(base64 ? Buffer.from(base64, 'base64') : text ?? JSON.stringify(body))
}
