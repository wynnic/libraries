# Changes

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
