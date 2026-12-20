# Karaoke NPH — implementation plan based on the original APK

## Decision

Karaoke NPH will be developed by reconstructing the supplied application's behavior, not by replacing it with an unrelated karaoke application. The original APKs remain immutable reference binaries; do not silently replace one APK with another when their checksums differ.

## What we will preserve

The recovered phone remote and server implementation demonstrate these existing capabilities:

- Current song and playback timeline.
- Search and add to waiting queue.
- Play a queued song immediately, prioritize it, or remove it.
- Pause/resume, next and seek.
- Tone adjustment.
- Audience reaction buttons and scoring.
- Direct video-link addition.
- Token-based phone-to-TV connection and disconnect/reconnect.

No feature is to be removed just because it is inconvenient to reimplement. Where the original behavior cannot yet be recovered, mark it as unknown and investigate rather than silently omitting it.

## Recovered architecture

### 1. Original application shell

Package: `com.vxm.karaoke`. The CI APK manifest reports version `1.4.3-kitkat`, versionCode 113, minSdk 19 and targetSdk 34. The launcher activity is `MainActivity`; the application class is `SecureApplication`.

### 2. Playback engine

The player wrapper `com.vxm.karaoke.b` creates the Media3 1.4.1 player and the associated player view. Pitch adjustment is handled by `PitchProcessor` and the optional native `libkaraokepitch.so`. The final dependency choices must continue to support API 19 or use a compatible fallback.

### 3. Display routing

The available decompiled call sites use DisplayManager for default-display refresh-rate and size information. They do not show a dedicated Presentation/secondary-display route. If HDMI must be selected as a separate display, implement and test an explicit output-routing layer rather than assuming the original APK already provides it.

### 4. Local control server

The app's server handler is `W0.o`. It starts on port 8686 with an ephemeral-port fallback, uses a persisted UUID token and serves the packaged `remote.html`. Server-side route and request-validation details are recorded in `REMOTE_PROTOCOL.md`.

### 5. User interface and assets

Retain the original remote HTML and app resources as reference. Changes should be additive and should not break the phone remote or TV interface.

## Hardware compatibility policy

- First target: Android 4.4 / API 19 on 32-bit ARMv7.
- Devices: Rockchip RK3128 and Allwinner H3.
- Do not assume that two devices with ARMv7 CPUs expose the same hardware decoder, HDMI display behavior, TLS provider or vendor firmware APIs.
- Use runtime capability detection and fallback behavior instead of hard-coded SoC assumptions.
- Test playback, audio, HDMI output, phone remote and long-duration stability on each physical target.

## Work sequence

1. Decompile `classes.dex` from the conversation-upload APK itself; keep the matching `classes2.dex` and shared resources/native libraries as separately verified references.
2. Preserve and index recovered Java, Smali, resources and native libraries.
3. Reconstruct a reproducible source project with a documented toolchain.
4. Build a minimal API 19 validation APK before restoring the full features.
5. Restore playback, queue, remote server and tone/scoring behavior.
6. Implement secondary-display routing if the physical hardware requires it.
7. Run feature parity tests and hardware tests on RK3128 and H3.
8. Create a release APK only after installation and playback validation.

## Current status and limitations

- The GitHub artifact was downloaded and extracted successfully. The archive contains 2,786 JADX Java files, 3,182 Smali files, decoded resources and reports. JADX finished with 24 errors and exit code 3; use Smali for cases where Java output is incomplete.
- The repository currently contains reference APK/documentation/workflow material, not a complete reproducible Android Gradle source project. The conversation-upload APK includes the extra class `LW0/G;`, which implements a TV song-selection/queue UI and is absent from the repository APK's CI decompilation; recovering this class from the user's primary DEX is now a required task.
- The APK uploaded in this conversation (SHA-256 `ea17de70…889f8d8`) differs from the APK used by the CI run (SHA-256 `a43ab3c9…d0fe72b`). Run #3 compared entries: `classes.dex` differs, `classes2.dex` matches, and the manifest differs; the remote page, resources table, and both ARM32/ARM64 native library pairs match. Use the supplied APK as the canonical reference and decompile its primary DEX directly. The CI Java output must not be substituted for that DEX.
- The app validates its signing-certificate digest at startup. A release signed with a different key will fail that check unless the original signing key is available or a deliberate integrity-check strategy is chosen. The supplied and repository APKs have the same leaf certificate fingerprint, although their `CERT.RSA` blocks differ byte-for-byte.
- No new APK has been built or tested on physical hardware yet.
