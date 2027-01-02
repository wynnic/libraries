<img src="https://raw.githubusercontent.com/wynnic/libraries/main/logo.png" alt="Wynnic" width="203">

# wynnic

Wynncraft's territories, guilds, worlds, items and more, now and in the past, for Java 17 and newer. It asks [our API](https://api.wynnic.com/docs), reads our data files, and needs only Gson 2.10 or newer, which Minecraft has since 1.19.4. Wynnic is an unofficial community project. It isn't made or run by Wynncraft.
```java
import com.wynnic.*;
class Example {
    public static void main(String[] arguments) {
        var api = new Client();
        for (var one : api.territories().now().join().data()) System.out.println(one.name() + ": " + (one.guild() == null ? "nobody" : one.guild().name()));
    }
}
```

```text
Ragni: Aequitas
```

Only players, their pictures and members of guilds need a key. Make one `Client` and use it everywhere. It keeps answers in memory for as long as the API says, so you can call it as often as you like, and everybody who asks gets the same object: don't change a list that you get. It tries again up to two times after a lost connection, and new fields and values in the API cause no error. [What a new version can change](https://github.com/wynnic/libraries/blob/main/COMPATIBILITY.md) is written down. Data from Wynnpool and Wynntils comes with a `source`: whom to credit, and the licence.

## Add it

These lines are for `build.gradle`. Take those for your kind of program. Those for Fabric and NeoForge put the library inside your mod, and if several mods bring it, the game takes one version for all. They were [tried in the game](mod-test/README.md).
```groovy
repositories { mavenCentral() }
dependencies {
    include(implementation("com.wynnic:wynnic:0.1.6"))   // a mod for Fabric
    jarJar(implementation("com.wynnic:wynnic:0.1.6"))    // a mod for NeoForge
    implementation("com.wynnic:wynnic:0.1.6")            // a plain program
    implementation("com.google.code.gson:gson:2.15.0")   // and this too, because the game isn't there to bring it
}
```

## In a mod

No call holds up the game. Each gives a `CompletableFuture`, and files are read and checked on another thread too. **Never call `join()` or `get()` on the game's thread.** What you do with an answer usually runs on another thread, so go back to the game's with `execute`:
```java
import net.minecraft.client.Minecraft;
import com.wynnic.*;
class MyMod {
    static final Client API = new Client(new Settings().program("my-mod/1.0").key("platform_public_of-your-project"));
    static void showMembers(String guild) {
        API.guilds().members(guild).whenComplete((members, error) -> Minecraft.getInstance().execute(() -> {
            var busy = BusyException.in(error);
            if (error == null) members.data().forEach(member -> System.out.println(member.player().name()));
            else System.out.println(busy == null ? error.getMessage() : busy.getMessage() + " Or ask " + busy.address());
        }));
    }
}
```

**When our API is full or can't be reached, a call for players, their pictures or members is "busy".** `BusyException.in(error)` finds that wherever you are in a chain of calls, and gives null for any other error. The ordinary error is its cause. It has `seconds()`, null if nobody knows, and `address()`, where Wynncraft answers the same in a form of its own. For a picture, it has what is in it, but no picture. The library never asks there. If your mod does, name `api.wynncraft.com` on its page, send no key, and keep to Wynncraft's own limits. A refused key or an unknown player is an ordinary error.

**A mod that others download gets a public key,** because everybody who has the mod can read it. **Never put a secret key in it:** that one is only for your own server. An owner of your project creates keys, and first accepts the rules for data about players. Without a key, these calls fail before anything is sent. What a player hides is null, and `hides` says so: don't show it as zero. These answers are never written to disk. `API.playerPictures().get("3c4a5b6d-1e2f-4a3b-8c9d-0e1f2a3b4c5d")` gives a picture of the made-up player with that UUID. The library doesn't keep it, so each call asks for a new one: hold on to the bytes while you show them.

