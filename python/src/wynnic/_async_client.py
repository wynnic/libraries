# Written by scripts/write_types.py from _client.py and _files.py. Don't change it by hand.

from datetime import datetime
from os import PathLike

from . import _client, _files, data, live
from ._about import API_ADDRESS, DATA_ADDRESS
from ._background import AsyncChangesSince, AsyncPages, Closes, Subject
from ._client import AdvertToDraw, MapNow
from ._files import Dataset


class Territories(Subject[_client.Territories]):
    async def now(self) -> MapNow:
        """Every territory with the guild that holds it now. Its `since` is a place for `changes_since`."""
        return await self._background.run(lambda: self._plain.now())

    async def at(self, time: datetime | str) -> live.TerritoryMap:
        """Every territory with the guild that held it at that moment, such as `2026-12-25T18:00:00Z`."""
        return await self._background.run(lambda: self._plain.at(time))

    def changes(
        self,
        *,
        from_: datetime | str | None = None,
        to: datetime | str | None = None,
        territory: str | None = None,
        guild: str | None = None,
        limit: int | None = None,
        after: str | None = None,
    ) -> AsyncPages[live.TerritoryChange, live.TerritoryChangePage]:
        """
        Captures and losses, newest first, from one time on and before another one. Each page also says which times were `recorded`.
        `territory` is one by its exact name, and `guild` is one by its UUID.
        `limit` is the most results to get in all, and `after` goes on after a page with that `next`.
        """
        return AsyncPages(self._background, self._plain.changes(from_=from_, to=to, territory=territory, guild=guild, limit=limit, after=after))

    def states(
        self,
        territory: str,
        *,
        from_: datetime | str | None = None,
        to: datetime | str | None = None,
        limit: int | None = None,
        after: str | None = None,
    ) -> AsyncPages[live.TerritoryState, live.TerritoryStatePage]:
        """
        What Wynncraft's list said about one territory, newest first: whether it was a headquarters, its treasury and defences, and what it made and had in store. Recorded since 2 January 2027.
        `territory` is its exact name. A day has about 1,440 entries, so ask for a time or a limit. Each page also says which times were `recorded`.
        `limit` is the most results to get in all, and `after` goes on after a page with that `next`.
        """
        return AsyncPages(self._background, self._plain.states(territory, from_=from_, to=to, limit=limit, after=after))

    def changes_since(self, place: str, *, territory: str | None = None, guild: str | None = None, limit: int | None = None) -> AsyncChangesSince:
        """
        One page of what came after a place, oldest first. Its `next` is your new place: save it, and go on from there whenever you like.
        Begin with `latest`, or with the `since` of the map now. After a page with changes, ask again at once. After an empty one, wait 10 seconds.
        If we don't know the place any more, you get an `ApiError` with the type `/errors#unknown-number`. Begin again then. Captures may be missing in between.
        `await` gives this one page. `async for` gives it and all later pages, and does the asking and the waiting.
        Save the `next` of a page once you are done with it, and go on from there after a restart. If your program ends before that, the same page comes again.
        An error ends the loop. Begin a new one then, from your place, or from the map now if we don't know that place any more. Run one loop on your server, and not one for each visitor of a web page.
        """
        return AsyncChangesSince(self._background, lambda place: self._plain.changes_since(place, territory=territory, guild=guild, limit=limit), place)


class Guilds(Subject[_client.Guilds]):
    async def find(self, *, prefix: str | None = None, name: str | None = None) -> list[live.GuildDetails]:
        """Every guild with this prefix or this whole name. Always a list, because prefixes aren't unique and names get used again. Capitals don't matter."""
        return await self._background.run(lambda: self._plain.find(prefix=prefix, name=name))

    async def get(self, uuid: str) -> live.GuildWithNames:
        """One guild, with the names it had before."""
        return await self._background.run(lambda: self._plain.get(uuid))

    def days(self, uuid: str, *, limit: int | None = None, after: str | None = None) -> AsyncPages[live.GuildDay, live.GuildDayPage]:
        """A guild's totals for each day, newest first. Subtract two days to know what it gained. Only `xp` is different, because it starts again with each level. After a level-up, the guild gained `xpNeeded` minus `xp` of the first day, plus `xpNeeded` of each level in between, plus `xp` of the last day. The wars of a single day are only a rough number, because Wynncraft updates its ranking late."""
        return AsyncPages(self._background, self._plain.days(uuid, limit=limit, after=after))

    async def on_day(self, day: str) -> live.AllGuildsDay:
        """The totals of all guilds on one day in UTC, such as `2026-12-26`. A day that we didn't record is an `ApiError` with the type `/errors#day-not-recorded`."""
        return await self._background.run(lambda: self._plain.on_day(day))

    async def members(self, uuid: str) -> live.GuildMemberList:
        """
        The guild's totals and its members now. `leftOut` is how many asked us to leave them out. Needs a key.
        This is data about players: see the API's `/rules#players`. Where a player hides something it is None, and `hides` names it.
        """
        return await self._background.run(lambda: self._plain.members(uuid))


