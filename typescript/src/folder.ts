export type Folder = {
  /** Undefined when it isn't there. */
  read(path: string): Promise<Uint8Array<ArrayBuffer> | undefined>
  write(path: string, bytes: Uint8Array): Promise<void>
}

type FileSystem = {
  readFile(path: string): Promise<Uint8Array<ArrayBuffer>>
  writeFile(path: string, bytes: Uint8Array): Promise<void>
  mkdir(path: string, options: { recursive: true }): Promise<unknown>
  rename(from: string, to: string): Promise<void>
  rm(path: string, options: { force: true }): Promise<void>
}

/** Node's file system, without an import that a browser bundle would trip over. */
export function folderAt(root: string): Folder {
  const found: FileSystem | undefined = (globalThis as any).process?.getBuiltinModule?.('node:fs/promises')
  if (!found) throw new TypeError('A folder needs Node or something like it. Leave `folder` out here')
  const fs = found

  return {
    async read(path) {
      return fs.readFile(`${root}/${path}`).catch(() => undefined)
    },
    // Written beside the target and then renamed, so another program never reads half a file.
    async write(path, bytes) {
      const target = `${root}/${path}`
      const unfinished = `${target}.${crypto.randomUUID()}.unfinished`
      try {
        await fs.mkdir(target.slice(0, target.lastIndexOf('/')), { recursive: true })
        await fs.writeFile(unfinished, bytes)
        await fs.rename(unfinished, target)
      } catch {
        // The answer is good all the same. A folder that can't be written only means that it is fetched again.
        await fs.rm(unfinished, { force: true }).catch(() => undefined)
      }
    },
  }
}
