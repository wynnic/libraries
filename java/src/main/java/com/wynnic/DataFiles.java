package com.wynnic;

import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.InstantSource;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * The data files. A file is fetched once for each version, checked against the manifest and kept. Everybody who asks gets the same object.
 *
 * <p>With a {@code version} you get that fixed one, such as {@code current} of an earlier manifest. Without it you get the newest one.
 * Files are read and checked on another thread, never on yours.
 */
public final class DataFiles {
    private record Lately(Object answer, long until, boolean isOld) {}

    private record Copy(Object content, String sum) {}

    private static final long BETWEEN_ASKING = Duration.ofMinutes(5).toMillis();

    private final Asker asker;
    private final Folder folder;
    private final InstantSource clock;
    private final Map<String, Asker.Underway<Copy>> held = new HashMap<>();
    private final Map<String, String> newest = new HashMap<>();
    private final Set<String> fixed = new HashSet<>();
    private final Map<String, Lately> lately = new HashMap<>();

    DataFiles(Asker asker, Folder folder, InstantSource clock) {
        this.asker = asker;
        this.folder = folder;
        this.clock = clock;
    }

    /** Weapons, armour and accessories. */
    public CompletableFuture<List<Data.Gear>> gear() { return newest("items", "gear", listOf(Data.Gear.class)); }
    /** Weapons, armour and accessories. */
    public CompletableFuture<List<Data.Gear>> gear(String version) { return fixed("items", "gear", version, listOf(Data.Gear.class)); }

    /** Gathering tools. */
    public CompletableFuture<List<Data.Tool>> tools() { return newest("items", "tools", listOf(Data.Tool.class)); }
    /** Gathering tools. */
    public CompletableFuture<List<Data.Tool>> tools(String version) { return fixed("items", "tools", version, listOf(Data.Tool.class)); }

    /** Crafting ingredients. */
    public CompletableFuture<List<Data.Ingredient>> ingredients() { return newest("items", "ingredients", listOf(Data.Ingredient.class)); }
    /** Crafting ingredients. */
    public CompletableFuture<List<Data.Ingredient>> ingredients(String version) { return fixed("items", "ingredients", version, listOf(Data.Ingredient.class)); }

    /** Crafting materials. */
    public CompletableFuture<List<Data.Material>> materials() { return newest("items", "materials", listOf(Data.Material.class)); }
    /** Crafting materials. */
    public CompletableFuture<List<Data.Material>> materials(String version) { return fixed("items", "materials", version, listOf(Data.Material.class)); }

    /** Crafting recipes. */
    public CompletableFuture<List<Data.Recipe>> recipes() { return newest("items", "recipes", listOf(Data.Recipe.class)); }
    /** Crafting recipes. */
    public CompletableFuture<List<Data.Recipe>> recipes(String version) { return fixed("items", "recipes", version, listOf(Data.Recipe.class)); }

    /** Item sets and their bonuses. */
    public CompletableFuture<List<Data.ItemSet>> sets() { return newest("items", "sets", listOf(Data.ItemSet.class)); }
    /** Item sets and their bonuses. */
    public CompletableFuture<List<Data.ItemSet>> sets(String version) { return fixed("items", "sets", version, listOf(Data.ItemSet.class)); }

    public CompletableFuture<List<Data.Tome>> tomes() { return newest("items", "tomes", listOf(Data.Tome.class)); }
    public CompletableFuture<List<Data.Tome>> tomes(String version) { return fixed("items", "tomes", version, listOf(Data.Tome.class)); }

    public CompletableFuture<List<Data.Charm>> charms() { return newest("items", "charms", listOf(Data.Charm.class)); }
    public CompletableFuture<List<Data.Charm>> charms(String version) { return fixed("items", "charms", version, listOf(Data.Charm.class)); }

    public CompletableFuture<List<Data.MajorId>> majorIds() { return newest("items", "major-ids", listOf(Data.MajorId.class)); }
    public CompletableFuture<List<Data.MajorId>> majorIds(String version) { return fixed("items", "major-ids", version, listOf(Data.MajorId.class)); }

