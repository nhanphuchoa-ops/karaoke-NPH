# Canonical supplied APK — manifest and binary identity

## Canonical file

The user-supplied reference binary mounted for this analysis is named:

`VXM-Karaoke-1.4.3-kitkat_01(1).apk`

Its SHA-256 is:

`ea17de70810a3c5f4a17e256d97263dc12774f89e9ebd9e6fe95cd890889f8d8`

Do not infer its version from the filename. The binary manifest declares the following:

| Manifest field | Value |
|---|---|
| Package | `com.vxm.karaoke` |
| Version name | `1.5.0` |
| Version code | `115` |
| minSdkVersion | `19` (Android 4.4 KitKat) |
| targetSdkVersion | `34` |
| Compile SDK | `34` |
| Application class | `com.vxm.karaoke.SecureApplication` |
| Launcher activity | `com.vxm.karaoke.MainActivity` |
| Activity orientation | Landscape |
| Activity launch mode | `singleTask` |
| Cleartext traffic | Enabled |
| Native extraction | Enabled |

The manifest includes INTERNET, WAKE_LOCK, REQUEST_INSTALL_PACKAGES and ACCESS_NETWORK_STATE permissions. Touchscreen and Leanback are declared as optional features.

## Native libraries and DEX identity

The canonical APK includes both `armeabi-v7a` and `arm64-v8a` libraries:

| ABI | Library |
|---|---|
| `armeabi-v7a` | `libkaraokepitch.so` |
| `armeabi-v7a` | `libconscrypt_jni.so` |
| `arm64-v8a` | `libkaraokepitch.so` |
| `arm64-v8a` | `libconscrypt_jni.so` |

The canonical DEX identities are:

- `classes.dex`: 3,216,280 bytes; SHA-256 `57f25b0773a75a0b6a0865ac07d3ce4ed9cfede656bbb3ee9e1f2d9a5e35d5ba`.
- `classes2.dex`: 650,648 bytes; SHA-256 `82fa98063e7bd8da146ac018d1cecc94850b701396814bf589690faab70e10f1`.

The `assets/remote.html` file is 38,526 bytes and has SHA-256 `d27436c4d8b276c074d2c2b4a15b545b10f47f76f33b2e613bd0afd0d92711c2`.

## Signing identity observed in the APK

The APK's signing certificate SHA-256 fingerprint is:

`B6:5E:B5:62:12:C5:D3:F5:1F:9F:97:58:54:80:04:91:34:7B:4B:F3:B4:42:62:2E:8F:66:97:C8:3D:26:8E:DB`

This is public certificate metadata, not the private signing key. The original private keystore is not present in the APK. Preserve this fact when planning a rebuild: a newly generated signing key will not have the same identity, and the app's certificate validation behavior must be understood before any rebuilt APK can be expected to launch.

## Important distinction from the repository APK

The APK currently stored at the repository root is a different binary:

- Repository candidate SHA-256: `a43ab3c97e3bfb97ce292a988f2d943a14122951dde1e3c3e6621d740d0fe72b`.
- Candidate size: 6,404,784 bytes.
- Supplied reference SHA-256: `ea17de70810a3c5f4a17e256d97263dc12774f89e9ebd9e6fe95cd890889f8d8`.
- Supplied reference size: 6,405,928 bytes.

The primary `classes.dex` and binary manifest differ. `classes2.dex`, `assets/remote.html`, native libraries and several resources match. Source reconstruction for the app-specific primary DEX must use the supplied reference, not the repository candidate's decompiled Java output.

## Compatibility interpretation

The manifest confirms that the supplied binary declares API 19 as its minimum SDK and packages ARMv7 native libraries. This is evidence of declared compatibility, not proof that every feature works on every Android 4.4 firmware or that every RK3128/H3 decoder and HDMI path is functional. Each device still needs installation, playback, remote, audio and HDMI tests.

This report was produced by inspecting the actual uploaded APK bytes and its binary Android manifest.

## Application-specific DEX inventory

A read-only inspection of the exact canonical APK's DEX class tables reports:

| DEX / class | Class definitions or members |
|---|---|
| `classes.dex` | 2,510 class definitions |
| `classes2.dex` | 673 class definitions |
| `Lcom/vxm/karaoke/MainActivity;` | 32 fields, 29 methods |
| `Lcom/vxm/karaoke/SecureApplication;` | 3 methods |
| `LW0/G;` | 31 fields, 19 methods |
| `LW0/t;` | 5 fields, 1 constructor |
| `LW0/A;`, `LW0/C;`, `LW0/D;`, `LW0/i;` | Worker and UI callback classes associated with TV search and queue controls |

The total is 3,183 class definitions. The custom TV UI class `LW0/G;` is present in the canonical primary DEX. This class was not present in the repository candidate primary DEX decompiled by the earlier CI workflow.

This inventory establishes class and member structure; it is not a full Java/Smali method-body decompilation. The exact reference source still requires a DEX decompiler run against these exact APK bytes.
