# Patch 02 corrective build — Dalvik bytecode repair

## Reason for correction

The first touch-panel APK was structurally valid as a ZIP/JAR and passed checksum/signature checks, but static inspection of its new `MainActivity.dispatchTouchEvent(MotionEvent)` code item found malformed Dalvik instruction encodings and register operands in the width/2 comparison sequence. This was consistent with the user's report that the app stopped immediately on launch. The APK should be treated as superseded and not installed.

## Correction

The corrective build modifies only the existing `dispatchTouchEvent(MotionEvent)` code item in `classes.dex`:

- Store the event's X coordinate in a dedicated local register so it is not overwritten by the width calculation.
- Convert the decor-view width to float, multiply by `0.5f`, compare the touch X coordinate with that midpoint, and branch to the correct half-screen handler using valid Dalvik instruction formats.
- Left half calls the original `LW0/G;.k(false)` search/keyboard panel.
- Right half calls the original `LW0/G;.k(true)` selected-song/queue panel.
- Preserve the original `super.dispatchTouchEvent` result, reset the existing overlay timer, and call the original refresh method after switching panels.

The original player, remote HTML, queue implementation, native pitch libraries, resources, manifest, and second DEX remain unchanged relative to the superseded Patch 02 parent. The two-minute overlay behavior remains inherited from Patch 01.

## Artifact

- File: `VXM-Karaoke-Touch-Panels-Fix-Test.apk`
- Size: 6,393,098 bytes
- APK SHA-256: `d1b2993105c0e0f177bbf03e39c5d9eb1d6267b5137b8059fe686624afcb0bad`
- Primary DEX SHA-256: `c17af439e97c7f5511e1ee973a65b0938d9304049c7b4a8db516814c8e490097`
- Package: `com.vxm.karaoke`
- Manifest unchanged from the original-derived build; minSdk remains API 19 (Android 4.4).

## Checks performed

- DEX header, SHA-1 signature and Adler-32 checksum: passed.
- Corrected method instruction sequence, branch targets and register allocation: manually decoded and checked.
- ZIP CRC/integrity: passed.
- JAR/v1 signature verification: passed.
- All STORED ZIP entries aligned to four-byte boundaries.
- Compared payload entries against the superseded Patch 02 APK: only `classes.dex` and expected `META-INF` signature/manifest entries differ.
- `AndroidManifest.xml`, `classes2.dex`, `assets/remote.html`, and both ARMv7/ARM64 native pitch libraries remain byte-for-byte identical.

## Signing and installation

The previous temporary private test-signing keystore was unavailable in the current build environment. This corrective APK is therefore signed with a new retained test key. Android will reject it as an in-place update over the superseded Patch 02 APK because the signing certificates differ. Uninstall the currently crashing test copy, then install this corrective APK. Uninstalling can clear local app data; preserve any data you need before removal. Future test APKs should reuse the newly retained keystore.

## Remaining device test

The corrected DEX has passed static verification checks, but the APK has not yet been run on the user's ST193/Android 4.4.2 device. Confirm app launch first, then test left-half search/keyboard, right-half queue, original buttons, D-pad behavior, and ongoing playback. Do not claim device-level acceptance until this test is reported.
