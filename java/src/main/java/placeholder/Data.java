package placeholder;

import com.google.gson.annotations.SerializedName;
import java.util.List;
import java.util.Map;

// Written by "./gradlew types" from descriptions/data.json. Don't change it by hand.

/**
 * What the data files have. Times are text, as the files write them. What can be missing is null.
 * A new field can come with any version, so read these records, but don't make or take apart your own.
 */
public final class Data {
    private Data() {}

    /**
     * @param current The newest version, and the name of its folder
     * @param gameVersion The newest game version Wynncraft had announced when this was fetched
     * @param license The SPDX name of the licence of the files. It is not MIT for every dataset. {@code notice} in manifest.json says who else gets credit
     * @param versions Every version still served, oldest first
     */
    public record Manifest(
            String dataset,
            String current,
            String gameVersion,
            String fetchedAt,
            String license,
            String notice,
            List<ManifestFile> files,
            List<String> versions) {}

    /**
     * @param path Seen from this manifest
     * @param size Bytes
     * @param rows Can be null.
     * @param sources The addresses it was made from Can be null.
     */
    public record ManifestFile(
            String path,
            long size,
            String sha256,
            Long rows,
            List<String> sources) {}

    /**
     * A weapon, a piece of armour or an accessory
     *
     * @param id Wynncraft's internal name. It stays the same when the shown name changes
     * @param name The name shown in the game. Two items can share one
     * @param otherName Only for ascended mythics, such as "Ascended Warp" for the ID "Masterwork Warp". The item itself shows only "Warp" in the game, but items shared from Wynntils say "Ascended Warp". Before version 4.2.15 of Wynntils they said "Masterwork Warp" Can be null.
     * @param earlierNames Names that it was shown with before, the oldest first. They come from our own versions, so nothing from before game version 2.2.7_5 is here. Such a name can belong to another item now: "Paradox" is the name of the item with the ID "One For All", and the ID of the one called "Dragon Dance". So look for an item by its present name first
     * @param type weapon, armour or accessory
     * @param subType Such as "bow", "helmet" or "ring"
     * @param level The combat level it needs
     * @param playerClass The only class that can use it Can be null.
     * @param quest The quest it needs, written as in the requirements in map/v1 Can be null.
     * @param skillPoints The skill points it needs
     * @param attackSpeed Can be null.
     * @param averageDps Can be null.
     * @param powderSlots Can be null.
     * @param base Damage, health and defences before any bonus
     * @param identifications The bonuses it gives, by name
     * @param identified True when there is nothing to identify: you get it identified, or none of its bonuses vary
     * @param majorIds By ID, such as "PHANTOM_SLIP". Wynncraft uses these IDs for sets. For gear it gives only the shown name, so we make the ID from that: in capitals, without apostrophes, and with _ between words
     * @param sets IDs in sets.json
     * @param restriction Such as "untradable". Missing when there is none Can be null.
     * @param dropRestriction Where it drops, such as "normal", "lootchest" or "never"
     * @param dropSource Can be null.
     * @param allowCraftsman Can be null.
     */
    public record Gear(
            String id,
            String name,
            String otherName,
            List<EarlierName> earlierNames,
            String type,
            String subType,
            String tier,
            long level,
            @SerializedName("class") String playerClass,
            String quest,
            Map<String, Long> skillPoints,
            String attackSpeed,
            Double averageDps,
            Long powderSlots,
            List<String> elements,
            Map<String, Stat> base,
            Map<String, Stat> identifications,
            boolean identified,
            Map<String, GearMajorId> majorIds,
            List<String> sets,
            String restriction,
            String dropRestriction,
            DropSource dropSource,
            Boolean allowCraftsman,
            List<Text> lore,
            String emblem,
            Icon icon) {}

    /**
     * @param until The game version in which we first saw another name
     */
    public record EarlierName(
            String name,
            String until) {}

    /**
     * For a bonus, min is the worst roll, max the best and raw the value before rolling. A cost has a higher min than max. For weapon damage and for ingredients, min and max are the range, and raw is only the same as min. All three are equal when the value never varies
     */
    public record Stat(
            double min,
            double max,
            double raw) {}

