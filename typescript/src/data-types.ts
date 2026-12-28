// Written by "npm run types" from descriptions/data.json. Don't change it by hand.

export type Manifest = {
  dataset: string
  /** The newest version, and the name of its folder */
  current: string
  /** The newest game version Wynncraft had announced when this was fetched */
  gameVersion: string
  fetchedAt: string
  /** The SPDX name of the licence of the files. It is not MIT for every dataset. `notice` in manifest.json says who else gets credit */
  license: string
  notice: string
  files: Array<ManifestFile>
  /** Every version still served, oldest first */
  versions: Array<string>
}

export type ManifestFile = {
  /** Seen from this manifest */
  path: string
  /** Bytes */
  size: number
  sha256: string
  rows?: number
  /** The addresses it was made from */
  sources?: Array<string>
}

/** A weapon, a piece of armour or an accessory */
export type Gear = {
  /** Wynncraft's internal name. It stays the same when the shown name changes */
  id: string
  /** The name shown in the game. Two items can share one */
  name: string
  /** Only for ascended mythics, such as "Ascended Warp" for the ID "Masterwork Warp". The item itself shows only "Warp" in the game, but items shared from Wynntils say "Ascended Warp". Before version 4.2.15 of Wynntils they said "Masterwork Warp" */
  otherName?: string
  /** Names that it was shown with before, the oldest first. They come from our own versions, so nothing from before game version 2.2.7_5 is here. Such a name can belong to another item now: "Paradox" is the name of the item with the ID "One For All", and the ID of the one called "Dragon Dance". So look for an item by its present name first */
  earlierNames: Array<EarlierName>
  /** weapon, armour or accessory */
  type: string
  /** Such as "bow", "helmet" or "ring" */
  subType: string
  tier: string
  /** The combat level it needs */
  level: number
  /** The only class that can use it */
  class?: string
  /** The quest it needs, written as in the requirements in map/v1 */
  quest?: string
  /** The skill points it needs */
  skillPoints: Record<string, number>
  attackSpeed?: string
  averageDps?: number
  powderSlots?: number
  elements: Array<string>
  /** Damage, health and defences before any bonus */
  base: Record<string, Stat>
  /** The bonuses it gives, by name */
  identifications: Record<string, Stat>
  /** True when there is nothing to identify: you get it identified, or none of its bonuses vary */
  identified: boolean
  /** By ID, such as "PHANTOM_SLIP". Wynncraft uses these IDs for sets. For gear it gives only the shown name, so we make the ID from that: in capitals, without apostrophes, and with _ between words */
  majorIds: Record<string, GearMajorId>
  /** IDs in sets.json */
  sets: Array<string>
  /** Such as "untradable". Missing when there is none */
  restriction?: string
  /** Where it drops, such as "normal", "lootchest" or "never" */
  dropRestriction: string
  dropSource?: DropSource
  allowCraftsman?: boolean
  lore: Array<Text>
  emblem: string
  icon: Icon
}

export type EarlierName = {
  name: string
  /** The game version in which we first saw another name */
  until: string
}

/** For a bonus, min is the worst roll, max the best and raw the value before rolling. A cost has a higher min than max. For weapon damage and for ingredients, min and max are the range, and raw is only the same as min. All three are equal when the value never varies */
export type Stat = {
  min: number
  max: number
  raw: number
}

export type GearMajorId = {
  /** The name shown in the game */
  name: string
  description: Array<Text>
}

/** A piece of text in one style. Join every `text` for the plain text */
export type Text = {
  text: string
  /** Like #ffaa00 */
  color?: string
  bold?: boolean
  italic?: boolean
  underline?: boolean
  strikethrough?: boolean
  /** Only for text that needs another Wynncraft font, such as the icons in "common" */
  font?: string
}

export type DropSource = {
  /** Such as "raid" or "merchant" */
  types: Array<string>
  name?: string
  event?: string
  /** Missing when it has no single place, such as for guild rewards */
  location?: DropSourceLocation
}

