# Remote protocol notes (observed from packaged remote.html)

This document records only client-side behavior directly visible in the APK's packaged `assets/remote.html`. Server behavior and validation rules still need confirmation from DEX analysis or device testing.

## Connection and request rules

- The remote page reads a `token` value from its URL query string.
- Every API request appends that token as a query parameter.
- Requests use `fetch` with `cache: no-store` and a 5-second abort timeout.
- GET is used when no data object is supplied.
- POST requests use `Content-Type: application/json; charset=utf-8` and JSON request bodies.
- The page polls `/state?phone=1`; the normal visible-page polling interval is about 1.5 seconds, and it backs off when hidden or disconnected.

## Observed endpoints

| Endpoint | Method | Client-supplied data / use |
|---|---|---|
| `/state?phone=1` | GET | Fetches current playback state, queue, tone and scoring state |
| `/search?q=...` | GET | Search query in URL; response is expected to contain `results` |
| `/add` | POST | `{id,title,channel,len}` |
| `/play` | POST | `{key}` for a queued item |
| `/priority` | POST | `{key}` for a queued item |
| `/remove` | POST | `{key}` for a queued item |
| `/pause` | POST | Empty JSON object |
| `/next` | POST | Empty JSON object |
| `/seek` | POST | `{ms}` |
| `/tone` | POST | `{tone}`; client clamps from -6 to +6 in 0.5 steps |
| `/cheer` | POST | `{type}`; values in client include applause, cheer, whistle, laugh, drum, badum, boo, kiss, horn |
| `/scoring` | POST | `{on}` boolean |
| `/disconnect` | POST | Empty JSON object |

## Expected state fields used by the client

The remote page reads these fields from the state response:

- `current`: current item, including `key`, `id`, `title`, and optionally `channel`.
- `waiting`: queue array. Each item is displayed with `key`, `id`, `title`, optionally `channel` and `len`.
- `pos`, `dur`, `paused`: playback position, duration and paused state.
- `tone`: current tone value.
- `scoring`: scoring enabled state.
- `score`: optional scoring result with `points`, `praise`, `title` and `at`.

Search results are expected to expose `id`, `title`, and optionally `channel`, `len`, and `views`.

## UI features confirmed in the remote page

- Four tabs: Search, Queue, Controls and More.
- Current song artwork/title, playback state and seek timeline.
- Search results with YouTube thumbnails.
- Queue item actions: play immediately, prioritize and remove.
- Pitch/tone adjustment, applause/reaction buttons and scoring toggle.
- Add by direct video link and title.
- Disconnect/reconnect behavior and connection status indicator.

## Reimplementation cautions

- Do not assume this client-side list is the complete server API.
- Do not invent a volume endpoint: no volume request was found in the inspected remote page section. Confirm whether volume is handled elsewhere in the app before implementing it.
- Keep token handling local to the TV/phone connection and never hard-code a shared token in source.
- Validate all request values on the TV-side server; the browser client is not a security boundary.
