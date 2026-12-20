# APK inspection — VXM Karaoke 1.4.3 KitKat reference

## Scope and preservation

- Reference file: `VXM-Karaoke-1.4.3-kitkat_01(1).apk`
- The supplied APK is treated as read-only reference material.
- This repository is a new project. Do not import code, libraries, or build configuration from earlier projects.
- APK decompilation can recover compiled classes/resources, but cannot guarantee restoration of the original source, comments, variable names, or exact project structure.

## Initial file integrity

- ZIP/APK integrity check: passed; no archive errors reported.
- DEX files: `classes.dex` and `classes2.dex`.
- Native libraries present:
  - `lib/armeabi-v7a/libconscrypt_jni.so`
  - `lib/armeabi-v7a/libkaraokepitch.so`
  - `lib/arm64-v8a/libconscrypt_jni.so`
  - `lib/arm64-v8a/libkaraokepitch.so`
- Packaged remote-control page: `assets/remote.html`.
- Manifest strings identify package `com.vxm.karaoke` and launcher activity `com.vxm.karaoke.MainActivity`.
- The manifest also includes INTERNET, ACCESS_NETWORK_STATE, WAKE_LOCK and REQUEST_INSTALL_PACKAGES permissions.

## Observed remote-control API paths

The packaged `assets/remote.html` contains client calls to these paths:

- `/state?phone=1` — fetch current TV/player state.
- `/search?q=...` — search.
- `/add` — add a song to the queue.
- `/remove` — remove a queued song.
- `/priority` — change queue priority/order.
- `/play`, `/pause`, `/next`, `/seek` — playback controls.
- `/tone` — pitch/tone adjustment.
- `/cheer` and `/scoring` — audience reaction and scoring controls.
- `/disconnect` — disconnect the phone remote.

The remote page appends a `token` query parameter to its API requests. This suggests a token-protected local control interface; the server-side implementation must be inspected in the compiled DEX before reproducing the protocol.

## Important unknowns / next analysis

1. Decode the binary AndroidManifest.xml to confirm minSdkVersion, targetSdkVersion, version code/name and component declarations.
2. Decompile both DEX files and identify the embedded HTTP server, route handlers, playback engine, display/second-screen handling and queue model.
3. Inspect resources and native library dependencies.
4. Build a clean, independently structured implementation and test on Android 4.4 / RK3128 before claiming compatibility.

## Compatibility caution

The presence of an `armeabi-v7a` native library is encouraging for 32-bit ARM devices, but does not by itself prove Android 4.4 compatibility. The manifest SDK values and native/API calls must be checked.
