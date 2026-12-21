# YouTube search pipeline recovered from the supplied APK

## Reference identity

The findings below were extracted from the conversation-upload APK:

- APK SHA-256: `ea17de70810a3c5f4a17e256d97263dc12774f89e9ebd9e6fe95cd890889f8d8`
- Primary DEX SHA-256: `57f25b0773a75a0b6a0865ac07d3ce4ed9cfede656bbb3ee9e1f2d9a5e35d5ba`

This is static DEX evidence. It documents the compiled code path; it does not prove the current YouTube endpoints still return the same responses.

## Entry points and control flow

- `LW0/A.run()` reads and trims the TV search field.
- `MainActivity.t(String)` validates a direct YouTube video URL and returns its 11-character video ID. The implementation recognizes `youtu.be`, `youtube.com`, `.youtube.com`, query parameter `v`, and `/shorts/` and `/embed/` paths. Invalid links raise `IllegalArgumentException("Dán link video YouTube hợp lệ")`.
- A valid direct link is converted to a `LW0/t` song object and added via `MainActivity.a(LW0/t)`.
- Keyword search uses `LW0/i.run()`, which calls `android.support.v4.media.session.b.w(String,String)` on a background worker and posts the result back with `Activity.runOnUiThread()`.
- The first argument to `b.w` is the search query; the second is the API key used by the API fallback URL.

## Search strategy in `b.w(String,String)`

### Primary path: YouTube search page

DEX strings and call sites show that the app constructs:

```
https://www.youtube.com/results?hl=vi&search_query=<URL-encoded query>
```

The search phrase has the suffix ` karaoke` appended before URL encoding. The request sets a browser-like `User-Agent: Mozilla/5.0`, sets connection/read timeouts, checks the HTTP response, reads the response body and enforces an 8,000,000-byte maximum.

The parser looks for the literal marker:

```
var ytInitialData =
```

It parses the following JSON and recursively traverses it through `b.d(Object, JSONArray, HashSet)`. The parser looks for `videoRenderer` nodes and extracts/deduplicates video IDs. The normalized fields include:

- `id` from `videoId`
- `title` from `title` / `simpleText` / `runs[].text`
- `channel` from `ownerText`
- `len` from `lengthText`
- `views` from `shortViewCountText`

The code uses a `HashSet` to avoid repeated video IDs.

### Fallback path: YouTube Data API v3

The same method constructs:

```
https://www.googleapis.com/youtube/v3/search?part=snippet&type=video&videoEmbeddable=true&maxResults=12&relevanceLanguage=vi&q=<URL-encoded query>&key=<URL-encoded API key>
```

It reads the JSON `items` array and normalizes each result using:
- `id.videoId`
- `snippet.title`
- `snippet.channelTitle`

The API-key parameter is therefore a genuine dependency of the fallback route, not just a UI setting.

## Reconstructed URL builder

The pure Java helper `core/src/main/java/com/vxm/karaoke/core/YouTubeSearchRequestBuilder.java` now constructs the two URL forms independently:
- HTML search URL using the Vietnamese locale and the encoded query plus ` karaoke`.
- Data API v3 URL using `part=snippet`, `type=video`, `videoEmbeddable=true`, `maxResults=12`, `relevanceLanguage=vi`, the encoded query and the encoded caller-supplied key.

The helper validates empty queries and missing API keys, uses UTF-8 URL encoding, and never stores or logs the API key. It is framework-independent and compiles against Java 8 APIs for future Android API 19 integration.

Its GitHub Actions test runner covers Vietnamese query encoding, endpoint parameters, special characters in the API key, trimming and invalid input.

## TV result rendering

The UI callback class `LB0/c.run()` handles the JSONArray from the worker. Its DEX references confirm that it:
- Shows `Không tìm thấy bài` when there are no results.
- Displays the guidance `Chọn bài để thêm vào hàng chờ`.
- Reads normalized result fields `id`, `title`, `channel`, `len`, `nam`, `nu`, `ca`.
- Constructs `LW0/t` song objects.
- Builds result cards using `LW0/G;.n(LW0/t,String)`.
- Attaches `LW0/C.onClick()` to result cards. The click callback adds the selected song with `MainActivity.a(LW0/t)`.

The card builder `LW0/G;.n` creates an image view and uses an `LruCache` and an executor to load/reuse thumbnails without blocking the UI thread.

## Error messages recovered from DEX

The search method contains these user-visible error messages:

- `Trang tìm kiếm quá lớn`
- `Không lấy được kết quả. Thử trang YouTube hoặc API key.`
- `YouTube yêu cầu mở trang tìm kiếm. Thử API hoặc gửi link video.`
- `Không tải được tìm kiếm YouTube`
- `YouTube từ chối tìm kiếm. Kiểm tra API key và hạn mức.`

These messages indicate that HTML parsing/network failures and API-key/quota rejection are handled as distinct failure cases. The exact fallback decision for every HTTP/error branch should be confirmed from a complete disassembly before reproducing it byte-for-byte.

## Engineering requirements for a reconstruction

1. Preserve both direct-link addition and keyword search; do not collapse them into one path.
2. Preserve the ` karaoke` suffix for keyword searches unless a deliberate product change is approved.
3. Keep YouTube page parsing and Data API fallback behind a small search-provider interface so either can be updated independently.
4. Make the API key configurable and never print it to logs, UI diagnostics or crash reports.
5. Handle missing/invalid keys, quota exhaustion, HTTP errors, timeout, oversized response bodies, malformed JSON and empty results without crashing the TV UI.
6. Deduplicate by video ID and normalize title, channel, duration, thumbnail and gender/tone markers into the existing song model.
7. Keep network work off the UI thread and apply results on the Android main thread.
8. Test on Android 4.4 / API 19 using the actual system WebView/TLS/network stack; do not rely on current-device behavior alone.

## What remains unknown

- The complete source-level implementation and precise error-to-fallback branches need full Smali/JADX review of the supplied APK's primary DEX.
- The exact meaning and source of the normalized fields `nam`, `nu`, `ca` need to be traced through the worker/result normalizer.
- Current YouTube HTML layout and Data API behavior must be live-tested before selecting one route as the primary production strategy.
- No rebuilt Android project or APK is claimed by this document.
