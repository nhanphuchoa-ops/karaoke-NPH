# Playback and external-display investigation

## Confirmed from decompiled output

The canonical reference DEX contains:

- AndroidX Media3 ExoPlayer 1.4.1 classes and codec renderer utilities.
- Android MediaCodec, MediaCodecList and MediaCodecInfo code.
- DisplayManager and DisplayManager.DisplayListener references.
- SurfaceView and GLSurfaceView rendering components.
- Native pitch-processing libraries for armeabi-v7a and arm64-v8a.

The manifest decoded from the canonical user-supplied APK (SHA-256 `ea17de70810a3c5f4a17e256d97263dc12774f89e9ebd9e6fe95cd890889f8d8`) reports package `com.vxm.karaoke`, version `1.5.0` / versionCode `115`, minSdk 19, targetSdk 34 and compileSdk 34. The filename itself says `1.4.3-kitkat`; do not treat that as the manifest version. See [CANONICAL_REFERENCE_APK.md](CANONICAL_REFERENCE_APK.md).

## Playback pipeline

The main activity creates the player wrapper `com.vxm.karaoke.b`. That wrapper constructs the Media3/ExoPlayer instance, creates a player view, disables the built-in controls and attaches the player. The app's pitch processor loads the `karaokepitch` native library; the Java path also adjusts the playback parameters as a fallback.

The explicit log marker is `AndroidXMedia3/1.4.1`. The app's native library set includes both 32-bit ARM and 64-bit ARM builds. This is evidence of packaged support for both ABIs, not proof of hardware decoder behavior on each vendor firmware.

## External display finding

The decompiled call sites narrow down the meaning of the display APIs:

- `O.x` owns an ExoPlayer video-frame-release helper and gets `DisplayManager.getDisplay(0)`.
- `O.v` implements `DisplayManager.DisplayListener`. Its `onDisplayChanged` refreshes timing data only when the changed ID is 0.
- `O.v.onDisplayAdded` and `O.v.onDisplayRemoved` are empty.
- `O.s` registers that listener and initializes it with display 0.
- `M.h` queries the default display's size and dimensions for media track parameters.
- No application-level calls to `Presentation`, `DisplayManager.getDisplays()`, `createVirtualDisplay()` or `MediaRouter` were found in the available JADX source.

The located DisplayManager code is therefore consistent with default-display refresh-rate/frame-release management for ExoPlayer. It is **not evidence of a second-display video-routing implementation**. SurfaceView and GLSurfaceView references belong to video rendering components and do not alone establish that the app chooses an HDMI secondary display.

JADX reported 24 decompilation errors, so the absence of these call sites in the recovered Java output is not absolute proof that no such code exists anywhere in the original DEX. The Smali tree should be searched again before finalizing that conclusion.

## Engineering implication

If the device exposes an external HDMI display as a distinct Android Display and the requirement is to show video on that secondary display, the reconstructed app likely needs an explicit display-selection and presentation/surface attachment layer. Keep the phone/control UI separate from the video output, and test the Android display IDs and firmware behavior on each physical box.

Do not assume RK3128 and Allwinner H3 expose HDMI in the same way. Some TV boxes expose HDMI as the default display, while other dual-display environments expose a distinct display ID; this must be measured on the actual device.

## Device validation

For each target box, record:
- `DisplayManager.getDisplays()` output and display IDs.
- Which display ID corresponds to HDMI.
- Supported resolution and refresh rates.
- Whether the video decoder can attach a Surface created for the HDMI display.
- Whether audio remains routed correctly while the phone remote controls playback.

No claim of working second-screen output should be made until tested on RK3128 and H3 hardware.
