from collections.abc import Mapping
from datetime import datetime
from gzip import decompress
from hashlib import sha256
from json import loads
from os import PathLike
from typing import Any, Literal, Required, TypedDict
from urllib.parse import quote

from . import live
from ._about import API_ADDRESS, DATA_ADDRESS
from ._ask import Api, Asker, WithoutKey
from ._files import Files
from ._pages import Pages
from ._share import Waited


class MapNow(live.TerritoryMap):
    since: str  # type: ignore[misc]
    """A place for `changes_since`."""


class ChangesSince(live.TerritoryChangePage):
    next: str  # type: ignore[misc]
    """Your new place."""


class ItemToDraw(TypedDict):
    kind: str
    """`gear`, `tomes`, `charms` or `ingredients`."""
    id: str
    """Its ID in that one of the item files."""


class _OwnAdvert(TypedDict, total=False):
    item: ItemToDraw
    sharedItem: str | None
    """The item as a player shared it from Wynntils. Then the picture shows its rolls. Give only the characters of the item."""
    type: Required[str]
    """`sell` or `buy`."""
    price: int | None
    """In emeralds. For one of them if `split` is true, and for all of `amount` together if not."""
    amount: int
    """How many there are. 1 if you leave it out."""
    split: bool
    """Whether somebody can take a part of them. Only what is for sale can be split."""


class OpenAdvert(_OwnAdvert, total=False):
    priceKind: Required[str]
    """`fixed` or `negotiable` with a `price`, or `open` without one."""
    reserved: int
    """How many of them are promised to somebody. Without `split`, all or none."""


class DoneAdvert(_OwnAdvert):
    done: Literal[True]
    """It is sold, or found by whoever looked for it. `price` is then what was paid, never what was asked. Leave it out if you don't know it, and for a lot that was sold in parts."""


AdvertToDraw = live.AdvertV2 | OpenAdvert | DoneAdvert
"""What `item_pictures.advert` draws: an advert from `adverts.now` as it is, or one of your own with an `item` or a `sharedItem`."""


class Client:
    """Everything the library can ask, grouped by subject. Make one and use it everywhere, also from several threads."""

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

        def asker(key: str | None = None) -> Asker:
            return Asker(key=key, program=program, longest_wait=longest_wait, timeout=timeout, more_tries=more_tries)

        api = Api(asker(key), api_address)
        with_key = api if key else WithoutKey(asker(), api_address)
        self.territories = Territories(api)
        self.guilds = Guilds(api, with_key)
        self.players = Players(with_key)
        self.worlds = Worlds(api)
        self.world_events = WorldEvents(api)
        self.annihilation = Annihilations(api)
        self.weights = Weights(api)
        self.guild_colors = GuildColors(api)
        self.shared_items = SharedItems(api)
        self.item_pictures = ItemPictures(api)
        self.player_pictures = PlayerPictures(with_key)
        self.adverts = Adverts(api, with_key)
        # The files of a month never change, and their address has no limit. The key is only for the API.
        self.months = Months(api, Api(asker(), data_address))
        self.files = Files(asker(), data_address, folder)


class _Subject:
    def __init__(self, api: Api) -> None:
        self._api = api


class _SomeWithKey(_Subject):
    def __init__(self, api: Api, with_key: Api) -> None:
        super().__init__(api)
        self._with_key = with_key