    /**
     * @param name The name shown in the game
     */
    public record GearMajorId(
            String name,
            List<Text> description) {}

    /**
     * A piece of text in one style. Join every {@code text} for the plain text
     *
     * @param color Like #ffaa00 Can be null.
     * @param bold Can be null.
     * @param italic Can be null.
     * @param underline Can be null.
     * @param strikethrough Can be null.
     * @param font Only for text that needs another Wynncraft font, such as the icons in "common" Can be null.
     */
    public record Text(
            String text,
            String color,
            Boolean bold,
            Boolean italic,
            Boolean underline,
            Boolean strikethrough,
            String font) {}

    /**
     * @param types Such as "raid" or "merchant"
     * @param name Can be null.
     * @param event Can be null.
     * @param location Missing when it has no single place, such as for guild rewards Can be null.
     */
    public record DropSource(
            List<String> types,
            String name,
            String event,
            DropSourceLocation location) {}

    /**
     * @param radius Can be null.
     */
    public record DropSourceLocation(
            double x,
            double y,
            double z,
            Double radius) {}

    /**
     * @param format "attribute" for a Minecraft item with model data, "skin" for a player head
     * @param value The skin ID of a player head As in the JSON: a {@code String}, {@code Long}, {@code Double}, {@code Boolean}, {@code List} or {@code Map}.
     */
    public record Icon(
            String format,
            Object value) {}

    /**
     * @param id The Minecraft item
     * @param customModelData As in the JSON: a {@code String}, {@code Long}, {@code Double}, {@code Boolean}, {@code List} or {@code Map}.
     */
    public record IconItem(
            String id,
            String name,
            Object customModelData) {}

    /**
     * @param select Can be null.
     */
    public record CustomModelData(
            List<Double> rangeDispatch,
            List<String> select) {}

    /**
     * A gathering tool
     *
     * @param id Wynncraft's internal name. It stays the same when the shown name changes
     * @param name The name shown in the game. Two items can share one
     * @param earlierNames Names that it was shown with before, the oldest first. They come from our own versions, so nothing from before game version 2.2.7_5 is here. Such a name can belong to another item now: "Paradox" is the name of the item with the ID "One For All", and the ID of the one called "Dragon Dance". So look for an item by its present name first
     * @param subType axe, pickaxe, rod or scythe
     * @param level The gathering level it needs
     * @param durability In points, not in thousandths as for recipes and ingredients
     * @param restriction Such as "untradable". Missing when there is none Can be null.
     * @param dropRestriction Where it drops, such as "normal", "lootchest" or "never"
     * @param allowCraftsman Can be null.
     */
    public record Tool(
            String id,
            String name,
            List<EarlierName> earlierNames,
            String subType,
            String tier,
            long level,
            double gatheringSpeed,
            double durability,
            String restriction,
            String dropRestriction,
            Boolean allowCraftsman,
            String emblem,
            Icon icon) {}

    /**
     * @param id Wynncraft's internal name. It stays the same when the shown name changes
     * @param name The name shown in the game. Two items can share one
     * @param earlierNames Names that it was shown with before, the oldest first. They come from our own versions, so nothing from before game version 2.2.7_5 is here. Such a name can belong to another item now: "Paradox" is the name of the item with the ID "One For All", and the ID of the one called "Dragon Dance". So look for an item by its present name first
     * @param tier TIER_0 to TIER_3, the stars it has
     * @param level The crafting level it needs
     * @param skills The professions that can use it
     * @param identifications The bonuses it gives, by name
     * @param itemOnly Changes to crafted gear only. durabilityModifier is in thousandths: -1000 is one point less
     * @param consumableOnly Changes to food, potions and scrolls only
     * @param positionModifiers How much stronger, in percent, it makes ingredients around it
     */
    public record Ingredient(
            String id,
            String name,
            List<EarlierName> earlierNames,
            String tier,
            long level,
            List<String> skills,
            Map<String, Stat> identifications,
            Map<String, Double> itemOnly,
            Map<String, Double> consumableOnly,
            Map<String, Double> positionModifiers,
            List<EnemyDrop> droppedBy,
            String emblem,
            Icon icon) {}

