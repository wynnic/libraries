/** The API answered, and said no. */
export class ApiError extends Error {
  override readonly name: string = 'ApiError'
  /** What kind of problem it is, for a program to compare, such as `/errors#unknown-guild`. New ones can appear. It is `about:blank` when the answer didn't say. */
  readonly type: string
  /** The HTTP status, such as 404. */
  readonly status: number
  /** What went wrong this time, for a person to read. */
  readonly detail: string
  /** The ID of this request. Name it when you report a problem. Null when the answer had none. */
  readonly requestId: string | null

  constructor({ type, status, detail, requestId }: Pick<ApiError, 'type' | 'status' | 'detail' | 'requestId'>) {
    super(detail)
    this.type = type
    this.status = status
    this.detail = detail
    this.requestId = requestId
  }
}

/** You are at a limit, and the wait is longer than you allow or didn't help. */
export class LimitError extends ApiError {
  override readonly name = 'LimitError'
  /** How long to wait before you ask again. Null when the answer didn't say. */
  readonly seconds: number | null

  constructor({ seconds, ...about }: Pick<LimitError, 'type' | 'status' | 'detail' | 'requestId' | 'seconds'>) {
    super(about)
    this.seconds = seconds
  }
}

/** Nothing that we can read came back: there is no connection, or something else than the API answered. `cause` says more. */
export class NoAnswerError extends Error {
  override readonly name = 'NoAnswerError'
}