class Territories(_Subject):
    def now(self) -> MapNow:
        """Every territory with the guild that holds it now. Its `since` is a place for `changes_since`."""
        return self._api.get("/territories/v1")

    def at(self, time: datetime | str) -> live.TerritoryMap:
        """Every territory with the guild that held it at that moment, such as `2026-12-25T18:00:00Z`."""
        return self._api.get("/territories/v1", {"at": time})

    def changes(
        self,
        *,
        from_: datetime | str | None = None,
        to: datetime | str | None = None,
        territory: str | None = None,
        guild: str | None = None,
        limit: int | None = None,
        after: str | None = None,
    ) -> Pages[live.TerritoryChange, live.TerritoryChangePage]:
        """
        Captures and losses, newest first, from one time on and before another one. Each page also says which times were `recorded`.
        `territory` is one by its exact name, and `guild` is one by its UUID.
        `limit` is the most results to get in all, and `after` goes on after a page with that `next`.
        """
        return Pages(self._api, "/territories/v1/changes", {"from": from_, "to": to, "territory": territory, "guild": guild}, limit, after)

    def states(
        self,
        territory: str,
        *,
        from_: datetime | str | None = None,
        to: datetime | str | None = None,
        limit: int | None = None,
        after: str | None = None,
    ) -> Pages[live.TerritoryState, live.TerritoryStatePage]:
        """
        What Wynncraft's list said about one territory, newest first: whether it was a headquarters, its treasury and defences, and what it made and had in store. Recorded since 2 January 2027.
        `territory` is its exact name. A day has about 1,440 entries, so ask for a time or a limit. Each page also says which times were `recorded`.
        `limit` is the most results to get in all, and `after` goes on after a page with that `next`.
        """
        return Pages(self._api, "/territories/v1/states", {"territory": territory, "from": from_, "to": to}, limit, after)

    def changes_since(self, place: str, *, territory: str | None = None, guild: str | None = None, limit: int | None = None) -> ChangesSince:
        """
        One page of what came after a place, oldest first. Its `next` is your new place: save it, and go on from there whenever you like.
        Begin with `latest`, or with the `since` of the map now. After a page with changes, ask again at once. After an empty one, wait 10 seconds.
        If we don't know the place any more, you get an `ApiError` with the type `/errors#unknown-number`. Begin again then. Captures may be missing in between.
        """
        return self._api.get("/territories/v1/changes", {"since": place, "territory": territory, "guild": guild, "limit": limit})


class Guilds(_SomeWithKey):
    def find(self, *, prefix: str | None = None, name: str | None = None) -> list[live.GuildDetails]:
        """Every guild with this prefix or this whole name. Always a list, because prefixes aren't unique and names get used again. Capitals don't matter."""
        return self._api.get("/guilds/v1", {"prefix": prefix, "name": name})["data"]

    def get(self, uuid: str) -> live.GuildWithNames:
        """One guild, with the names it had before."""
        return self._api.get(f"/guilds/v1/{_part(uuid)}")["data"]

    def days(self, uuid: str, *, limit: int | None = None, after: str | None = None) -> Pages[live.GuildDay, live.GuildDayPage]:
        """A guild's totals for each day, newest first. Subtract two days to know what it gained. Only `xp` is different, because it starts again with each level. After a level-up, the guild gained `xpNeeded` minus `xp` of the first day, plus `xpNeeded` of each level in between, plus `xp` of the last day. The wars of a single day are only a rough number, because Wynncraft updates its ranking late."""
        return Pages(self._api, f"/guilds/v1/{_part(uuid)}/days", {}, limit, after)

    def on_day(self, day: str) -> live.AllGuildsDay:
        """The totals of all guilds on one day in UTC, such as `2026-12-26`. A day that we didn't record is an `ApiError` with the type `/errors#day-not-recorded`."""
        return self._api.get(f"/guilds/v1/days/{_part(day)}")

    def members(self, uuid: str) -> live.GuildMemberList:
        """
        The guild's totals and its members now. `leftOut` is how many asked us to leave them out. Needs a key.
        This is data about players: see the API's `/rules#players`. Where a player hides something it is None, and `hides` names it.
        """
        return self._with_key.get(f"/guilds/v1/{_part(uuid)}/members")


class Players(_Subject):
    """Data about players, with rules: see the API's `/rules#players`. Every method needs a key. `readAt` says how old an answer is."""

    def find(self, name: str) -> list[live.Player]:
        """Everyone who had this name when they last played. Always a list, because there can be several. Capitals don't matter. Store the UUID."""
        return self._api.get("/players/v1", {"name": name})["data"]

    def get(self, uuid: str) -> live.PlayerAnswer:
        """One player. What they hide is None, and `hides` names it. Never show that as zero."""
        return self._api.get(f"/players/v1/{_part(uuid)}")

    def characters(self, uuid: str) -> live.CharacterList:
        """A player's characters. `data` is None, not empty, when we can't tell which there are, normally because `hides` has `characters`."""
        return self._api.get(f"/players/v1/{_part(uuid)}/characters")