    /** The names and units of bonuses. */
    public CompletableFuture<List<Data.Bonus>> bonuses() { return newest("items", "bonuses", listOf(Data.Bonus.class)); }
    /** The names and units of bonuses. */
    public CompletableFuture<List<Data.Bonus>> bonuses(String version) { return fixed("items", "bonuses", version, listOf(Data.Bonus.class)); }

    /** Hits per second of each attack speed. */
    public CompletableFuture<List<Data.AttackSpeed>> attackSpeeds() { return newest("items", "attack-speeds", listOf(Data.AttackSpeed.class)); }
    /** Hits per second of each attack speed. */
    public CompletableFuture<List<Data.AttackSpeed>> attackSpeeds(String version) { return fixed("items", "attack-speeds", version, listOf(Data.AttackSpeed.class)); }

    public CompletableFuture<List<Data.Ability>> abilities() { return newest("abilities", "abilities", listOf(Data.Ability.class)); }
    public CompletableFuture<List<Data.Ability>> abilities(String version) { return fixed("abilities", "abilities", version, listOf(Data.Ability.class)); }

    public CompletableFuture<List<Data.Archetype>> archetypes() { return newest("abilities", "archetypes", listOf(Data.Archetype.class)); }
    public CompletableFuture<List<Data.Archetype>> archetypes(String version) { return fixed("abilities", "archetypes", version, listOf(Data.Archetype.class)); }

    public CompletableFuture<List<Data.Aspect>> aspects() { return newest("abilities", "aspects", listOf(Data.Aspect.class)); }
    public CompletableFuture<List<Data.Aspect>> aspects(String version) { return fixed("abilities", "aspects", version, listOf(Data.Aspect.class)); }

    public CompletableFuture<List<Data.Marker>> markers() { return newest("map", "markers", listOf(Data.Marker.class)); }
    public CompletableFuture<List<Data.Marker>> markers(String version) { return fixed("map", "markers", version, listOf(Data.Marker.class)); }

    public CompletableFuture<List<Data.GatheringNode>> gatheringNodes() { return newest("map", "gathering-nodes", listOf(Data.GatheringNode.class)); }
    public CompletableFuture<List<Data.GatheringNode>> gatheringNodes(String version) { return fixed("map", "gathering-nodes", version, listOf(Data.GatheringNode.class)); }

    public CompletableFuture<List<Data.WorldEvent>> worldEvents() { return newest("map", "world-events", listOf(Data.WorldEvent.class)); }
    public CompletableFuture<List<Data.WorldEvent>> worldEvents(String version) { return fixed("map", "world-events", version, listOf(Data.WorldEvent.class)); }

    public CompletableFuture<List<Data.TimeTrial>> timeTrials() { return newest("map", "time-trials", listOf(Data.TimeTrial.class)); }
    public CompletableFuture<List<Data.TimeTrial>> timeTrials(String version) { return fixed("map", "time-trials", version, listOf(Data.TimeTrial.class)); }

    public CompletableFuture<List<Data.Camp>> camps() { return newest("map", "camps", listOf(Data.Camp.class)); }
    public CompletableFuture<List<Data.Camp>> camps(String version) { return fixed("map", "camps", version, listOf(Data.Camp.class)); }

    public CompletableFuture<List<Data.Raid>> raids() { return newest("map", "raids", listOf(Data.Raid.class)); }
    public CompletableFuture<List<Data.Raid>> raids(String version) { return fixed("map", "raids", version, listOf(Data.Raid.class)); }

    /** Where each territory is, what it makes and its neighbours. Who holds it is in {@link Territories#now}. */
    public CompletableFuture<List<Data.Territory>> territories() { return newest("map", "territories", listOf(Data.Territory.class)); }
    /** Where each territory is, what it makes and its neighbours. Who holds it is in {@link Territories#now}. */
    public CompletableFuture<List<Data.Territory>> territories(String version) { return fixed("map", "territories", version, listOf(Data.Territory.class)); }

    public CompletableFuture<List<Data.LootPool>> lootPools() { return newest("loot", "pools", listOf(Data.LootPool.class)); }
    public CompletableFuture<List<Data.LootPool>> lootPools(String version) { return fixed("loot", "pools", version, listOf(Data.LootPool.class)); }

