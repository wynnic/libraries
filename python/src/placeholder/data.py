# Written by scripts/write_types.py from descriptions/data.json. Don't change it by hand.

from __future__ import annotations

from typing import Any, NotRequired, TypedDict


class ManifestFile(TypedDict):
    path: str
    """Seen from this manifest"""
    size: float
    """Bytes"""
    sha256: str
    rows: NotRequired[float]
    sources: NotRequired[list[str]]
    """The addresses it was made from"""


class Manifest(TypedDict):
    dataset: str
    current: str
    """The newest version, and the name of its folder"""
    gameVersion: str
    """The newest game version Wynncraft had announced when this was fetched"""
    fetchedAt: str
    license: str
    """The SPDX name of the licence of the files. It is not MIT for every dataset. `notice` in manifest.json says who else gets credit"""
    notice: str
    files: list[ManifestFile]
    versions: list[str]
    """Every version still served, oldest first"""


class EarlierName(TypedDict):
    name: str
    until: str
    """The game version in which we first saw another name"""


class Stat(TypedDict):
    """For a bonus, min is the worst roll, max the best and raw the value before rolling. A cost has a higher min than max. For weapon damage and for ingredients, min and max are the range, and raw is only the same as min. All three are equal when the value never varies"""

    min: float
    max: float
    raw: float


class Text(TypedDict):
    """A piece of text in one style. Join every `text` for the plain text"""

    text: str
    color: NotRequired[str]
    """Like #ffaa00"""
    bold: NotRequired[bool]
    italic: NotRequired[bool]
    underline: NotRequired[bool]
    strikethrough: NotRequired[bool]
    font: NotRequired[str]
    """Only for text that needs another Wynncraft font, such as the icons in "common\""""


class DropSourceLocation(TypedDict):
    """Missing when it has no single place, such as for guild rewards"""

    x: float
    y: float
    z: float
    radius: NotRequired[float]


class DropSource(TypedDict):
    types: list[str]
    """Such as "raid" or "merchant\""""
    name: NotRequired[str]
    event: NotRequired[str]
    location: NotRequired[DropSourceLocation]
    """Missing when it has no single place, such as for guild rewards"""


class IconValueCustomModelData(TypedDict):
    rangeDispatch: list[float]
    select: NotRequired[list[str]]


class IconValue(TypedDict):
    id: str
    """The Minecraft item"""
    name: str
    customModelData: float | IconValueCustomModelData


class Icon(TypedDict):
    format: str
    """"attribute" for a Minecraft item with model data, "skin" for a player head"""
    value: str | IconValue


class Tool(TypedDict):
    """A gathering tool"""

    id: str
    """Wynncraft's internal name. It stays the same when the shown name changes"""
    name: str
    """The name shown in the game. Two items can share one"""
    earlierNames: list[EarlierName]
    """Names that it was shown with before, the oldest first. They come from our own versions, so nothing from before game version 2.2.7_5 is here. Such a name can belong to another item now: "Paradox" is the name of the item with the ID "One For All", and the ID of the one called "Dragon Dance". So look for an item by its present name first"""
    subType: str
    """axe, pickaxe, rod or scythe"""
    tier: str
    level: float
    """The gathering level it needs"""
    gatheringSpeed: float
    durability: float
    """In points, not in thousandths as for recipes and ingredients"""
    restriction: NotRequired[str]
    """Such as "untradable". Missing when there is none"""
    dropRestriction: str
    """Where it drops, such as "normal", "lootchest" or "never\""""
    allowCraftsman: NotRequired[bool]
    emblem: str
    icon: Icon


class EnemyDropLocation(TypedDict):
    x: float
    y: float
    z: float
    radius: float


class EnemyDrop(TypedDict):
    name: str
    """The enemy, without colour codes"""
    locations: list[EnemyDropLocation]
    """Empty when Wynncraft doesn't say where"""


