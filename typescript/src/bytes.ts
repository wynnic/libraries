export async function sha256(bytes: ArrayBuffer | Uint8Array<ArrayBuffer>) {
  const digest = await crypto.subtle.digest('SHA-256', bytes)
  return Array.from(new Uint8Array(digest), (byte) => byte.toString(16).padStart(2, '0')).join('')
}

const PNG = [0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]

export function pngOf(body: ArrayBuffer) {
  const bytes = new Uint8Array(body)
  if (!PNG.every((byte, at) => bytes[at] === byte)) throw new Error("It isn't a PNG")
  return bytes
}

export async function textOf(name: string, body: ArrayBuffer): Promise<string> {
  if (!name.endsWith('.gz')) return new TextDecoder().decode(body)
  return new Response(new Blob([body]).stream().pipeThrough(new DecompressionStream('gzip'))).text()
}