export type DropSourceLocation = {
  x: number
  y: number
  z: number
  radius?: number
}

export type Icon = {
  /** "attribute" for a Minecraft item with model data, "skin" for a player head */
  format: string
  /** The skin ID of a player head */
  value: string | IconItem
}

export type IconItem = {
  /** The Minecraft item */
  id: string
  name: string
  customModelData: number | CustomModelData
}

export type CustomModelData = {
  rangeDispatch: Array<number>
  select?: Array<string>
}

/** A gathering tool */
export type Tool = {
  /** Wynncraft's internal name. It stays the same when the shown name changes */
  id: string
  /** The name shown in the game. Two items can share one */
  name: string
  /** Names that it was shown with before, the oldest first. They come from our own versions, so nothing from before game version 2.2.7_5 is here. Such a name can belong to another item now: "Paradox" is the name of the item with the ID "One For All", and the ID of the one called "Dragon Dance". So look for an item by its present name first */
  earlierNames: Array<EarlierName>
  /** axe, pickaxe, rod or scythe */
  subType: string
  tier: string
  /** The gathering level it needs */
  level: number
  gatheringSpeed: number
  /** In points, not in thousandths as for recipes and ingredients */
  durability: number
  /** Such as "untradable". Missing when there is none */
  restriction?: string
  /** Where it drops, such as "normal", "lootchest" or "never" */
  dropRestriction: string
  allowCraftsman?: boolean
  emblem: string
  icon: Icon
}

export type Ingredient = {
  /** Wynncraft's internal name. It stays the same when the shown name changes */
  id: string
  /** The name shown in the game. Two items can share one */
  name: string
  /** Names that it was shown with before, the oldest first. They come from our own versions, so nothing from before game version 2.2.7_5 is here. Such a name can belong to another item now: "Paradox" is the name of the item with the ID "One For All", and the ID of the one called "Dragon Dance". So look for an item by its present name first */
  earlierNames: Array<EarlierName>
  /** TIER_0 to TIER_3, the stars it has */
  tier: string
  /** The crafting level it needs */
  level: number
  /** The professions that can use it */
  skills: Array<string>
  /** The bonuses it gives, by name */
  identifications: Record<string, Stat>
  /** Changes to crafted gear only. durabilityModifier is in thousandths: -1000 is one point less */
  itemOnly: Record<string, number>
  /** Changes to food, potions and scrolls only */
  consumableOnly: Record<string, number>
  /** How much stronger, in percent, it makes ingredients around it */
  positionModifiers: Record<string, number>
  droppedBy: Array<EnemyDrop>
  emblem: string
  icon: Icon
}

export type EnemyDrop = {
  /** The enemy, without colour codes */
  name: string
  /** Empty when Wynncraft doesn't say where */
  locations: Array<EnemyDropLocation>
}

export type EnemyDropLocation = {
  x: number
  y: number
  z: number
  radius: number
}

/** A refined gathering material, used in recipes */
export type Material = {
  /** Wynncraft's internal name. It stays the same when the shown name changes */
  id: string
  /** The name shown in the game. Two items can share one */
  name: string
  /** Names that it was shown with before, the oldest first. They come from our own versions, so nothing from before game version 2.2.7_5 is here. Such a name can belong to another item now: "Paradox" is the name of the item with the ID "One For All", and the ID of the one called "Dragon Dance". So look for an item by its present name first */
  earlierNames: Array<EarlierName>
  /** The profession that gathers it */
  subType: string
  /** The gathering level it needs */
  level: number
  /** The chance of each tier, as Wynncraft gives it */
  chances: Record<string, number>
  lore: Array<Text>
  emblem: string
  icon: Icon
}

