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

The supplied TV interface adds on-screen song search, a D-pad keyboard, queue cards and queue actions. Preserve the whole feature set. No feature is to be removed just because it is inconvenient to reimplement. Where the original behavior cannot yet be recovered, mark it as unknown and investigate rather than silently omitting it.

## Recovered architecture

### 1. Original application shell

Package: `com.vxm.karaoke`. The canonical user-supplied APK has SHA-256 `ea17de70810a3c5f4a17e256d97263dc12774f89e9ebd9e6fe95cd890889f8d8`; its actual manifest declares version `1.5.0`, versionCode 115, minSdk 19 and targetSdk 34, despite the filename containing `1.4.3-kitkat`. The launcher activity is `MainActivity`; the application class is `SecureApplication`. The repository candidate APK is a different binary and its metadata must not be substituted for the canonical reference. See [CANONICAL_REFERENCE_APK.md](CANONICAL_REFERENCE_APK.md).

### 2. Playback engine

The player wrapper `com.vxm.karaoke.b` creates the Media3 1.4.1 player and the associated player view. Pitch adjustment is handled by `PitchProcessor` and the optional native `libkaraokepitch.so`. The final dependency choices must continue to support API 19 or use a compatible fallback.

### API 19 playback dependency guardrail

Media3 1.4.1 is the compatibility-preserving playback baseline identified in the reference APK. The official release notes say Media3 1.3.0 raised minSdk to 19, while Media3 1.5.0 raised it to 21. Keep all Media3 modules pinned to 1.4.1 for the KitKat build unless a separately tested API 19-compatible alternative is introduced. See [ANDROID_19_MEDIA3_COMPATIBILITY.md](ANDROID_19_MEDIA3_COMPATIBILITY.md). This version choice still requires a transitive-dependency check and real-device playback tests.

### 3. Display routing

The available decompiled call sites use DisplayManager for default-display refresh-rate and size information. They do not show a dedicated Presentation/secondary-display route. If HDMI must be selected as a separate display, implement and test an explicit output-routing layer rather than assuming the original APK already provides it.

### 4. Local control server

The app's server handler is `W0.o`. It starts on port 8686 with an ephemeral-port fallback, uses a persisted UUID token and serves the packaged `remote.html`. Server-side route and request-validation details are recorded in `REMOTE_PROTOCOL.md`.

### 5. User interface and assets

The supplied APK defines `LW0/G;`, the TV song-selection/queue UI. It is constructed from `MainActivity.onCreate()`; queue updates flow through `MainActivity.s()` into `LW0/G;.p(ArrayList)`. The class contains an on-screen keyboard, focus/key handling, queue cards and Play/Priority/Delete controls. The verified queue-button callback mapping and current-song transitions are documented in `TV_SELECTION_UI_RECOVERY.md`.

Retain the original remote HTML and app resources as reference. Changes should be additive and should not break the phone remote or TV interface.

## Hardware compatibility policy

- First target: Android 4.4 / API 19 on 32-bit ARMv7.
- Equal first-class hardware targets: Rockchip RK3128 and Allwinner H3. H3 requirements are detailed in `ALLWINNER_H3_TARGET.md`.
- The first TV-box APK must include `armeabi-v7a`; ARM64-only builds are not acceptable.
- Do not assume that two devices with ARMv7 CPUs expose the same hardware decoder, HDMI display behavior, TLS provider or vendor firmware APIs.
- Use runtime capability detection and fallback behavior instead of hard-coded SoC assumptions.
- Test playback, audio, HDMI output, phone remote and long-duration stability on each physical target.

## Work sequence

1. Complete a full Smali/JADX decompilation of the exact supplied APK's `classes.dex`; the DEX inventory is an evidence/indexing tool, not a source decompiler.
2. Preserve and index recovered classes, callback classes, resources and native libraries from the correct reference binary.
3. Reconstruct the TV keyboard, D-pad navigation, search-result cards and the verified queue action callbacks.
4. Reconstruct the hybrid YouTube search flow (direct URL parsing, YouTube HTML results, then Data API fallback) as documented in `YOUTUBE_SEARCH_PIPELINE.md`.
5. Finish framework-independent Java core components based on confirmed DEX behavior. The current set includes song metadata tags, YouTube video-ID parsing, search URL building, song identity and waiting-queue state.
6. Reconstruct a reproducible Android source project with a documented API 19-compatible toolchain.
7. Build a minimal API 19 validation APK before restoring the full features.
8. Integrate tested core components with Android UI, search workers, local remote server and Media3 playback.
9. Implement secondary-display routing only if HDMI testing on the target devices requires it.
10. Run the full feature-parity and hardware acceptance matrix independently on RK3128 and Allwinner H3, including ABI/JNI fallback, MediaCodec discovery, HDMI topology and long playback stability.
11. Resolve signing and installation strategy before creating a release APK.

## Current status and limitations

- The repository/CI artifact was downloaded and extracted successfully. It contains JADX Java and APKTool Smali outputs for the repository APK; JADX finished with 24 errors and exit code 3. That APK is not identical to the supplied reference APK.
- The uploaded APK SHA-256 is `ea17de70810a3c5f4a17e256d97263dc12774f89e9ebd9e6fe95cd890889f8d8`. Its `classes.dex` SHA-256 is `57f25b0773a75a0b6a0865ac07d3ce4ed9cfede656bbb3ee9e1f2d9a5e35d5ba`; `classes2.dex` matches the repository APK. The repository candidate's primary DEX differs. Do not substitute the CI Java output for the supplied primary DEX.
- A read-only DEX inventory of the supplied APK confirmed 3,183 class definitions across the two DEX files. `LW0/G;` has 31 fields and 19 methods; its strings and method-call references establish the TV search keyboard, focus navigation, queue display and Play/Priority/Delete controls. The inventory tool is `scripts/dex_inventory.py`; the parser tests and repository-APK integration test pass. This is not a complete source decompilation.
- The TV queue callback mapping has been traced to its actual DEX switch: PHÁT sets the selected waiting item as current; ƯU TIÊN moves it to index zero; XÓA removes the matching pending item. Queue completion advances the first waiting item into current.
- Three framework-independent Java components have been reconstructed: `SongMetadataParser`, `YouTubeVideoIdParser`, `YouTubeSearchRequestBuilder`, `SongItem` and `SongQueue`. They compile against the Java 8 API surface using `javac --release 8`. GitHub Actions reports 6 metadata tests, 12 YouTube URL parser tests, 6 search URL builder tests, 8 queue tests and 6 song model tests passing (38 core tests in total). They are not yet integrated into an Android application module.
- The CI workflow decompiles the repository APK candidate (not the canonical uploaded APK) and compares its binary entries with the supplied reference. The workflow and artifacts are now labelled as candidate decompilation to avoid confusing them with a full decompilation of the user's primary DEX.
- The repository includes standard-library tools to inventory APK ABI folders and parse Android binary manifests. The latest Python and Java CI checks pass; candidate checks enforce minSdk no higher than API 19 and require `armeabi-v7a`.
- The app validates its signing-certificate digest at startup. A release signed with a different key will fail that check unless the original signing key is available or a deliberate, documented integrity-check strategy is chosen. The original private signing keystore is not present in the APK.
- No new APK has been built or tested on physical hardware yet. Allwinner H3 and RK3128 are both explicit first-release targets; the repository currently documents and enforces the target requirements, but neither device can yet be claimed as physically validated.
