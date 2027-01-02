# Changes

## 0.1.7 - 2027-01-02

- New fields from the API: `treasury`, `defences` and `resources` of a territory. Each resource has how much the territory makes in an hour, how much is in store and how much fits in. They are null for times before 2 January 2027.
- `territories.states` gives these values of one territory over time, newest first and in pages. A day has about 1,440 entries, so give it a time or a limit.
- `headquarters` of a territory is known for past moments too, since 2 January 2027.
- The API now draws Bars when you ask for a picture of an item without a `design`. Give `card` to get the Card as before.

## 0.1.6 - 2026-12-31

- `playerPictures.get` gives a picture of a player as the bytes of a PNG. It has their skin, ranks, guild, totals, raids and highest characters. [The API's docs](https://api.wynnic.com/docs#tag/players) show one of a made-up player.
- It needs a key that can look up players, and has the same rules and limits. The library doesn't keep the picture in memory or on the disk, so each call asks for a new one.

## 0.1.5 - 2026-12-31

- **If your program compares the XP of a guild on two days, please check it.** The explanation of `guilds.days` said to subtract them. That is wrong after a level-up, because `xp` starts again with each level. The new field `xpNeeded` has all the XP that the level needs, and the explanation says how to count with it.
- `api.with({ signal })` gives a client whose calls, loops and data files stop when the signal is aborted, also while they wait at a limit. They fail with the signal's reason, as with `fetch`. It shares its memory and requests with the first client, and if that one has a signal too, both count.
- `territories.follow` is a loop that gives every new capture. It asks again at once after a page with captures, and waits 11 to 12 seconds after an empty one, or longer if the API says so.
- `files.manifest` gives the newest version of a dataset with its files, or an error if it can't be read now. With its `current` as `version` you get several files of one version, and a new version that can't be read is an error too. A program that reads each new version that way doesn't keep the ones before in memory.
- `package.json` names the oldest Node.js that is tested: 22.18. [What a new version can change](https://github.com/wynnic/libraries/blob/main/COMPATIBILITY.md) is written down now, and when an old Node.js is dropped.

## 0.1.4 - 2026-12-30

- `adverts.now` and `adverts.nowWithPlayers` read the new version of the adverts. It also has what the old one leaves out: several items in one advert, ingredients for sale, adverts that are open to offers, and what is reserved.
- **If you change from `adverts.all` to `adverts.now`, read `priceFor` before you show a `price`.** The price can now be for all of `amount` together, or null.
- `itemPictures.advert` gives a picture of an advert, as the bytes of a PNG. Give it an advert from `adverts.now`, or one of your own, also once it is sold or found. It can show gear, tomes, charms and ingredients.
- `adverts.all` and `adverts.withPlayers` are deprecated and stop working on 2027-03-31. Until then they work as before.
- New field from the API: `previousDefences` of a capture.

## 0.1.3 - 2026-12-30

- `package.json` names the types, so npm shows that the package has them, and TypeScript finds them with the old setting `"moduleResolution": "node10"` too.

## 0.1.2 - 2026-12-29

- New fields from the API: `headquarters` of a territory, `wasHeadquarters` of a capture, `powderSpecial` of a shared item, `rerolls` of a shiny counter, and `changed` of an advert's item.

## 0.1.1 - 2026-12-29

- `itemPictures.shared` and `itemPictures.plain` give the picture of a shared item or of an item of the game, as the bytes of a PNG, in the design `card`, `bars` or `strip`.

## 0.1.0 - 2026-12-28

- The first version: all open data of our API, and all data files.
- With a key: guild members, players, their characters, and adverts with their players.
- `sharedItems.read` gives the item that a player shared from Wynntils, with its rolls.
