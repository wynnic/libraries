// Loaded before an example of the README. The API then answers as it does in the shared cases, and nothing goes out.
import { isDeepStrictEqual } from 'node:util'
import { caseFiles } from './shared-cases.ts'
import type { ExpectedRequest } from './stand-in.ts'

const cases: { requests?: ExpectedRequest[]; calls?: object[] }[] = caseFiles.map(({ text }) => JSON.parse(text))
const goesWell = ({ calls = [] }: (typeof cases)[number]) => calls.flat().every((call) => !('fails' in call))
const requests = [...cases.filter(goesWell), ...cases.filter((one) => !goesWell(one))].flatMap(({ requests = [] }) => requests)
// An example gets an ordinary answer where a case has one, and not the busy one before it.
requests.sort((one, other) => Number((one.answer.status ?? 200) !== 200) - Number((other.answer.status ?? 200) !== 200))

globalThis.fetch = async (input) => {
  const { pathname, searchParams } = new URL(`${input}`)
  const request = requests.find(({ path, query = {} }) => path === pathname && isDeepStrictEqual(query, Object.fromEntries(searchParams)))
  if (!request) throw new Error(`No case has ${input}`)
  const { status = 200, body, text, base64 } = request.answer
  if (base64 !== undefined) return new Response(Buffer.from(base64, 'base64'), { status })
  return text === undefined ? Response.json(body, { status }) : new Response(text, { status })
}