export type Recipe = {
  /** Wynncraft's internal name. It stays the same when the shown name changes */
  id: string
  /** What it makes, such as "boots" or "food" */
  type: string
  /** The profession that crafts it */
  skill: string
  level: WholeRange
  materials: Array<RecipeMaterial>
  /** Missing for rings, bracelets and necklaces */
  healthOrDamage?: Range
  /** In thousandths: 1000 is one point. Only for gear */
  durability?: Range
  /** In seconds. Only for food, potions and scrolls */
  duration?: Range
  /** The duration when no ingredient is used */
  basicDuration?: Range
  xp: number
}

export type WholeRange = {
  min: number
  max: number
}

export type RecipeMaterial = {
  /** An ID in materials.json */
  material: string
  amount: number
}

export type Range = {
  min: number
  max: number
}

export type ItemSet = {
  /** Wynncraft's internal name. It stays the same when the shown name changes */
  id: string
  /** The name shown in the game */
  name: string
  /** IDs in gear.json. Empty for sets whose parts Wynncraft doesn't list */
  parts: Array<string>
  /** The total bonus, by how many parts are worn */
  bonuses: Record<string, ItemSetBonus>
}

export type ItemSetBonus = {
  /** IDs in major-ids.json */
  majorIds: Array<string>
  identifications: Record<string, number>
}

export type Tome = {
  /** Wynncraft's internal name. It stays the same when the shown name changes */
  id: string
  /** The name shown in the game. Two items can share one */
  name: string
  /** Names that it was shown with before, the oldest first. They come from our own versions, so nothing from before game version 2.2.7_5 is here. Such a name can belong to another item now: "Paradox" is the name of the item with the ID "One For All", and the ID of the one called "Dragon Dance". So look for an item by its present name first */
  earlierNames: Array<EarlierName>
  /** Such as "weapon_tome" */
  subType: string
  tier: string
  /** The combat level it needs */
  level: number
  /** Only for what looks like an old copy of another tome: the ID of the tome that has this name now. Players can still own a copy. Its other values are nearly always the same */
  oldCopyOf?: string
  /** The bonuses it gives, by name */
  identifications: Record<string, Stat>
  /** Such as "untradable". Missing when there is none */
  restriction?: string
  /** Where it drops, such as "normal", "lootchest" or "never" */
  dropRestriction: string
  dropSource?: DropSource
  allowCraftsman?: boolean
  emblem: string
  icon: Icon
}

export type Charm = {
  /** Wynncraft's internal name. It stays the same when the shown name changes */
  id: string
  /** The name shown in the game. Two items can share one */
  name: string
  /** Names that it was shown with before, the oldest first. They come from our own versions, so nothing from before game version 2.2.7_5 is here. Such a name can belong to another item now: "Paradox" is the name of the item with the ID "One For All", and the ID of the one called "Dragon Dance". So look for an item by its present name first */
  earlierNames: Array<EarlierName>
  tier: string
  /** The combat level it needs */
  level: number
  /** What it always gives */
  base: Record<string, Stat>
  /** The bonuses it gives, by name */
  identifications: Record<string, Stat>
  /** Such as "untradable". Missing when there is none */
  restriction?: string
  /** Where it drops, such as "normal", "lootchest" or "never" */
  dropRestriction: string
  allowCraftsman?: boolean
  emblem: string
  icon: Icon
}

export type MajorId = {
  /** Such as "PHANTOM_SLIP", the same as on gear and on sets. How it is made for gear is said there */
  id: string
  /** The name shown in the game. Missing when only sets have it, because Wynncraft gives no more than an ID there */
  name?: string
  /** What it does, in words. Missing for the same ones as `name`, and for the same reason */
  description?: Array<Text>
}

export type Bonus = {
  /** Wynncraft's own key, as in the `identifications` of items and sets and the `base` of charms */
  id: string
  /** As the game shows it. For a spell cost, items show the name of the spell instead, such as "Heal Cost". X-Y stands for the levels on the charm, which Wynncraft's API doesn't give */
  label: string
  /** What comes right after the number, such as "%", "/3s" or " tier" with a space. Missing when there is none */
  unit?: string
  /** True for spell costs and for damage taken from mobs. The best roll of a spell cost is its `max`, and of damage taken its `min` */
  lowerIsBetter: boolean
  /** Its place among the lines of an item in the game, from 1 */
  order: number
  /** Its number in items shared from Wynntils. Missing when Wynntils has none */
  wynntilsNumber?: number
}

