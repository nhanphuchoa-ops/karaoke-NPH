# Playback and platform findings — deeper DEX string inspection

## Evidence recovered from the supplied APK

APK reference SHA-256:

`ea17de70810a3c5f4a17e256d97263dc12774f89e9ebd9e6fe95cd890889f8d8`

The archive contains 302 entries, including two DEX files, an Android manifest, the remote page, and ARM native libraries.

### Media playback

The DEX contains the explicit version marker:

`[AndroidXMedia3/1.4.1]`

It also contains Media3/ExoPlayer symbols including:

- `androidx.media3.exoplayer.ExoPlayer`
- `androidx.media3.ui.SubtitleView`
- `androidx.media3.ui.AspectRatioFrameLayout`
- `androidx.media3.exoplayer.mediacodec.MediaCodecRenderer`
- Media3 audio, datasource, extractor and decoder packages

This is stronger evidence than a generic ExoPlayer reference: Media3 version 1.4.1 is explicitly embedded in DEX strings. The exact playback call graph still needs decompilation.

### YouTube integration

The DEX contains YouTube web/InnerTube URL and client parsing strings, including:

- `https://www.youtube.com/youtubei/v1/`
- YouTube player and next endpoints
- YouTube WEB client-version parsing markers
- YouTube watch and playlist URL patterns
- YouTube Data API v3 search URL pattern

This indicates more than a simple external YouTube app launch: the compiled application includes code paths related to YouTube web/InnerTube handling and API search. The precise active flow and current service compatibility need further investigation.

### Display and rendering

The DEX contains Android display and surface references including:

- `android.hardware.display.DisplayManager`
- `DisplayManager.DisplayListener`
- `android.view.SurfaceView`
- `android.opengl.GLSurfaceView`
- `onPresentationEnded`

These symbols make external-display handling a concrete investigation target. They do not by themselves prove that a second display is detected or that video is rendered to it on a given firmware.

### Local network server

The DEX contains:

- `java.net.ServerSocket`
- `javax.net.ssl.SSLServerSocket`
- `org.conscrypt.ConscryptServerSocket`

Together with the endpoints documented in `REMOTE_PROTOCOL.md`, these are consistent with an embedded local HTTP/TLS server. Port, bind address, TLS policy, token validation and exact route handlers remain to be recovered.

## Compatibility impact

- The APK includes Media3 1.4.1 and both ARM32 and ARM64 native libraries.
- The presence of ARM32 libraries is relevant to 32-bit RK3128 and Allwinner H3 devices.
- Media3 1.4.1's Android minimum API requirements and the APK's actual manifest SDK values must be verified before choosing the same version for the new app.
- Vendor codec behavior and HDMI display enumeration remain device-specific; physical tests are mandatory.

## Next tasks

1. Obtain readable decompiled Java/Kotlin output for both DEX files.
2. Trace the app's player construction and media-source pipeline.
3. Trace display discovery, display selection and presentation lifecycle.
4. Trace embedded server creation, token generation/validation and HTTP routing.
5. Verify manifest SDK levels and native ABI loading behavior.