class Players(Subject[_client.Players]):
    """Data about players, with rules: see the API's `/rules#players`. Every method needs a key. `readAt` says how old an answer is."""

    async def find(self, name: str) -> list[live.Player]:
        """Everyone who had this name when they last played. Always a list, because there can be several. Capitals don't matter. Store the UUID."""
        return await self._background.run(lambda: self._plain.find(name))

    async def get(self, uuid: str) -> live.PlayerAnswer:
        """One player. What they hide is None, and `hides` names it. Never show that as zero."""
        return await self._background.run(lambda: self._plain.get(uuid))

    async def characters(self, uuid: str) -> live.CharacterList:
        """A player's characters. `data` is None, not empty, when we can't tell which there are, normally because `hides` has `characters`."""
        return await self._background.run(lambda: self._plain.characters(uuid))


class Worlds(Subject[_client.Worlds]):
    async def now(self) -> live.WorldList:
        """The worlds now, with their age and how many players can be seen. Only `total` counts everybody."""
        return await self._background.run(lambda: self._plain.now())

    def hours(
        self,
        *,
        from_: datetime | str | None = None,
        to: datetime | str | None = None,
        world: str | None = None,
        limit: int | None = None,
        after: str | None = None,
    ) -> AsyncPages[live.WorldHour, live.WorldHourPage]:
        """Players in each hour, in total and on each world, newest first. Each page also says which times were `recorded`."""
        return AsyncPages(self._background, self._plain.hours(from_=from_, to=to, world=world, limit=limit, after=after))

    def runs(self, *, world: str | None = None, limit: int | None = None, after: str | None = None) -> AsyncPages[live.WorldRun, live.WorldRunPage]:
        """When each world was first and last seen, newest first."""
        return AsyncPages(self._background, self._plain.runs(world=world, limit=limit, after=after))


class WorldEvents(Subject[_client.WorldEvents]):
    async def all(self) -> live.WorldEventList:
        """Every world event, with its places and its next start. Most starts are known only 5 minutes ahead."""
        return await self._background.run(lambda: self._plain.all())


class Annihilations(Subject[_client.Annihilations]):
    async def next(self) -> live.AnnihilationAnswer:
        """When Prelude to Annihilation starts. If `guess` is true, say so when you show it."""
        return await self._background.run(lambda: self._plain.next())


class Weights(Subject[_client.Weights]):
    async def all(self) -> live.WeightList:
        """How much each bonus of an item counts, in the opinion of Wynnpool's team."""
        return await self._background.run(lambda: self._plain.all())


class GuildColors(Subject[_client.GuildColors]):
    async def all(self) -> live.GuildColorList:
        """The colours of guilds on the map of Wynntils. Credit Wynntils if you use them."""
        return await self._background.run(lambda: self._plain.all())


class SharedItems(Subject[_client.SharedItems]):
    async def read(self, characters: str) -> live.SharedItem:
        """
        An item that a player shared in the chat with the mod Wynntils, with its rolls. Give it only the characters of the item, never the rest of the message, which can be private.
        The pattern that finds them in a message is in the API's docs, at `/docs#tag/shared-items`.
        One that can't be read is an `ApiError`, with a type such as `/errors#broken-item`, `/errors#newer-format` or `/errors#unsupported-item`.
        """
        return await self._background.run(lambda: self._plain.read(characters))