export type AttackSpeed = {
  /** Wynncraft's own key, as in the `attackSpeed` of gear */
  id: string
  /** The average damage times this is `averageDps` */
  hitsPerSecond: number
}

export type Changelog = {
  /** The version before this one, or null for the first */
  from: string | null
  to: string
  /** When this version was fetched */
  fetchedAt: string
  /** When the source was last seen to still give the version before */
  checkedAt?: string
  /** Those of corrections.json that this version has */
  corrections?: Array<Correction>
  /** By file. Files that stayed the same are left out */
  files: Record<string, ChangelogFile>
}

/** A single mistake in Wynncraft's data that is right in our files. When the field is a list, `wynncraft` and `ours` are one entry of it, unless they are lists themselves */
export type Correction = {
  /** The dataset and the file, such as "items/gear" */
  file: string
  /** The ID of the row */
  id: string
  /** Written as in changelog.json, such as "links" or "identifications.rawHealth" */
  field: string
  /** Wynncraft's value, in the form of our files. Missing when it has none */
  wynncraft?: unknown
  /** The value in our file. Missing when we leave it out */
  ours?: unknown
  /** Why we changed it */
  reason: string
  /** How we know, with links. It says so when nobody has looked in the game */
  proof: string
}

export type ChangelogFile = {
  added: Array<string>
  removed: Array<string>
  /** By ID, then by field. A missing "from" or "to" means the field was not there */
  changed: Record<string, Record<string, ChangedField>>
}

export type ChangedField = {
  from?: unknown
  to?: unknown
}

export type History = {
  notice: string
  /** The times that we have copies of, and where they are from */
  recorded: Array<HistoryRecorded>
  /** What isn't listed, although it differs between two copies, with the reason */
  leftOut: Array<LeftOut>
  /** Every item that was added, removed or changed, or that has `firstSeenAt`. One that is not here stayed the same, except for what `leftOut` names */
  items: Array<ItemHistory>
}

export type HistoryRecorded = {
  files: Array<string>
  /** The first copy. What an item was like before is unknown */
  from: string
  /** The last copy. Missing for the one that goes on */
  until?: string
  source: string
}

export type LeftOut = {
  files: Array<string>
  /** Paths in the row, with everything below them. * stands for any key */
  fields: Array<string>
  /** Changes seen from this time on are left out. Missing for: from the start */
  from?: string
  /** The last time that this counts for. Missing for: until today */
  until?: string
  reason: string
}

export type ItemHistory = {
  /** The file that has or had the item, such as "gear" for gear.json */
  file: string
  /** The same ID as in that file. Before Wynn 2.0 it is the name, because items had no ID then */
  id: string
  /** The name it is shown with now, or was when it went */
  name: string
  /** The time of the first copy with this item, when we can't tell if it was added then. An older copy had another item with the same shown name, and could only hold one of them */
  firstSeenAt?: string
  /** The oldest first. Empty for an item that is only here because of `firstSeenAt` */
  changes: Array<HistoryChange>
}

export type HistoryChange = {
  what: string
  /** When we last know that it was still as before. It happened between this time and `seenAt` */
  after: string
  /** When we first saw it like this */
  seenAt: string
  /** The newest version in the Wynncraft news at `seenAt`. Missing before October 2025, because the news goes back no further */
  gameVersion?: string
  /** By path in the row, as in changelog.json. A missing "from" or "to" means the field was not there. Only for "changed" */
  fields?: Record<string, ChangedField>
}

