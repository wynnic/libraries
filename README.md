# Libraries

Libraries for our API and data files, in TypeScript, Java and Python. Not released yet, and the name is a placeholder. This is not an official Wynncraft project.

TypeScript is the first one. It has the territories and guilds so far:

```ts
import { Client } from 'placeholder'

const api = new Client()
const map = await api.territories.now()
const guilds = await api.guilds.find({ prefix: 'Aeq' })
```

Make one client and use it everywhere. You can call it as often as you like:

- **It keeps answers** in memory for as long as the API says, and then only asks whether something changed. Everybody who asks gets the same object, so make a copy before you change one.
- **It waits at a limit** as long as the API says, up to 60 seconds in all for one call. If the API asks for more, you get a `LimitError` at once, with the `seconds` to wait. `new Client({ longestWait: 5 })` changes that, and 0 means never.
- **It tries again** up to two times after a lost connection or when the API is down for a moment. A try without an answer ends after 30 seconds, which `timeout` changes.

## What is where

| Folder | What it has |
|---|---|
| `typescript` | The library for TypeScript and JavaScript |
| `cases` | [Shared cases](cases/README.md) that every language is tested with |
| `descriptions` | Copies of the descriptions of the API and of the data files (`data.json`), from which the types are written. `answer-names.json` names the answers that have no name in it yet |

## Work on it

You need Node.js 26.

```sh
cd typescript
npm ci
npm run check    # types, tests and build
npm run types    # writes the types in src again after a change in descriptions
```

**The placeholder name** is in `typescript/package.json`, its lock file, `typescript/src/about.ts`, and the examples in the READMEs. `about.ts` also has the address of the API. In `cases`, keys start with `platform_`, which will change too.
