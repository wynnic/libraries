from contextlib import suppress
from os import PathLike
from pathlib import Path
from uuid import uuid4


class Folder:
    """Where data files are kept too. Without a place it is always empty."""

    def __init__(self, place: str | PathLike[str] | None) -> None:
        self._place = None if place is None else Path(place)

    def read(self, path: str) -> bytes | None:
        """None when it isn't there."""
        if self._place:
            with suppress(OSError):
                return (self._place / path).read_bytes()
        return None

    def write(self, path: str, content: bytes) -> None:
        if not self._place:
            return
        target = self._place / path
        # Written beside the target and then renamed, so another program never reads half a file.
        unfinished = target.with_name(f"{target.name}.{uuid4()}.unfinished")
        # The answer is good all the same. A folder that can't be written only means that it is fetched again.
        with suppress(OSError):
            target.parent.mkdir(parents=True, exist_ok=True)
            try:
                unfinished.write_bytes(content)
                unfinished.replace(target)
            finally:
                unfinished.unlink(missing_ok=True)
