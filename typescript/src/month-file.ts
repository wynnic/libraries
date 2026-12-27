/** Stops at a page in HTML that something in between can send. Otherwise it would be kept like a file. */
export function packedOrText(name: string, body: ArrayBuffer): ArrayBuffer {
  const [first, second] = new Uint8Array(body)
  const fits = name.endsWith('.gz') ? first === 0x1f && second === 0x8b : first !== '<'.charCodeAt(0)
  if (!fits) throw new Error(`This is not ${name}`)
  return body
}

export async function textOf(name: string, body: ArrayBuffer): Promise<string> {
  if (!name.endsWith('.gz')) return new TextDecoder().decode(body)
  return new Response(new Blob([body]).stream().pipeThrough(new DecompressionStream('gzip'))).text()
}
