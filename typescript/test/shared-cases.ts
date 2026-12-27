import { readdirSync, readFileSync } from 'node:fs'
import type { ExpectedRequest } from './stand-in.ts'

const CASES = new URL('../../cases/', import.meta.url)

export const caseFiles = readdirSync(CASES).filter((file) => file.endsWith('.json')).map((file) => ({ file, text: readFileSync(new URL(file, CASES), 'utf8') }))

const requestsIn = (text: string): ExpectedRequest[] => JSON.parse(text).requests ?? []

/** Every request in the cases that gets an ordinary answer. */
export const answered = caseFiles
  .flatMap(({ text }) => requestsIn(text))
  .filter(({ to = 'api', answer }) => to === 'api' && !answer.drop && (answer.status ?? 200) === 200)