class Material(TypedDict):
    """A refined gathering material, used in recipes"""

    id: str
    """Wynncraft's internal name. It stays the same when the shown name changes"""
    name: str
    """The name shown in the game. Two items can share one"""
    earlierNames: list[EarlierName]
    """Names that it was shown with before, the oldest first. They come from our own versions, so nothing from before game version 2.2.7_5 is here. Such a name can belong to another item now: "Paradox" is the name of the item with the ID "One For All", and the ID of the one called "Dragon Dance". So look for an item by its present name first"""
    subType: str
    """The profession that gathers it"""
    level: float
    """The gathering level it needs"""
    chances: dict[str, float]
    """The chance of each tier, as Wynncraft gives it"""
    lore: list[Text]
    emblem: str
    icon: Icon


class RecipeMaterial(TypedDict):
    material: str
    """An ID in materials.json"""
    amount: float


class Range(TypedDict):
    min: float
    max: float


class ItemSetBonuses(TypedDict):
    majorIds: list[str]
    """IDs in major-ids.json"""
    identifications: dict[str, float]


class ItemSet(TypedDict):
    id: str
    """Wynncraft's internal name. It stays the same when the shown name changes"""
    name: str
    """The name shown in the game"""
    parts: list[str]
    """IDs in gear.json. Empty for sets whose parts Wynncraft doesn't list"""
    bonuses: dict[str, ItemSetBonuses]
    """The total bonus, by how many parts are worn"""


class Tome(TypedDict):
    id: str
    """Wynncraft's internal name. It stays the same when the shown name changes"""
    name: str
    """The name shown in the game. Two items can share one"""
    earlierNames: list[EarlierName]
    """Names that it was shown with before, the oldest first. They come from our own versions, so nothing from before game version 2.2.7_5 is here. Such a name can belong to another item now: "Paradox" is the name of the item with the ID "One For All", and the ID of the one called "Dragon Dance". So look for an item by its present name first"""
    subType: str
    """Such as "weapon_tome\""""
    tier: str
    level: float
    """The combat level it needs"""
    oldCopyOf: NotRequired[str]
    """Only for what looks like an old copy of another tome: the ID of the tome that has this name now. Players can still own a copy. Its other values are nearly always the same"""
    identifications: dict[str, Stat]
    """The bonuses it gives, by name"""
    restriction: NotRequired[str]
    """Such as "untradable". Missing when there is none"""
    dropRestriction: str
    """Where it drops, such as "normal", "lootchest" or "never\""""
    dropSource: NotRequired[DropSource]
    allowCraftsman: NotRequired[bool]
    emblem: str
    icon: Icon


class Charm(TypedDict):
    id: str
    """Wynncraft's internal name. It stays the same when the shown name changes"""
    name: str
    """The name shown in the game. Two items can share one"""
    earlierNames: list[EarlierName]
    """Names that it was shown with before, the oldest first. They come from our own versions, so nothing from before game version 2.2.7_5 is here. Such a name can belong to another item now: "Paradox" is the name of the item with the ID "One For All", and the ID of the one called "Dragon Dance". So look for an item by its present name first"""
    tier: str
    level: float
    """The combat level it needs"""
    base: dict[str, Stat]
    """What it always gives"""
    identifications: dict[str, Stat]
    """The bonuses it gives, by name"""
    restriction: NotRequired[str]
    """Such as "untradable". Missing when there is none"""
    dropRestriction: str
    """Where it drops, such as "normal", "lootchest" or "never\""""
    allowCraftsman: NotRequired[bool]
    emblem: str
    icon: Icon


class MajorId(TypedDict):
    id: str
    """Such as "PHANTOM_SLIP", the same as on gear and on sets. How it is made for gear is said there"""
    name: NotRequired[str]
    """The name shown in the game. Missing when only sets have it, because Wynncraft gives no more than an ID there"""
    description: NotRequired[list[Text]]
    """What it does, in words. Missing for the same ones as `name`, and for the same reason"""