    /** How much a material gives a mount. From Wynntils. */
    public CompletableFuture<List<Data.MountFood>> mountFood() { return newest("wynntils", "mount-food", listOf(Data.MountFood.class)); }
    /** How much a material gives a mount. From Wynntils. */
    public CompletableFuture<List<Data.MountFood>> mountFood(String version) { return fixed("wynntils", "mount-food", version, listOf(Data.MountFood.class)); }

    public CompletableFuture<List<Data.MountColour>> mountColours() { return newest("wynntils", "mount-colours", listOf(Data.MountColour.class)); }
    public CompletableFuture<List<Data.MountColour>> mountColours(String version) { return fixed("wynntils", "mount-colours", version, listOf(Data.MountColour.class)); }

    public CompletableFuture<List<Data.ShinyStat>> shinyStats() { return newest("wynntils", "shiny-stats", listOf(Data.ShinyStat.class)); }
    public CompletableFuture<List<Data.ShinyStat>> shinyStats(String version) { return fixed("wynntils", "shiny-stats", version, listOf(Data.ShinyStat.class)); }

    public CompletableFuture<List<Data.SeaskipperDestination>> seaskipperDestinations() { return newest("wynntils", "seaskipper-destinations", listOf(Data.SeaskipperDestination.class)); }
    public CompletableFuture<List<Data.SeaskipperDestination>> seaskipperDestinations(String version) { return fixed("wynntils", "seaskipper-destinations", version, listOf(Data.SeaskipperDestination.class)); }

    /** Where items come from. Not for commercial use: CC BY-NC-SA 4.0. */
    public CompletableFuture<List<Data.ItemSources>> itemSources() { return newest("noncommercial", "item-sources", listOf(Data.ItemSources.class)); }
    /** Where items come from. Not for commercial use: CC BY-NC-SA 4.0. */
    public CompletableFuture<List<Data.ItemSources>> itemSources(String version) { return fixed("noncommercial", "item-sources", version, listOf(Data.ItemSources.class)); }

    /** Not for commercial use: CC BY-NC-SA 4.0. */
    public CompletableFuture<List<Data.LootrunTask>> lootrunTasks() { return newest("noncommercial", "lootrun-tasks", listOf(Data.LootrunTask.class)); }
    /** Not for commercial use: CC BY-NC-SA 4.0. */
    public CompletableFuture<List<Data.LootrunTask>> lootrunTasks(String version) { return fixed("noncommercial", "lootrun-tasks", version, listOf(Data.LootrunTask.class)); }

    /** How gear, tomes, charms and ingredients changed since August 2024. */
    public CompletableFuture<Data.History> history() { return Asker.own(latest("items/v1/history.json", Data.History.class, new AtomicLong(), false)); }

    /** How they changed before that. */
    public CompletableFuture<Data.History> historyBeforeWynn2() { return Asker.own(latest("items/v1/history-before-wynn-2.json", Data.History.class, new AtomicLong(), false)); }

    /** What was added, removed and changed in a dataset since the version before. A dataset is {@code items}, {@code abilities}, {@code map}, {@code loot}, {@code wynntils} or {@code noncommercial}. */
    public CompletableFuture<Data.Changelog> changelog(String dataset) { return newest(dataset, "changelog", Data.Changelog.class); }
    /** The same for one fixed version. */
    public CompletableFuture<Data.Changelog> changelog(String dataset, String version) { return fixed(dataset, "changelog", version, Data.Changelog.class); }

    /** Every mistake of Wynncraft's that is right in the files. */
    public CompletableFuture<List<Data.Correction>> corrections() { return Asker.own(latest("corrections.json", listOf(Data.Correction.class), new AtomicLong(), false)); }

    /**
     * What a dataset such as {@code items} has now: its newest version in {@code current}, its {@code gameVersion} and its files. Read at most every five minutes.
     * Give {@code current} to other methods, and you get files that belong together.
     * If it can't be read, this is an error, and so is a file of a version that can't be read. Without a version, a method then gives what it read before.
     */
    public CompletableFuture<Data.Manifest> manifest(String dataset) { return Asker.own(manifestOf(dataset, new AtomicLong(), true)); }

    private static Type listOf(Class<?> row) {
        return TypeToken.getParameterized(List.class, row).getType();
    }

    private static String folderOf(String dataset) {
        if (!dataset.matches("[a-z]+")) throw new IllegalArgumentException("\"" + dataset + "\" is no dataset");
        return dataset + "/v1/";
    }