Mod sites want to know what a mod sends. Put this on your page, with your own reason. Leave out the second address if you read no data files or months. If you look up players or members, or ask for pictures of players, add that it sends their UUID or name, or that of the guild. If you read shared items or ask for pictures of them, add that it sends those:
> This mod contacts api.wynnic.com and data.wynnic.com to show who holds each territory. It sends what it asks for and the name and version of the mod, but not who you are. Like every server, they see your IP address.

## Methods

| Method | What you get | Address |
|---|---|---|
| `territories().now()`, `territories().at(time)`, `territories().changes(new ChangeSearch()…)`, `territories().states(name, new StateSearch()…)`, `territories().changesSince(place)`, `territories().follow(place, each, failed)` | Who holds each territory, now or at a moment, with its treasury, defences and resources. Captures, newest first, in pages. Those three values of one territory over time, in pages. One page of what came after a place. Each new capture, in a loop without an end | `/territories/v1`, and `/changes` or `/states` after it |
| `guilds().find(new GuildSearch()…)`, `guilds().get(uuid)`, `guilds().days(uuid)`, `guilds().onDay(day)` | A list, because several guilds can fit. One guild with its earlier names. Its totals for each day, in pages. The totals of all guilds on one day | `/guilds/v1`, `/guilds/v1/{uuid}`, `/guilds/v1/{uuid}/days`, `/guilds/v1/days/{day}` |
| `guilds().members(uuid)`, `players().find(name)`, `players().get(uuid)`, `players().characters(uuid)` | With a key: a guild now, and its members. A list, because several players can have had a name. One player. Their characters | `/guilds/v1/{uuid}/members`, `/players/v1`, `/players/v1/{uuid}`, and `/characters` after it |
| `worlds().now()`, `worlds().hours(new HourSearch()…)`, `worlds().runs(world)` | Worlds with their age and players. In pages: players in each hour, and when each world was seen | `/worlds/v1`, and `/hours` or `/runs` after it |
| `worldEvents().all()`, `annihilation().next()`, `weights().all()`, `guildColors().all()`, `sharedItems().read(characters)` | World events, Prelude to Annihilation, how much each bonus counts, colours of guilds, and an item that a player shared from Wynntils. For that, send only its characters, never the whole message | `/world-events/v1`, `/annihilation/v1`, `/weights/v1`, `/guild-colors/v1`, `/shared-items/v1` |
| `itemPictures().shared(characters, design)`, `itemPictures().plain(kind, id, design)`, `itemPictures().advert(advert)` | A PNG as `byte[]`: a shared item, one of the game by its kind and ID, or an advert. `design`, if you give one: `card`, `bars` or `strip` | `/item-pictures/v1/shared`, `/item-pictures/v1/{kind}/{id}` |
| `playerPictures().get(uuid)` | With a key: a PNG as `byte[]` of a player now, with their skin, ranks, guild, totals, raids and highest characters. The art in it belongs to Wynncraft, and our licence doesn't cover it | `/player-pictures/v1/{uuid}` |
| `adverts().now()`, `adverts().nowWithPlayers()`, `adverts().all()`, `adverts().withPlayers()` | What players sell and look for now. In pages. With a secret key also who. `all` and `withPlayers` are the old version, with only the adverts for one item that have a price and aren't reserved. **`all` and `withPlayers` stop working on 2027-03-31** | `/adverts/v2`, `/adverts/v1`, and `/with-players` after them |
| `months().all()`, `months().file("2026-12", 1, "changes.csv.gz")` | Finished months, and one file as text, unpacked and checked | `/months/v1` |
| `files().gear()`, `files().tools()`, `files().ingredients()`, `files().materials()`, `files().recipes()`, `files().sets()`, `files().tomes()`, `files().charms()`, `files().majorIds()`, `files().bonuses()`, `files().attackSpeeds()`, `files().history()`, `files().historyBeforeWynn2()`, `files().abilities()`, `files().archetypes()`, `files().aspects()` | Whole data files with full types, such as `List<Data.Gear>` | data: `/items/v1/`, and `/abilities/v1/` for the last three |
| `files().markers()`, `files().gatheringNodes()`, `files().worldEvents()`, `files().timeTrials()`, `files().camps()`, `files().raids()`, `files().territories()`, `files().mountFood()`, `files().mountColours()`, `files().shinyStats()`, `files().seaskipperDestinations()` | The same. The last four are from Wynntils | data: `/map/v1/`, and `/wynntils/v1/` for the last four |
| `files().lootPools()`, `files().changelog("items")`, `files().manifest("items")`, `files().corrections()`, `files().itemSources()`, `files().lootrunTasks()` | What gives which loot, what changed in a dataset, its newest version, and mistakes that are put right. The last two are not for commercial use, CC BY-NC-SA 4.0 | data: `/loot/v1/`, each dataset, `/corrections.json`, `/noncommercial/v1/` |

