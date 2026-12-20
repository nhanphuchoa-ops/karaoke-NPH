# Remote protocol notes

This document combines the client-side contract in the packaged `assets/remote.html` with server-side behavior recovered from the decompiled DEX.

## Connection and request rules

- The TV starts the local server on port `8686`; if that port cannot be bound, the app tries an ephemeral port.
- A UUID token is generated once and persisted in app preferences as `remote_token`.
- The TV builds a local URL from its LAN IPv4 address, the actual server port and `?token=<uuid>`, then generates a QR code for that URL.
- The remote page reads the `token` query parameter and appends it to API requests.
- The server handler checks the token on incoming requests. If an Origin header is present, it must match `http://<Host>`.
- JSON POST bodies must use `application/json` and have a content length from 1 to 8192 bytes.
- Requests use `cache: no-store` and the remote page uses a 5-second abort timeout.
- The page polls `/state?phone=1`; the normal visible-page polling interval is about 1.5 seconds and it backs off when hidden or disconnected.

## Recovered server routes

| Endpoint | Method | Client-supplied data / use |
|---|---|---|
| `/` | GET | Returns the packaged `remote.html` page |
| `/state?phone=1` | GET | Fetches current playback state, queue, tone and scoring state; marks phone as connected |
| `/search?q=...` | GET | Searches using the stored YouTube API key |
| `/add` | POST | `{id,title,channel,len}` |
| `/play` | POST | `{key}` for a queued item |
| `/priority` | POST | `{key}` for a queued item |
| `/remove` | POST | `{key}` for a queued item |
| `/pause` | POST | Empty JSON object |
| `/next` | POST | Empty JSON object |
| `/seek` | POST | `{ms}` |
| `/tone` | POST | `{tone}`; client clamps from -6 to +6 in 0.5 steps |
| `/cheer` | POST | `{type}`; client values include applause, cheer, whistle, laugh, drum, badum, boo, kiss, horn |
| `/scoring` | POST | `{on}` boolean |
| `/disconnect` | POST | Marks the phone remote disconnected |

## State response fields

The server returns:
- `current`: current item, including `key`, `id`, `title`, and optional `channel`.
- `waiting`: queue array. Each item may include `key`, `id`, `title`, `channel`, and `len`.
- `api`: whether a YouTube API key is configured.
- `tone`: current pitch/tone value.
- `paused`: paused state.
- `pos`, `dur`: playback position and duration.
- `scoring`: scoring enabled state.
- `score`: latest scoring result or null; fields include `points`, `praise`, `title`, and `at`.

Search results are expected to expose `id`, `title`, and optional `channel`, `len`, and `views`.

## UI features confirmed in the remote page

- Four tabs: Search, Queue, Controls and More.
- Current song artwork/title, playback state and seek timeline.
- Search results with YouTube thumbnails.
- Queue item actions: play immediately, prioritize and remove.
- Pitch/tone adjustment, applause/reaction buttons and scoring toggle.
- Add by direct video link and title.
- Disconnect/reconnect behavior and connection status indicator.

## Security and implementation notes

- Keep token handling local to the TV/phone connection and never hard-code a shared token in source.
- Validate all request values on the TV-side server; the browser client is not a security boundary.
- The recovered server also applies `Cache-Control: no-store`, `X-Content-Type-Options: nosniff`, `Referrer-Policy: no-referrer`, `X-Frame-Options: DENY` and a Content-Security-Policy header.
- The server code uses cleartext HTTP for this local interface; do not assume HTTPS/TLS is active merely because Conscrypt/TLS classes are packaged.
- The inspected remote page does not show a volume endpoint. Do not invent one without confirming the volume-control path elsewhere in the app.
