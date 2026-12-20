# Extracted APK artifact — verified findings

Inspection date: 2026-12-21  
Repository: `nhanphuchoa-ops/karaoke-NPH`  
Workflow run: `50652491168` (commit `b499b343f53d72b4b84d3c1d09fba675d75dc532`)  
Artifact: `karaoke-nph-decompiled-reference` (ID `17376442491`)

## 1. Artifact integrity and contents

The GitHub Actions artifact ZIP was downloaded through the GitHub artifact connector. The ZIP digest matched the digest shown by the Actions run:

```
577e715970e233c8617272388f90cb20a2491f10de7ea6f90b2fd9594eac3f40
```

The ZIP contains:
- `karaoke-nph-decompiled-reference.tar.gz`
- `karaoke-nph-decompiled-reference.tar.gz.sha256`

The TAR.GZ checksum matched its sidecar:
```
33b491cb1df5b700a6832b208bc1a28795debd1f73c5d99310fdfe22fc1a1fb9
```

The archive was extracted and its reports and directory tree were inspected locally.

| Item | Verified value |
|---|---:|
| APKTool decoded tree | 3,743 files |
| JADX output tree | 3,355 files |
| Total extracted files | 7,102 |
| `file-index.txt` entries | 7,101 lines |
| Java source files | 2,786 |
| Smali source files | 3,182 |
| APKTool output size report | 52M |
| JADX output size report | 31M |
| APKTool version | 3.0.3 |
| JADX version | 1.5.7 |
| JADX work units | 1,981 of 1,982 (99%) |
| JADX errors | 24 |
| JADX exit code | 3 |

The file count differs from the file-index line count by one because the index is generated before the index file itself is added to the report directory.

## 2. APK identity: repository copy vs supplied conversation APK

The reference APK uploaded in this conversation has:
- Size: 6,405,928 bytes
- SHA-256: `ea17de70810a3c5f4a17e256d97263dc12774f89e9ebd9e6fe95cd890889f8d8`

At the workflow commit, the repository APK blob is 6,404,784 bytes. The CI job log recorded its SHA-256 as:
`a43ab3c97e3bfb97ce292a988f2d943a14122951dde1e3c3e6621d740d0fe72b`

These are different binary files. Do not assume the decompiled CI tree is byte-for-byte the same APK as the conversation upload.

However, the following entries were compared byte-for-byte between the supplied APK and the extracted CI decode output and matched:
- `assets/remote.html`
- `assets/donate.png`
- `lib/armeabi-v7a/libkaraokepitch.so`
- `lib/arm64-v8a/libkaraokepitch.so`
- `lib/armeabi-v7a/libconscrypt_jni.so`
- `lib/arm64-v8a/libconscrypt_jni.so`

The signing certificate fingerprints also match:
`B6:E5:B5:62:12:C5:D3:F5:1F:9F:97:58:54:80:04:91:34:7B:4B:F3:B4:42:62:2E:8F:66:97:C8:3D:26:8E:DB`

The two DEX payloads have not yet been compared directly. Keep both APKs as separate immutable references until the DEX and resource differences are resolved.

## 3. Manifest and platform information recovered from the CI APK

The decoded manifest reports:
- Package: `com.vxm.karaoke`
- Version name: `1.4.3-kitkat`
- Version code: `113`
- Minimum SDK: `19` (Android 4.4)
- Target SDK: `34`
- Launcher activity: `com.vxm.karaoke.MainActivity`
- Application class: `com.vxm.karaoke.SecureApplication`
- Landscape orientation
- `usesCleartextTraffic=true`

Native libraries are included for both `armeabi-v7a` and `arm64-v8a`, including `libkaraokepitch.so` and Conscrypt JNI.

## 4. Recovered application structure

### Playback and tone
- `MainActivity` creates the player wrapper in `com.vxm.karaoke.b`.
- The player wrapper constructs a Media3/ExoPlayer instance and a player view.
- The APK logs an explicit Media3 version marker: `AndroidXMedia3/1.4.1`.
- `PitchProcessor` loads the native library `karaokepitch`; a Java-side fallback adjusts playback parameters.
- Scoring and audience reactions are also represented in the recovered application classes.

### Phone remote and local server
- The embedded server starts on port `8686`, with an ephemeral-port fallback if that bind fails.
- A UUID token is persisted in app preferences under `remote_token`.
- The TV constructs a local URL using its LAN IPv4 address, server port and token, then generates a QR code.
- Server-side checks validate the token. When an Origin header is supplied, it must match the request host.
- JSON POST bodies are limited to 8,192 bytes.

Recovered routes include:
- GET `/`, `/state`, `/search`
- POST `/add`, `/priority`, `/play`, `/remove`
- POST `/disconnect`, `/pause`, `/next`
- POST `/tone`, `/seek`, `/scoring`, `/cheer`

The state response includes current/waiting songs, API-key availability, tone, paused state, playback position/duration, scoring state and the latest score result.

## 5. External-display / HDMI finding

The decompiled Java output was searched for display routing APIs.

Observed:
- `DisplayManager.getDisplay(0)` is used to query the default display.
- A `DisplayManager.DisplayListener` updates refresh-rate information when display 0 changes.
- `onDisplayAdded` and `onDisplayRemoved` in that listener are empty.
- The relevant ExoPlayer frame-release helper uses display refresh timing and surface frame-rate hints.
- The player uses a video surface view.

No application-level use of `Presentation`, `DisplayManager.getDisplays()`, `createVirtualDisplay()` or `MediaRouter` was found in the available JADX output.

Therefore, the current evidence does **not** show a dedicated second-display video-routing implementation. The discovered DisplayManager code appears to support refresh-rate/frame-release handling on the default display, not HDMI secondary-screen selection. JADX did report 24 decompilation errors, so this is a finding from available decompiled output, not proof that no such code can exist anywhere in the original DEX.

## 6. Important signing constraint

`SecureApplication.onCreate()` calls a signature validation routine and throws the Vietnamese error `Ứng dụng đã bị ký lại` when the signing-certificate digest does not match the embedded expected digest.

The expected SHA-256 certificate digest matches the certificate extracted from both APK references. This confirms that a repackaged APK signed with an unrelated key will fail this application check. The APK contains the public certificate, not the original private signing keystore.

Before making a modified installable APK, determine whether the original signing keystore is available. If it is not, an explicit engineering decision is required about how to handle the app's integrity check and whether the updated APK must install as an update or as a fresh installation. Do not silently remove this check.

## 7. Repository/build status and next steps

At commit `b499b34`, the repository contains the APK reference, documentation and the decompilation workflow; it does not yet contain a reproducible Gradle source project.

Recommended next steps:
1. Compare `classes.dex` and `classes2.dex` between the conversation APK and repository APK.
2. Reconcile the APK identity before choosing the canonical base.
3. Preserve the recovered APKTool Smali/resources and JADX Java tree as read-only references.
4. Reconstruct a reproducible Android project with API 19 compatibility and ARMv7 support.
5. Decide the signing strategy before producing a modified APK.
6. Implement and test secondary-display output explicitly on RK3128 and Allwinner H3 hardware; do not infer HDMI support from the default-display refresh-rate code.
