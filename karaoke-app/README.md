# Karaoke NPH — Prototype 0.2.0

This is an installable development APK, separate from the Device Check utility and separate from the original immutable APK.

## Implemented in 0.2.0

- Android 4.4 / API 19 compatible Java application shell; package ID is `com.nph.karaoke`.
- Landscape TV interface.
- Search for a song by keyword using YouTube's public Vietnamese search results page; no API key is embedded in this prototype.
- Search result cards with title, channel, duration and thumbnail when YouTube exposes them.
- Add a result to the waiting queue or play it immediately.
- Add a song by pasting a supported YouTube URL or 11-character video ID.
- Current-song / waiting-queue model using the reconstructed core `SongItem`, `SongQueue` and `YouTubeVideoIdParser`.
- Queue actions: play selected now, prioritize, remove, advance to next.
- Queue state is saved locally and restored when the app is reopened.
- Embedded YouTube IFrame player in the same app window; it does not intentionally launch the standalone YouTube app.
- Automatic next-song advance when the IFrame API reports that a video ended.
- Basic TV remote D-pad key reporting and focusable controls.

## Still not implemented / not validated

- Phone remote HTTP server / pairing token.
- Original tone/pitch processing, audience reactions and scoring.
- Separate HDMI display routing.
- Full feature parity with the supplied original APK.
- Reliable keyword search on every old Android 4.4 vendor WebView/network stack.
- Playback of every video: YouTube may restrict some videos, require sign-in/consent, or change its page markup.

Search parses public YouTube search-page metadata without a Data API key. YouTube can change the HTML response or present a verification page; if that happens, search will show an error and direct-link addition remains available. The embedded player depends on the device's WebView, TLS stack and YouTube's current player.

## Compatibility and installation

- minSdk 19 (Android 4.4)
- Java 8 source compatibility
- No native libraries required
- Installs alongside original package `com.vxm.karaoke` as `com.nph.karaoke`

This remains a development prototype and must be tested on the physical Sunchip ST193 and separately on RK3128 / confirmed H3 devices. It is not a release replacement for the original APK.
