# placeholder

Wynncraft's territories, guilds, worlds and more, now and in the past, for TypeScript and JavaScript. It asks our API and brings no other packages. This is not an official Wynncraft project.

It is not released yet, and the name is a placeholder. Later you install it with `npm install placeholder`.

```ts
import { Client } from 'placeholder'

const api = new Client()
const map = await api.territories.now()
for (const { name, guild } of map.data) console.log(`${name}: ${guild?.name ?? 'nobody'}`)
```

```text
Ragni: Aequitas
```

You need no key. Make one client and use it everywhere. You can call it as often as you like:

- It keeps answers in memory for as long as the API says, and then only asks whether something changed. Everybody who asks gets the same object, so make a copy before you change one.
- It waits at a limit for as long as the API says, up to 60 seconds in all for one call.
- It tries again up to two times after a lost connection or when the API is down for a moment.
- New fields and values in the API cause no error, so your program goes on working.

## Methods

| Method | What you get | Address |
|---|---|---|
| `territories.now()` | Who holds each territory | `/territories/v1` |
| `territories.at(time)` | Who held each one at a moment | `/territories/v1?at=` |
| `territories.changes({ from, to, territory, guild })` | Captures, newest first. In pages | `/territories/v1/changes` |
| `territories.changesSince(place, { territory, guild })` | One page of what came after a place | `/territories/v1/changes?since=` |
| `guilds.find({ prefix, name })` | A list, because several guilds can fit | `/guilds/v1` |
| `guilds.get(uuid)` | One guild with its earlier names | `/guilds/v1/{uuid}` |
| `guilds.days(uuid)` | Its totals for each day. In pages | `/guilds/v1/{uuid}/days` |
| `guilds.onDay(day)` | The totals of all guilds on one day | `/guilds/v1/days/{day}` |
| `worlds.now()` | Worlds with their age and players | `/worlds/v1` |
| `worlds.hours({ from, to, world })` | Players in each hour. In pages | `/worlds/v1/hours` |
| `worlds.runs({ world })` | When each world was seen. In pages | `/worlds/v1/runs` |
| `worldEvents.all()` | World events and their next starts | `/world-events/v1` |
| `annihilation.next()` | When Prelude to Annihilation starts | `/annihilation/v1` |
| `weights.all()` | How much each bonus of an item counts | `/weights/v1` |
| `guildColors.all()` | Colours on the map of Wynntils | `/guild-colors/v1` |
| `adverts.all()` | What players sell and buy now. In pages | `/adverts/v1` |
| `months.all()` | Finished months and their files | `/months/v1` |
| `months.file('2026-12', 1, 'changes.csv.gz')` | One file as text, unpacked | `/months/v1/{month}/{revision}/{file}` |

Data from Wynnpool and Wynntils comes with a `source`: whom to credit, and the licence.

**Results in pages** can be read in one loop, which loads the next page when it needs it. With `limit` you get at most that many in all. `pages()` gives whole pages, which also say which times were recorded:

```ts
import { Client } from 'placeholder'

const { territories } = new Client()
for await (const { territory, guild } of territories.changes({ limit: 3 })) console.log(territory, guild?.prefix)
for await (const { data, recorded } of territories.changes().pages()) console.log(data.length, recorded[0]?.startedAt)
```

**To miss no capture,** save your place. This program prints what is new each time you start it:

```ts
import { existsSync, readFileSync, writeFileSync } from 'node:fs'
import { Client } from 'placeholder'

const api = new Client()
let place = existsSync('place.txt') ? readFileSync('place.txt', 'utf8') : 'latest'
for (let more = true; more; ) {
  const { data, next } = await api.territories.changesSince(place)
  for (const { territory, guild } of data) console.log(`${guild?.name ?? 'Nobody'} took ${territory}`)
  writeFileSync('place.txt', (place = next))
  more = data.length > 0
}
```

## Errors and settings

An `ApiError` is an answer that says no, with `type`, `status`, `detail`, `requestId`, and `seconds` if you should wait. `LimitError` is the kind for a limit. A `NoAnswerError` means that nothing readable came back.

```ts
import { ApiError, Client } from 'placeholder'

const api = new Client({ program: 'my-bot/1.0', longestWait: 5, timeout: 10 })
await api.guilds.onDay('2026-12-01').catch((error) => {
  if (error instanceof ApiError && error.type === '/errors#day-not-recorded') console.log(error.detail)
  else throw error
})
```

`longestWait` and `timeout` are in seconds. With `longestWait: 0` it never waits. `fetch` takes a function of your own that sends every request. Each request names the library, its version and your `program`, except from web pages. A `key` goes only to our API and is never in an error. In a web page, a secret key is refused.