    /**
     * @param name The enemy, without colour codes
     * @param locations Empty when Wynncraft doesn't say where
     */
    public record EnemyDrop(
            String name,
            List<EnemyDropLocation> locations) {}

    public record EnemyDropLocation(
            double x,
            double y,
            double z,
            double radius) {}

    /**
     * A refined gathering material, used in recipes
     *
     * @param id Wynncraft's internal name. It stays the same when the shown name changes
     * @param name The name shown in the game. Two items can share one
     * @param earlierNames Names that it was shown with before, the oldest first. They come from our own versions, so nothing from before game version 2.2.7_5 is here. Such a name can belong to another item now: "Paradox" is the name of the item with the ID "One For All", and the ID of the one called "Dragon Dance". So look for an item by its present name first
     * @param subType The profession that gathers it
     * @param level The gathering level it needs
     * @param chances The chance of each tier, as Wynncraft gives it
     */
    public record Material(
            String id,
            String name,
            List<EarlierName> earlierNames,
            String subType,
            long level,
            Map<String, Double> chances,
            List<Text> lore,
            String emblem,
            Icon icon) {}

    /**
     * @param id Wynncraft's internal name. It stays the same when the shown name changes
     * @param type What it makes, such as "boots" or "food"
     * @param skill The profession that crafts it
     * @param healthOrDamage Missing for rings, bracelets and necklaces Can be null.
     * @param durability In thousandths: 1000 is one point. Only for gear Can be null.
     * @param duration In seconds. Only for food, potions and scrolls Can be null.
     * @param basicDuration The duration when no ingredient is used Can be null.
     */
    public record Recipe(
            String id,
            String type,
            String skill,
            WholeRange level,
            List<RecipeMaterial> materials,
            Range healthOrDamage,
            Range durability,
            Range duration,
            Range basicDuration,
            double xp) {}

    public record WholeRange(
            long min,
            long max) {}

    /**
     * @param material An ID in materials.json
     */
    public record RecipeMaterial(
            String material,
            long amount) {}

    public record Range(
            double min,
            double max) {}

    /**
     * @param id Wynncraft's internal name. It stays the same when the shown name changes
     * @param name The name shown in the game
     * @param parts IDs in gear.json. Empty for sets whose parts Wynncraft doesn't list
     * @param bonuses The total bonus, by how many parts are worn
     */
    public record ItemSet(
            String id,
            String name,
            List<String> parts,
            Map<String, ItemSetBonus> bonuses) {}

    /**
     * @param majorIds IDs in major-ids.json
     */
    public record ItemSetBonus(
            List<String> majorIds,
            Map<String, Double> identifications) {}

    /**
     * @param id Wynncraft's internal name. It stays the same when the shown name changes
     * @param name The name shown in the game. Two items can share one
     * @param earlierNames Names that it was shown with before, the oldest first. They come from our own versions, so nothing from before game version 2.2.7_5 is here. Such a name can belong to another item now: "Paradox" is the name of the item with the ID "One For All", and the ID of the one called "Dragon Dance". So look for an item by its present name first
     * @param subType Such as "weapon_tome"
     * @param level The combat level it needs
     * @param oldCopyOf Only for what looks like an old copy of another tome: the ID of the tome that has this name now. Players can still own a copy. Its other values are nearly always the same Can be null.
     * @param identifications The bonuses it gives, by name
     * @param restriction Such as "untradable". Missing when there is none Can be null.
     * @param dropRestriction Where it drops, such as "normal", "lootchest" or "never"
     * @param dropSource Can be null.
     * @param allowCraftsman Can be null.
     */
    public record Tome(
            String id,
            String name,
            List<EarlierName> earlierNames,
            String subType,
            String tier,
            long level,
            String oldCopyOf,
            Map<String, Stat> identifications,
            String restriction,
            String dropRestriction,
            DropSource dropSource,
            Boolean allowCraftsman,
            String emblem,
            Icon icon) {}

