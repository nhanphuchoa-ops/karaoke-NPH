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

This is stronger evidence than a generic ExoPlayer reference: Media3 version 1.4.1 is explicitly embedded in DEX strings. The decompiled player wrapper is `com.vxm.karaoke.b`; it constructs the Media3 player and attaches it to the app's player view.

### YouTube integration

The DEX contains YouTube web/InnerTube URL and client parsing strings, including:

- `https://www.youtube.com/youtubei/v1/`
- YouTube player and next endpoints
- YouTube WEB client-version parsing markers
- YouTube watch and playlist URL patterns
- YouTube Data API v3 search URL pattern

This indicates more than a simple external YouTube app launch: the compiled application includes code paths related to YouTube web/InnerTube handling and API search. The precise active flow and current service compatibility need further investigation.

### Display and rendering

Initial DEX strings included `DisplayManager`, `DisplayManager.DisplayListener`, `SurfaceView` and `GLSurfaceView`. Follow-up inspection of the decompiled call sites is recorded in `PLAYBACK_DISPLAY_INVESTIGATION.md`: the located DisplayManager code queries display ID 0 and tracks its refresh rate for ExoPlayer frame release. It does not implement an observed second-display Presentation/video-routing path.

### Local network server

The DEX contains Java server and TLS server socket references. Follow-up inspection confirmed the application-owned server class, port selection, token validation and routes; see `REMOTE_PROTOCOL.md`.

## Compatibility impact

- Manifest values recovered from the CI APK: minSdk 19, targetSdk 34, versionCode 113, versionName `1.4.3-kitkat`.
- The APK includes Media3 1.4.1 and both ARM32 and ARM64 native libraries.
- The presence of ARM32 libraries is relevant to 32-bit RK3128 and Allwinner H3 devices.
- Vendor codec behavior and HDMI display enumeration remain device-specific; physical tests are mandatory.

## Follow-up decompilation results — 2026-12-21

The workflow artifact was downloaded and extracted. It contains 2,786 JADX `.java` files and 3,182 APKTool `.smali` files. JADX 1.5.7 processed 1,981 of 1,982 units (99%) and reported 24 decompilation errors; the Smali tree remains available as a lower-level reference.

The following application classes were identified:

- `com.vxm.karaoke.MainActivity`: activity, queue orchestration, QR/token display and app UI lifecycle.
- `com.vxm.karaoke.b`: Media3 player wrapper and pitch adjustment.
- `com.vxm.karaoke.PitchProcessor`: native pitch processing, loading `libkaraokepitch.so`.
- `W0.o`: local HTTP request handler.
- `W0.C0183a`: nine audience sound effects.

The extracted CI APK manifest reports package `com.vxm.karaoke`, minSdk 19, targetSdk 34, versionCode 113 and versionName `1.4.3-kitkat`.

## APK identity note

The conversation-upload APK has SHA-256 `ea17de70810a3c5f4a17e256d97263dc12774f89e9ebd9e6fe95cd890889f8d8` and is 6,405,928 bytes. The CI workflow log recorded the repository APK checksum as `a43ab3c97e3bfb97ce292a988f2d943a14122951dde1e3c3e6621d740d0fe72b`; the repository Git tree at the workflow commit records that file as 6,404,784 bytes. They are different APK binaries and must remain separate references until DEX/resource parity is confirmed.

The six checked files `assets/remote.html`, `assets/donate.png`, and the ARM32/ARM64 `libkaraokepitch.so` and `libconscrypt_jni.so` libraries matched byte-for-byte between the conversation APK and the artifact's decoded CI tree. The signing-certificate SHA-256 fingerprint also matched between the two references. The DEX payloads have not yet been compared directly.

## Important signing constraint

`SecureApplication.onCreate()` invokes an embedded signing-certificate digest check and throws `SecurityException("Ứng dụng đã bị ký lại")` if it fails. The expected digest matches the certificate found in both APK references. A repackaged APK signed with a different key would therefore fail this check; the original private signing keystore is not included in the APK. Obtain the original keystore or make an explicit, documented decision about integrity-check handling before producing a modified release.

## Next tasks

1. Compare `classes.dex` and `classes2.dex` between the two APK references.
2. Reconcile which APK binary is the canonical base for the new project.
3. Preserve APKTool Smali/resources and JADX Java output as read-only reconstruction references.
4. Reconstruct a reproducible source project and trace playback/source selection and error handling.
5. Add a deliberate secondary-display routing implementation only if HDMI output on the target devices requires it; do not mistake default-display refresh-rate handling for secondary display routing.
6. Validate install, playback, tone processing, remote control and HDMI output on physical RK3128 and Allwinner H3 devices.
