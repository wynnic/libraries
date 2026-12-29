# Changes

## 0.1.2 - 2026-12-29

- New fields from the API: `headquarters` of a territory, `wasHeadquarters` of a capture, `powderSpecial` of a shared item, `rerolls` of a shiny counter, and `changed` of an advert's item.
- The records of these answers have more parts. Only code that makes one itself, such as a test, has to add them.

## 0.1.1 - 2026-12-29

- `itemPictures().shared` and `itemPictures().plain` give the picture of a shared item or of an item of the game, as the bytes of a PNG, in the design `card`, `bars` or `strip`.

## 0.1.0 - 2026-12-28

- The first version: all open data of our API, and all data files.
- Players, members of guilds, and who posted an advert, with a key. A lookup says when our API is busy, for how long, and where Wynncraft answers the same.
- `sharedItems().read` gives the item that a player shared from Wynntils, with its rolls.
