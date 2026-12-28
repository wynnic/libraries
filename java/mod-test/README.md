# The library in the game

A small mod that shows one guild and the number of items in the gear file. A second mod brings another version of the library. Neither is part of the library or gets published.

## What was tried

On 28 December 2026, on macOS on Apple silicon, without an account, on the title screen.

| Minecraft | Java | Fabric | NeoForge |
|---|---|---|---|
| 1.19.4 | 17 | works (Loader 0.20.1, Fabric API 0.87.2) | doesn't exist |
| 1.21.4 | 21 | not tried | works (21.4.161) |
| 1.21.11 | 21 | works (Fabric API 0.141.7) | works (21.11.48) |
| 26.4.1 | 25 | works (Fabric API 0.170.1) | works (26.4.1.7-beta) |

Wynncraft's [FAQ](https://wynncraft.com/community/faq) says that it supports 1.21.4 and newer, and recommends the newest. So its players don't use 1.19.4 any more.

"Works" means all of these:

- From Gradle's `runClient`, the mod shows the guild and the number.
- With only the built jars in the `mods` folder, the library inside them, the same happens. On Fabric this is the game as players start it. On NeoForge it is the development game with our classes only in the `mods` folder, because its build plugin has no task for the players' game. **The NeoForge installer and a launcher weren't tried.**
- With both mods, the game starts, both get an answer, and both use version 0.0.1, the newer one.
- While an answer takes 6 to 16 seconds, the game goes on. The call is made 5 seconds after the title screen appears. After it, the longest time between two ticks was under 0.1 seconds, and a tick is 0.05 seconds. The call itself held up the game's thread for at most 0.02 seconds.
- Closing the game while a call waits for 60 seconds ends it at once.

## What was wrong

- **NeoForge before 1.21.9 left the library out in development.** It took the jar on the class path for a Fabric mod and showed a warning screen. The built mod was fine. The jar now says `FMLModType: LIBRARY`, which NeoForge gives a nested jar anyway.
- **Minecraft 1.19.4 has Gson 2.10,** not 2.10.1 as the README said. The library works with it, and its tests now use 2.10.

Not tried: joining a world or a server, Windows and Linux, and versions of Minecraft that aren't in the table.

## Run it again

The mods build with the lines in [the library's README](../README.md), from a folder instead of Maven Central. From `java/mod-test`:

```sh
./library.sh          # the library as versions 0.0.0 and 0.0.1, into build/repo
python3 stand-in.py   # in another terminal: asks our API and data files once each, and can answer late
```

```sh
../gradlew -p fabric -Pmc=26.4.1 build            # the mod
../gradlew -p fabric -Pmc=26.4.1 -Psecond build   # the second mod
../gradlew -p fabric -Pmc=26.4.1 runClient        # from the sources
../gradlew -p fabric -Pmc=26.4.1 runPlayer -Pjars="$PWD/fabric/build/26.4.1-first/libs/libtest-first-26.4.1.jar,$PWD/fabric/build/26.4.1-second/libs/libtest-second-26.4.1.jar"
```

For NeoForge, use `-p neoforge`, and `runClient` with `-Pjars` in place of `runPlayer`. `-Paddress=http://127.0.0.1:47206/slow8` sends the calls to `stand-in.py`, which then answers after 8 seconds. Without `-Paddress` the mods ask our API and data files. `-PquitAfter=20` closes the game 20 seconds after the call. The answers are in the log, and a screenshot is in the game's folder.
