> **Superseded for installation:** the first Patch 02 APK contained incorrectly encoded Dalvik instructions in `dispatchTouchEvent`, which caused the app to stop during launch on the user's Android 4.4 device. Use the corrective artifact documented in `PATCH_02_BYTECODE_FIX.md`, not the original `VXM-Karaoke-Original-Touch-Panels-Test.apk`.

# Original APK patch 02 — touch-screen panel selection

## Source and parent build

The patch is based on the previously tested original-derived build:

- Canonical source APK: `VXM-Karaoke-1.4.3-kitkat_01(1).apk`
- Canonical SHA-256: `ea17de70810a3c5f4a17e256d97263dc12774f89e9ebd9e6fe95cd890889f8d8`
- Parent test build: `VXM-Karaoke-Original-2Minute-Overlay-Test.apk`
- Parent build SHA-256: `95ae999d933ac6f150aae42cade0f7daf152ac8db356ebdccff1dcff3a01538a`

The user's immutable original APK is unchanged. The 2-minute overlay timer and the prior test-build startup signing adjustment are retained.

## Requested behavior implemented

The existing `MainActivity.dispatchTouchEvent(MotionEvent)` method now handles a completed screen tap after allowing the original Activity/View dispatch to run:

- Tap on the **left half** of the TV screen calls the original TV panel method `LW0/G;.k(false)`, selecting the existing song-search/keyboard panel (the same panel as the original D-pad RIGHT mode).
- Tap on the **right half** calls `LW0/G;.k(true)`, selecting the existing selected-song/queue panel (the same panel as the original D-pad LEFT mode).
- The existing `MainActivity.s()` refresh call runs after the panel switch so the existing panel/queue state is refreshed.
- The original 2-minute timer reset `MainActivity.q()` remains in place.
- The original `super.dispatchTouchEvent()` is invoked first, so existing button taps and normal View/WebView touch handling are preserved before the panel switch.

This reuses the original TV UI, keyboard, queue and focus logic. No separate replacement interface was introduced.

## DEX patch details

- Class: `Lcom/vxm/karaoke/MainActivity;`
- Method patched: `dispatchTouchEvent(Landroid/view/MotionEvent;)Z`
- Existing method ID: 6971 (no new method/type/string/field IDs)
- New method code item: offset `0x25f74c`, 59 code units, 7 registers, 2 input registers, 2 outs.
- Original panel method reused: `LW0/G;.k(Z)V`
- Existing queue refresh reused: `MainActivity.s()V`
- Existing two-minute timer `MainActivity.q()V` is retained; its instruction body is unchanged. Only its DEX debug-info offset was relocated as required by the inserted code item.

## Preserved binary entries

Binary comparison against the parent build found that the only non-signature file whose payload changed is `classes.dex`. The following were verified byte-for-byte identical:

- `AndroidManifest.xml` (package, version and minSdk remain unchanged)
- `classes2.dex`
- `assets/remote.html`
- All native `.so` libraries for `armeabi-v7a` and `arm64-v8a`
- Every resource and non-signature `META-INF` entry

The APK continues to use package `com.vxm.karaoke`, minSdk API 19, and includes the original ARMv7 pitch and Conscrypt native libraries.

## Test artifact

- File: `VXM-Karaoke-Original-Touch-Panels-Test.apk`
- Size: 6,398,388 bytes
- APK SHA-256: `ae721be794bfa51edca1c6ebeb64da2e2647692919ab30d8ad31e19ebe697a2a`
- Primary DEX SHA-256: `c80d62794ba70f66a154a5d6b2d79dcafe92012efcfdeba6d4d743f631d10288`

## Verification

Passed:
- DEX file size/header check.
- DEX SHA-1 and Adler-32 checks.
- All class-data items and referenced code-item bounds parsed without errors.
- ZIP CRC test.
- JAR/v1 signature verification.
- 4-byte alignment of all uncompressed ZIP entries.
- Same signing certificate as the previous 2-minute test build; therefore it can be installed as an update over that specific test build without uninstalling it.

Not yet confirmed:
- Physical tap behavior on the user's ST193 screen.
- Which side is most intuitive in the user's final landscape orientation.
- Interaction while a touch is directly on an embedded YouTube player control.

## Install and acceptance test

Install this APK as an update over the currently installed `VXM-Karaoke-Original-2Minute-Overlay-Test.apk`; the signer identity is the same. Do not uninstall the current app. Confirm:

1. Tap left half: original search/keyboard panel appears.
2. Tap right half: original selected-song/queue panel appears.
3. Tap an original control: it still responds normally.
4. D-pad LEFT/RIGHT still works.
5. Video playback continues while changing panels.

This is a targeted test patch, not a claim that every original feature has been fully re-tested on the device.
