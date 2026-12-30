<img src="logo.png" alt="Wynnic" width="203">

# Wynnic libraries

Libraries for our API and data files, in TypeScript, Java and Python. They are on npm as `wynnic`, on Maven Central as `com.wynnic:wynnic`, and on PyPI as `wynnic`. Wynnic is an unofficial community project. It isn't made or run by Wynncraft.

TypeScript, Java and Python can read all open data, and with a key also look up players and guild members. The READMEs for [TypeScript](typescript/README.md), [Java](java/README.md) and [Python](python/README.md) show how.

```ts
import { Client } from 'wynnic'

const api = new Client()
const map = await api.territories.now()
const guilds = await api.guilds.find({ prefix: 'Aeq' })
```

```java
import com.wynnic.*;

var api = new Client();
api.guilds().find(new GuildSearch().prefix("Aeq")).thenAccept(guilds -> System.out.println(guilds));
```

```python
from wynnic import Client

api = Client()
territories = api.territories.now()
guilds = api.guilds.find(prefix="Aeq")
```

## What is where

| Folder | What it has |
|---|---|
| `typescript` | The library for TypeScript and JavaScript, for web pages and for Node.js 22.18 and newer |
| `java` | The library for Java 17 and newer. It needs Gson 2.10 or newer, and no call holds up the thread that makes it |
| `python` | The library for Python 3.11 and newer, with nothing but the standard library. It has a plain client and one for `async` |
| `scripts` | What a [release](RELEASING.md) needs, and what fetches the descriptions |
| `cases` | [Shared cases](cases/README.md) that every language is tested with |
| `COMPATIBILITY.md` | [What a new version can change](COMPATIBILITY.md), and when old versions of Node.js, Python, Java and Gson are dropped |
| `descriptions` | Copies of the descriptions of the API and of the data files (`data.json`), from which the types are written. Every name of a type comes from there. Examples and the introductions are left out |

## Work on it

You need Node.js 22.18 or newer.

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

The oldest Python that has to work is the oldest one that [still gets security fixes](https://devguide.python.org/versions/) on the day of a release. It is in `pyproject.toml` twice, `scripts/write_types.py`, `python/README.md`, `COMPATIBILITY.md`, the table above, `checks.yml` and `release-pypi.yml`. The oldest Node.js follows the same rule, with [its own dates](https://nodejs.org/en/about/previous-releases). It is in `typescript/package.json`, `typescript/README.md`, `COMPATIBILITY.md`, `checks.yml` and twice in this file.

A pull request only tests the libraries that it changes. `checks.yml` says which files outside a library's folder count for it too. If a library starts to use another one, add it there.

## Keep up with the API

Two jobs run every day, and by hand under "Actions". Neither merges or releases anything.

| Job | What it does |
|---|---|
| New descriptions | Fetches both descriptions, writes the types of every language again, and opens a pull request if something changed. It lists what is new, changed or gone |
| Real API | Uses each library against the real API and files, without a key |

- **The checks fail** if the types aren't what the descriptions give, or if a dataset or a data file has no method yet. They name it. Add the method in the branch of that pull request: the job adds to the branch and keeps your commits.
- **If something is gone,** the pull request begins with a warning. Usually an older API is running then. Leave it open until the new one runs. If you close it, it comes again the next day.
- **A new language** adds its own step to `descriptions.yml` and its own job to `real-api.yml` and `checks.yml`.

The same by hand:

```sh
python3 scripts/descriptions.py              # the API's address and that of the data files can follow, such as file:///tmp/api.json
(cd typescript && npm run real)
(cd java && ./gradlew real)
(cd python && uv run tests/real.py)
```

**What a person has to do:**

1. Once, in the organisation's settings, and then in the repository's: Actions, General, "Allow GitHub Actions to create and approve pull requests". It is off in a new organisation. The job needs no other token.
2. Each time the job opens or updates its pull request, [choose "Approve workflows to run"](https://docs.github.com/en/actions/concepts/security/github_token#when-github_token-triggers-workflow-runs) in it. Until then its checks don't start.
3. Once, in your own [notification settings](https://github.com/settings/notifications), under "Actions", choose email and "Only notify for failed workflows". GitHub tells [only one person](https://docs.github.com/en/actions/concepts/workflows-and-actions/notifications-for-workflow-runs) about a scheduled job: whoever last changed its `cron` line, or whoever last switched the job off and on again under "Actions". So the maintainer who wants to hear of it does that with both jobs.
4. Once, watch the repository's pull requests, to hear about new types.

In a public repository, GitHub stops scheduled jobs after 60 days without activity. Switch them on again under "Actions".

**To release a version,** follow [RELEASING.md](RELEASING.md).

## Licence

MIT, in [LICENSE](LICENSE). That doesn't cover the logo, `logo.png`: its letters are from Wynncraft's own fonts.
