# Karaoke NPH — Device Check APK

This is a small, separate diagnostic APK for the first hardware test on Android 4.4/API 19 TV boxes. Its package ID is `com.vxm.karaoke.devicecheck`, so it can be installed beside the original application without replacing it.

## What it checks

- Android release and API level, board/model and CPU ABI.
- Available RAM.
- Default display resolution and refresh rate.
- Android display enumeration (to help identify whether HDMI appears as a separate display).
- Video decoder names, MIME types, advertised profile/level values and color formats exposed through Android `MediaCodecList` (where the vendor firmware reports them).
- Active network state.
- TV remote D-pad key delivery captured at the Activity dispatch level before child views can consume navigation keys.

## What it does not do

This diagnostic is not the Karaoke NPH application and does not play YouTube videos, implement the karaoke queue, pitch processing or the phone remote. It does not include the original app's JNI libraries. It is intended to collect hardware/firmware facts before the full app is reconstructed and built.

## Build target

- minSdk 19 (Android 4.4)
- targetSdk 28
- Java 8 source compatibility
- No external runtime libraries
- Debug-signed APK from GitHub Actions; current diagnostic build is 0.1.1

The first photographed physical test is a Sunchip ST193 running Android 4.4.2 / API 19. Its observed configuration and open tests are recorded in `../docs/DEVICE_PROFILE_SUNCHIP_ST193.md`. Install on the RK3128 and a separately confirmed Allwinner H3 box independently. Open the app, select “KIEM TRA LAI”, then take a photo of the diagnostic screen and share it with the development team. Please include the box label/model and Android version if visible.
