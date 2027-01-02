<img src="https://raw.githubusercontent.com/wynnic/libraries/main/logo.png" alt="Wynnic" width="203">

# wynnic

Wynncraft's territories, guilds, worlds, items and more, now and in the past, for Python 3.11 and newer. It asks [our API](https://api.wynnic.com/docs), reads our data files and brings no other packages. Wynnic is an unofficial community project. It isn't made or run by Wynncraft. Install it with `pip install wynnic`.
```python
from wynnic import Client

api = Client()
gear = api.files.gear()
for territory in api.territories.now()["data"]:
    guild = territory["guild"]
    print(f"{territory['name']}: {guild['name'] if guild else 'nobody'}")
```

```text
Ragni: Aequitas
```

Open data needs no key. Answers are dictionaries that look like the JSON in the docs, and your editor knows their fields. The types have names too, in `live` and for the data files in `data`, such as `data.Gear`. A time that you give is a `datetime`, or a text such as `2026-12-25T18:00:00Z`. Make one client and use it everywhere, also from several threads. It keeps answers in memory for as long as the API says, so you can call it as often as you like, and everybody who asks gets the same object: copy it before you change one. At a limit it waits as long as the API says, up to 60 seconds in all for one call, and other calls go on. It tries again up to two times after a lost connection, and new fields and values in the API cause no error. [What a new version can change](https://github.com/wynnic/libraries/blob/main/COMPATIBILITY.md) is written down. Data from Wynnpool and Wynntils comes with a `source`: whom to credit, and the licence.

## Methods

| Method | What you get | Address |
|---|---|---|
| `territories.now()`, `territories.at(time)` | Who holds each territory now, or held it at a moment, with its treasury, defences and resources | `/territories/v1`, `/territories/v1?at=` |
| `territories.changes(from_=, to=, territory=, guild=)` | Captures, newest first. In pages | `/territories/v1/changes` |
| `territories.states(name, from_=, to=)` | Treasury, defences and resources of one territory over time, newest first. In pages | `/territories/v1/states` |
| `territories.changes_since(place, territory=, guild=)` | One page of what came after a place | `/territories/v1/changes?since=` |
| `guilds.find(prefix=, name=)` | A list, because several guilds can fit | `/guilds/v1` |
| `guilds.get(uuid)` | One guild with its earlier names | `/guilds/v1/{uuid}` |
| `guilds.days(uuid)`, `guilds.on_day(day)` | Its totals for each day, in pages. The totals of all guilds on one day | `/guilds/v1/{uuid}/days`, `/guilds/v1/days/{day}` |
| `guilds.members(uuid)` (key) | A guild now, with its members | `/guilds/v1/{uuid}/members` |
| `players.find(name)`, `players.get(uuid)`, `players.characters(uuid)` (key) | Everyone with a name, one player, their characters | `/players/v1`, `/players/v1/{uuid}`, `/players/v1/{uuid}/characters` |
| `worlds.now()` | Worlds with their age and players | `/worlds/v1` |
| `worlds.hours(from_=, to=, world=)` | Players in each hour. In pages | `/worlds/v1/hours` |
| `worlds.runs(world=)` | When each world was seen. In pages | `/worlds/v1/runs` |
| `world_events.all()`, `annihilation.next()` | World events and their next starts, and when Prelude to Annihilation starts | `/world-events/v1`, `/annihilation/v1` |
| `weights.all()`, `guild_colors.all()` | How much each bonus of an item counts, and colours on the map of Wynntils | `/weights/v1`, `/guild-colors/v1` |
| `shared_items.read(characters)` | An item that a player shared from Wynntils. Send only its characters, never the whole message | `/shared-items/v1` |
| `item_pictures.shared(characters, design)`, `item_pictures.plain(kind, id, design)`, `item_pictures.advert(advert)` | A PNG as `bytes`: a shared item, one of the game by its kind and ID, or an advert. `design`, if you give one: `card`, `bars` or `strip` | `/item-pictures/v1/shared`, `/item-pictures/v1/{kind}/{id}` |
| `player_pictures.get(uuid)` (key) | A PNG as `bytes`: a player now, with their skin, ranks, guild, totals, raids and highest characters | `/player-pictures/v1/{uuid}` |
| `adverts.now()`, `adverts.now_with_players()` (secret key) | What players sell and look for now, and the same with who posted each one. In pages | `/adverts/v2`, `/adverts/v2/with-players` |
| `adverts.all()`, `adverts.with_players()` (secret key) | The old version, with only the adverts for one item that have a price and aren't reserved. **It stops working on 2027-03-31** | `/adverts/v1`, `/adverts/v1/with-players` |
| `months.all()`, `months.file("2026-12", 1, "changes.csv.gz")` | Finished months and their files. One file as text, unpacked and checked | `/months/v1`, data: `/months/v1/{month}/{revision}/{file}` |
| `files.gear()`, `files.tools()`, `files.ingredients()`, `files.materials()`, `files.recipes()`, `files.sets()`, `files.tomes()`, `files.charms()`, `files.major_ids()`, `files.bonuses()`, `files.attack_speeds()`, `files.history()`, `files.history_before_wynn2()` | Items and what belongs to them | `/items/v1/{version}/`, the last two without a version |
| `files.abilities()`, `files.archetypes()`, `files.aspects()` | Abilities, archetypes and aspects | `/abilities/v1/{version}/` |
| `files.markers()`, `files.gathering_nodes()`, `files.world_events()`, `files.time_trials()`, `files.camps()`, `files.raids()`, `files.territories()` | What is on the map | `/map/v1/{version}/` |
| `files.mount_food()`, `files.mount_colours()`, `files.shiny_stats()`, `files.seaskipper_destinations()` | From Wynntils | `/wynntils/v1/{version}/` |
| `files.item_sources()`, `files.lootrun_tasks()` (not for commercial use, CC BY-NC-SA 4.0) | Where items come from, and lootrun tasks | `/noncommercial/v1/{version}/` |
| `files.loot_pools()`, `files.changelog("items")`, `files.manifest("items")`, `files.corrections()` | Loot, what changed in the files, and the newest version of a dataset | `/loot/v1/{version}/pools.json`, `/{dataset}/v1/{version}/changelog.json`, `/{dataset}/v1/manifest.json`, `/corrections.json` |

Each method of `files` gives a whole file. It is fetched once for each version, and compared with the SHA-256 in the manifest. `Client(folder="wynncraft-data")` keeps files there too, for when the address is down or after a restart. `files.gear(version="2.2.7_5-13e00303")` gives one fixed version. An older one has no SHA-256 to compare with. Neither have `history`, `history_before_wynn2` and `corrections`. **For several files of one version,** take `current` from `api.files.manifest("items")`, and give it to each method as `version`. Then a new version that can't be read is an error. Without a `version` you get what was read before, and no error.

**Results in pages** can be read in one loop, such as `for change in api.territories.changes(limit=3)`. It loads the next page when it needs it, and with `limit` you get at most that many in all. `changes().pages()` gives whole pages, which also say which times were recorded. **To miss no capture,** pass the `since` of the map now, or `latest`, to `changes_since` and save the `next` that you get. Pass that the next time.

**An advert can be for several items.** Read its `priceFor` before you show its `price`: `one` means that it is for each of them, and `all` that it is for all of its `amount` together. Both are `None` when it is open to offers. `api.item_pictures.advert(advert)` draws it. One of your own is a dictionary with the same names. It needs an `item` or a `sharedItem`, a `type`, and a `priceKind`, or `"done": True` once it is sold or found.

## Players and guild members

These need a key of your project. A key comes from the developer panel, in your project's Data tab. A public key, for programs on other people's computers, can do all of them but `adverts.now_with_players()`. Never put a secret key in a program that others download. This is data about players, with rules (the API's `/rules#players`): you may keep it, but delete what a player hides later, except messages that are already in a chat. What a player hides is `None` and named in `hides`: it is hidden, not zero. `Path("player.png").write_bytes(api.player_pictures.get("3c4a5b6d-1e2f-4a3b-8c9d-0e1f2a3b4c5d"))` saves a picture of the made-up player with that UUID. The library doesn't keep it, so each call asks for a new one. Give it a description for people who can't see it. The art in it belongs to Wynncraft, and our licence doesn't cover it.

## Bots and other programs with async

`AsyncClient` has the same methods with `await`. While a call waits, your bot and its other calls go on. This one looks up a player with [discord.py](https://discordpy.readthedocs.io):

```python
import discord
from wynnic import ApiError, AsyncClient, NoAnswerError

class Bot(discord.Client):
    async def setup_hook(self) -> None:
        await commands.sync()

api, bot = AsyncClient(key="your-secret-key", longest_wait=5), Bot(intents=discord.Intents.default())
commands = discord.app_commands.CommandTree(bot)

@commands.command(description="How long has this player played?")
async def played(interaction: discord.Interaction, name: str) -> None:
    await interaction.response.defer()
    try:
        lines = []
        for one in await api.players.find(name):  # Several players can have had a name.
            player = (await api.players.get(one["uuid"]))["data"]
            totals = player["totals"]
            lines.append(f"{player['name']}, hours played: {totals['hoursPlayed'] if totals else 'hidden'}")
        reply = "\n".join(lines)
    except (ApiError, NoAnswerError) as error:
        reply = str(error)
    await interaction.followup.send(reply)

bot.run("the token of your bot")
```

Read pages with `async for`. `async for page in api.territories.changes_since(place)` gives every later page too, without an end, and waits when there is nothing new. Save the `next` of a page once you are done with it, and go on from there after a restart. If your program ends before that, the same page comes again. An error ends the loop: begin a new one from your place, or from the map now if the `type` is `/errors#unknown-number`, because captures may be missing then. Run one loop on your server, and not one for each visitor of a web page. A call that you cancel ends at once, and `await api.close()` or `async with` ends all of them.

## Errors and settings

An `ApiError` is an answer that says no, with `type`, `status`, `detail`, `request_id`, and `seconds` if you should wait. `LimitError` is the kind for a limit: its `type` is `/errors#too-many-requests` for yours, and `/errors#lookups-used-up` when our lookups are busy. A `NoAnswerError` means that nothing readable came back. `longest_wait` and `timeout` are in seconds. With `longest_wait=0` it never waits, and with `more_tries=0` it never asks again. `data_address` and `api_address` change where requests go. A proxy in `HTTPS_PROXY` is used. Each request names the library, its version and your `program`. The API counts requests by library and version for each day, without your IP address, key or program name. A `key` goes only to our API and is never in an error.
