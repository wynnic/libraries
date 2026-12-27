# placeholder

Libraries for our API and data files, for TypeScript and JavaScript. Not released yet, and the name is a placeholder. This is not an official Wynncraft project.

## Data files

Items, abilities, the map and loot, each with one call and full types. You need no key.

```ts
import { Client, type data } from 'placeholder'

const api = new Client({ folder: 'wynncraft-data' })
const gear: data.Gear[] = await api.files.gear()
const pools = await api.files.lootPools()
```

- A file is fetched once for each version. The manifest is asked for at most every five minutes.
- Each newest file is compared with the SHA-256 in the manifest, and a wrong one is never given out.
- With a `folder`, files are kept there too and used when the address is down, also after a restart. Several programs can share it. Older versions stay until you delete them. Leave it out in web pages.
- `api.files.gear({ version: '2.2.7_5-13e00303' })` gives one fixed version. The manifest only has the SHA-256 of the newest version, so an older one is not compared.
- `history`, `historyBeforeWynn2` and `corrections` have no version and no SHA-256.
- Everybody who asks gets the same object, so make a copy before you change one.
- `itemSources` and `lootrunTasks` are not for commercial use (CC BY-NC-SA 4.0).
