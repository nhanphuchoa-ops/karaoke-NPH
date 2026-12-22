# Android and TV-box compatibility strategy

## Target platforms

**Both Rockchip RK3128 and Allwinner H3 are first-class release targets.** The first installable TV-box APK must support 32-bit ARMv7 devices and Android 4.4 / API 19 where that OS is installed.

| Target | CPU family | Required initial target |
|---|---|---|
| Rockchip RK3128 | 32-bit ARMv7 | Android 4.4 KitKat TV boxes |
| Allwinner H3 | Quad-core Cortex-A7 / ARMv7-A, 32-bit | Android 4.4 KitKat TV boxes |

Exact Android build, vendor firmware, RAM and hardware decoder capabilities vary by device. A chip name alone is not enough to guarantee compatibility.

The H3-specific build and device acceptance requirements are recorded in [ALLWINNER_H3_TARGET.md](ALLWINNER_H3_TARGET.md). The separate Sunchip ST193 diagnostic observations are recorded in [DEVICE_PROFILE_SUNCHIP_ST193.md](DEVICE_PROFILE_SUNCHIP_ST193.md); ST193 is not yet confirmed to contain an H3 SoC.

## Build strategy

1. The first TV-box APK must include the `armeabi-v7a` ABI. An ARM64-only package is not acceptable.
2. Keep the core queue, network protocol and UI independent from vendor-specific playback code.
3. Use Android platform media APIs supported by API 19, with runtime codec capability checks and fallbacks.
4. Keep the pitch-processing native library optional; handle load/initialization failure without crashing.
5. Avoid making Rockchip- or Allwinner-specific native libraries mandatory.
6. Keep optional hardware-specific optimizations behind capability detection and fallback paths.
7. Treat HDMI as a runtime display-topology question: it may be the default display or a separate Android display depending on firmware.
8. Do not make Google Play Services, ARM64 native code or APIs introduced after API 19 mandatory for the first TV-box build.
9. Test TV playback and HDMI output separately on actual RK3128 and H3 hardware.

When an Android Gradle application module is created, its release configuration must explicitly retain `minSdkVersion 19` and include `armeabi-v7a` in `ndk.abiFilters` (or the equivalent modern Android Gradle Plugin ABI filter). Do not add an ARM64-only restriction.

## Android 4.4 constraints

- Android 4.4 is API level 19. The final manifest must declare a minimum SDK compatible with API 19 if KitKat support is required.
- Avoid relying on APIs introduced after API 19 unless guarded by version checks and provided with a fallback.
- Test WebView behavior on the actual vendor image; old Android WebView implementations vary.
- Check TLS/network compatibility against the actual system libraries and firmware.
- Query the installed device's `MediaCodecList` and `MediaCodecInfo` capabilities; do not infer Android codec availability from the SoC datasheet alone.
- Confirm supported codecs, profiles, resolution limits and frame rates on each target box.
- Test runtime behavior with the actual amount of available RAM; keep search results, thumbnails and queue UI memory-bounded.

## Device test matrix

| Test | RK3128 device | Allwinner H3 device |
|---|---|---|
| Install / launch on Android 4.4 | Required | Required |
| Confirm 32-bit ARMv7 process / ABI | Required | Required |
| JNI / optional pitch-library fallback | Required | Required |
| TV search, on-screen keyboard and D-pad | Required | Required |
| Phone search and queue | Required | Required |
| Play, pause, next and seek | Required | Required |
| Hardware video decoder and stability | Required | Required |
| Audio output and pitch processing | Required | Required |
| HDMI output / display routing | Required | Required |
| Reconnect after Wi-Fi interruption | Required | Required |
| Long playback / memory stability | Required | Required |

Each device must pass independently. H3 success does not imply RK3128 success, and RK3128 success does not imply H3 success.

## Current evidence and limits

- The supplied reference APK includes an `armeabi-v7a` native library set, which is relevant to both 32-bit ARMv7 targets.
- The APK also includes `arm64-v8a` libraries, but that does not remove the need for an `armeabi-v7a` build on older 32-bit-only boxes.
- Allwinner's H3 datasheet describes a quad-core Cortex-A7, Mali-400 MP2 graphics, hardware video engine and HDMI/CVBS display interfaces. These are silicon capabilities, not guarantees that every Android vendor firmware exposes the same MediaCodec implementation or Android display topology.
- The reference DEX contains Android media codec and display-related class references. This is a lead for further investigation, not proof that external display behavior works on every device.
- Do not claim RK3128 or H3 support until installation, playback, audio, phone remote and HDMI output have been tested on the respective physical device.

## First physical device evidence: Sunchip ST193\n\nA diagnostic APK has successfully installed and launched on one Sunchip ST193 unit. Android reported Android 4.4.2 / API 19, `armeabi-v7a` primary ABI, 1002 MB total RAM, 1280 × 672 at 60 Hz, one Android display (ID 0), Wi-Fi connected, and 42 codec entries including Allwinner AVC/H.264 and HEVC/H.265 decoder names. This is evidence of installation and system/codec enumeration only. It is not proof of actual video playback, hardware acceleration, HDMI routing, D-pad input, or H3 silicon identity. The reported `sun8i` hardware string is shared by several Allwinner SoCs and must not be used alone to identify H3.\n\nThe D-pad test footer remained at “no key received” in the supplied photos. Remote key delivery is therefore an open test. The exact device observations and test requirements are in [DEVICE_PROFILE_SUNCHIP_ST193.md](DEVICE_PROFILE_SUNCHIP_ST193.md).\n\n## Next engineering tasks

1. Decode the binary manifest and verify `minSdkVersion`, `targetSdkVersion`, version code/name and component declarations from the canonical supplied APK.
2. Inspect DEX call sites for media playback, display selection, HTTP server routes and pitch processing.
3. Identify the original playback pipeline and determine whether the second display is implemented using Presentation, DisplayManager or another mechanism.
4. Design a clean API boundary for playback and display output.
5. Create an Android application module targeting API 19 with mandatory `armeabi-v7a` packaging.
6. Produce a minimal installable test build before implementing the full feature set, then test it on both physical targets.