    private static String pathOf(String dataset, String version, String file) {
        if (!version.matches("\\w[\\w.+-]*")) throw new IllegalArgumentException("\"" + version + "\" is no version of a data file");
        return folderOf(dataset) + version + "/" + file + ".json";
    }

    private <Content> CompletableFuture<Content> fixed(String dataset, String file, String version, Type type) {
        var path = pathOf(dataset, version, file);
        var waited = new AtomicLong();
        var seen = latelyAt(folderOf(dataset) + "manifest.json");
        Data.Manifest last = seen == null ? null : Asker.as(seen.answer);
        if (last != null && version.equals(last.current())) return Asker.own(CompletableFuture.completedFuture(last).thenCompose((manifest) -> currentIn(manifest, dataset, file, type, waited)));
        synchronized (this) {
            fixed.add(path);
        }
        return Asker.own(copy(path, type, null, () -> manifestOf(dataset, waited, false).thenApply((manifest) -> checksumIn(manifest, version, file)), waited));
    }

    private <Content> CompletableFuture<Content> newest(String dataset, String file, Type type) {
        var name = folderOf(dataset) + file + ".newest";
        var resting = latelyAt(name);
        if (resting != null && clock.millis() < resting.until) return CompletableFuture.completedFuture(Asker.as(resting.answer));
        var waited = new AtomicLong();
        return Asker.own(manifestOf(dataset, waited, false)
                .thenCompose((manifest) -> currentIn(manifest, dataset, file, type, waited))
                .handle((content, error) -> error == null ? CompletableFuture.completedFuture(content) : before(name, dataset, file, type, error, waited))
                .thenCompose(Function.identity()));
    }

    private CompletableFuture<Object> currentIn(Data.Manifest manifest, String dataset, String file, Type type, AtomicLong waited) {
        var expected = checksumIn(manifest, manifest.current(), file);
        return copy(pathOf(dataset, manifest.current(), file), type, expected, () -> CompletableFuture.completedFuture(expected), waited)
                .thenCompose((content) -> remember(dataset, file, manifest.current(), content));
    }

    /** The version before is let go, unless somebody asked for it by its name once it was old. */
    private CompletableFuture<Object> remember(String dataset, String file, String version, Object content) {
        var name = folderOf(dataset) + file + ".newest";
        synchronized (this) {
            var before = newest.put(name, version);
            if (version.equals(before)) return CompletableFuture.completedFuture(content);
            if (before != null && !fixed.contains(pathOf(dataset, before, file))) held.remove(pathOf(dataset, before, file));
            lately.remove(name);
        }
        return CompletableFuture.supplyAsync(() -> {
            folder.write(name, version.getBytes(StandardCharsets.UTF_8));
            return content;
        });
    }

    /** What we had when the newest version can't be read, or that error. */
    private CompletableFuture<Object> before(String name, String dataset, String file, Type type, Throwable error, AtomicLong waited) {
        return CompletableFuture.supplyAsync(() -> {
            synchronized (this) {
                if (newest.containsKey(name)) return newest.get(name);
            }
            var stored = folder.read(name);
            return stored == null ? null : Bytes.text(stored);
        }).thenCompose((version) -> {
            if (version == null) return CompletableFuture.failedFuture(error);
            return copy(pathOf(dataset, version, file), type, null, () -> CompletableFuture.failedFuture(error), waited);
        }).thenApply((content) -> {
            // A broken new version must not be downloaded again for every call.
            keepLately(name, content, true);
            return content;
        });
    }

    /**
     * A version never changes, so what is held or in the folder needs no asking. `wanted` is its SHA-256, or null when it takes a request to know.
     * Then `lookUp` finds it, or null when nothing says it.
     * What came before the manifest listed it can be wrong. Then it is fetched again.
     */
    private CompletableFuture<Object> copy(String path, Type type, String wanted, Supplier<CompletableFuture<String>> lookUp, AtomicLong waited) {
        Asker.Underway<Copy> before;
        synchronized (this) {
            before = held.get(path);
            if (before == null) {
                var mine = new Asker.Underway<>(load(path, type, wanted, lookUp, waited), waited);
                held.put(path, mine);
                return mine.answer().whenComplete((copy, error) -> {
                    if (error != null) letGo(path, mine);
                }).thenApply(Copy::content);
            }
        }
        return before.<Copy>join(waited).thenCompose((copy) -> {
            if (wanted == null || wanted.equals(copy.sum)) return CompletableFuture.completedFuture(copy.content);
            letGo(path, before);
            return copy(path, type, wanted, lookUp, waited);
        });
    }

