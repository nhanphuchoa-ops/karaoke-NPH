# Original APK patch 01 — 2-minute UI timeout test

## Source of truth

- Source file: `VXM-Karaoke-1.4.3-kitkat_01(1).apk`
- Source SHA-256: `ea17de70810a3c5f4a17e256d97263dc12774f89e9ebd9e6fe95cd890889f8d8`
- Package: `com.vxm.karaoke`
- Manifest version: `1.5.0` / versionCode `115`
- minSdk: `19`
- targetSdk: `34`

The patched APK was produced from this exact uploaded file. The original remains unchanged.

## Patch scope

Only two control-flow/data changes were made in the original `classes.dex`:

1. `Lcom/vxm/karaoke/MainActivity;->q()V`
   - Original idle timer: 15,000 ms.
   - New idle timer: 120,000 ms (2 minutes).
   - The method is called from touch/key activity and posts the existing overlay-hide callback; the callback and hide behavior itself are unchanged.

2. `Lcom/vxm/karaoke/SecureApplication;->onCreate()V`
   - The original startup path calls the signing-certificate verifier `LW0/d;->b(SecureApplication)Z`.
   - The original private signing keystore is not available in the supplied APK.
   - The verifier call remains present, but the conditional branch that throws `SecurityException("Ứng dụng đã bị ký lại")` is redirected to the normal return path. This is the minimum change needed for a locally re-signed test copy to start.
   - No playback, queue, phone-remote, pitch, scoring, or UI feature methods were removed.

## Preserved entries

The following remain byte-for-byte identical to the canonical source APK:

- `classes2.dex`
- `AndroidManifest.xml`
- `assets/remote.html`
- `lib/armeabi-v7a/libkaraokepitch.so`
- `lib/arm64-v8a/libkaraokepitch.so`
- `lib/armeabi-v7a/libconscrypt_jni.so`
- `lib/arm64-v8a/libconscrypt_jni.so`
- `resources.arsc` and all app resources

The primary `classes.dex` is modified only at the two method bodies described above. Old APK signature entries were replaced with a new JAR/v1 signature for this test build.

## Test artifact

- File name: `VXM-Karaoke-Original-2Minute-Overlay-Test.apk`
- Size: 6,398,418 bytes
- SHA-256: `95ae999d933ac6f150aae42cade0f7daf152ac8db356ebdccff1dcff3a01538a`
- Primary DEX SHA-256: `bcf4561ef6958b8ab74328a01691fe740e603ab90204b7af074e410810d09bf7`

## Build checks performed

- APK ZIP structure integrity: passed.
- JAR/v1 APK signature verification: passed.
- DEX SHA-1 signature and Adler-32 checksum: passed.
- Confirmed new idle timeout immediate: 120,000 ms.
- Confirmed startup rejection branch now goes to normal return.
- Confirmed manifest, second DEX, original remote HTML, resources and native libraries are preserved.

## Physical-device status and installation warning

This artifact has **not yet been installed or tested on the physical ST193**. WebView playback, remote controls, pitch, audio, HDMI and the 2-minute hide behavior still require device confirmation.

The package ID remains `com.vxm.karaoke`, but the APK is signed with a new test certificate because the original private signing key is unavailable. Android will not accept it as an in-place update over an installed copy signed by the original certificate. Keep the original APK safely. To install this test copy, the existing app with the same package must be uninstalled first; uninstalling may remove its local app data. Do not uninstall the original installation if its stored settings/queue must be retained and have not been backed up.

This is a development test build, not a final release. Future patches should reuse the same private test keystore where available so subsequent test builds can update one another.
