# Libraries

Libraries for our API and data files, in TypeScript, Java and Python. Not released yet, and the name is a placeholder. This is not an official Wynncraft project.

TypeScript and Java can read all open data. [The README for TypeScript](typescript/README.md) and [the one for Java](java/README.md) show how.

```ts
import { Client } from 'placeholder'

const api = new Client()
const map = await api.territories.now()
const guilds = await api.guilds.find({ prefix: 'Aeq' })
```

```java
import placeholder.*;

var api = new Client();
api.guilds().find(new GuildSearch().prefix("Aeq")).thenAccept(guilds -> System.out.println(guilds));
```

## What is where

| Folder | What it has |
|---|---|
| `typescript` | The library for TypeScript and JavaScript |
| `java` | The library for Java 17 and newer. It needs Gson 2.10.1 or newer, and no call holds up the thread that makes it |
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

For Java you need a JDK, 17 or newer.

```sh
cd java
./gradlew check    # types and tests, with the oldest and the newest Gson
./gradlew types    # writes Live.java and Data.java again after a change in descriptions
```

**The placeholder name** is in `typescript/package.json`, its lock file, `typescript/src/about.ts`, and the examples in the READMEs. `about.ts` also has the addresses of the API and of the data files. For Java it is in `java/settings.gradle.kts`, `About.java`, `fabric.mod.json` and the name of the package, which is also in `java/build.gradle.kts`, `WriteTypes.java` and the folders. In `cases`, keys start with `platform_`, which will change too.