class Bonus(TypedDict):
    id: str
    """Wynncraft's own key, as in the `identifications` of items and sets and the `base` of charms"""
    label: str
    """As the game shows it. For a spell cost, items show the name of the spell instead, such as "Heal Cost". X-Y stands for the levels on the charm, which Wynncraft's API doesn't give"""
    unit: NotRequired[str]
    """What comes right after the number, such as "%", "/3s" or " tier" with a space. Missing when there is none"""
    lowerIsBetter: bool
    """True for spell costs and for damage taken from mobs. The best roll of a spell cost is its `max`, and of damage taken its `min`"""
    order: float
    """Its place among the lines of an item in the game, from 1"""
    wynntilsNumber: NotRequired[float]
    """Its number in items shared from Wynntils. Missing when Wynntils has none"""


class AttackSpeed(TypedDict):
    id: str
    """Wynncraft's own key, as in the `attackSpeed` of gear"""
    hitsPerSecond: float
    """The average damage times this is `averageDps`"""


ChangelogFilesChanged = TypedDict(
    'ChangelogFilesChanged',
    {
        'from': NotRequired[Any],
        'to': NotRequired[Any],
    },
)


class ChangelogFiles(TypedDict):
    added: list[str]
    removed: list[str]
    changed: dict[str, dict[str, ChangelogFilesChanged]]
    """By ID, then by field. A missing "from" or "to" means the field was not there"""


class Correction(TypedDict):
    """A single mistake in Wynncraft's data that is right in our files. When the field is a list, `wynncraft` and `ours` are one entry of it, unless they are lists themselves"""

    file: str
    """The dataset and the file, such as "items/gear\""""
    id: str
    """The ID of the row"""
    field: str
    """Written as in changelog.json, such as "links" or "identifications.rawHealth\""""
    wynncraft: NotRequired[Any]
    """Wynncraft's value, in the form of our files. Missing when it has none"""
    ours: NotRequired[Any]
    """The value in our file. Missing when we leave it out"""
    reason: str
    """Why we changed it"""
    proof: str
    """How we know, with links. It says so when nobody has looked in the game"""


HistoryRecordedItem = TypedDict(
    'HistoryRecordedItem',
    {
        'files': list[str],
        'from': str,
        'until': NotRequired[str],
        'source': str,
    },
)


LeftOut = TypedDict(
    'LeftOut',
    {
        'files': list[str],
        'fields': list[str],
        'from': NotRequired[str],
        'until': NotRequired[str],
        'reason': str,
    },
)


HistoryChangeFields = TypedDict(
    'HistoryChangeFields',
    {
        'from': NotRequired[Any],
        'to': NotRequired[Any],
    },
)


class HistoryChange(TypedDict):
    what: str
    after: str
    """When we last know that it was still as before. It happened between this time and `seenAt`"""
    seenAt: str
    """When we first saw it like this"""
    gameVersion: NotRequired[str]
    """The newest version in the Wynncraft news at `seenAt`. Missing before October 2025, because the news goes back no further"""
    fields: NotRequired[dict[str, HistoryChangeFields]]
    """By path in the row, as in changelog.json. A missing "from" or "to" means the field was not there. Only for "changed\""""


class AbilityRequiresArchetype(TypedDict):
    id: str
    amount: float


class AbilityRequires(TypedDict):
    abilities: list[str]
    """IDs of abilities that must be unlocked"""
    archetype: NotRequired[AbilityRequiresArchetype]
    combatLevel: NotRequired[float]


class AbilityPosition(TypedDict):
    """On its page: x 1 to 9, y 1 to 6"""

    x: float
    y: float


Ability = TypedDict(
    'Ability',
    {
        'id': str,
        'name': str,
        'class': str,
        'archetype': NotRequired[str],
        'cost': float,
        'requires': AbilityRequires,
        'links': list[str],
        'blocks': list[str],
        'page': float,
        'position': AbilityPosition,
        'description': list[Text],
        'icon': Icon,
    },
)


Archetype = TypedDict(
    'Archetype',
    {
        'id': str,
        'name': str,
        'class': str,
        'description': list[Text],
        'shortDescription': list[Text],
        'icon': Icon,
    },
)