    /**
     * @param id Wynncraft's internal name. It stays the same when the shown name changes
     * @param name The name shown in the game. Two items can share one
     * @param earlierNames Names that it was shown with before, the oldest first. They come from our own versions, so nothing from before game version 2.2.7_5 is here. Such a name can belong to another item now: "Paradox" is the name of the item with the ID "One For All", and the ID of the one called "Dragon Dance". So look for an item by its present name first
     * @param level The combat level it needs
     * @param base What it always gives
     * @param identifications The bonuses it gives, by name
     * @param restriction Such as "untradable". Missing when there is none Can be null.
     * @param dropRestriction Where it drops, such as "normal", "lootchest" or "never"
     * @param allowCraftsman Can be null.
     */
    public record Charm(
            String id,
            String name,
            List<EarlierName> earlierNames,
            String tier,
            long level,
            Map<String, Stat> base,
            Map<String, Stat> identifications,
            String restriction,
            String dropRestriction,
            Boolean allowCraftsman,
            String emblem,
            Icon icon) {}

    /**
     * @param id Such as "PHANTOM_SLIP", the same as on gear and on sets. How it is made for gear is said there
     * @param name The name shown in the game. Missing when only sets have it, because Wynncraft gives no more than an ID there Can be null.
     * @param description What it does, in words. Missing for the same ones as {@code name}, and for the same reason Can be null.
     */
    public record MajorId(
            String id,
            String name,
            List<Text> description) {}

    /**
     * @param id Wynncraft's own key, as in the {@code identifications} of items and sets and the {@code base} of charms
     * @param label As the game shows it. For a spell cost, items show the name of the spell instead, such as "Heal Cost". X-Y stands for the levels on the charm, which Wynncraft's API doesn't give
     * @param unit What comes right after the number, such as "%", "/3s" or " tier" with a space. Missing when there is none Can be null.
     * @param lowerIsBetter True for spell costs and for damage taken from mobs. The best roll of a spell cost is its {@code max}, and of damage taken its {@code min}
     * @param order Its place among the lines of an item in the game, from 1
     * @param wynntilsNumber Its number in items shared from Wynntils. Missing when Wynntils has none Can be null.
     */
    public record Bonus(
            String id,
            String label,
            String unit,
            boolean lowerIsBetter,
            long order,
            Long wynntilsNumber) {}

    /**
     * @param id Wynncraft's own key, as in the {@code attackSpeed} of gear
     * @param hitsPerSecond The average damage times this is {@code averageDps}
     */
    public record AttackSpeed(
            String id,
            double hitsPerSecond) {}

    /**
     * @param from The version before this one, or null for the first
     * @param fetchedAt When this version was fetched
     * @param checkedAt When the source was last seen to still give the version before Can be null.
     * @param corrections Those of corrections.json that this version has Can be null.
     * @param files By file. Files that stayed the same are left out
     */
    public record Changelog(
            String from,
            String to,
            String fetchedAt,
            String checkedAt,
            List<Correction> corrections,
            Map<String, ChangelogFile> files) {}

    /**
     * A single mistake in Wynncraft's data that is right in our files. When the field is a list, {@code wynncraft} and {@code ours} are one entry of it, unless they are lists themselves
     *
     * @param file The dataset and the file, such as "items/gear"
     * @param id The ID of the row
     * @param field Written as in changelog.json, such as "links" or "identifications.rawHealth"
     * @param wynncraft Wynncraft's value, in the form of our files. Missing when it has none Can be null. As in the JSON: a {@code String}, {@code Long}, {@code Double}, {@code Boolean}, {@code List} or {@code Map}.
     * @param ours The value in our file. Missing when we leave it out Can be null. As in the JSON: a {@code String}, {@code Long}, {@code Double}, {@code Boolean}, {@code List} or {@code Map}.
     * @param reason Why we changed it
     * @param proof How we know, with links. It says so when nobody has looked in the game
     */
    public record Correction(
            String file,
            String id,
            String field,
            Object wynncraft,
            Object ours,
            String reason,
            String proof) {}

    /**
     * @param changed By ID, then by field. A missing "from" or "to" means the field was not there
     */
    public record ChangelogFile(
            List<String> added,
            List<String> removed,
            Map<String, Map<String, ChangedField>> changed) {}

    /**
     * @param from Can be null. As in the JSON: a {@code String}, {@code Long}, {@code Double}, {@code Boolean}, {@code List} or {@code Map}.
     * @param to Can be null. As in the JSON: a {@code String}, {@code Long}, {@code Double}, {@code Boolean}, {@code List} or {@code Map}.
     */
    public record ChangedField(
            Object from,
            Object to) {}

