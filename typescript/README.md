<img src="https://raw.githubusercontent.com/wynnic/libraries/main/logo.png" alt="Wynnic" width="203">

# wynnic

Wynncraft's territories, guilds, worlds, items and more, now and in the past, for TypeScript and JavaScript. It asks [our API](https://api.wynnic.com/docs), reads our data files and brings no other packages. Wynnic is an unofficial community project. It isn't made or run by Wynncraft. It runs in Node.js 22.18 and newer, and in web pages. Install it with `npm install wynnic`.

```ts
import { Client, type data } from 'wynnic'

const api = new Client()
const gear: data.Gear[] = await api.files.gear()
const map = await api.territories.now()
for (const { name, guild } of map.data) console.log(`${name}: ${guild?.name ?? 'nobody'}`)
```

```text
Ragni: Aequitas
```

Open data needs no key. Make one client and use it everywhere. It keeps answers in memory for as long as the API says, so you can call it as often as you like, and everybody who asks gets the same object: copy it before you change one. At a limit it waits as long as the API says, up to 60 seconds in all for one call. It tries again up to two times after a lost connection, and new fields and values in the API cause no error. [What a new version can change](https://github.com/wynnic/libraries/blob/main/COMPATIBILITY.md) is written down. Data from Wynnpool and Wynntils comes with a `source`: whom to credit, and the licence.

## Methods

| Method | What you get | Address |
|---|---|---|
| `territories.now()`, `territories.at(time)` | Who holds each territory now, or held it at a moment, with its treasury, defences and resources | `/territories/v1`, `/territories/v1?at=` |
| `territories.changes({ from, to, territory, guild })` | Captures, newest first. In pages | `/territories/v1/changes` |
| `territories.states(name, { from, to })` | Treasury, defences and resources of one territory over time, newest first. In pages | `/territories/v1/states` |
| `territories.follow(place, { territory, guild })`, `territories.changesSince(place, { territory, guild })` | Each new capture in a loop without an end, or one page of what came after a place | `/territories/v1/changes?since=` |
| `guilds.find({ prefix, name })`, `guilds.get(uuid)` | A list, because several guilds can fit. One guild with its earlier names | `/guilds/v1`, `/guilds/v1/{uuid}` |
| `guilds.days(uuid)`, `guilds.onDay(day)` | Its totals for each day, in pages. The totals of all guilds on one day | `/guilds/v1/{uuid}/days`, `/guilds/v1/days/{day}` |
| `guilds.members(uuid)` (key) | A guild now, with its members | `/guilds/v1/{uuid}/members` |
| `players.find(name)`, `players.get(uuid)`, `players.characters(uuid)` (key) | Everyone with a name, one player, their characters | `/players/v1`, `/players/v1/{uuid}`, `/players/v1/{uuid}/characters` |
| `worlds.now()` | Worlds with their age and players | `/worlds/v1` |
| `worlds.hours({ from, to, world })`, `worlds.runs({ world })` | Players in each hour, and when each world was seen. In pages | `/worlds/v1/hours`, `/worlds/v1/runs` |
| `worldEvents.all()`, `annihilation.next()` | World events and their next starts, and when Prelude to Annihilation starts | `/world-events/v1`, `/annihilation/v1` |
| `weights.all()`, `guildColors.all()` | How much each bonus of an item counts, and the colours on the map of Wynntils | `/weights/v1`, `/guild-colors/v1` |
| `sharedItems.read(characters)` | An item that a player shared from Wynntils. Send only its characters, never the whole message | `/shared-items/v1` |
| `itemPictures.shared(characters, design)`, `itemPictures.plain(kind, id, design)`, `itemPictures.advert(advert)` | A PNG as bytes: a shared item, one of the game by its kind and ID, or an advert. `design`, if you give one: `card`, `bars` or `strip` | `/item-pictures/v1/shared`, `/item-pictures/v1/{kind}/{id}` |
| `playerPictures.get(uuid)` (key) | A PNG as bytes: a player now, with their skin, ranks, guild, totals, raids and highest characters | `/player-pictures/v1/{uuid}` |
| `adverts.now()`, `adverts.nowWithPlayers()` (secret key) | What players sell and look for now, and the same with who posted each one. In pages | `/adverts/v2`, `/adverts/v2/with-players` |
| `adverts.all()`, `adverts.withPlayers()` (secret key) | The old version, with only the adverts for one item that have a price and aren't reserved. **It stops working on 2027-03-31** | `/adverts/v1`, `/adverts/v1/with-players` |
| `months.all()`, `months.file('2026-12', 1, 'changes.csv.gz')` | Finished months and their files. One file as text, unpacked and checked | `/months/v1`, data: `/months/v1/{month}/{revision}/{file}` |

## Data files

Each gives a whole file with full types, such as `data.Gear[]`, as in the first example.

| Methods | Address |
|---|---|
| `files.gear()`, `files.tools()`, `files.ingredients()`, `files.materials()`, `files.recipes()`, `files.sets()`, `files.tomes()`, `files.charms()`, `files.majorIds()`, `files.bonuses()`, `files.attackSpeeds()`, `files.history()`, `files.historyBeforeWynn2()` | `/items/v1/{version}/`, the last two without a version |
| `files.abilities()`, `files.archetypes()`, `files.aspects()` | `/abilities/v1/{version}/` |
| `files.markers()`, `files.gatheringNodes()`, `files.worldEvents()`, `files.timeTrials()`, `files.camps()`, `files.raids()`, `files.territories()` | `/map/v1/{version}/` |
| `files.mountFood()`, `files.mountColours()`, `files.shinyStats()`, `files.seaskipperDestinations()` | `/wynntils/v1/{version}/` |
| `files.itemSources()`, `files.lootrunTasks()` (not for commercial use, CC BY-NC-SA 4.0) | `/noncommercial/v1/{version}/` |
| `files.lootPools()`, `files.changelog('items')`, `files.manifest('items')`, `files.corrections()` | `/loot/v1/{version}/pools.json`, `/{dataset}/v1/{version}/changelog.json`, `/{dataset}/v1/manifest.json`, `/corrections.json` |

A file is fetched once for each version, and compared with the SHA-256 in the manifest. `new Client({ folder: 'wynncraft-data' })` keeps files there too, for when the address is down or after a restart (not in web pages). `files.gear({ version: '2.2.7_5-13e00303' })` gives one fixed version. An older one has no SHA-256 to compare with. Neither have `history`, `historyBeforeWynn2` and `corrections`. **For several files of one version,** take `current` from `await api.files.manifest('items')`, and give it to each method as `version`. Then a new version that can't be read is an error. Without a `version` you get what was read before, and no error.

**Results in pages** can be read in one loop, such as `for await (const change of api.territories.changes({ limit: 3 }))`. It loads the next page when it needs it, and with `limit` you get at most that many in all. `changes().pages()` gives whole pages, which also say which times were recorded.

**An advert can be for several items.** Read its `priceFor` before you show its `price`: `one` means that it is for each of them, and `all` that it is for all of its `amount` together. Both are `null` when it is open to offers. `await api.itemPictures.advert(advert)` draws it. One of your own needs an `item` or a `sharedItem`, a `type`, and a `priceKind`, or `done: true` once it is sold or found.

**To miss no capture,** use `for await (const page of api.territories.follow(place))`. It gives whole pages, asks for the next one and waits when there is nothing new. Begin with the `since` of the map now, or with `latest`. Save `page.next` once you are done with a page, and go on from there after a restart. If your program ends before that, the same page comes again. An error ends the loop: begin a new one from your place, or from the map now if the `type` is `/errors#unknown-number`, because captures may be missing then. Run one loop on your server, and not one for each visitor of a web page.

## Players and guild members

These need a key of your project. A key comes from the developer panel, in your project's Data tab. A public key, for programs on other people's computers, can do all of them but `adverts.nowWithPlayers()`. Never put a secret key in a web page or in a program that others download. This is data about players, with rules (the API's `/rules#players`): you may keep it, but delete what a player hides later, except messages that are already in a chat. What a player hides is `null` and named in `hides`: it is hidden, not zero. The library doesn't keep a picture of a player, so each call asks for a new one. Give it a description for people who can't see it. The art in it belongs to Wynncraft, and our licence doesn't cover it.

```ts
import { Client } from 'wynnic'

const { players, playerPictures } = new Client({ key: 'your-key' })
const { data } = await players.get('3c4a5b6d-1e2f-4a3b-8c9d-0e1f2a3b4c5d')
console.log(data.name, data.hides.includes('totals') ? 'hidden' : data.totals?.hoursPlayed)
const png = await playerPictures.get(data.uuid)
```

```text
ExamplePlayer hidden
```

## Errors and settings

An `ApiError` is an answer that says no, with `type`, `status`, `detail`, `requestId`, and `seconds` if you should wait. `LimitError` is the kind for a limit: its `type` is `/errors#too-many-requests` for yours, and `/errors#lookups-used-up` when our lookups are busy. A `NoAnswerError` means that nothing readable came back.

```ts
import { ApiError, Client } from 'wynnic'

const api = new Client({ program: 'my-bot/1.0', longestWait: 5, timeout: 10 })
await api.guilds.onDay('2026-12-01').catch((error) => {
  if (error instanceof ApiError && error.type === '/errors#day-not-recorded') console.log(error.detail)
  else throw error
})
```

**To stop a call,** use `api.with({ signal })`. It gives a client whose calls and loops all end when the signal does, also while they wait at a limit, and they fail with its reason, as with `fetch`. `api.with({ signal: AbortSignal.timeout(5000) }).worlds.now()` waits five seconds in all. The new client shares the memory and requests of the first, so make one whenever you need it. Others who wait for the same answer still get it.

`longestWait` and `timeout` are in seconds. With `longestWait: 0` it never waits, and with `moreTries: 0` it never asks again. `fetch` takes a function of your own that sends every request, and `dataAddress` and `apiAddress` change where it goes. Each request names the library, its version and your `program`, except from web pages. The API counts requests by library and version for each day, without your IP address, key or program name. A `key` goes only to our API and is never in an error. In a web page, a secret key is refused.