class AspectTier(TypedDict):
    threshold: float
    """How many of this aspect the tier needs"""
    description: list[Text]


Aspect = TypedDict(
    'Aspect',
    {
        'id': str,
        'name': str,
        'class': str,
        'rarity': str,
        'tiers': list[AspectTier],
        'icon': Icon,
    },
)


class Marker(TypedDict):
    """A place on the official map"""

    id: str
    """Made by us from the name, the icon and the place, as Wynncraft gives them. It stays the same when we correct one of them, and changes when Wynncraft does"""
    name: str
    icon: str
    x: float
    y: float
    z: float


class GatheringNode(TypedDict):
    id: str
    """Made by us from the resource, the type and the place, as Wynncraft gives them. It stays the same when we correct one of them, and changes when Wynncraft does"""
    resource: str
    """Such as "COPPER". Wynncraft doesn't say whether a node is ore, a tree, a crop or fish. Most names make it clear, but two don't: "DERNIC" can be all four, and "MOLTEN" can be ore or fish"""
    type: str
    """NODE, WALL or CORNER"""
    level: float
    """The gathering level it needs"""
    x: float
    y: float
    z: float
    angle: float


class Requirement(TypedDict):
    """Names of quests are written as in items/v1"""

    type: str
    """Such as "COMBAT_LEVEL" or "QUEST\""""
    value: str | float


class Place(TypedDict):
    x: float
    y: float
    z: float


class TimeTrialMedalChestItem(TypedDict):
    name: str
    """The name to show. "Unknown reward" when Wynncraft only gives a code that we can't read"""
    code: NotRequired[str]
    """What Wynncraft sends when it gives no name, such as "GROOT IngredientBag1". Two rewards can share a name and differ only here, such as the crafter bags of two raids"""
    type: str
    tier: NotRequired[str]
    amount: float


class TimeTrialMedalChest(TypedDict):
    amount: Range
    items: list[TimeTrialMedalChestItem]


class TimeTrialMedal(TypedDict):
    name: str
    requiredTime: NotRequired[float]
    """Seconds"""
    experience: float
    emeralds: Range
    chests: list[TimeTrialMedalChest]


class TimeTrialDailyRewardsTrait(TypedDict):
    trait: str
    limit: NotRequired[float]


class TimeTrialDailyRewards(TypedDict):
    experience: float
    emeralds: Range
    traits: list[TimeTrialDailyRewardsTrait]


class TimeTrial(TypedDict):
    id: str
    """Wynncraft's own key"""
    name: str
    lore: NotRequired[str]
    difficulty: NotRequired[str]
    level: NotRequired[float]
    length: NotRequired[str]
    requirements: list[Requirement]
    subtitle: NotRequired[str]
    region: NotRequired[str]
    location: NotRequired[Place]
    mounts: list[str]
    timeLimit: NotRequired[float]
    """Seconds"""
    checkpoints: float
    medals: list[TimeTrialMedal]
    dailyRewards: TimeTrialDailyRewards
    rewards: list[str]
    """Reward text from the Content Book"""


class Camp(TypedDict):
    """A lootrun camp. What it drops is in loot/v1"""

    id: str
    """Wynncraft's own key"""
    name: str
    lore: NotRequired[str]
    difficulty: NotRequired[str]
    level: NotRequired[float]
    length: NotRequired[str]
    requirements: list[Requirement]
    location: NotRequired[Place]


class Raid(TypedDict):
    """What it drops is in loot/v1"""

    id: str
    """Wynncraft's own key"""
    name: str
    lore: NotRequired[str]
    difficulty: NotRequired[str]
    level: NotRequired[float]
    length: NotRequired[str]
    requirements: list[Requirement]
    location: NotRequired[Place]
    """As Wynncraft gives it: inside the raid. Most entrances are in markers.json, with the raid's name. The one of Orphion's Nexus of Light isn't, because Wynncraft leaves it out"""