    /**
     * @param recorded The times that we have copies of, and where they are from
     * @param leftOut What isn't listed, although it differs between two copies, with the reason
     * @param items Every item that was added, removed or changed, or that has {@code firstSeenAt}. One that is not here stayed the same, except for what {@code leftOut} names
     */
    public record History(
            String notice,
            List<HistoryRecorded> recorded,
            List<LeftOut> leftOut,
            List<ItemHistory> items) {}

    /**
     * @param from The first copy. What an item was like before is unknown
     * @param until The last copy. Missing for the one that goes on Can be null.
     */
    public record HistoryRecorded(
            List<String> files,
            String from,
            String until,
            String source) {}

    /**
     * @param fields Paths in the row, with everything below them. * stands for any key
     * @param from Changes seen from this time on are left out. Missing for: from the start Can be null.
     * @param until The last time that this counts for. Missing for: until today Can be null.
     */
    public record LeftOut(
            List<String> files,
            List<String> fields,
            String from,
            String until,
            String reason) {}

    /**
     * @param file The file that has or had the item, such as "gear" for gear.json
     * @param id The same ID as in that file. Before Wynn 2.0 it is the name, because items had no ID then
     * @param name The name it is shown with now, or was when it went
     * @param firstSeenAt The time of the first copy with this item, when we can't tell if it was added then. An older copy had another item with the same shown name, and could only hold one of them Can be null.
     * @param changes The oldest first. Empty for an item that is only here because of {@code firstSeenAt}
     */
    public record ItemHistory(
            String file,
            String id,
            String name,
            String firstSeenAt,
            List<HistoryChange> changes) {}

    /**
     * @param after When we last know that it was still as before. It happened between this time and {@code seenAt}
     * @param seenAt When we first saw it like this
     * @param gameVersion The newest version in the Wynncraft news at {@code seenAt}. Missing before October 2025, because the news goes back no further Can be null.
     * @param fields By path in the row, as in changelog.json. A missing "from" or "to" means the field was not there. Only for "changed" Can be null.
     */
    public record HistoryChange(
            String what,
            String after,
            String seenAt,
            String gameVersion,
            Map<String, ChangedField> fields) {}

    /**
     * One ability in a class tree
     *
     * @param id Wynncraft's own key for the ability
     * @param playerClass archer, assassin, mage, shaman or warrior
     * @param archetype The archetype it counts towards, an ID in archetypes.json Can be null.
     * @param cost Ability points
     * @param links IDs of the abilities it is joined to in the tree
     * @param blocks IDs of abilities that can't be used together with it. A lock is always on both abilities
     */
    public record Ability(
            String id,
            String name,
            @SerializedName("class") String playerClass,
            String archetype,
            long cost,
            AbilityRequires requires,
            List<String> links,
            List<String> blocks,
            long page,
            AbilityPosition position,
            List<Text> description,
            Icon icon) {}

    /**
     * @param abilities IDs of abilities that must be unlocked
     * @param archetype Can be null.
     * @param combatLevel Can be null.
     */
    public record AbilityRequires(
            List<String> abilities,
            AbilityRequiresArchetype archetype,
            Long combatLevel) {}

    public record AbilityRequiresArchetype(
            String id,
            long amount) {}

    /**
     * On its page: x 1 to 9, y 1 to 6
     */
    public record AbilityPosition(
            long x,
            long y) {}

    /**
     * @param id Wynncraft's own key for the archetype
     * @param playerClass archer, assassin, mage, shaman or warrior
     */
    public record Archetype(
            String id,
            String name,
            @SerializedName("class") String playerClass,
            List<Text> description,
            List<Text> shortDescription,
            Icon icon) {}

    /**
     * @param id Wynncraft's own key for the aspect
     * @param playerClass archer, assassin, mage, shaman or warrior
     */
    public record Aspect(
            String id,
            String name,
            @SerializedName("class") String playerClass,
            String rarity,
            List<AspectTier> tiers,
            Icon icon) {}

    /**
     * @param threshold How many of this aspect the tier needs
     */
    public record AspectTier(
            long threshold,
            List<Text> description) {}

