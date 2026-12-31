# Shared cases

Each file is one case: what a program calls, what the library then sends, what the API answers, and what the program gets. Every language runs all of them with a small stand-in for the API that it writes itself. The TypeScript one is in `typescript/test`, and the Python one in `python/tests`.

```json
{
  "about": "Two calls. The second fails.",
  "client": { "key": "platform_secret_only-for-these-cases" },
  "requests": [
    { "path": "/territories/v1", "answer": { "body": { "data": [] } } },
    { "path": "/guilds/v1/some-uuid", "answer": { "status": 404, "body": { "type": "/errors#unknown-guild" } } }
  ],
  "calls": [
    { "call": "territories.now", "with": [], "gives": { "data": [] } },
    { "call": "guilds.get", "with": ["some-uuid"], "fails": { "error": "api", "status": 404 } }
  ]
}
```

Every dataset of the API has a case with an ordinary answer and with all that it can be asked for. A check in `typescript` compares that with `descriptions/api.json`.

## Rules for a runner

1. Start the stand-in at an address of its own, and make one client with the settings in `client`.
2. Make the `calls` one after the other, and compare each result.
3. The stand-in answers the first request with the first answer in `requests`, the second with the second, and so on.
4. At the end, compare what came with `requests`. **It is the whole list, in order.** One request more or less is a failure, so a kept answer or a new try shows in how many there are.
5. Print the client once it is made, and each error, as fully as the language can. The key, the word `Authorization` and the library's name for `User-Agent` must not be in it. Nor may the message of an error have the characters of a shared item that `sharedItems.read`, `itemPictures.shared` or `itemPictures.advert` was given.
6. **Stop at a field or value that you don't know,** unless `notIn` skips the case. Otherwise a case could pass without being checked.

## Fields

| Field | Meaning |
|---|---|
| `about` | What the case shows, in a sentence |
| `in` | `browser`: run it as if in a web page. Without it, run it as an ordinary program |
| `notIn` | Languages that can't have this case, each with the reason: `java`, `python`, `typescript`. The runner reports it as skipped, with the reason |
| `client` | Settings: `key`, `program`, `moreTries`, and `longestWait` and `timeout` in seconds. The default of `longestWait` isn't the same in every language, so a case about waiting names it. `"folder": true` is a new empty folder for data files, which stays the same after a `restart` |
| `refused` | `true`: making the client must already fail. Rule 5 counts here too. There are no requests or calls |
| `requests` | What the library sends, and what it gets |
| `calls` | What the program calls, and what it gets. Besides calls the list can have the steps below |

**A request**

| Field | Meaning |
|---|---|
| `to` | `api`, `data` for the address of the data files, or `elsewhere` for one that isn't ours. `api` if left out |
| `path` | Without the query |
| `query` | The whole query, decoded. The order doesn't matter. None if left out |
| `headers` | Only the headers to compare. `null`: the library doesn't send it. What an HTTP client adds by itself, such as its own `User-Agent`, counts as not sent |
| `after` | It comes at least this many seconds after the request before it. This shows that the library waited |
| `pause` | Only for `territories.follow`: the library wants to wait before this request, at least the first number of seconds and at most the second. The runner writes down how long, moves its clock that far, and doesn't wait. Without `pause`, the request comes at once |
| `answer` | `status` (200 if left out), `headers`, and `body` for JSON, `text` for exact text, or `base64` for exact bytes, such as a compressed file. `body` has the `Content-Type` `application/json` unless `headers` says otherwise. `"drop": true` closes the connection without an answer. `delay`: seconds before the stand-in answers |

**A call**

| Field | Meaning |
|---|---|
| `call` | Subject and method as in TypeScript. Other languages change the spelling, so `changesSince` is `changes_since` in Python. There, `territories.follow` is an `async for` over `changes_since`, which only the async client has |
| `with` | The arguments in order. A time is text here. An object is a set of named arguments. Only `itemPictures.advert` takes an object as it is: an advert as the API gives it if it has an `id`, and otherwise one that a program made |
| `gives` | The result. Compare only the fields that are named, at every depth. Lists must have the same length. `null` means null. Bytes, such as a picture, are written in base64 |
| `fails` | `error` is `api` (an answer that says no), `limit` (a kind of `api`: 429, or 503 with `/errors#lookups-used-up`), `no-answer`, `busy` (only for lookups in Java, in place of `limit`, `no-answer` and any status from 500 on), or `no-key` (refused before anything is sent: the language's usual error for a wrong argument or state, whose message says `needs a key`). Compare the fields that are named: `type`, `status`, `detail`, `requestId`, and `seconds`, which is how long to wait and null if the answer didn't say. `busy` only has `seconds` and `address`, which is where Wynncraft answers the same, or for a picture of a player has what is in it |
| `take` | Only for a method whose results come in pages. Stop after this many. Without it, read all of them. `gives` is a list either way. `territories.follow` has no end, so it needs this or `fails`, and it counts whole pages |
| `byPage` | `true`, also only for such a method: read whole pages, so `gives` is a list of pages |
| `within` | The result comes in fewer seconds than this. This shows that an error came at once |

**Other steps in `calls`**

| Step | Meaning |
|---|---|
| A list of calls | These calls start at the same time |
| `{ "pass": 300 }` | So many seconds go by. A runner can move its clock instead of waiting |
| `{ "restart": true }` | Go on with a new client that has the same settings |

**Words in braces** can be in any text:

| Text | Becomes |
|---|---|
| `{library}` | Name and version for `User-Agent`, such as `wynnic-typescript/0.0.0` |
| `{api}`, `{data}`, `{elsewhere}` | The three addresses of the stand-in, such as `http://127.0.0.1:50123` |

A SHA-256 is always of `text` or `base64`, never of `body`, because languages write JSON differently.
