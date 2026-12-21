# Karaoke NPH — Device Check APK

This is a small, separate diagnostic APK for the first hardware test on Android 4.4/API 19 TV boxes. Its package ID is `com.vxm.karaoke.devicecheck`, so it can be installed beside the original application without replacing it.

## What it checks

- Android release and API level, board/model and CPU ABI.
- Available RAM.
- Default display resolution and refresh rate.
- Android display enumeration (to help identify whether HDMI appears as a separate display).
- Video decoder names and MIME types exposed through Android `MediaCodecList`.
- Active network state.
- Basic D-pad key delivery.

## What it does not do

This diagnostic is not the Karaoke NPH application and does not play YouTube videos, implement the karaoke queue, pitch processing or the phone remote. It does not include the original app's JNI libraries. It is intended to collect hardware/firmware facts before the full app is reconstructed and built.

## Build target

- minSdk 19 (Android 4.4)
- targetSdk 28
- Java 8 source compatibility
- No external runtime libraries
- Debug-signed APK from GitHub Actions

Install on the RK3128 and Allwinner H3 boxes independently. Open the app, select “KIEM TRA LAI”, then take a photo of the diagnostic screen and share it with the development team. Please include the box label/model and Android version if visible.
