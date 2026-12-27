import { API_ADDRESS, LIBRARY } from './about.ts'
import { asker, inBrowser, type Patience } from './ask.ts'
import { NoAnswerError } from './errors.ts'

export type Settings = Patience & {
  /** A key of your project. Open data needs none. Never put a secret key in a web page. */
  key?: string
  /** The name of your program, such as `my-bot/1.0`. We see it in each request, except from web pages. */
  program?: string
  /** Where the API is. You only need this for an API of your own. */
  apiAddress?: string
  /** Where the data files are. */
  dataAddress?: string
  /** A folder where data files are kept too, for after a restart or when their address doesn't answer. Not in web pages. */
  folder?: string
}

export type Get = <Answer>(path: string, query?: Record<string, string | undefined>) => Promise<Answer>

export function requests({ key, program, apiAddress = API_ADDRESS, ...patience }: Settings): Get {
  const ask = asker(headersFor(key, program), patience)
  const base = apiAddress.replace(/\/$/, '')

  return async <Answer>(path: string, query: Record<string, string | undefined> = {}) => {
    const url = new URL(base + path)
    for (const [name, value] of Object.entries(query)) if (value !== undefined) url.searchParams.set(name, value)
    return ask(url.href, (body) => {
      try {
        return JSON.parse(new TextDecoder().decode(body)) as Answer
      } catch (cause) {
        throw new NoAnswerError(`The answer from ${url} is not JSON`, { cause })
      }
    })
  }
}

export function headersFor(key?: string, program?: string): Record<string, string> {
  // fetch would refuse these too, but its error shows the whole header with the key.
  if (key && !/^[\x21-\x7e]+$/.test(key)) throw new TypeError('The key has a space, a line break or another character that no key has')
  if (program && !/^[\x20-\x7e]+$/.test(program)) throw new TypeError('The name of the program can only have plain ASCII characters')

  const headers: Record<string, string> = {}
  if (key) headers.Authorization = `Bearer ${key}`
  if (!inBrowser()) headers['User-Agent'] = program ? `${LIBRARY} ${program}` : LIBRARY
  else if (key && !key.includes('_public_')) throw new TypeError('A secret key in a web page can be read by every visitor. Keep it on your server')
  return headers
}