    /**
     * A place on the official map
     *
     * @param id Made by us from the name, the icon and the place, as Wynncraft gives them. It stays the same when we correct one of them, and changes when Wynncraft does
     */
    public record Marker(
            String id,
            String name,
            String icon,
            double x,
            double y,
            double z) {}

    /**
     * @param id Made by us from the resource, the type and the place, as Wynncraft gives them. It stays the same when we correct one of them, and changes when Wynncraft does
     * @param resource Such as "COPPER". Wynncraft doesn't say whether a node is ore, a tree, a crop or fish. Most names make it clear, but two don't: "DERNIC" can be all four, and "MOLTEN" can be ore or fish
     * @param type NODE, WALL or CORNER
     * @param level The gathering level it needs
     */
    public record GatheringNode(
            String id,
            String resource,
            String type,
            long level,
            double x,
            double y,
            double z,
            double angle) {}

    /**
     * @param id Wynncraft's own key
     * @param lore Can be null.
     * @param difficulty Can be null.
     * @param level The level of the event itself, which the game shows. The level that a player needs is the "COMBAT_LEVEL" in {@code requirements}, and is mostly lower Can be null.
     * @param length Can be null.
     * @param rewardsByLevel Reward text, by the level from which it applies
     */
    public record WorldEvent(
            String id,
            String name,
            String lore,
            String difficulty,
            Long level,
            String length,
            List<Requirement> requirements,
            Map<String, List<String>> rewardsByLevel,
            List<WorldEventLocation> locations) {}

    /**
     * Names of quests are written as in items/v1
     *
     * @param type Such as "COMBAT_LEVEL" or "QUEST"
     * @param value As in the JSON: a {@code String}, {@code Long}, {@code Double}, {@code Boolean}, {@code List} or {@code Map}.
     */
    public record Requirement(
            String type,
            Object value) {}

    /**
     * @param event Can be null.
     * @param spawn Can be null.
     * @param reward Can be null.
     * @param radius Can be null.
     * @param spawnRadius Can be null.
     */
    public record WorldEventLocation(
            Place event,
            Place spawn,
            Place reward,
            Double radius,
            Double spawnRadius) {}

    public record Place(
            double x,
            double y,
            double z) {}

    /**
     * @param id Wynncraft's own key
     * @param lore Can be null.
     * @param difficulty Can be null.
     * @param level Can be null.
     * @param length Can be null.
     * @param subtitle Can be null.
     * @param region Can be null.
     * @param location Can be null.
     * @param timeLimit Seconds Can be null.
     * @param rewards Reward text from the Content Book
     */
    public record TimeTrial(
            String id,
            String name,
            String lore,
            String difficulty,
            Long level,
            String length,
            List<Requirement> requirements,
            String subtitle,
            String region,
            Place location,
            List<String> mounts,
            Double timeLimit,
            long checkpoints,
            List<TimeTrialMedal> medals,
            TimeTrialDailyRewards dailyRewards,
            List<String> rewards) {}

    /**
     * @param requiredTime Seconds Can be null.
     */
    public record TimeTrialMedal(
            String name,
            Double requiredTime,
            double experience,
            WholeRange emeralds,
            List<TimeTrialMedalChest> chests) {}

    public record TimeTrialMedalChest(
            WholeRange amount,
            List<TimeTrialMedalChestItem> items) {}

    /**
     * @param name The name to show. "Unknown reward" when Wynncraft only gives a code that we can't read
     * @param code What Wynncraft sends when it gives no name, such as "GROOT IngredientBag1". Two rewards can share a name and differ only here, such as the crafter bags of two raids Can be null.
     * @param tier Can be null.
     */
    public record TimeTrialMedalChestItem(
            String name,
            String code,
            String type,
            String tier,
            long amount) {}

    public record TimeTrialDailyRewards(
            double experience,
            WholeRange emeralds,
            List<TimeTrialDailyRewardsTrait> traits) {}

    /**
     * @param limit Can be null.
     */
    public record TimeTrialDailyRewardsTrait(
            String trait,
            Double limit) {}

