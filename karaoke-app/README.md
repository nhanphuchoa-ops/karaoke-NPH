# Karaoke NPH — Prototype 0.1.0

This is the first installable Karaoke application prototype, separate from the Device Check diagnostic app and separate from the original immutable APK.

## Implemented in this build

- Android 4.4 / API 19 compatible Java application shell.
- Landscape TV interface.
- Add a YouTube video by pasting a supported YouTube URL or its 11-character video ID.
- Local current-song / waiting-queue model using the reconstructed core `SongItem`, `SongQueue` and `YouTubeVideoIdParser`.
- Queue actions: play selected now, prioritize, remove and advance to next.
- Embedded YouTube IFrame player in the same app window; does not intentionally launch the standalone YouTube app.
- Basic TV remote D-pad key display and focusable controls.

## Not yet implemented / not validated

- YouTube text search and metadata result cards.
- Phone remote HTTP server / pairing token.
- Original scoring, audience reactions and pitch/tone processing.
- Secondary HDMI display routing.
- Full feature parity with the supplied original APK.
- Reliable YouTube playback on old Android 4.4 vendor WebView firmware.

The embedded YouTube player depends on YouTube's current web player and the device's old WebView/TLS implementation. It must be tested on the physical ST193 box; codec enumeration alone does not guarantee playback.

## Compatibility

- minSdk 19 (Android 4.4)
- Java 8 source compatibility
- No native libraries required in this prototype
- APK installs alongside the original `com.vxm.karaoke` package as `com.nph.karaoke`

This APK is a first functional trial of direct-link queue control and embedded playback, not a replacement release or a claim of full original feature parity.
