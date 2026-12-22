# Hardware test profile — Sunchip ST193

## Evidence source

This record is based on photographs of the screen produced by the separate `Karaoke NPH - Device Check 0.1.0` diagnostic APK on the user's physical TV Box. It records what Android reported; it is not a teardown-based SoC identification or a successful playback certification.

## Reported device information

| Field | Reported value |
|---|---|
| Manufacturer | Sunchip |
| Model | ST193 |
| Device | `dolphin-fvd-p1` |
| Board | `exdroid` |
| Hardware | `sun8i` |
| Android release | 4.4.2 |
| API level | 19 |
| Primary CPU ABI | `armeabi-v7a` |
| Secondary CPU ABI | `armeabi` |
| Expected app process | 32-bit ARM |
| Total RAM reported | 1002 MB |
| Available RAM at capture | 737 MB |
| Low-memory flag | false |
| Default display | ID 0 |
| Display resolution | 1280 × 672 |
| Density | 1.00 |
| Refresh rate | 60.00 Hz |
| Android displays enumerated | 1 (default display only) |
| Network | Connected; Wi-Fi |

## Video codec inventory

The Device Check 0.1.1 screen reported **42 Android codec entries**. Across the supplied photographs, the following decoder names and MIME types are visible:

- Allwinner vendor decoders visible across the supplied photos: MJPEG (`video/jpeg`), MPEG-1 (`video/mpeg1`), MPEG-2 (`video/mpeg2`), MPEG-4 (`video/mp4v-es`), Microsoft MPEG-4 v1/v2 (`video/x-ms-mpeg4v1`, `video/x-ms-mpeg4v2`), DivX (`video/divx`), Xvid (`video/xvid`), H.263/3GPP (`video/3gpp`), FLV1 (`video/flv1`), RVG2 (`video/rv-g2`), WMV1 (`video/wmv1`), WMV2 (`video/wmv2`), VC-1 (`video/wvc1`), VP6 (`video/x-vnd.on2.vp6` and `video/x-vp6`), AVC/H.264 (`video/avc`) and HEVC/H.265 (`video/hevc`).
- Android/Google software decoders: MPEG-4, H.263/3GPP, VP8 and VP9.

The photographed report shows decoder names and MIME types. It does **not** establish supported profiles, maximum resolution/frame rate, hardware acceleration for every format, or successful playback. Those require capability inspection and playback tests on this exact firmware.

The later photographs also directly show RVG2, WMV1, WMV2, VC-1 and two VP6 MIME mappings (`video/x-vnd.on2.vp6` and `video/x-vp6`). The displayed color format is `0x13` for these vendor entries; profile/level is frequently not reported by the firmware. This remains codec enumeration evidence only.

## Interpretation and limits

1. The device is confirmed as an Android 4.4.2 / API 19, 32-bit ARMv7 test target. The app's initial package must retain `minSdk 19` and `armeabi-v7a`.
2. Android reports `sun8i`, but this string alone does not uniquely identify the SoC as H3. The sun8i family includes multiple SoCs (for example A23, A33, H2+, H3, R40 and V3 variants). Do not label this unit “Allwinner H3 confirmed” without a more specific hardware identifier.
3. Android sees one display, ID 0, marked default. HDMI may be the active default output; the diagnostic does not prove or disprove a second physical HDMI output path.
4. Wi-Fi connectivity was true at the time of capture.
5. The D-pad footer still displayed “chua co phim nao duoc nhan” (no key received). Remote-key delivery therefore remains unverified.
6. No YouTube playback, queue operation, pitch processing, phone-remote session or sustained HDMI playback was tested by this diagnostic APK.

## Required next tests on this unit

| Test | Required evidence |
|---|---|
| Remote / D-pad | On-screen key counter changes for Up, Down, Left, Right and OK |
| AVC playback | A known-good H.264 test clip plays with picture and sound |
| HEVC playback | A known-good HEVC test clip plays, or a clear unsupported result is recorded |
| HDMI | Confirm visible picture and sound through the actual HDMI connection |
| Stability | Repeat playback and navigation without crash or persistent black screen |
| Phone remote | Phone can connect over the same Wi-Fi and issue queue/playback commands |

Do not mark the ST193 as a passed playback target until the real media and remote tests above are completed.

## Related project requirements

- [Platform compatibility strategy](PLATFORM_COMPATIBILITY.md)
- [Allwinner H3 target requirements](ALLWINNER_H3_TARGET.md)

The ST193 profile is a separate observed device record. It does not replace the independently required RK3128 and confirmed H3 hardware test profiles.
