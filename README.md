# Libraries

Libraries for our API and data files, in TypeScript, Java and Python. Not released yet, and the name is a placeholder. This is not an official Wynncraft project.

TypeScript is the first one, and [its README](typescript/README.md) shows how to use it:

```ts
import { Client } from 'placeholder'

const api = new Client()
const map = await api.territories.now()
const guilds = await api.guilds.find({ prefix: 'Aeq' })
```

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
