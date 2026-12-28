"""The small part of discord.py that the README uses. `run` gives each command to the bot once, with the name ExamplePlayer, and prints the reply."""

import asyncio
from collections.abc import Awaitable, Callable

Command = Callable[["Interaction", str], Awaitable[None]]
_commands: list[Command] = []


class Intents:
    @classmethod
    def default(cls) -> "Intents":
        return cls()


class Response:
    async def defer(self) -> None:
        pass


class Followup:
    async def send(self, content: str) -> None:
        print(content)


class Interaction:
    def __init__(self) -> None:
        self.response = Response()
        self.followup = Followup()


class Client:
    def __init__(self, *, intents: Intents) -> None:
        pass

    async def setup_hook(self) -> None:
        pass

    def run(self, token: str) -> None:
        async def start() -> None:
            await self.setup_hook()
            for command in _commands:
                await command(Interaction(), "ExamplePlayer")

        asyncio.run(start())


class CommandTree:
    def __init__(self, client: Client) -> None:
        pass

    def command(self, *, description: str) -> Callable[[Command], Command]:
        def add(command: Command) -> Command:
            _commands.append(command)
            return command

        return add

    async def sync(self) -> None:
        pass


class app_commands:
    CommandTree = CommandTree
