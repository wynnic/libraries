class ApiError(Exception):
    """The API answered, and said no."""

    type: str
    """What kind of problem it is, for a program to compare, such as `/errors#unknown-guild`. New ones can appear. It is `about:blank` when the answer didn't say."""
    status: int
    """The HTTP status, such as 404."""
    detail: str
    """What went wrong this time, for a person to read."""
    request_id: str | None
    """The ID of this request. Name it when you report a problem. None when the answer had none."""
    seconds: int | None
    """How long to wait before you ask again. None when the answer didn't say."""

    def __init__(self, type: str, status: int, detail: str, request_id: str | None, seconds: int | None) -> None:
        super().__init__(type, status, detail, request_id, seconds)
        self.type = type
        self.status = status
        self.detail = detail
        self.request_id = request_id
        self.seconds = seconds

    def __str__(self) -> str:
        return self.detail


class LimitError(ApiError):
    """You are at a limit, and the wait is longer than you allow or didn't help. `type` says whether it is your limit or that our lookups are busy."""


class NoAnswerError(Exception):
    """Nothing that we can read came back: there is no connection, or something else than the API answered. `__cause__` says more."""