    /**
     * A lootrun camp. What it drops is in loot/v1
     *
     * @param id Wynncraft's own key
     * @param lore Can be null.
     * @param difficulty Can be null.
     * @param level Can be null.
     * @param length Can be null.
     * @param location Can be null.
     */
    public record Camp(
            String id,
            String name,
            String lore,
            String difficulty,
            Long level,
            String length,
            List<Requirement> requirements,
            Place location) {}

    /**
     * What it drops is in loot/v1
     *
     * @param id Wynncraft's own key
     * @param lore Can be null.
     * @param difficulty Can be null.
     * @param level Can be null.
     * @param length Can be null.
     * @param location As Wynncraft gives it: inside the raid. Most entrances are in markers.json, with the raid's name. The one of Orphion's Nexus of Light isn't, because Wynncraft leaves it out Can be null.
     */
    public record Raid(
            String id,
            String name,
            String lore,
            String difficulty,
            Long level,
            String length,
            List<Requirement> requirements,
            Place location) {}

    /**
     * A territory that guilds fight for. Who holds it now is not here
     *
     * @param id The same as {@code name}, which is what Wynncraft's list of territories and other APIs use
     * @param area A rectangle on the map, from its north-west corner to its south-east corner
     * @param neighbours IDs of the territories it is joined to by a trading route
     * @param resources What it makes
     */
    public record Territory(
            String id,
            String name,
            TerritoryArea area,
            List<String> neighbours,
            List<TerritoryResource> resources) {}

    public record TerritoryArea(
            double minX,
            double minZ,
            double maxX,
            double maxZ) {}

    /**
     * @param type EMERALD, ORE, WOOD, FISH or CROP
     * @param perHour Before any upgrade of the guild that holds it
     */
    public record TerritoryResource(
            String type,
            double perHour) {}

    /**
     * What a lootrun camp or a raid gives now. The rewards rotate, so an old copy is wrong. {@code fetchedAt} in manifest.json says how old this one is
     *
     * @param id Wynncraft's own key, the same as in camps.json and raids.json
     * @param type CAMP or RAID
     * @param rewards What a player at the highest level can get. Raids give lower levels something else
     */
    public record LootPool(
            String id,
            String name,
            String type,
            List<Reward> rewards) {}

    /**
     * @param type ITEM, TOME, ASPECT, INGREDIENT, WARD or CURRENCY
     * @param name The name to show. "Unknown reward" when Wynncraft only gives a code that we can't read
     * @param code What Wynncraft sends when it gives no name, such as "GROOT IngredientBag1". Two rewards can share a name and differ only here, such as the crafter bags of two raids Can be null.
     * @param file Where the reward is described, such as "items/gear" Can be null.
     * @param id Its ID in that file. Missing for things Wynncraft doesn't list, such as keys Can be null.
     * @param tier Can be null.
     * @param always Given without any luck or choice
     * @param shiny Can be null.
     */
    public record Reward(
            String type,
            String name,
            String code,
            String file,
            String id,
            String tier,
            long amount,
            boolean always,
            Boolean shiny) {}

    /**
     * What a material gives a mount that eats it
     *
     * @param id An ID in items/materials.json
     * @param traits By trait, written as in the {@code dailyRewards} of map/time-trials.json. Horses and adasaurs show ALTITUDE as Jump Height
     */
    public record MountFood(
            String id,
            Map<String, Double> traits) {}

    /**
     * @param id Wynntils' own key. Wynncraft's API doesn't have the colours
     * @param wynntilsNumber Its number in items shared from Wynntils
     * @param mounts The mounts that can have it, and as which of their two colours
     */
    public record MountColour(
            String id,
            String name,
            long wynntilsNumber,
            List<MountColourMount> mounts) {}

    /**
     * @param mount horse, wyvern or adasaur
     * @param type primary or secondary
     */
    public record MountColourMount(
            String mount,
            String type) {}

    /**
     * Something that a shiny mythic can count, such as "Raids Won"
     *
     * @param id Wynntils' own key. Wynncraft's API doesn't have these
     * @param label As the game shows it
     * @param wynntilsNumber Its number in items shared from Wynntils
     */
    public record ShinyStat(
            String id,
            String label,
            long wynntilsNumber) {}

