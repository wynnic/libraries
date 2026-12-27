# Libraries

Libraries for our API and data files, in TypeScript, Java and Python. Not released yet, and the name is a placeholder. This is not an official Wynncraft project.

TypeScript, Java and Python can read all open data. The READMEs for [TypeScript](typescript/README.md), [Java](java/README.md) and [Python](python/README.md) show how.

```ts
import { Client } from 'placeholder'

const api = new Client()
const map = await api.territories.now()
const guilds = await api.guilds.find({ prefix: 'Aeq' })
```

```python
from placeholder import Client

api = Client()
territories = api.territories.now()
guilds = api.guilds.find(prefix="Aeq")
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
| `python` | The library for Python 3.11 and newer, with nothing but the standard library. It has a plain client and one for `async` |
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

For Python you need [uv](https://docs.astral.sh/uv/), which fetches the rest.

```sh
cd python
uv run mypy                              # types
uv run python -m unittest discover tests # tests
uv run scripts/write_types.py            # writes live.py, data.py and the async client again after a change in descriptions, _client.py or _files.py
```

The oldest Python that has to work is the oldest one that [still gets security fixes](https://devguide.python.org/versions/) on the day of a release. It is in `pyproject.toml` twice, `scripts/write_types.py`, `python/README.md`, the table above and the workflow.

**The placeholder name** is in `typescript/package.json`, its lock file, `typescript/src/about.ts`, and the examples in the READMEs. `about.ts` also has the addresses of the API and of the data files. For Java it is in `java/settings.gradle.kts`, `About.java`, `fabric.mod.json` and the name of the package, which is also in `java/build.gradle.kts`, `WriteTypes.java` and the folders. For Python it is in `python/pyproject.toml`, its lock file, `_about.py`, both `scripts`, the names of the threads in `_send.py` and `_background.py`, the tests, and the folder of the package. In `cases`, keys start with `platform_`, which will change too.
