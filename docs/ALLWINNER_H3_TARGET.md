# Allwinner H3 target profile

## Support commitment

Allwinner H3 is a first-class target for Karaoke NPH, alongside Rockchip RK3128. It is not an optional or secondary target.

The first TV-box build must support:
- Android 4.4 / API 19 where that is the installed OS.
- 32-bit ARMv7-A application processes.
- The mandatory `armeabi-v7a` ABI.
- TV remote/D-pad operation, YouTube search, queue controls, playback, tone processing and phone remote control.
- HDMI output on the device's active Android display, with separate-display routing tested when the firmware exposes a distinct HDMI Display.

## Hardware facts and software implications

The Allwinner H3 datasheet describes a quad-core Cortex-A7 processor, Mali-400 MP2 graphics, a hardware video engine, and HDMI/CVBS display interfaces. Cortex-A7 is an ARMv7-A 32-bit CPU. These facts justify the 32-bit application target; they do not guarantee that every H3 Android image exposes the same codecs, display IDs or vendor media APIs.

Implementation rules:
1. Include `armeabi-v7a` in the Android package. Do not produce an ARM64-only APK.
2. Use Java/framework APIs available on API 19. Guard newer platform calls and provide KitKat-compatible fallback behavior.
3. Use Android `MediaCodecList` / codec capability queries at runtime; select only a decoder and profile actually exposed by the installed firmware.
4. Keep hardware video decoding as the preferred path, but provide a clear unsupported-codec/error path. Do not assume a processor datasheet decoder is necessarily wired into Android MediaCodec by every vendor ROM.
5. Keep pitch processing optional. If the native ARMv7 pitch library cannot load or initialize on a particular firmware, retain the safe Java/player-parameter fallback instead of crashing at launch.
6. Keep HDMI routing independent from the player UI. On some firmware HDMI is the default display; on others it may be exposed as a distinct display. Detect the actual Android display topology at runtime.
7. Keep TV UI/search/queue and phone remote/network control independent from SoC-specific media code.
8. Do not require Google Play Services or 64-bit native code for the H3 first build.

## Required H3 device validation

Record the exact TV box board, Android build fingerprint/version, RAM, screen resolution and firmware before testing. Run this checklist on an actual H3 device:

| Test | Pass condition |
|---|---|
| APK install | Installs and launches on the actual Android version; Android 4.4/API 19 must work where present. |
| ABI | App process runs as 32-bit ARM and all required JNI libraries load; optional native failure has a safe fallback. |
| TV UI | Search field, on-screen keyboard, D-pad focus and queue actions remain usable from a TV remote. |
| YouTube search | Search result cards render; direct links and API fallback handle errors safely. |
| Queue | Add, play-now, prioritize, delete and advance preserve entry identity even for duplicate videos. |
| Video decoder | Actual device `MediaCodecList` exposes the selected decoder; supported formats/resolutions play without black screen or persistent frame drops. |
| Audio / tone | Sound is routed correctly; pitch/tone works or uses a safe fallback. |
| HDMI | Video is visible on HDMI; record whether Android treats HDMI as default display or a separate display. |
| Phone remote | Phone connects over the same LAN and can search, queue, pause, next and seek. |
| Network recovery | Remote reconnects after Wi-Fi interruption without losing the current queue unexpectedly. |
| Stability | Long playback does not cause crashes, memory growth or thermal instability. |

Repeat the same matrix on RK3128 separately. Passing H3 does not imply RK3128 passed, and vice versa.

## Hardware test report template

For each physical device, record:

- SoC and board revision:
- Android version / API:
- Build fingerprint / firmware:
- RAM:
- Display resolution and refresh rate:
- ABI reported by the device:
- Available video decoder names and MIME types:
- HDMI display IDs / default display:
- Native pitch library load result:
- Test date and pass/fail notes:

## Evidence and limitations

The H3 CPU, GPU, video-engine and display interface descriptions are from the Allwinner H3 datasheet. A third-party H3/H5 platform overview independently describes H3 as four 32-bit Cortex-A7 cores / ARMv7-A. These hardware specifications are not a substitute for testing the particular Android firmware.

References:
- [Allwinner H3 datasheet, FriendlyElec copy](https://wiki.friendlyelec.com/wiki/images/4/4b/Allwinner_H3_Datasheet_V1.2.pdf)
- [H3/H5 platform overview](https://sbcwiki.com/docs/soc-manufacturers/allwinner/h3-h5/)

No H3 physical-device install, playback or HDMI test has been completed by this repository yet. Support is a build and validation requirement, not a claim of already verified device compatibility.