    /**
     * A place that the V.S.S. Seaskipper sails to. Its dock is the marker called "Seaskipper Fast Travel" inside {@code area}
     *
     * @param id The same as {@code name}
     * @param name As on the boat pass
     * @param level The combat level that Wynntils shows for it. We don't know whether the game asks for it
     * @param area A rectangle on the map, from its north-west corner to its south-east corner
     */
    public record SeaskipperDestination(
            String id,
            String name,
            long level,
            TerritoryArea area) {}

    /**
     * An item that has no source in Wynncraft's API, with the places it comes from
     *
     * @param file The file that has the item, such as "items/gear"
     * @param id Its ID in that file
     */
    public record ItemSources(
            String file,
            String id,
            List<ItemSourcesSource> sources) {}

    /**
     * @param type Such as "raid" or "merchant". The same words as {@code types} in {@code dropSource} of gear, and some more
     * @param name Of the place, enemy, quest or event. Missing when there is no single one Can be null.
     */
    public record ItemSourcesSource(
            String type,
            String name) {}

    /**
     * A task that a lootrun can lead to
     *
     * @param id Made from its name and place. It changes when one of them does
     * @param camp The ID of its lootrun camp in map/camps.json, which is also the one in loot/pools.json
     * @param type What to do there, such as "loot"
     */
    public record LootrunTask(
            String id,
            String name,
            String camp,
            String type,
            Place location) {}

    /**
     * Every finished month that is published here
     *
     * @param data The newest revision of each month, newest first
     * @param replaced Older revisions. Their files stay at their address
     */
    public record MonthList(
            List<Month> data,
            List<Month> replaced) {}

    /**
     * @param month Such as "2026-12"
     * @param revision Goes up when the files are made again to correct something
     * @param change What was wrong in the revision before, and is different now. Null for the first
     * @param startedAt When the files start: with the month, or in the first month when we started recording
     * @param endedAt When the month ended
     * @param whole True when nothing of the month is missing. If it is false, {@code notRecorded} says how much is
     * @param notRecorded What is missing, counted from the first of the month
     * @param license The licence of the files. Its text is in /LICENSE.txt
     */
    public record Month(
            String month,
            long revision,
            String change,
            String madeAt,
            String startedAt,
            String endedAt,
            boolean whole,
            MonthNotRecorded notRecorded,
            String license,
            String notice,
            List<MonthFile> files) {}

    /**
     * @param territoryMinutes Minutes in which we may have missed captures
     * @param guildDays Days without guild totals
     * @param raidRankings Rankings of a single raid that we have no numbers of. There are five a day
     * @param worldMinutes Minutes in which we didn't count the players
     */
    public record MonthNotRecorded(
            long territoryMinutes,
            long guildDays,
            long raidRankings,
            long worldMinutes) {}

    /**
     * @param path Where to get it, after the address
     * @param size Bytes
     * @param sha256 Of the file as you download it, before you unpack it
     * @param rows Without the line that names the columns
     */
    public record MonthFile(
            String path,
            long size,
            String sha256,
            long rows) {}

    /**
     * Every dataset that is published here
     *
     * @param months Can be null.
     */
    public record Index(
            String notice,
            List<IndexDataset> datasets,
            IndexMonths months) {}

    /**
     * @param version The form of the data, such as "v1"
     * @param manifest Where its manifest is, seen from this index
     * @param current The newest version, and the name of its folder
     * @param gameVersion The newest game version Wynncraft had announced when this was fetched
     * @param license The SPDX name of the licence of the files. It is not MIT for every dataset. {@code notice} in manifest.json says who else gets credit
     * @param fetchedAt When the newest version was fetched
     * @param checkedAt When its source was last seen to give this same data. An old time means that updates have stopped or wait for a person
     */
    public record IndexDataset(
            String dataset,
            String version,
            String manifest,
            String current,
            String gameVersion,
            String license,
            String fetchedAt,
            String checkedAt) {}

    /**
     * The history of each finished month
     *
     * @param list Where the list of all months is, seen from this index
     * @param newest The newest month, such as "2026-12". Missing before there is one Can be null.
     * @param license The licence of the files. Its text is in /LICENSE.txt
     */
    public record IndexMonths(
            String list,
            String newest,
            String license) {}
}
