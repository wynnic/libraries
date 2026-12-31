import json
import re
import time
from collections.abc import Callable
from hashlib import sha256
from os import PathLike
from typing import Any, Literal, NamedTuple

from . import data
from ._ask import Asker
from ._errors import NoAnswerError
from ._folder import Folder
from ._share import Shared, Waited

Dataset = Literal["items", "abilities", "map", "loot", "wynntils", "noncommercial"]

BETWEEN_ASKING = 300


class _Copy(NamedTuple):
    content: Any
    sum: str


class _Lately(NamedTuple):
    answer: Any
    until: float
    is_old: bool = False


class Files:
    """
    The data files. A file is fetched once for each version, checked against the manifest and kept.
    Everybody who asks gets the same object. `version` is one fixed version, such as `current` of an earlier manifest.
    Without it you get the newest one.
    """

    def __init__(self, asker: Asker, address: str, folder: str | PathLike[str] | None) -> None:
        self._asker = asker
        self._base = address.removesuffix("/")
        self._folder = Folder(folder)
        self._shared = Shared()
        self._held: dict[str, _Copy] = {}
        self._newest: dict[str, str] = {}
        self._fixed: set[str] = set()
        self._lately: dict[str, _Lately] = {}
        """What was read, and until when nobody asks for it again."""

    def gear(self, *, version: str | None = None) -> list[data.Gear]:
        """Weapons, armour and accessories."""
        return self._file("items", "gear", version)

    def tools(self, *, version: str | None = None) -> list[data.Tool]:
        """Gathering tools."""
        return self._file("items", "tools", version)

    def ingredients(self, *, version: str | None = None) -> list[data.Ingredient]:
        """Crafting ingredients."""
        return self._file("items", "ingredients", version)

    def materials(self, *, version: str | None = None) -> list[data.Material]:
        """Crafting materials."""
        return self._file("items", "materials", version)

    def recipes(self, *, version: str | None = None) -> list[data.Recipe]:
        """Crafting recipes."""
        return self._file("items", "recipes", version)

    def sets(self, *, version: str | None = None) -> list[data.ItemSet]:
        """Item sets and their bonuses."""
        return self._file("items", "sets", version)

    def tomes(self, *, version: str | None = None) -> list[data.Tome]:
        return self._file("items", "tomes", version)

    def charms(self, *, version: str | None = None) -> list[data.Charm]:
        return self._file("items", "charms", version)

    def major_ids(self, *, version: str | None = None) -> list[data.MajorId]:
        return self._file("items", "major-ids", version)

    def bonuses(self, *, version: str | None = None) -> list[data.Bonus]:
        """The names and units of bonuses."""
        return self._file("items", "bonuses", version)

    def attack_speeds(self, *, version: str | None = None) -> list[data.AttackSpeed]:
        """Hits per second of each attack speed."""
        return self._file("items", "attack-speeds", version)

    def history(self) -> data.History:
        """How gear, tomes, charms and ingredients changed since August 2024."""
        return self._latest("items/v1/history.json")

    def history_before_wynn2(self) -> data.History:
        """How they changed before that."""
        return self._latest("items/v1/history-before-wynn-2.json")

    def abilities(self, *, version: str | None = None) -> list[data.Ability]:
        return self._file("abilities", "abilities", version)

    def archetypes(self, *, version: str | None = None) -> list[data.Archetype]:
        return self._file("abilities", "archetypes", version)

    def aspects(self, *, version: str | None = None) -> list[data.Aspect]:
        return self._file("abilities", "aspects", version)

    def markers(self, *, version: str | None = None) -> list[data.Marker]:
        return self._file("map", "markers", version)

    def gathering_nodes(self, *, version: str | None = None) -> list[data.GatheringNode]:
        return self._file("map", "gathering-nodes", version)

    def world_events(self, *, version: str | None = None) -> list[data.WorldEvent]:
        return self._file("map", "world-events", version)

    def time_trials(self, *, version: str | None = None) -> list[data.TimeTrial]:
        return self._file("map", "time-trials", version)

    def camps(self, *, version: str | None = None) -> list[data.Camp]:
        return self._file("map", "camps", version)

    def raids(self, *, version: str | None = None) -> list[data.Raid]:
        return self._file("map", "raids", version)

    def territories(self, *, version: str | None = None) -> list[data.Territory]:
        """Where each territory is, what it makes and its neighbours. Who holds it is in `territories.now()`."""
        return self._file("map", "territories", version)

    def loot_pools(self, *, version: str | None = None) -> list[data.LootPool]:
        return self._file("loot", "pools", version)

    def mount_food(self, *, version: str | None = None) -> list[data.MountFood]:
        """How much a material gives a mount. From Wynntils."""
        return self._file("wynntils", "mount-food", version)

    def mount_colours(self, *, version: str | None = None) -> list[data.MountColour]:
        return self._file("wynntils", "mount-colours", version)

    def shiny_stats(self, *, version: str | None = None) -> list[data.ShinyStat]:
        return self._file("wynntils", "shiny-stats", version)

    def seaskipper_destinations(self, *, version: str | None = None) -> list[data.SeaskipperDestination]:
        return self._file("wynntils", "seaskipper-destinations", version)

    def item_sources(self, *, version: str | None = None) -> list[data.ItemSources]:
        """Where items come from. Not for commercial use: CC BY-NC-SA 4.0."""
        return self._file("noncommercial", "item-sources", version)

    def lootrun_tasks(self, *, version: str | None = None) -> list[data.LootrunTask]:
        """Not for commercial use: CC BY-NC-SA 4.0."""
        return self._file("noncommercial", "lootrun-tasks", version)

    def changelog(self, dataset: Dataset, *, version: str | None = None) -> data.Changelog:
        """What was added, removed and changed in a dataset since the version before."""
        return self._file(dataset, "changelog", version)

    def corrections(self) -> list[data.Correction]:
        """Every mistake of Wynncraft's that is right in the files."""
        return self._latest("corrections.json")

    def manifest(self, dataset: Dataset) -> data.Manifest:
        """
        What a dataset such as `items` has now: its newest version in `current`, its `gameVersion` and its files. Read at most every five minutes.
        Give `current` to other methods as `version`, and you get files that belong together.
        If it can't be read, this is an error, and so is a file of a `version` that can't be read. Without a `version`, a method then gives what it read before.
        """
        return self._manifest(f"{dataset}/v1", Waited(), only_now=True)

    def _file(self, dataset: Dataset, file: str, version: str | None) -> Any:
        waited = Waited()
        folder = f"{dataset}/v1"
        if version is None:
            return self._shared.once(f"{folder}/{file}", lambda: self._newest_file(folder, file, waited), waited)
        path = _path(folder, version, file)
        seen = self._lately.get(f"{folder}/manifest.json")
        listed = _checksum_in(seen.answer, version, file) if seen else None
        if listed is None:
            self._fixed.add(path)
        content = self._copy(path, listed or (lambda: _checksum_in(self._manifest(folder, waited), version, file)), waited)
        if listed:
            self._remember(folder, file, version)
        return content

    def _newest_file(self, folder: str, file: str, waited: Waited) -> Any:
        name = f"{folder}/{file}"
        resting = self._lately.get(name)
        if resting and time.time() < resting.until:
            return resting.answer
        before = self._newest.get(name)
        try:
            manifest = self._manifest(folder, waited)
            current = manifest["current"]
            content = self._copy(_path(folder, current, file), _checksum_in(manifest, current, file), waited)
        except Exception as error:
            stored = self._folder.read(f"{name}.newest")
            before = before or (stored.decode() if stored else None)
            if before is None:
                raise
            content = self._copy(_path(folder, before, file), lambda: _fail(error), waited)
            # A broken new version must not be downloaded again for every call.
            self._lately[name] = _Lately(content, time.time() + BETWEEN_ASKING)
            return content
        self._remember(folder, file, current)
        return content

    def _remember(self, folder: str, file: str, version: str) -> None:
        """The version before is let go, unless somebody asked for it by its name once it was old."""
        name = f"{folder}/{file}"
        before = self._newest.get(name)
        if before == version:
            return
        if before is not None and _path(folder, before, file) not in self._fixed:
            self._held.pop(_path(folder, before, file), None)
        self._newest[name] = version
        self._lately.pop(name, None)
        self._folder.write(f"{name}.newest", version.encode())

    def _copy(self, path: str, wanted: str | None | Callable[[], str | None], waited: Waited) -> Any:
        """
        A version never changes, so what is held or in the folder needs no asking. `wanted` is its SHA-256.
        What came before the manifest listed it can be wrong. Then it is fetched again.
        """

        def fits(copy: _Copy) -> bool:
            return not isinstance(wanted, str) or wanted == copy.sum

        def work() -> _Copy:
            held = self._held.get(path)
            if held is None or not fits(held):
                self._held.pop(path, None)
                held = self._held[path] = self._load(path, wanted, waited)
            return held

        while True:
            copy: _Copy = self._shared.once(path, work, waited)
            # Another call can have fetched it without a SHA-256.
            if fits(copy):
                return copy.content

    def _load(self, path: str, wanted: str | None | Callable[[], str | None], waited: Waited) -> _Copy:
        stored = self._folder.read(path)
        if stored is not None:
            actual = sha256(stored).hexdigest()
            if self._folder.read(f"{path}.sha256") == actual.encode() and (callable(wanted) or wanted == actual):
                return _Copy(_parse(stored, path), actual)
        # Only the newest version has a SHA-256 in the manifest, so an older fixed one can't be compared.
        expected = wanted() if callable(wanted) else wanted
        body = self._asker.ask(f"{self._base}/{path}", bytes, waited, keeps=False)
        actual = sha256(body).hexdigest()
        if expected is not None and actual != expected:
            raise NoAnswerError(f"The file {self._base}/{path} doesn't match its SHA-256")
        content = _parse(body, path)
        self._folder.write(path, body)
        self._folder.write(f"{path}.sha256", actual.encode())
        return _Copy(content, actual)

    def _manifest(self, folder: str, waited: Waited, *, only_now: bool = False) -> data.Manifest:
        return self._latest(f"{folder}/manifest.json", waited, only_now=only_now)

    def _latest(self, path: str, waited: Waited | None = None, *, only_now: bool = False) -> Any:
        """
        For addresses whose content changes. Asked at most every five minutes. When asking fails, what was read before is given, unless `only_now`.
        Apart from the manifests these are files without a version or a SHA-256.
        """
        waited = waited or Waited()

        def work() -> Any:
            last = self._lately.get(path)
            if last and time.time() < last.until and not (only_now and last.is_old):
                return last.answer
            is_old = False
            try:
                body, content = self._asker.ask(f"{self._base}/{path}", lambda body: (body, _parse(body, path)), waited)
                self._folder.write(path, body)
            except Exception:
                if only_now:
                    raise
                is_old = True
                stored = None if last else self._folder.read(path)
                if last:
                    content = last.answer
                elif stored is not None:
                    content = _parse(stored, path)
                else:
                    raise
            self._lately[path] = _Lately(content, time.time() + BETWEEN_ASKING, is_old)
            return content

        # Two that end differently can't share one answer. The request itself is still sent once.
        return self._shared.once(f"{path} only now" if only_now else path, work, waited)


def _path(folder: str, version: str, file: str) -> str:
    if not re.fullmatch(r"\w[\w.+-]*", version, re.ASCII):
        raise ValueError(f'"{version}" is no version of a data file')
    return f"{folder}/{version}/{file}.json"


def _checksum_in(manifest: data.Manifest, version: str, file: str) -> str | None:
    if manifest["current"] != version:
        return None
    for listed in manifest["files"]:
        if listed["path"] == f"{version}/{file}.json":
            return listed["sha256"]
    raise NoAnswerError(f"The manifest of {manifest['dataset']} doesn't list {file}.json")


def _parse(body: bytes, path: str) -> Any:
    try:
        return json.loads(body)
    except ValueError as cause:
        raise NoAnswerError(f"The file {path} is not JSON") from cause


def _fail(error: Exception) -> None:
    raise error