class TerritoryArea(TypedDict):
    """A rectangle on the map, from its north-west corner to its south-east corner"""

    minX: float
    minZ: float
    maxX: float
    maxZ: float


class TerritoryResource(TypedDict):
    type: str
    """EMERALD, ORE, WOOD, FISH or CROP"""
    perHour: float
    """Before any upgrade of the guild that holds it"""


class Territory(TypedDict):
    """A territory that guilds fight for. Who holds it now is not here"""

    id: str
    """The same as `name`, which is what Wynncraft's list of territories and other APIs use"""
    name: str
    area: TerritoryArea
    """A rectangle on the map, from its north-west corner to its south-east corner"""
    neighbours: list[str]
    """IDs of the territories it is joined to by a trading route"""
    resources: list[TerritoryResource]
    """What it makes"""


class Reward(TypedDict):
    type: str
    """ITEM, TOME, ASPECT, INGREDIENT, WARD or CURRENCY"""
    name: str
    """The name to show. "Unknown reward" when Wynncraft only gives a code that we can't read"""
    code: NotRequired[str]
    """What Wynncraft sends when it gives no name, such as "GROOT IngredientBag1". Two rewards can share a name and differ only here, such as the crafter bags of two raids"""
    file: NotRequired[str]
    """Where the reward is described, such as "items/gear\""""
    id: NotRequired[str]
    """Its ID in that file. Missing for things Wynncraft doesn't list, such as keys"""
    tier: NotRequired[str]
    amount: float
    always: bool
    """Given without any luck or choice"""
    shiny: NotRequired[bool]


class MountFood(TypedDict):
    """What a material gives a mount that eats it"""

    id: str
    """An ID in items/materials.json"""
    traits: dict[str, float]
    """By trait, written as in the `dailyRewards` of map/time-trials.json. Horses and adasaurs show ALTITUDE as Jump Height"""


class MountColourMount(TypedDict):
    mount: str
    """horse, wyvern or adasaur"""
    type: str
    """primary or secondary"""


class MountColour(TypedDict):
    id: str
    """Wynntils' own key. Wynncraft's API doesn't have the colours"""
    name: str
    wynntilsNumber: float
    """Its number in items shared from Wynntils"""
    mounts: list[MountColourMount]
    """The mounts that can have it, and as which of their two colours"""


class ShinyStat(TypedDict):
    """Something that a shiny mythic can count, such as "Raids Won\" """

    id: str
    """Wynntils' own key. Wynncraft's API doesn't have these"""
    label: str
    """As the game shows it"""
    wynntilsNumber: float
    """Its number in items shared from Wynntils"""


class SeaskipperDestinationArea(TypedDict):
    """A rectangle on the map, from its north-west corner to its south-east corner"""

    minX: float
    minZ: float
    maxX: float
    maxZ: float


class SeaskipperDestination(TypedDict):
    """A place that the V.S.S. Seaskipper sails to. Its dock is the marker called "Seaskipper Fast Travel" inside `area`"""

    id: str
    """The same as `name`"""
    name: str
    """As on the boat pass"""
    level: float
    """The combat level that Wynntils shows for it. We don't know whether the game asks for it"""
    area: SeaskipperDestinationArea
    """A rectangle on the map, from its north-west corner to its south-east corner"""


class ItemSourcesSource(TypedDict):
    type: str
    """Such as "raid" or "merchant". The same words as `types` in `dropSource` of gear, and some more"""
    name: NotRequired[str]
    """Of the place, enemy, quest or event. Missing when there is no single one"""


class ItemSources(TypedDict):
    """An item that has no source in Wynncraft's API, with the places it comes from"""

    file: str
    """The file that has the item, such as "items/gear\""""
    id: str
    """Its ID in that file"""
    sources: list[ItemSourcesSource]


class LootrunTask(TypedDict):
    """A task that a lootrun can lead to"""

    id: str
    """Made from its name and place. It changes when one of them does"""
    name: str
    camp: str
    """The ID of its lootrun camp in map/camps.json, which is also the one in loot/pools.json"""
    type: str
    """What to do there, such as "loot\""""
    location: Place


