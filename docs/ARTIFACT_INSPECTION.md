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

### Direct per-entry comparison — workflow run #3 (2026-12-20)

A new CI comparison script was added at `scripts/compare_reference_apk.py` and executed on repository APK commit `825d954ea27d550e92ca80db898ca584c47b2a1a`. The run succeeded and its report was saved inside the new artifact.

| Entry | Supplied APK | Repository APK (CI) | Result |
|---|---|---|---|
| `classes.dex` | 3,216,280 bytes; SHA-256 `57f25b0773a75a0b6a0865ac07d3ce4ed9cfede656bbb3ee9e1f2d9a5e35d5ba` | 3,213,464 bytes; SHA-256 `5407d0beabde33e0207ef7ba5853579e77c3d395cb1594c766fa84ce24839d65` | **DIFFERENT** |
| `classes2.dex` | 650,648 bytes; SHA-256 `82fa98063e7bd8da146ac018d1cecc94850b701396814bf589690faab70e10f1` | same SHA-256 and size | **MATCH** |
| `assets/remote.html` | SHA-256 `d27436c4d8b276c074d2c2b4a15b545b10f47f76f33b2e613bd0afd0d92711c2` | same | **MATCH** |
| `assets/donate.png` | SHA-256 `78e59628b33b2456f5c8cd2242c8a01f69f2d1425ddfabf1236a9762168b91fe` | same | **MATCH** |
| `lib/armeabi-v7a/libkaraokepitch.so` | SHA-256 `7c11fe5092080a883ee7a2777da275063eed4a4eebce085a23db2bba761b3394` | same | **MATCH** |
| `lib/arm64-v8a/libkaraokepitch.so` | SHA-256 `5bc45bcde7bcda7e2babd4bd6e74e6307da1f75433d23cafb0a3a59ace6873b2` | same | **MATCH** |
| `lib/armeabi-v7a/libconscrypt_jni.so` | SHA-256 `afc1b6b0773522a808b204d93a464194b41f790eb98e4dc0b344e0f6310d04ee` | same | **MATCH** |
| `lib/arm64-v8a/libconscrypt_jni.so` | SHA-256 `e56cef08ace020564ec2de3899cdc0c7bb3ae3123dc547df544055f23636acb6` | same | **MATCH** |
| `resources.arsc` | SHA-256 `67286d11efeb74f95b101ef92945cdfa5a9f1d091595186892e0e918356e99af` | same | **MATCH** |
| `AndroidManifest.xml` | 6,684 bytes; SHA-256 `092f0afb478d5b8314003c9fd30b243ff3f0a1c0edb76d904c2f5cd37c23d76d` | 6,700 bytes; SHA-256 `5b725b6032643b62fc2cdb8de8c0f910f943b8cef5e5ac744a4e958907d4f197` | **DIFFERENT** |
| `META-INF/CERT.RSA` | 2,078 bytes; SHA-256 `ae2ad94250ede9b5fc424b3f81828fde3c30563c3cb0e06414c7cf5dc05150fd` | 2,078 bytes; SHA-256 `684d1a1fadd8b12d8b9012981d75661ee45265db5bf3ee800f6cd6cc296c6d79` | **DIFFERENT bytes** |

Summary: **8 matched, 3 differed, 0 missing**. The CI APK is not identical to the supplied APK. In particular, the primary DEX and binary manifest differ; the secondary DEX, resources table, remote page and native libraries match.

The raw `CERT.RSA` PKCS#7 files differ byte-for-byte, but `keytool -printcert` reports the same certificate subject, serial number and SHA-256 certificate fingerprint for both APKs. Thus the leaf signing certificate matches; the binary signature block differs because its signed APK contents differ. Do not interpret a differing `CERT.RSA` file hash alone as proof of a different certificate.

**Base-selection decision:** treat the conversation-upload APK (SHA-256 beginning `ea17de70`) as the user's supplied reference. Do not substitute the repository APK (SHA-256 beginning `a43ab3c9`) without explicit confirmation. Use the identical `classes2.dex`, assets and native libraries as corroborating overlap only; the primary DEX must be compared/decompiled from the supplied APK before source reconstruction.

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


## 8. Additional TV selection UI class in the user-supplied APK

A direct DEX class-definition parse of the conversation-upload APK identified **3,183 distinct class definitions** across its two DEX files. The CI APK decompilation produced 3,182 Smali class files. The one class descriptor present in the supplied APK but absent from the CI Smali tree is:

`LW0/G;`

The class is referenced from the supplied APK's `MainActivity` and has:
- 31 instance fields and 1 static field.
- 5 direct methods and 14 virtual methods.
- A constructor taking `MainActivity` and `I/h` arguments.
- Android UI members including FrameLayout, LinearLayout, HorizontalScrollView, ScrollView, TextView, Button and ImageView.
- A Handler, ExecutorService, LruCache, ArrayList, and a reference to MainActivity.

The DEX bytecode strings embedded in this class include:
- `NHẬP TÊN BÀI…`
- `TÌM`
- `QWERTYUIOP`, `ASDFGHJKL`, `ZXCVBNM`, `1234567890`
- `Quét mã để vào web chọn bài`
- `BÀI TIẾP`, `TẠM DỪNG`, `THOÁT`
- `DANH SÁCH ĐÃ CHỌN`
- `Chưa có bài chờ`, `PHÁT`, `XÓA`, `ƯU TIÊN`

These references strongly indicate that `W0/G` implements a custom on-TV song selection/search/queue interface, including an on-screen keyboard and queue item actions. Its constructor is called from `MainActivity.onCreate`; MainActivity also calls its visibility/cleanup-related methods from other lifecycle/input handlers and passes queue data to its `p(ArrayList)` method. The exact mapping of obfuscated methods should be confirmed by full method-level decompilation before rewriting.

This finding strengthens the decision to use the conversation-upload APK as the canonical reference: the CI APK used for the earlier decompilation does not contain this class, so its recovered Java tree is missing part of the supplied app's TV UI. Do not silently substitute the repository APK's main DEX.

The original uploaded DEX string table was also checked for `android.app.Presentation`, `DisplayManager.getDisplays()`, `createVirtualDisplay()` and `MediaRouter`; no such explicit references were found. The primary DEX does contain DisplayManager/DisplayListener references, but the presence of those references alone still does not establish a distinct HDMI presentation path.