A file is fetched once for each version, and compared with the SHA-256 in the manifest. `new Settings().folder(path)` keeps files there too, for when the address is down or after a restart. `files().gear("2.2.7_5-13e00303")` gives one fixed version. An older one has no SHA-256 to compare with. Neither have `history`, `historyBeforeWynn2` and `corrections`. **For several files of one version,** take `current()` from `files().manifest("items")`, and give it to each method. Then a new version that can't be read is an error. Without a version you get what was read before, and no error.

**An advert can be for several items.** Read its `priceFor()` before you show its `price()`: `one` means that it is for each of them, and `all` that it is for all of its `amount()` together. Both are null when it is open to offers. `api.itemPictures().advert(advert)` draws it. One of your own is a `new AdvertToDraw()` with an item or a shared item, a `type`, and a `priceKind`, or `done()` once it is sold or found.

**To miss no capture,** use `var following = api.territories().follow(place, page -> …, error -> …)`. Your first function gets whole pages, one after the other and on another thread, and the library asks for the next one and waits when there is nothing new. Begin with the `since` of the map now, or with `latest`. Save `page.next()` once you are done with a page, and go on from there after a restart. If your program ends before that, the same page comes again. An error ends the loop, and your second function gets it: begin a new one from your place, or from the map now if the `type()` is `/errors#unknown-number`, because captures may be missing then. `following.close()` ends it too. Run one loop on your server, and not one for each visitor of a web page.

**Results in pages** come with `toList()`, or one by one with `forEach`, which loads the next page when it needs it. `forEachWhile` stops when you give `false`, and `forEachPage` gives whole pages, which can also say which times were recorded:
```java
var week = new ChangeSearch().territory("Ragni").guild("77fe2851-1e3b-4b78-9a95-6295f1ead642").from(Instant.parse("2026-12-25T00:00:00Z")).to(Instant.parse("2027-01-01T00:00:00Z"));
new Client().territories().changes(week).forEach(change -> System.out.println(change.at() + " " + change.territory())).join();
```

## Errors and settings

A call fails with an `ApiException` when the answer says no. It has `type()`, `status()`, `detail()`, `requestId()`, and `seconds()` if you should wait. `LimitException` is the kind for a limit. A `NoAnswerException` means that nothing readable came back. `join()` puts them inside a `CompletionException`, and so does every step after the first that you add to a call.
```java
var api = new Client(new Settings().program("my-bot/1.0").longestWait(Duration.ofSeconds(5)).timeout(Duration.ofSeconds(10)));
api.guilds().onDay("2026-12-01").whenComplete((day, error) -> {
    if (error instanceof ApiException no && no.type().equals("/errors#day-not-recorded")) System.out.println(no.detail());
}).exceptionally(error -> null).join();
```

**At a limit it doesn't wait** unless you set `longestWait`, for all waits of one call together. With `moreTries(0)` it never asks again. `httpClient` takes an `HttpClient` of your own, and `dataAddress` and `apiAddress` change where requests go. Each request names the library, its version and your `program`. The API counts requests by library and version for each day, without your IP address, key or program name. A `key` goes only to our API and is never in an error.
