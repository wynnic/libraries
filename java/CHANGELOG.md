# Changes

## 0.1.6 - 2027-01-02

- New fields from the API: `treasury`, `defences` and `resources` of a territory. Each resource has how much the territory makes in an hour, how much is in store and how much fits in. They are null for times before 2 January 2027.
- `territories().states` gives these values of one territory over time, newest first and in pages. A day has about 1,440 entries, so give it a time or a limit.
- `headquarters` of a territory is known for past moments too, since 2 January 2027.
- The API now draws Bars when you ask for a picture of an item without a `design`. Give `card` to get the Card as before.
- The record of a territory has three more parts. Only code that makes one itself, such as a test, has to add them.

## 0.1.5 - 2026-12-31

- `playerPictures().get` gives a picture of a player as the bytes of a PNG. It has their skin, ranks, guild, totals, raids and highest characters. [The API's docs](https://api.wynnic.com/docs#tag/players) show one of a made-up player.
- It needs a key that can look up players, and has the same rules and limits. The library doesn't keep the picture in memory or on the disk, so each call asks for a new one.
- When our API is full or can't be reached, the call fails with a `BusyException`, as those for players do. Its `address()` is where Wynncraft has what is in the picture.

## 0.1.4 - 2026-12-31

- **If your program compares the XP of a guild on two days, please check it.** The explanation of `guilds().days` said to subtract them. That is wrong after a level-up, because `xp` starts again with each level. The new field `xpNeeded` has all the XP that the level needs, and the explanation says how to count with it.
- The records of a guild's day have one more part for that. Only code that makes one itself, such as a test, has to add it.
- `territories().follow` gives every new capture to a function of yours, page by page, until you close it. It asks again at once after a page with captures, and waits 11 to 12 seconds after an empty one, or longer if the API says so. An error ends it and reaches your second function.
- When you cancel a call and nobody else waits for the same answer, its request can now stop too.
- `files().manifest` gives the newest version of a dataset with its files, or an error if it can't be read now. With its `current()` you get several files of one version, and a new version that can't be read is an error too. A program that reads each new version that way doesn't keep the ones before in memory.
- [What a new version can change](https://github.com/wynnic/libraries/blob/main/COMPATIBILITY.md) is written down now, and when an old Java or Gson is dropped.

## 0.1.3 - 2026-12-30

- `adverts().now` and `adverts().nowWithPlayers` read the new version of the adverts. It also has what the old one leaves out: several items in one advert, ingredients for sale, adverts that are open to offers, and what is reserved.
- **If you change from `adverts().all` to `adverts().now`, read `priceFor` before you show a `price`.** The price can now be for all of `amount` together, or null.
- `itemPictures().advert` gives a picture of an advert, as the bytes of a PNG. Give it an advert from `adverts().now`, or one of your own, also once it is sold or found. It can show gear, tomes, charms and ingredients.
- `adverts().all` and `adverts().withPlayers` are deprecated and stop working on 2027-03-31. Until then they work as before. The compiler warns about them, so a build that takes warnings for errors stops there.
- New field from the API: `previousDefences` of a capture. Its record has one more part. Only code that makes one itself, such as a test, has to add it.

## 0.1.2 - 2026-12-29

- New fields from the API: `headquarters` of a territory, `wasHeadquarters` of a capture, `powderSpecial` of a shared item, `rerolls` of a shiny counter, and `changed` of an advert's item.
- The records of these answers have more parts. Only code that makes one itself, such as a test, has to add them.

## 0.1.1 - 2026-12-29

- `itemPictures().shared` and `itemPictures().plain` give the picture of a shared item or of an item of the game, as the bytes of a PNG, in the design `card`, `bars` or `strip`.

## 0.1.0 - 2026-12-28

- The first version: all open data of our API, and all data files.
- Players, members of guilds, and who posted an advert, with a key. A lookup says when our API is busy, for how long, and where Wynncraft answers the same.
- `sharedItems().read` gives the item that a player shared from Wynntils, with its rolls.
