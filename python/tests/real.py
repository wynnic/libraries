"""Asks the real API and the real files a few times, without a key. It runs once a day and is no part of the checks."""

import asyncio
import unittest

from placeholder import AsyncClient, Client


class RealTest(unittest.TestCase):
    def setUp(self) -> None:
        self.api = Client()

    def test_the_territories_and_a_guild_that_holds_one(self) -> None:
        territories = self.api.territories.now()
        self.assertTrue(territories["since"])
        uuid, name = next((one["guild"]["uuid"], one["name"]) for one in territories["data"] if one["guild"])
        self.assertTrue(name)
        self.assertEqual(self.api.guilds.get(uuid)["uuid"], uuid)

    def test_two_captures(self) -> None:
        captures = [(change["at"], change["territory"]) for change in self.api.territories.changes(limit=2)]
        self.assertEqual([all(one) for one in captures], [True, True])

    def test_the_worlds_with_async(self) -> None:
        async def first() -> tuple[str, int]:
            async with AsyncClient() as api:
                world = (await api.worlds.now())["data"][0]
                return world["name"], world["visible"]

        name, visible = asyncio.run(first())
        self.assertIsInstance(name, str)
        self.assertIsInstance(visible, int)

    def test_a_data_file_that_fits_its_manifest(self) -> None:
        speed = self.api.files.attack_speeds()[0]
        self.assertIsInstance(speed["id"], str)
        self.assertIsInstance(speed["hitsPerSecond"], float | int)


if __name__ == "__main__":
    unittest.main()
