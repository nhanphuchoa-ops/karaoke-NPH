# Karaoke NPH — implementation plan based on the exact original APK

## Non-negotiable decision

The main product must be developed from the exact APK supplied by the user, not from the independent Karaoke prototype and not from the repository's lookalike candidate APK.

Canonical file: `VXM-Karaoke-1.4.3-kitkat_01(1).apk`  
SHA-256: `ea17de70810a3c5f4a17e256d97263dc12774f89e9ebd9e6fe95cd890889f8d8`  
Package: `com.vxm.karaoke`; versionName `1.5.0`; versionCode `115`; minSdk `19`.

The original user file is immutable. All work must produce a separate patched copy. The repository APK `VXM-Karaoke-1.4.3-kitkat.apk` has SHA-256 `a43ab3c97e3bfb97ce292a988f2d943a14122951dde1e3c3e6621d740d0fe72b`; its primary `classes.dex` and manifest differ. Its decompile is useful only for corroboration of components proven identical, not as a substitute for the user's APK.

## Feature preservation

The original app's recovered behavior includes:

- YouTube keyword search and direct video-link parsing.
- Current video playback and pending-song queue.
- Add, play-now, prioritize, remove, next, pause/resume and seek.
- TV song-selection UI, D-pad keyboard, focus navigation and queue cards.
- Phone remote served over the local network with UUID token protection.
- Tone/pitch processing through `PitchProcessor` and the optional native library.
- Audience reactions and scoring.
- Original YouTube metadata and thumbnail display.
- Network reconnect/disconnect behavior.

The original local HTTP server routes are documented in [REMOTE_PROTOCOL.md](REMOTE_PROTOCOL.md). No recovered feature should be removed without explicit user instruction. Features requested for future changes (such as simplifying the registration/payment entry flow, manual IP entry, keyboard layout/visibility, overlay timeout, resolution selection, volume handling and external-display behavior) must be implemented as targeted additions after their exact code path is identified.

## Exact original APK evidence

See [CANONICAL_REFERENCE_APK.md](CANONICAL_REFERENCE_APK.md).

The exact uploaded APK's read-only DEX inventory reports 3,183 class definitions. Relevant verified types include:

- `com.vxm.karaoke.MainActivity`: 32 fields and 29 methods.
- `com.vxm.karaoke.SecureApplication`.
- `LW0/G;`: TV search/keyboard/queue screen, 31 fields and 19 methods.
- `LW0/t;`: queue song model.
- Worker/callback types `LW0/A;`, `LW0/C;`, `LW0/D;`, `LW0/i;`.

The TV queue button callbacks have been traced: play-now changes current song, prioritize moves the selected queue entry to the front, and delete removes the matching queue UUID. The current song is stored separately from the pending list.

Playback uses Media3 1.4.1; maintain API 19 compatibility and check the full dependency graph. The original APK bundles `armeabi-v7a` and `arm64-v8a` copies of `libkaraokepitch.so` and `libconscrypt_jni.so`.

## Critical signing constraint

The APK checks its signing certificate during app startup. The original certificate fingerprint is recorded in [CANONICAL_REFERENCE_APK.md](CANONICAL_REFERENCE_APK.md), but the private keystore is not included in the APK. Rebuilding with a different key may trigger `SecurityException("Ứng dụng đã bị ký lại")`.

Before any rebuilt APK is offered:
1. Inspect the exact verifier call path in the canonical APK.
2. Determine whether the original signing keystore can be obtained from the user/developer.
3. If it cannot, implement and document the smallest deliberate change required for the user's authorized rebuild to accept its new signing identity, while retaining the rest of the app's functionality.
4. Never claim a re-signed build will install as an update over the original; Android package signatures may prevent that. Test install/replace behavior explicitly.
5. Keep the original APK untouched and preserve a recovery copy.

## Required development workflow

1. Use the exact canonical APK bytes, verified by SHA-256, as the input to APKTool/JADX.
2. Produce full APKTool Smali and JADX output for both DEX files from that exact APK. Label the output with the canonical hash.
3. Identify the precise class/method/resource for each requested change before editing.
4. Make the narrowest Smali/resource/manifest patch possible. Prefer keeping the original classes, dependencies, assets, native libraries, package ID and app flow.
5. Rebuild from the canonical decoded project, not from the separate prototype app module.
6. Verify APK signature, zip alignment, manifest package/minSdk/ABI, and all expected native libraries.
7. Install and test on the Sunchip ST193 first, then on Rockchip RK3128 and a separately confirmed Allwinner H3 device.
8. Maintain a change log: original behavior, exact changed class/method, reason, test result and rollback point.

## Device evidence and open validation

The Sunchip ST193 diagnostic report is in [DEVICE_PROFILE_SUNCHIP_ST193.md](DEVICE_PROFILE_SUNCHIP_ST193.md). It reports Android 4.4.2/API 19, ARMv7, 1002 MB RAM, 1280×672 at 60 Hz, Wi-Fi and 42 codec entries. The hardware string `sun8i` does not uniquely prove H3. Codec enumeration does not prove playback; D-pad remained unverified in the photos. Real H.264/HEVC, remote-key, HDMI and phone-remote tests are still required.

## Status of the independent prototype

`karaoke-app/` was an exploratory, separately packaged app used only to check that direct-link embedded YouTube playback could work on the test TV Box. The user confirmed that pasting a link and starting playback worked in version 0.1.0. It is **not** the product baseline and must not be used to replace the original APK. Its separate build workflow has been disabled to avoid wasting CI resources. Do not extend that app unless the user explicitly changes the project direction.

The separate Device Check APK remains a diagnostic utility only.