class Worlds(_Subject):
    def now(self) -> live.WorldList:
        """The worlds now, with their age and how many players can be seen. Only `total` counts everybody."""
        return self._api.get("/worlds/v1")

    def hours(
        self,
        *,
        from_: datetime | str | None = None,
        to: datetime | str | None = None,
        world: str | None = None,
        limit: int | None = None,
        after: str | None = None,
    ) -> Pages[live.WorldHour, live.WorldHourPage]:
        """Players in each hour, in total and on each world, newest first. Each page also says which times were `recorded`."""
        return Pages(self._api, "/worlds/v1/hours", {"from": from_, "to": to, "world": world}, limit, after, largest=168)

    def runs(self, *, world: str | None = None, limit: int | None = None, after: str | None = None) -> Pages[live.WorldRun, live.WorldRunPage]:
        """When each world was first and last seen, newest first."""
        return Pages(self._api, "/worlds/v1/runs", {"world": world}, limit, after)


class WorldEvents(_Subject):
    def all(self) -> live.WorldEventList:
        """Every world event, with its places and its next start. Most starts are known only 5 minutes ahead."""
        return self._api.get("/world-events/v1")


class Annihilations(_Subject):
    def next(self) -> live.AnnihilationAnswer:
        """When Prelude to Annihilation starts. If `guess` is true, say so when you show it."""
        return self._api.get("/annihilation/v1")


class Weights(_Subject):
    def all(self) -> live.WeightList:
        """How much each bonus of an item counts, in the opinion of Wynnpool's team."""
        return self._api.get("/weights/v1")


class GuildColors(_Subject):
    def all(self) -> live.GuildColorList:
        """The colours of guilds on the map of Wynntils. Credit Wynntils if you use them."""
        return self._api.get("/guild-colors/v1")


class SharedItems(_Subject):
    def read(self, characters: str) -> live.SharedItem:
        """
        An item that a player shared in the chat with the mod Wynntils, with its rolls. Give it only the characters of the item, never the rest of the message, which can be private.
        The pattern that finds them in a message is in the API's docs, at `/docs#tag/shared-items`.
        One that can't be read is an `ApiError`, with a type such as `/errors#broken-item`, `/errors#newer-format` or `/errors#unsupported-item`.
        """
        return self._api.get("/shared-items/v1", {"item": characters})


class ItemPictures(_Subject):
    """
    Pictures that the API draws of items, as the bytes of a PNG. `design` is `card`, `bars` or `strip`, and Bars without one.
    The art in a picture belongs to Wynncraft, and our licence doesn't cover it.
    """

    def shared(self, characters: str, design: str | None = None) -> bytes:
        """An item that a player shared from Wynntils, with its rolls. Give it only the characters of the item, as for `shared_items.read`, and one that can't be drawn is the same error."""
        return self._api.get("/item-pictures/v1/shared", {"item": characters, "design": design}, _png)

    def plain(self, kind: str, id: str, design: str | None = None) -> bytes:
        """An item of the game without rolls. `kind` is `gear`, `tomes` or `charms`, and `id` is the item's ID in the item files."""
        return self._api.get(_plain(kind, id), {"design": design}, _png)

    def advert(self, advert: AdvertToDraw) -> bytes:
        """
        A low picture of an advert: its item, what somebody wants for it, and how many there are. For gear, tomes, charms and ingredients.
        An advert from `adverts.now` can go in as it is. One for an item that has gone from the game is an `ApiError` with the type `/errors#unknown-item`.
        """
        given: Mapping[str, Any] = advert
        # Only these, because the API refuses a request with anything else in it, such as a field that comes later.
        look = {name: given.get(name) for name in ("type", "priceKind", "price", "amount", "split", "reserved", "done")}
        shared, item = given.get("sharedItem"), given.get("item")
        if shared:
            path = "/item-pictures/v1/shared"
        elif item:
            path = _plain(item["kind"], item["id"])
        else:
            raise ValueError("An advert needs an item or a sharedItem")
        return self._api.get(path, {"item": shared, "design": "advert", **look}, _png)