class ItemPictures(Subject[_client.ItemPictures]):
    """
    Pictures that the API draws of items, as the bytes of a PNG. `design` is `card`, `bars` or `strip`, and Bars without one.
    The art in a picture belongs to Wynncraft, and our licence doesn't cover it.
    """

    async def shared(self, characters: str, design: str | None = None) -> bytes:
        """An item that a player shared from Wynntils, with its rolls. Give it only the characters of the item, as for `shared_items.read`, and one that can't be drawn is the same error."""
        return await self._background.run(lambda: self._plain.shared(characters, design))

    async def plain(self, kind: str, id: str, design: str | None = None) -> bytes:
        """An item of the game without rolls. `kind` is `gear`, `tomes` or `charms`, and `id` is the item's ID in the item files."""
        return await self._background.run(lambda: self._plain.plain(kind, id, design))

    async def advert(self, advert: AdvertToDraw) -> bytes:
        """
        A low picture of an advert: its item, what somebody wants for it, and how many there are. For gear, tomes, charms and ingredients.
        An advert from `adverts.now` can go in as it is. One for an item that has gone from the game is an `ApiError` with the type `/errors#unknown-item`.
        """
        return await self._background.run(lambda: self._plain.advert(advert))


class PlayerPictures(Subject[_client.PlayerPictures]):
    """Pictures that the API draws of players. They have the rules for data about players: see the API's `/rules#players`."""

    async def get(self, uuid: str) -> bytes:
        """
        A picture of one player now, as the bytes of a PNG: their skin, ranks, guild, totals, raids and highest characters. Needs a key.
        The library doesn't keep it, so each call asks for a new one. Give it a description for people who can't see it, from `players.get` and `players.characters`.
        The art in it belongs to Wynncraft, and our licence doesn't cover it.
        """
        return await self._background.run(lambda: self._plain.get(uuid))


class Adverts(Subject[_client.Adverts]):
    def now(self, *, limit: int | None = None, after: str | None = None) -> AsyncPages[live.AdvertV2, live.AdvertV2Page]:
        """
        Items that players want to sell or buy now, newest first. Stop showing what isn't in it any more.
        **Read `priceFor` before you show a `price`:** it can be for one of them, or for all of `amount` together. It is None when the advert is open to offers.
        `item_pictures.advert` draws one.
        """
        return AsyncPages(self._background, self._plain.now(limit=limit, after=after))

    def now_with_players(self, *, limit: int | None = None, after: str | None = None) -> AsyncPages[live.AdvertV2WithPlayer, live.AdvertV2WithPlayerPage]:
        """
        The same with the players who posted them. Needs a secret key. This is data about players: see the API's `/rules#players`.
        Delete a name as soon as its advert is gone from here.
        """
        return AsyncPages(self._background, self._plain.now_with_players(limit=limit, after=after))

    def all(self, *, limit: int | None = None, after: str | None = None) -> AsyncPages[live.Advert, live.AdvertPage]:
        """
        Only the adverts for one item that have a price and that nobody has reserved. Here, `price` is always for one.

        Deprecated: use `now`, and read its `priceFor`: a price can be for several there, or None. This stops working on 2027-03-31.
        """
        return AsyncPages(self._background, self._plain.all(limit=limit, after=after))

    def with_players(self, *, limit: int | None = None, after: str | None = None) -> AsyncPages[live.AdvertWithPlayer, live.AdvertWithPlayerPage]:
        """
        The adverts of `all` with the players who posted them. Needs a secret key. The rules of `now_with_players` count here too.

        Deprecated: use `now_with_players`, and read its `priceFor`: a price can be for several there, or None. This stops working on 2027-03-31.
        """
        return AsyncPages(self._background, self._plain.with_players(limit=limit, after=after))


class Months(Subject[_client.Months]):
    async def all(self) -> list[live.Month]:
        """Every finished month with the names of its files, newest first."""
        return await self._background.run(lambda: self._plain.all())

    async def file(self, month: str, revision: int, name: str) -> str:
        """
        One file of a month as text, already unpacked: CSV, or JSON if its name ends with that. For example `file("2026-12", 1, "changes.csv.gz")`.
        It is compared with the SHA-256 in the manifest of the month.
        """
        return await self._background.run(lambda: self._plain.file(month, revision, name))