/** One ability in a class tree */
export type Ability = {
  /** Wynncraft's own key for the ability */
  id: string
  name: string
  /** archer, assassin, mage, shaman or warrior */
  class: string
  /** The archetype it counts towards, an ID in archetypes.json */
  archetype?: string
  /** Ability points */
  cost: number
  requires: AbilityRequires
  /** IDs of the abilities it is joined to in the tree */
  links: Array<string>
  /** IDs of abilities that can't be used together with it. A lock is always on both abilities */
  blocks: Array<string>
  page: number
  position: AbilityPosition
  description: Array<Text>
  icon: Icon
}

export type AbilityRequires = {
  /** IDs of abilities that must be unlocked */
  abilities: Array<string>
  archetype?: AbilityRequiresArchetype
  combatLevel?: number
}

export type AbilityRequiresArchetype = {
  id: string
  amount: number
}

/** On its page: x 1 to 9, y 1 to 6 */
export type AbilityPosition = {
  x: number
  y: number
}

export type Archetype = {
  /** Wynncraft's own key for the archetype */
  id: string
  name: string
  /** archer, assassin, mage, shaman or warrior */
  class: string
  description: Array<Text>
  shortDescription: Array<Text>
  icon: Icon
}

export type Aspect = {
  /** Wynncraft's own key for the aspect */
  id: string
  name: string
  /** archer, assassin, mage, shaman or warrior */
  class: string
  rarity: string
  tiers: Array<AspectTier>
  icon: Icon
}

export type AspectTier = {
  /** How many of this aspect the tier needs */
  threshold: number
  description: Array<Text>
}

/** A place on the official map */
export type Marker = {
  /** Made by us from the name, the icon and the place, as Wynncraft gives them. It stays the same when we correct one of them, and changes when Wynncraft does */
  id: string
  name: string
  icon: string
  x: number
  y: number
  z: number
}

export type GatheringNode = {
  /** Made by us from the resource, the type and the place, as Wynncraft gives them. It stays the same when we correct one of them, and changes when Wynncraft does */
  id: string
  /** Such as "COPPER". Wynncraft doesn't say whether a node is ore, a tree, a crop or fish. Most names make it clear, but two don't: "DERNIC" can be all four, and "MOLTEN" can be ore or fish */
  resource: string
  /** NODE, WALL or CORNER */
  type: string
  /** The gathering level it needs */
  level: number
  x: number
  y: number
  z: number
  angle: number
}

export type WorldEvent = {
  /** Wynncraft's own key */
  id: string
  name: string
  lore?: string
  difficulty?: string
  /** The level of the event itself, which the game shows. The level that a player needs is the "COMBAT_LEVEL" in `requirements`, and is mostly lower */
  level?: number
  length?: string
  requirements: Array<Requirement>
  /** Reward text, by the level from which it applies */
  rewardsByLevel: Record<string, Array<string>>
  locations: Array<WorldEventLocation>
}

/** Names of quests are written as in items/v1 */
export type Requirement = {
  /** Such as "COMBAT_LEVEL" or "QUEST" */
  type: string
  value: string | number
}

export type WorldEventLocation = {
  event?: Place
  spawn?: Place
  reward?: Place
  radius?: number
  spawnRadius?: number
}

export type Place = {
  x: number
  y: number
  z: number
}

export type TimeTrial = {
  /** Wynncraft's own key */
  id: string
  name: string
  lore?: string
  difficulty?: string
  level?: number
  length?: string
  requirements: Array<Requirement>
  subtitle?: string
  region?: string
  location?: Place
  mounts: Array<string>
  /** Seconds */
  timeLimit?: number
  checkpoints: number
  medals: Array<TimeTrialMedal>
  dailyRewards: TimeTrialDailyRewards
  /** Reward text from the Content Book */
  rewards: Array<string>
}

export type TimeTrialMedal = {
  name: string
  /** Seconds */
  requiredTime?: number
  experience: number
  emeralds: WholeRange
  chests: Array<TimeTrialMedalChest>
}

export type TimeTrialMedalChest = {
  amount: WholeRange
  items: Array<TimeTrialMedalChestItem>
}

