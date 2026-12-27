import { API_ADDRESS, LIBRARY } from './about.ts'
import { ApiError, NoAnswerError } from './errors.ts'
import type { Problem } from './live-types.ts'

export type Settings = {
  /** A key of your project. Open data needs none. Never put a secret key in a web page. */
  key?: string
  /** The name of your program, such as `my-bot/1.0`. We see it in each request, except from web pages. */
  program?: string
  /** Where the API is. You only need this for an API of your own. */
  apiAddress?: string
}

export type Get = <Answer>(path: string, query?: Record<string, string | undefined>) => Promise<Answer>

const inBrowser = () => 'document' in globalThis || 'importScripts' in globalThis

export function requests({ key, program, apiAddress = API_ADDRESS }: Settings): Get {
  const headers = headersFor(key, program)
  const base = apiAddress.replace(/\/$/, '')

  return async <Answer>(path: string, query: Record<string, string | undefined> = {}) => {
    const url = new URL(base + path)
    for (const [name, value] of Object.entries(query)) if (value !== undefined) url.searchParams.set(name, value)

    let response: Response
    let text: string
    try {
      // When an address redirects to another one, fetch leaves out the key by itself.
      response = await fetch(url, { headers })
      text = await response.text()
    } catch (cause) {
      throw new NoAnswerError(`No answer from ${url}`, { cause })
    }
    if (!response.ok) throw problemIn(response, text)
    try {
      return JSON.parse(text) as Answer
    } catch (cause) {
      throw new NoAnswerError(`The answer from ${url} is not JSON`, { cause })
    }
  }
}

function headersFor(key?: string, program?: string): Record<string, string> {
  // fetch would refuse these too, but its error shows the whole header with the key.
  if (key && !/^[\x21-\x7e]+$/.test(key)) throw new TypeError('The key has a space, a line break or another character that no key has')
  if (program && !/^[\x20-\x7e]+$/.test(program)) throw new TypeError('The name of the program can only have plain ASCII characters')

  const headers: Record<string, string> = {}
  if (key) headers.Authorization = `Bearer ${key}`
  if (!inBrowser()) headers['User-Agent'] = program ? `${LIBRARY} ${program}` : LIBRARY
  else if (key && !key.includes('_public_')) throw new TypeError('A secret key in a web page can be read by every visitor. Keep it on your server')
  return headers
}

function problemIn(response: Response, text: string): ApiError {
  let problem: Partial<Problem> | null = null
  try {
    problem = JSON.parse(text)
  } catch {
    // Something in front of the API answered, with a page of its own.
  }
  return new ApiError({
    type: problem?.type ?? 'about:blank',
    status: response.status,
    detail: problem?.detail ?? `The API answered with status ${response.status}.`,
    requestId: problem?.requestId ?? response.headers.get('X-Request-Id'),
  })
}