class PlayerPictures(_Subject):
    """Pictures that the API draws of players. They have the rules for data about players: see the API's `/rules#players`."""

    def get(self, uuid: str) -> bytes:
        """
        A picture of one player now, as the bytes of a PNG: their skin, ranks, guild, totals, raids and highest characters. Needs a key.
        The library doesn't keep it, so each call asks for a new one. Give it a description for people who can't see it, from `players.get` and `players.characters`.
        The art in it belongs to Wynncraft, and our licence doesn't cover it.
        """
        return self._api.get(f"/player-pictures/v1/{_part(uuid)}", read=_png, keeps=False)


class Adverts(_SomeWithKey):
    def now(self, *, limit: int | None = None, after: str | None = None) -> Pages[live.AdvertV2, live.AdvertV2Page]:
        """
        Items that players want to sell or buy now, newest first. Stop showing what isn't in it any more.
        **Read `priceFor` before you show a `price`:** it can be for one of them, or for all of `amount` together. It is None when the advert is open to offers.
        `item_pictures.advert` draws one.
        """
        return Pages(self._api, "/adverts/v2", {}, limit, after)

    def now_with_players(self, *, limit: int | None = None, after: str | None = None) -> Pages[live.AdvertV2WithPlayer, live.AdvertV2WithPlayerPage]:
        """
        The same with the players who posted them. Needs a secret key. This is data about players: see the API's `/rules#players`.
        Delete a name as soon as its advert is gone from here.
        """
        return Pages(self._with_key, "/adverts/v2/with-players", {}, limit, after)

    def all(self, *, limit: int | None = None, after: str | None = None) -> Pages[live.Advert, live.AdvertPage]:
        """
        Only the adverts for one item that have a price and that nobody has reserved. Here, `price` is always for one.

        Deprecated: use `now`, and read its `priceFor`: a price can be for several there, or None. This stops working on 2027-03-31.
        """
        return Pages(self._api, "/adverts/v1", {}, limit, after)

    def with_players(self, *, limit: int | None = None, after: str | None = None) -> Pages[live.AdvertWithPlayer, live.AdvertWithPlayerPage]:
        """
        The adverts of `all` with the players who posted them. Needs a secret key. The rules of `now_with_players` count here too.

        Deprecated: use `now_with_players`, and read its `priceFor`: a price can be for several there, or None. This stops working on 2027-03-31.
        """
        return Pages(self._with_key, "/adverts/v1/with-players", {}, limit, after)


class Months:
    def __init__(self, api: Api, data: Api) -> None:
        self._api = api
        self._data = data

    def all(self) -> list[live.Month]:
        """Every finished month with the names of its files, newest first."""
        return self._api.get("/months/v1")["data"]

    def file(self, month: str, revision: int, name: str) -> str:
        """
        One file of a month as text, already unpacked: CSV, or JSON if its name ends with that. For example `file("2026-12", 1, "changes.csv.gz")`.
        It is compared with the SHA-256 in the manifest of the month.
        """
        waited = Waited()
        folder = f"/months/v1/{_part(month)}/{revision}"

        def json_bytes(body: bytes) -> bytes:
            loads(body)
            return body

        manifest: bytes = self._data.get(f"{folder}/manifest.json", read=json_bytes, waited=waited)
        if name == "manifest.json":
            return manifest.decode()
        wanted = next((file["sha256"] for file in loads(manifest)["files"] if file["path"].endswith(f"/{name}")), None)

        def check(body: bytes) -> bytes:
            if sha256(body).hexdigest() != wanted:
                raise ValueError(f"{name} doesn't match its SHA-256")
            return body

        body: bytes = self._data.get(f"{folder}/{_part(name)}", read=check, waited=waited)
        return (decompress(body) if name.endswith(".gz") else body).decode()


def _png(body: bytes) -> bytes:
    if not body.startswith(b"\x89PNG\r\n\x1a\n"):
        raise ValueError("It isn't a PNG")
    return body


def _plain(kind: str, id: str) -> str:
    return f"/item-pictures/v1/{_part(kind)}/{_part(id)}"


def _part(text: str) -> str:
    return quote(text, safe="")