class Files(Subject[_files.Files]):
    """
    The data files. A file is fetched once for each version, checked against the manifest and kept.
    Everybody who asks gets the same object. `version` is one fixed version, such as `current` of an earlier manifest.
    Without it you get the newest one.
    """

    async def gear(self, *, version: str | None = None) -> list[data.Gear]:
        """Weapons, armour and accessories."""
        return await self._background.run(lambda: self._plain.gear(version=version))

    async def tools(self, *, version: str | None = None) -> list[data.Tool]:
        """Gathering tools."""
        return await self._background.run(lambda: self._plain.tools(version=version))

    async def ingredients(self, *, version: str | None = None) -> list[data.Ingredient]:
        """Crafting ingredients."""
        return await self._background.run(lambda: self._plain.ingredients(version=version))

    async def materials(self, *, version: str | None = None) -> list[data.Material]:
        """Crafting materials."""
        return await self._background.run(lambda: self._plain.materials(version=version))

    async def recipes(self, *, version: str | None = None) -> list[data.Recipe]:
        """Crafting recipes."""
        return await self._background.run(lambda: self._plain.recipes(version=version))

    async def sets(self, *, version: str | None = None) -> list[data.ItemSet]:
        """Item sets and their bonuses."""
        return await self._background.run(lambda: self._plain.sets(version=version))

    async def tomes(self, *, version: str | None = None) -> list[data.Tome]:
        return await self._background.run(lambda: self._plain.tomes(version=version))

    async def charms(self, *, version: str | None = None) -> list[data.Charm]:
        return await self._background.run(lambda: self._plain.charms(version=version))

    async def major_ids(self, *, version: str | None = None) -> list[data.MajorId]:
        return await self._background.run(lambda: self._plain.major_ids(version=version))

    async def bonuses(self, *, version: str | None = None) -> list[data.Bonus]:
        """The names and units of bonuses."""
        return await self._background.run(lambda: self._plain.bonuses(version=version))

    async def attack_speeds(self, *, version: str | None = None) -> list[data.AttackSpeed]:
        """Hits per second of each attack speed."""
        return await self._background.run(lambda: self._plain.attack_speeds(version=version))

    async def history(self) -> data.History:
        """How gear, tomes, charms and ingredients changed since August 2024."""
        return await self._background.run(lambda: self._plain.history())

    async def history_before_wynn2(self) -> data.History:
        """How they changed before that."""
        return await self._background.run(lambda: self._plain.history_before_wynn2())

    async def abilities(self, *, version: str | None = None) -> list[data.Ability]:
        return await self._background.run(lambda: self._plain.abilities(version=version))

    async def archetypes(self, *, version: str | None = None) -> list[data.Archetype]:
        return await self._background.run(lambda: self._plain.archetypes(version=version))

    async def aspects(self, *, version: str | None = None) -> list[data.Aspect]:
        return await self._background.run(lambda: self._plain.aspects(version=version))

    async def markers(self, *, version: str | None = None) -> list[data.Marker]:
        return await self._background.run(lambda: self._plain.markers(version=version))

    async def gathering_nodes(self, *, version: str | None = None) -> list[data.GatheringNode]:
        return await self._background.run(lambda: self._plain.gathering_nodes(version=version))

    async def world_events(self, *, version: str | None = None) -> list[data.WorldEvent]:
        return await self._background.run(lambda: self._plain.world_events(version=version))

    async def time_trials(self, *, version: str | None = None) -> list[data.TimeTrial]:
        return await self._background.run(lambda: self._plain.time_trials(version=version))

    async def camps(self, *, version: str | None = None) -> list[data.Camp]:
        return await self._background.run(lambda: self._plain.camps(version=version))

    async def raids(self, *, version: str | None = None) -> list[data.Raid]:
        return await self._background.run(lambda: self._plain.raids(version=version))

    async def territories(self, *, version: str | None = None) -> list[data.Territory]:
        """Where each territory is, what it makes and its neighbours. Who holds it is in `territories.now()`."""
        return await self._background.run(lambda: self._plain.territories(version=version))

    async def loot_pools(self, *, version: str | None = None) -> list[data.LootPool]:
        return await self._background.run(lambda: self._plain.loot_pools(version=version))

    async def mount_food(self, *, version: str | None = None) -> list[data.MountFood]:
        """How much a material gives a mount. From Wynntils."""
        return await self._background.run(lambda: self._plain.mount_food(version=version))

    async def mount_colours(self, *, version: str | None = None) -> list[data.MountColour]:
        return await self._background.run(lambda: self._plain.mount_colours(version=version))

    async def shiny_stats(self, *, version: str | None = None) -> list[data.ShinyStat]:
        return await self._background.run(lambda: self._plain.shiny_stats(version=version))

    async def seaskipper_destinations(self, *, version: str | None = None) -> list[data.SeaskipperDestination]:
        return await self._background.run(lambda: self._plain.seaskipper_destinations(version=version))

    async def item_sources(self, *, version: str | None = None) -> list[data.ItemSources]:
        """Where items come from. Not for commercial use: CC BY-NC-SA 4.0."""
        return await self._background.run(lambda: self._plain.item_sources(version=version))

    async def lootrun_tasks(self, *, version: str | None = None) -> list[data.LootrunTask]:
        """Not for commercial use: CC BY-NC-SA 4.0."""
        return await self._background.run(lambda: self._plain.lootrun_tasks(version=version))

    async def changelog(self, dataset: Dataset, *, version: str | None = None) -> data.Changelog:
        """What was added, removed and changed in a dataset since the version before."""
        return await self._background.run(lambda: self._plain.changelog(dataset, version=version))

    async def corrections(self) -> list[data.Correction]:
        """Every mistake of Wynncraft's that is right in the files."""
        return await self._background.run(lambda: self._plain.corrections())

    async def manifest(self, dataset: Dataset) -> data.Manifest:
        """
        What a dataset such as `items` has now: its newest version in `current`, its `gameVersion` and its files. Read at most every five minutes.
        Give `current` to other methods as `version`, and you get files that belong together.
        If it can't be read, this is an error, and so is a file of a `version` that can't be read. Without a `version`, a method then gives what it read before.
        """
        return await self._background.run(lambda: self._plain.manifest(dataset))