class MonthNotRecorded(TypedDict):
    """What is missing, counted from the first of the month"""

    territoryMinutes: float
    """Minutes in which we may have missed captures"""
    guildDays: float
    """Days without guild totals"""
    raidRankings: float
    """Rankings of a single raid that we have no numbers of. There are five a day"""
    worldMinutes: float
    """Minutes in which we didn't count the players"""


class MonthFile(TypedDict):
    path: str
    """Where to get it, after the address"""
    size: float
    """Bytes"""
    sha256: str
    """Of the file as you download it, before you unpack it"""
    rows: float
    """Without the line that names the columns"""


class Month(TypedDict):
    month: str
    """Such as "2026-12\""""
    revision: float
    """Goes up when the files are made again to correct something"""
    change: str | None
    """What was wrong in the revision before, and is different now. Null for the first"""
    madeAt: str
    startedAt: str
    """When the files start: with the month, or in the first month when we started recording"""
    endedAt: str
    """When the month ended"""
    whole: bool
    """True when nothing of the month is missing. If it is false, `notRecorded` says how much is"""
    notRecorded: MonthNotRecorded
    """What is missing, counted from the first of the month"""
    license: str
    """The licence of the files. Its text is in /LICENSE.txt"""
    notice: str
    files: list[MonthFile]


class IndexDataset(TypedDict):
    dataset: str
    version: str
    """The form of the data, such as "v1\""""
    manifest: str
    """Where its manifest is, seen from this index"""
    current: str
    """The newest version, and the name of its folder"""
    gameVersion: str
    """The newest game version Wynncraft had announced when this was fetched"""
    license: str
    """The SPDX name of the licence of the files. It is not MIT for every dataset. `notice` in manifest.json says who else gets credit"""
    fetchedAt: str
    """When the newest version was fetched"""
    checkedAt: str
    """When its source was last seen to give this same data. An old time means that updates have stopped or wait for a person"""


class IndexMonths(TypedDict):
    """The history of each finished month"""

    list: str
    """Where the list of all months is, seen from this index"""
    newest: NotRequired[str]
    """The newest month, such as "2026-12". Missing before there is one"""
    license: str
    """The licence of the files. Its text is in /LICENSE.txt"""


class Index(TypedDict):
    """Every dataset that is published here"""

    notice: str
    datasets: list[IndexDataset]
    months: NotRequired[IndexMonths]
    """The history of each finished month"""


class GearMajorId(TypedDict):
    name: str
    """The name shown in the game"""
    description: list[Text]


class Ingredient(TypedDict):
    id: str
    """Wynncraft's internal name. It stays the same when the shown name changes"""
    name: str
    """The name shown in the game. Two items can share one"""
    earlierNames: list[EarlierName]
    """Names that it was shown with before, the oldest first. They come from our own versions, so nothing from before game version 2.2.7_5 is here. Such a name can belong to another item now: "Paradox" is the name of the item with the ID "One For All", and the ID of the one called "Dragon Dance". So look for an item by its present name first"""
    tier: str
    """TIER_0 to TIER_3, the stars it has"""
    level: float
    """The crafting level it needs"""
    skills: list[str]
    """The professions that can use it"""
    identifications: dict[str, Stat]
    """The bonuses it gives, by name"""
    itemOnly: dict[str, float]
    """Changes to crafted gear only. durabilityModifier is in thousandths: -1000 is one point less"""
    consumableOnly: dict[str, float]
    """Changes to food, potions and scrolls only"""
    positionModifiers: dict[str, float]
    """How much stronger, in percent, it makes ingredients around it"""
    droppedBy: list[EnemyDrop]
    emblem: str
    icon: Icon


