import { readFileSync, writeFileSync } from 'node:fs'

type Schema = Record<string, any>
type Operation = { operationId: string; responses: Record<string, { content?: Record<string, { schema?: Schema }> }> }
type Description = { paths: Record<string, Record<string, Operation>>; components: { schemas: Record<string, Schema> } }

const DESCRIPTIONS = new URL('../../descriptions/', import.meta.url)
export const LIVE_TYPES = new URL('../src/live-types.ts', import.meta.url)

const REFERENCE = '#/components/schemas/'
/** These say more about a value, but don't change its type. */
const REMARKS = ['description', 'example', 'default', 'format', 'pattern', 'minLength', 'minimum', 'maximum', 'exclusiveMinimum']

/** One exported type for each schema, and for each answer. `answerNames` names the answers that the description doesn't. */
export function typesOf(description: Description, answerNames: Record<string, string>): string {
  const types = { ...description.components.schemas }
  for (const { operationId, responses } of Object.values(description.paths).flatMap((path) => Object.values(path))) {
    const answer = responses[200]?.content?.['application/json']?.schema
    if (!answer || answer.$ref) continue
    const name = answerNames[operationId]
    if (!name) throw new Error(`The answer of ${operationId} has no name`)
    if (types[name]) throw new Error(`Two types are called ${name}`)
    types[name] = answer
  }
  return Object.entries(types)
    .map(([name, schema]) => `${comment(schema, '')}export type ${name} = ${typeOf(schema, name, '')}\n`)
    .join('\n')
}

/** `where` is only for the message when we have to stop. */
function typeOf(schema: Schema, where: string, indent: string): string {
  if ('$ref' in schema) {
    allowOnly(schema, where, '$ref')
    if (!schema.$ref.startsWith(REFERENCE)) throw new Error(`${where}: unknown reference ${schema.$ref}`)
    return schema.$ref.slice(REFERENCE.length)
  }
  if ('anyOf' in schema) {
    allowOnly(schema, where, 'anyOf')
    return schema.anyOf.map((option: Schema) => typeOf(option, where, indent)).join(' | ')
  }
  if (Array.isArray(schema.type)) return schema.type.map((type) => typeOf({ ...schema, type }, where, indent)).join(' | ')

  switch (schema.type) {
    case 'string':
      // New values can appear at any time, so a list of them stays plain text.
      allowOnly(schema, where, 'type', 'enum')
      return 'string'
    case 'integer':
    case 'number':
      allowOnly(schema, where, 'type')
      return 'number'
    case 'boolean':
    case 'null':
      allowOnly(schema, where, 'type')
      return schema.type
    case 'array':
      allowOnly(schema, where, 'type', 'items')
      return `Array<${typeOf(schema.items, `${where}[]`, indent)}>`
    case 'object':
      return schema.properties ? withFields(schema, where, indent) : withAnyKeys(schema, where, indent)
    default:
      throw new Error(`${where}: unknown kind of schema ${JSON.stringify(schema)}`)
  }
}

function withFields(schema: Schema, where: string, indent: string): string {
  allowOnly(schema, where, 'type', 'properties', 'required')
  const inner = `${indent}  `
  const fields = Object.entries<Schema>(schema.properties).map(([name, field]) => {
    const optional = schema.required?.includes(name) ? '' : '?'
    return `${comment(field, inner)}${inner}${name}${optional}: ${typeOf(field, `${where}.${name}`, inner)}\n`
  })
  return `{\n${fields.join('')}${indent}}`
}

function withAnyKeys(schema: Schema, where: string, indent: string): string {
  allowOnly(schema, where, 'type', 'additionalProperties', 'propertyNames')
  return `Record<string, ${typeOf(schema.additionalProperties ?? {}, `${where}{}`, indent)}>`
}

function allowOnly(schema: Schema, where: string, ...keywords: string[]) {
  const unknown = Object.keys(schema).filter((keyword) => !keywords.includes(keyword) && !REMARKS.includes(keyword))
  if (unknown.length) throw new Error(`${where}: this writer doesn't know ${unknown.join(', ')} here`)
}

/** The explanation can also be at one of the options, as it is for `Territory.exact`. */
function comment(schema: Schema, indent: string): string {
  const text = schema.description ?? schema.anyOf?.find((option: Schema) => option.description)?.description
  return text ? `${indent}/** ${text.replaceAll('*/', '*\\/').replaceAll('\n', `\n${indent} * `)} */\n` : ''
}

export function liveTypes(): string {
  const read = (file: string) => JSON.parse(readFileSync(new URL(file, DESCRIPTIONS), 'utf8'))
  return `// Written by "npm run types" from descriptions/api.json. Don't change it by hand.\n\n${typesOf(read('api.json'), read('answer-names.json'))}`
}

if (import.meta.main) writeFileSync(LIVE_TYPES, liveTypes())