export type TimeTrialMedalChestItem = {
  /** The name to show. "Unknown reward" when Wynncraft only gives a code that we can't read */
  name: string
  /** What Wynncraft sends when it gives no name, such as "GROOT IngredientBag1". Two rewards can share a name and differ only here, such as the crafter bags of two raids */
  code?: string
  type: string
  tier?: string
  amount: number
}

export type TimeTrialDailyRewards = {
  experience: number
  emeralds: WholeRange
  traits: Array<TimeTrialDailyRewardsTrait>
}

export type TimeTrialDailyRewardsTrait = {
  trait: string
  limit?: number
}

/** A lootrun camp. What it drops is in loot/v1 */
export type Camp = {
  /** Wynncraft's own key */
  id: string
  name: string
  lore?: string
  difficulty?: string
  level?: number
  length?: string
  requirements: Array<Requirement>
  location?: Place
}

/** What it drops is in loot/v1 */
export type Raid = {
  /** Wynncraft's own key */
  id: string
  name: string
  lore?: string
  difficulty?: string
  level?: number
  length?: string
  requirements: Array<Requirement>
  /** As Wynncraft gives it: inside the raid. Most entrances are in markers.json, with the raid's name. The one of Orphion's Nexus of Light isn't, because Wynncraft leaves it out */
  location?: Place
}

/** A territory that guilds fight for. Who holds it now is not here */
export type Territory = {
  /** The same as `name`, which is what Wynncraft's list of territories and other APIs use */
  id: string
  name: string
  /** A rectangle on the map, from its north-west corner to its south-east corner */
  area: TerritoryArea
  /** IDs of the territories it is joined to by a trading route */
  neighbours: Array<string>
  /** What it makes */
  resources: Array<TerritoryResource>
}

export type TerritoryArea = {
  minX: number
  minZ: number
  maxX: number
  maxZ: number
}

export type TerritoryResource = {
  /** EMERALD, ORE, WOOD, FISH or CROP */
  type: string
  /** Before any upgrade of the guild that holds it */
  perHour: number
}

/** What a lootrun camp or a raid gives now. The rewards rotate, so an old copy is wrong. `fetchedAt` in manifest.json says how old this one is */
export type LootPool = {
  /** Wynncraft's own key, the same as in camps.json and raids.json */
  id: string
  name: string
  /** CAMP or RAID */
  type: string
  /** What a player at the highest level can get. Raids give lower levels something else */
  rewards: Array<Reward>
}

export type Reward = {
  /** ITEM, TOME, ASPECT, INGREDIENT, WARD or CURRENCY */
  type: string
  /** The name to show. "Unknown reward" when Wynncraft only gives a code that we can't read */
  name: string
  /** What Wynncraft sends when it gives no name, such as "GROOT IngredientBag1". Two rewards can share a name and differ only here, such as the crafter bags of two raids */
  code?: string
  /** Where the reward is described, such as "items/gear" */
  file?: string
  /** Its ID in that file. Missing for things Wynncraft doesn't list, such as keys */
  id?: string
  tier?: string
  amount: number
  /** Given without any luck or choice */
  always: boolean
  shiny?: boolean
}

/** What a material gives a mount that eats it */
export type MountFood = {
  /** An ID in items/materials.json */
  id: string
  /** By trait, written as in the `dailyRewards` of map/time-trials.json. Horses and adasaurs show ALTITUDE as Jump Height */
  traits: Record<string, number>
}

export type MountColour = {
  /** Wynntils' own key. Wynncraft's API doesn't have the colours */
  id: string
  name: string
  /** Its number in items shared from Wynntils */
  wynntilsNumber: number
  /** The mounts that can have it, and as which of their two colours */
  mounts: Array<MountColourMount>
}

export type MountColourMount = {
  /** horse, wyvern or adasaur */
  mount: string
  /** primary or secondary */
  type: string
}