    private synchronized void letGo(String path, Asker.Underway<Copy> copy) {
        held.remove(path, copy);
    }

    private CompletableFuture<Copy> load(String path, Type type, String wanted, Supplier<CompletableFuture<String>> lookUp, AtomicLong waited) {
        return CompletableFuture.supplyAsync(() -> inFolder(path, type, wanted)).thenCompose((stored) -> {
            if (stored != null) return CompletableFuture.completedFuture(stored);
            return lookUp.get().thenCompose((expected) -> asker.bytes("/" + path, (body) -> {
                var actual = Bytes.sha256(body);
                if (expected != null && !actual.equals(expected)) throw new IllegalStateException(path + " doesn't match its SHA-256");
                var copy = new Copy(Asker.json(body, type), actual);
                folder.write(path, body);
                folder.write(path + ".sha256", actual.getBytes(StandardCharsets.UTF_8));
                return copy;
            }, waited, false));
        });
    }

    private Copy inFolder(String path, Type type, String wanted) {
        var stored = folder.read(path);
        var sum = stored == null ? null : folder.read(path + ".sha256");
        if (sum == null) return null;
        var actual = Bytes.sha256(stored);
        if (!actual.equals(Bytes.text(sum)) || (wanted != null && !wanted.equals(actual))) return null;
        var content = readOrNull(stored, type);
        return content == null ? null : new Copy(content, actual);
    }

    /** A folder can hold a file that is damaged, or that another version of this library wrote. */
    private static Object readOrNull(byte[] stored, Type type) {
        try {
            return stored == null ? null : Asker.json(stored, type);
        } catch (JsonParseException unreadable) {
            return null;
        }
    }

    private CompletableFuture<Data.Manifest> manifestOf(String dataset, AtomicLong waited, boolean onlyNow) {
        return latest(folderOf(dataset) + "manifest.json", Data.Manifest.class, waited, onlyNow);
    }

    /**
     * For addresses whose content changes. Asked at most every five minutes. When asking fails, what was read before is given, unless `onlyNow`.
     * Apart from the manifests these are files without a version or a SHA-256.
     */
    private <Content> CompletableFuture<Content> latest(String path, Type type, AtomicLong waited, boolean onlyNow) {
        var last = latelyAt(path);
        if (last != null && clock.millis() < last.until && !(onlyNow && last.isOld)) return CompletableFuture.completedFuture(Asker.as(last.answer));
        return asker.<Content>bytes("/" + path, (body) -> {
            Content content = Asker.json(body, type);
            folder.write(path, body);
            return content;
        }, waited, true).handleAsync((content, error) -> {
            if (error != null) {
                if (onlyNow) return CompletableFuture.<Content>failedFuture(error);
                content = Asker.as(last != null ? last.answer : readOrNull(folder.read(path), type));
                if (content == null) return CompletableFuture.<Content>failedFuture(error);
            }
            keepLately(path, content, error != null);
            return CompletableFuture.completedFuture(content);
        }).thenCompose(Function.identity());
    }

    private synchronized Lately latelyAt(String name) {
        return lately.get(name);
    }

    private synchronized void keepLately(String name, Object answer, boolean isOld) {
        lately.put(name, new Lately(answer, clock.millis() + BETWEEN_ASKING, isOld));
    }

    /** Null when the manifest is about another version. */
    private static String checksumIn(Data.Manifest manifest, String version, String file) {
        if (manifest.current() == null || manifest.files() == null) throw new NoAnswerException("The manifest doesn't name its version and files", null);
        if (!manifest.current().equals(version)) return null;
        return manifest.files().stream()
                .filter((listed) -> listed.path().equals(version + "/" + file + ".json"))
                .map(Data.ManifestFile::sha256)
                .findFirst()
                .orElseThrow(() -> new NoAnswerException("The manifest of " + manifest.dataset() + " doesn't list " + file + ".json", null));
    }
}