class Recipe(TypedDict):
    id: str
    """Wynncraft's internal name. It stays the same when the shown name changes"""
    type: str
    """What it makes, such as "boots" or "food\""""
    skill: str
    """The profession that crafts it"""
    level: Range
    materials: list[RecipeMaterial]
    healthOrDamage: NotRequired[Range]
    """Missing for rings, bracelets and necklaces"""
    durability: NotRequired[Range]
    """In thousandths: 1000 is one point. Only for gear"""
    duration: NotRequired[Range]
    """In seconds. Only for food, potions and scrolls"""
    basicDuration: NotRequired[Range]
    """The duration when no ingredient is used"""
    xp: float


Changelog = TypedDict(
    'Changelog',
    {
        'from': str | None,
        'to': str,
        'fetchedAt': str,
        'checkedAt': NotRequired[str],
        'corrections': NotRequired[list[Correction]],
        'files': dict[str, ChangelogFiles],
    },
)


class ItemHistory(TypedDict):
    file: str
    """The file that has or had the item, such as "gear" for gear.json"""
    id: str
    """The same ID as in that file. Before Wynn 2.0 it is the name, because items had no ID then"""
    name: str
    """The name it is shown with now, or was when it went"""
    firstSeenAt: NotRequired[str]
    """The time of the first copy with this item, when we can't tell if it was added then. An older copy had another item with the same shown name, and could only hold one of them"""
    changes: list[HistoryChange]
    """The oldest first. Empty for an item that is only here because of `firstSeenAt`"""


class WorldEventLocation(TypedDict):
    event: NotRequired[Place]
    spawn: NotRequired[Place]
    reward: NotRequired[Place]
    radius: NotRequired[float]
    spawnRadius: NotRequired[float]


class WorldEvent(TypedDict):
    id: str
    """Wynncraft's own key"""
    name: str
    lore: NotRequired[str]
    difficulty: NotRequired[str]
    level: NotRequired[float]
    """The level of the event itself, which the game shows. The level that a player needs is the "COMBAT_LEVEL" in `requirements`, and is mostly lower"""
    length: NotRequired[str]
    requirements: list[Requirement]
    rewardsByLevel: dict[str, list[str]]
    """Reward text, by the level from which it applies"""
    locations: list[WorldEventLocation]


class LootPool(TypedDict):
    """What a lootrun camp or a raid gives now. The rewards rotate, so an old copy is wrong. `fetchedAt` in manifest.json says how old this one is"""

    id: str
    """Wynncraft's own key, the same as in camps.json and raids.json"""
    name: str
    type: str
    """CAMP or RAID"""
    rewards: list[Reward]
    """What a player at the highest level can get. Raids give lower levels something else"""


class MonthList(TypedDict):
    """Every finished month that is published here"""

    data: list[Month]
    """The newest revision of each month, newest first"""
    replaced: list[Month]
    """Older revisions. Their files stay at their address"""


Gear = TypedDict(
    'Gear',
    {
        'id': str,
        'name': str,
        'otherName': NotRequired[str],
        'earlierNames': list[EarlierName],
        'type': str,
        'subType': str,
        'tier': str,
        'level': float,
        'class': NotRequired[str],
        'quest': NotRequired[str],
        'skillPoints': dict[str, float],
        'attackSpeed': NotRequired[str],
        'averageDps': NotRequired[float],
        'powderSlots': NotRequired[float],
        'elements': list[str],
        'base': dict[str, Stat],
        'identifications': dict[str, Stat],
        'identified': bool,
        'majorIds': dict[str, GearMajorId],
        'sets': list[str],
        'restriction': NotRequired[str],
        'dropRestriction': str,
        'dropSource': NotRequired[DropSource],
        'allowCraftsman': NotRequired[bool],
        'lore': list[Text],
        'emblem': str,
        'icon': Icon,
    },
)


class History(TypedDict):
    notice: str
    recorded: list[HistoryRecordedItem]
    """The times that we have copies of, and where they are from"""
    leftOut: list[LeftOut]
    """What isn't listed, although it differs between two copies, with the reason"""
    items: list[ItemHistory]
    """Every item that was added, removed or changed, or that has `firstSeenAt`. One that is not here stayed the same, except for what `leftOut` names"""
