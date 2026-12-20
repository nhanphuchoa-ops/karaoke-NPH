# Android and TV-box compatibility strategy

## Target platforms

| Target | CPU family | Initial target |
|---|---|---|
| Rockchip RK3128 | 32-bit ARM Cortex-A7 class; ARMv7 | Android 4.4 KitKat TV boxes |
| Allwinner H3 | 32-bit ARM Cortex-A7; ARMv7 | Android 4.4 KitKat TV boxes |

Exact Android build, vendor firmware, RAM and hardware decoder capabilities vary by device. A chip name alone is not enough to guarantee compatibility.

## Build strategy

1. Use a 32-bit ARM-compatible application baseline for the first TV-box build.
2. Keep the core queue, network protocol and UI independent from vendor-specific playback code.
3. Use Android platform media APIs supported by the device firmware, with runtime capability checks.
4. Avoid making Rockchip- or Allwinner-specific native libraries mandatory.
5. Keep optional hardware-specific optimizations behind capability detection and fallback paths.
6. Test TV playback and secondary-display output separately on real hardware.

## Android 4.4 constraints

- Android 4.4 is API level 19. The final manifest must declare a minimum SDK compatible with API 19 if KitKat support is required.
- Avoid relying on APIs introduced after API 19 unless guarded by version checks and provided with a fallback.
- Test WebView behavior on the actual vendor image; old Android WebView implementations vary.
- Check TLS/network compatibility against the actual system libraries and firmware.
- Confirm media decoder support, supported codecs, resolution limits and frame rates on each target box.

## Device test matrix

| Test | RK3128 device | Allwinner H3 device |
|---|---|---|
| Install / launch on Android 4.4 | Required | Required |
| Search and queue from phone | Required | Required |
| Play, pause, next and seek | Required | Required |
| Audio output and pitch processing | Required | Required |
| Video decode stability | Required | Required |
| HDMI / second-screen output | Required | Required |
| Reconnect after Wi-Fi interruption | Required | Required |
| Long playback / memory stability | Required | Required |

## Current evidence and limits

- The reference APK includes an `armeabi-v7a` native library set, which is relevant to 32-bit ARM devices.
- The APK also includes `arm64-v8a` libraries, but that does not remove the need for a 32-bit build on older 32-bit-only boxes.
- The reference DEX contains Android media codec and display-related class references. This is a lead for further investigation, not proof that external display behavior works on every device.
- Do not claim RK3128 or H3 support until installation, playback, audio and HDMI output have been tested on physical devices.

## Next engineering tasks

1. Decode the binary manifest and verify `minSdkVersion`, `targetSdkVersion`, package and activity declarations.
2. Inspect DEX call sites for media playback, display selection, HTTP server routes and pitch processing.
3. Identify the original playback pipeline and determine whether the second display is implemented using Presentation, DisplayManager or another mechanism.
4. Design a clean API boundary for playback and display output.
5. Produce a minimal installable test build before implementing the full feature set.