/** Something that a shiny mythic can count, such as "Raids Won" */
export type ShinyStat = {
  /** Wynntils' own key. Wynncraft's API doesn't have these */
  id: string
  /** As the game shows it */
  label: string
  /** Its number in items shared from Wynntils */
  wynntilsNumber: number
}

/** A place that the V.S.S. Seaskipper sails to. Its dock is the marker called "Seaskipper Fast Travel" inside `area` */
export type SeaskipperDestination = {
  /** The same as `name` */
  id: string
  /** As on the boat pass */
  name: string
  /** The combat level that Wynntils shows for it. We don't know whether the game asks for it */
  level: number
  /** A rectangle on the map, from its north-west corner to its south-east corner */
  area: TerritoryArea
}

/** An item that has no source in Wynncraft's API, with the places it comes from */
export type ItemSources = {
  /** The file that has the item, such as "items/gear" */
  file: string
  /** Its ID in that file */
  id: string
  sources: Array<ItemSourcesSource>
}

export type ItemSourcesSource = {
  /** Such as "raid" or "merchant". The same words as `types` in `dropSource` of gear, and some more */
  type: string
  /** Of the place, enemy, quest or event. Missing when there is no single one */
  name?: string
}

/** A task that a lootrun can lead to */
export type LootrunTask = {
  /** Made from its name and place. It changes when one of them does */
  id: string
  name: string
  /** The ID of its lootrun camp in map/camps.json, which is also the one in loot/pools.json */
  camp: string
  /** What to do there, such as "loot" */
  type: string
  location: Place
}

/** Every finished month that is published here */
export type MonthList = {
  /** The newest revision of each month, newest first */
  data: Array<Month>
  /** Older revisions. Their files stay at their address */
  replaced: Array<Month>
}

export type Month = {
  /** Such as "2026-12" */
  month: string
  /** Goes up when the files are made again to correct something */
  revision: number
  /** What was wrong in the revision before, and is different now. Null for the first */
  change: string | null
  madeAt: string
  /** When the files start: with the month, or in the first month when we started recording */
  startedAt: string
  /** When the month ended */
  endedAt: string
  /** True when nothing of the month is missing. If it is false, `notRecorded` says how much is */
  whole: boolean
  /** What is missing, counted from the first of the month */
  notRecorded: MonthNotRecorded
  /** The licence of the files. Its text is in /LICENSE.txt */
  license: string
  notice: string
  files: Array<MonthFile>
}

export type MonthNotRecorded = {
  /** Minutes in which we may have missed captures */
  territoryMinutes: number
  /** Days without guild totals */
  guildDays: number
  /** Rankings of a single raid that we have no numbers of. There are five a day */
  raidRankings: number
  /** Minutes in which we didn't count the players */
  worldMinutes: number
}

export type MonthFile = {
  /** Where to get it, after the address */
  path: string
  /** Bytes */
  size: number
  /** Of the file as you download it, before you unpack it */
  sha256: string
  /** Without the line that names the columns */
  rows: number
}

/** Every dataset that is published here */
export type Index = {
  notice: string
  datasets: Array<IndexDataset>
  months?: IndexMonths
}

export type IndexDataset = {
  dataset: string
  /** The form of the data, such as "v1" */
  version: string
  /** Where its manifest is, seen from this index */
  manifest: string
  /** The newest version, and the name of its folder */
  current: string
  /** The newest game version Wynncraft had announced when this was fetched */
  gameVersion: string
  /** The SPDX name of the licence of the files. It is not MIT for every dataset. `notice` in manifest.json says who else gets credit */
  license: string
  /** When the newest version was fetched */
  fetchedAt: string
  /** When its source was last seen to give this same data. An old time means that updates have stopped or wait for a person */
  checkedAt: string
}

/** The history of each finished month */
export type IndexMonths = {
  /** Where the list of all months is, seen from this index */
  list: string
  /** The newest month, such as "2026-12". Missing before there is one */
  newest?: string
  /** The licence of the files. Its text is in /LICENSE.txt */
  license: string
}
