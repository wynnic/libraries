# placeholder

Wynncraft's territories, guilds, worlds, items and more, now and in the past, for Java 17 and newer. It asks our API, reads our data files, and needs only Gson 2.10 or newer, which Minecraft has since 1.19.4. This is not an official Wynncraft project. It is not released yet, and the name is a placeholder.

```java
import placeholder.*;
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

You need no key. Make one `Client` and use it everywhere. It keeps answers in memory for as long as the API says, so you can call it as often as you like, and everybody who asks gets the same object: don't change a list that you get. It tries again up to two times after a lost connection, and new fields and values in the API cause no error. Data from Wynnpool and Wynntils comes with a `source`: whom to credit, and the licence.

## Add it

These lines are for `build.gradle`, and work after the first release. Take those for your kind of program. Those for Fabric and NeoForge put the library inside your mod, and if several mods bring it, the game takes one version for all. They were [tried in the game](mod-test/README.md).

```groovy
repositories { mavenCentral() }
dependencies {
    include(implementation("placeholder:placeholder:0.0.0"))   // a mod for Fabric
    jarJar(implementation("placeholder:placeholder:0.0.0"))    // a mod for NeoForge
    implementation("placeholder:placeholder:0.0.0")            // a plain program
    implementation("com.google.code.gson:gson:2.15.0")         // and this too, because the game isn't there to bring it
}
```

## In a mod

No call holds up the game. Each gives a `CompletableFuture`, and files are read and checked on another thread too. **Never call `join()` or `get()` on the game's thread.** What you do with an answer usually runs on another thread, so go back to the game's with `execute`:

```java
import net.minecraft.client.Minecraft;
import placeholder.*;
class MyMod {
    static final Client API = new Client(new Settings().program("my-mod/1.0"));
    static void showGuilds(String prefix) {
        API.guilds().find(new GuildSearch().prefix(prefix)).whenComplete((guilds, error) -> Minecraft.getInstance().execute(() -> {
            if (error != null) System.out.println(error.getMessage());
            else guilds.forEach(guild -> System.out.println(guild.name()));
        }));
    }
}
```

Mod sites want to know what a mod sends. Put this on your page, with your own reason. Leave out the second address if you read no data files or months:

> This mod contacts api-test.scyu.dev and data-test.scyu.dev to show who holds each territory. It sends what it asks for and the name and version of the mod, but not who you are. Like every server, they see your IP address.

## Methods

| Method | What you get | Address |
|---|---|---|
| `territories().now()`, `territories().at(time)` | Who holds each territory, now or at a moment | `/territories/v1` |
| `territories().changes(new ChangeSearch()…)` | Captures, newest first. In pages | `/territories/v1/changes` |
| `territories().changesSince(place)` | One page of what came after a place | `/territories/v1/changes?since=` |
| `guilds().find(new GuildSearch()…)` | A list, because several guilds can fit | `/guilds/v1` |
| `guilds().get(uuid)`, `guilds().days(uuid)` | One guild with its earlier names, and its totals for each day. The totals come in pages | `/guilds/v1/{uuid}`, and `/days` after it |
| `guilds().onDay(day)` | The totals of all guilds on one day | `/guilds/v1/days/{day}` |
| `worlds().now()`, `worlds().hours(new HourSearch()…)`, `worlds().runs(world)` | Worlds with their age and players. In pages: players in each hour, and when each world was seen | `/worlds/v1`, and `/hours` or `/runs` after it |
| `worldEvents().all()`, `annihilation().next()` | World events, and Prelude to Annihilation | `/world-events/v1`, `/annihilation/v1` |
| `weights().all()`, `guildColors().all()` | How much each bonus counts, and colours of guilds | `/weights/v1`, `/guild-colors/v1` |
| `adverts().all()` | What players sell and buy now. In pages | `/adverts/v1` |
| `months().all()`, `months().file("2026-12", 1, "changes.csv.gz")` | Finished months, and one file as text, unpacked and checked | `/months/v1` |
| `files().gear()`, `files().tools()`, `files().ingredients()`, `files().materials()`, `files().recipes()`, `files().sets()`, `files().tomes()`, `files().charms()`, `files().majorIds()`, `files().bonuses()`, `files().attackSpeeds()`, `files().history()`, `files().historyBeforeWynn2()`, `files().abilities()`, `files().archetypes()`, `files().aspects()` | Whole data files with full types, such as `List<Data.Gear>` | data: `/items/v1/`, and `/abilities/v1/` for the last three |
| `files().markers()`, `files().gatheringNodes()`, `files().worldEvents()`, `files().timeTrials()`, `files().camps()`, `files().raids()`, `files().territories()` | The same | data: `/map/v1/` |
| `files().mountFood()`, `files().mountColours()`, `files().shinyStats()`, `files().seaskipperDestinations()` | The same, from Wynntils | data: `/wynntils/v1/` |
| `files().itemSources()`, `files().lootrunTasks()` | Not for commercial use, CC BY-NC-SA 4.0 | data: `/noncommercial/v1/` |
| `files().lootPools()`, `files().changelog("items")`, `files().corrections()` | What gives which loot, what changed in a dataset, and mistakes that are put right | data: `/loot/v1/`, each dataset, `/corrections.json` |

A file is fetched once for each version, and compared with the SHA-256 in the manifest. `new Settings().folder(path)` keeps files there too, for when the address is down or after a restart. `files().gear("2.2.7_5-13e00303")` gives one fixed version. An older one has no SHA-256 to compare with. Neither have `history`, `historyBeforeWynn2` and `corrections`.

**Results in pages** come with `toList()`, or one by one with `forEach`, which loads the next page when it needs it. `forEachWhile` stops when you give `false`, and `forEachPage` gives whole pages, which can also say which times were recorded. **To miss no capture,** save the `next` of `changesSince` and go on from there, also after a restart:

```java
var changes = new Client().territories().changes(new ChangeSearch().territory("Ragni").guild("77fe2851-1e3b-4b78-9a95-6295f1ead642")
        .from(Instant.parse("2026-12-25T00:00:00Z")).to(Instant.parse("2027-01-01T00:00:00Z")));
changes.forEach(change -> System.out.println(change.at() + " " + change.territory())).join();
```

## Errors and settings

A call fails with an `ApiException` when the answer says no. It has `type()`, `status()`, `detail()`, `requestId()`, and `seconds()` if you should wait. `LimitException` is the kind for a limit. A `NoAnswerException` means that nothing readable came back. `join()` puts them inside a `CompletionException`, and so does every step after the first that you add to a call.

```java
var api = new Client(new Settings().program("my-bot/1.0").longestWait(Duration.ofSeconds(5)).timeout(Duration.ofSeconds(10)));
api.guilds().onDay("2026-12-01").whenComplete((day, error) -> {
    if (error instanceof ApiException no && no.type().equals("/errors#day-not-recorded")) System.out.println(no.detail());
}).exceptionally(error -> null).join();
```

**At a limit it doesn't wait** unless you set `longestWait`, for all waits of one call together. With `moreTries(0)` it never asks again. `httpClient` takes an `HttpClient` of your own, and `dataAddress` and `apiAddress` change where requests go. Each request names the library, its version and your `program`. A `key` goes only to our API and is never in an error. Never put a secret key in a mod.