class AsyncClient(Closes):
    """
    The same as `Client`, for a program with `async`, such as a bot. Make one and use it everywhere.
    While a call waits, your program and its other calls go on. `await close()` when you are done, or use `async with`.
    """

    def __init__(
        self,
        *,
        key: str | None = None,
        program: str | None = None,
        longest_wait: float = 60,
        timeout: float = 30,
        more_tries: int = 2,
        folder: str | PathLike[str] | None = None,
        api_address: str = API_ADDRESS,
        data_address: str = DATA_ADDRESS,
    ) -> None:
        """
        `key`: a key of your project. Open data needs none.
        `program`: the name of your program, such as `my-bot/1.0`. We see it in each request.
        `longest_wait`: the most seconds that one call waits in all, at a limit or before it tries again. With 0 it never waits.
        `timeout`: after how many seconds without a whole answer one try ends.
        `more_tries`: how often it asks again after a lost connection, 429, 502, 503 or 504. 2, 1 or 0.
        `folder`: where data files are kept too, for after a restart or when their address doesn't answer.
        `api_address` and `data_address`: where the API and the data files are.
        """
        super().__init__()
        plain = _client.Client(key=key, program=program, longest_wait=longest_wait, timeout=timeout, more_tries=more_tries, folder=folder, api_address=api_address, data_address=data_address)
        self.territories = Territories(self._background, plain.territories)
        self.guilds = Guilds(self._background, plain.guilds)
        self.players = Players(self._background, plain.players)
        self.worlds = Worlds(self._background, plain.worlds)
        self.world_events = WorldEvents(self._background, plain.world_events)
        self.annihilation = Annihilations(self._background, plain.annihilation)
        self.weights = Weights(self._background, plain.weights)
        self.guild_colors = GuildColors(self._background, plain.guild_colors)
        self.shared_items = SharedItems(self._background, plain.shared_items)
        self.item_pictures = ItemPictures(self._background, plain.item_pictures)
        self.player_pictures = PlayerPictures(self._background, plain.player_pictures)
        self.adverts = Adverts(self._background, plain.adverts)
        self.months = Months(self._background, plain.months)
        self.files = Files(self._background, plain.files)
