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

The direct per-entry comparison from workflow run #3 established:
- `classes.dex` differs: supplied APK size 3,216,280 bytes and SHA-256 `57f25b0773a75a0b6a0865ac07d3ce4ed9cfede656bbb3ee9e1f2d9a5e35d5ba`; repository APK size 3,213,464 bytes and SHA-256 `5407d0beabde33e0207ef7ba5853579e77c3d395cb1594c766fa84ce24839d65`.
- `classes2.dex` matches exactly: SHA-256 `82fa98063e7bd8da146ac018d1cecc94850b701396814bf589690faab70e10f1`.
- `AndroidManifest.xml` differs (6,684 vs 6,700 bytes).
- `resources.arsc`, `assets/remote.html`, `assets/donate.png`, and both ABI variants of `libkaraokepitch.so` and `libconscrypt_jni.so` match exactly.
- The `META-INF/CERT.RSA` containers differ byte-for-byte, but the extracted certificate's SHA-256 fingerprint matches across both APKs.

Do not treat the CI decompiled Java tree as a byte-for-byte reconstruction of the supplied APK's primary DEX. The CI tree is suitable for shared components and for the matching second DEX, but the primary DEX must be decompiled from the supplied APK itself before selecting source as the reconstruction base.

## Important signing constraint

`SecureApplication.onCreate()` invokes an embedded signing-certificate digest check and throws `SecurityException("Ứng dụng đã bị ký lại")` if it fails. The expected digest matches the certificate found in both APK references. A repackaged APK signed with a different key would therefore fail this check; the original private signing keystore is not included in the APK. Obtain the original keystore or make an explicit, documented decision about integrity-check handling before producing a modified release.

## Next tasks

1. Compare `classes.dex` and `classes2.dex` between the two APK references.
2. Reconcile which APK binary is the canonical base for the new project.
3. Preserve APKTool Smali/resources and JADX Java output as read-only reconstruction references.
4. Reconstruct a reproducible source project and trace playback/source selection and error handling.
5. Add a deliberate secondary-display routing implementation only if HDMI output on the target devices requires it; do not mistake default-display refresh-rate handling for secondary display routing.
6. Validate install, playback, tone processing, remote control and HDMI output on physical RK3128 and Allwinner H3 devices.


## Additional UI class found only in the user-supplied APK

The conversation-upload APK contains the class descriptor `LW0/G;`, which is missing from the CI APK's Smali tree. The supplied APK has 3,183 DEX class definitions; the CI APK tree contains 3,182 Smali classes.

DEX metadata for `LW0/G`:
- 31 instance fields and 1 static field.
- 5 direct methods and 14 virtual methods.
- Constructor accepts `MainActivity` and `I/h`.
- Owns multiple Android layout widgets, an on-screen keyboard, queue views, a Handler, ExecutorService and LruCache.
- Embedded UI labels include search text, keyboard rows, selected-list heading, empty-queue message and Play/Delete/Priority actions.

The supplied APK's `MainActivity.onCreate` invokes the `LW0/G` constructor. Other MainActivity handlers invoke its methods for visibility/input handling and queue updates. This is strong evidence that the user's supplied APK includes an on-TV song selection and queue interface absent from the repository APK that was decompiled in the initial CI run.

The CI APK's Java output must therefore not be treated as a complete source representation of the user's supplied APK. The missing class and differing primary DEX must be recovered from the user's APK directly.
