# Playback and external-display investigation

## Confirmed from DEX string/class references

The APK's primary DEX contains references to:

- AndroidX Media3 ExoPlayer classes, including `androidx.media3.exoplayer.ExoPlayer`.
- Media3/ExoPlayer codec renderer and media codec utility classes.
- Android `MediaCodec`, `MediaCodecList`, `MediaCodecInfo` and codec capability classes.
- Android `DisplayManager` and `DisplayManager.DisplayListener`.
- Android `SurfaceView` and `GLSurfaceView`.
- Java `ServerSocket` and TLS server socket classes.
- YouTube URL/client parsing strings and YouTube InnerTube-related messages.

These are static DEX string/class references. They confirm that these APIs/libraries are present in the compiled app, but do not alone prove which code path is used at runtime or that external-display playback succeeds.

## Engineering implications

### Playback
The presence of Media3/ExoPlayer suggests the original application uses a Media3-based playback pipeline or embeds related code. The implementation should inspect the actual class call sites and dependency versions before selecting a replacement. Do not assume the newest Media3 release is suitable for Android 4.4; choose a version whose documented minimum API supports API 19, or use an Android platform fallback.

### Hardware decoding
The presence of MediaCodec APIs suggests hardware codec discovery/decoding is relevant. Runtime checks must query available decoders and supported formats on each box. RK3128 and Allwinner H3 firmware can expose different codec capabilities even when both use 32-bit ARM.

### External display
The presence of DisplayManager and SurfaceView suggests display enumeration and surface-based video output are relevant investigation targets. The next step is to locate call sites and determine whether the app creates a Presentation, selects a secondary Display, or routes video through another surface. Do not treat class references as proof that HDMI output works.

### Local remote server
ServerSocket and TLS server socket references are consistent with a local network service. The exact server implementation, port, authentication checks and request handlers must be recovered from DEX before reproducing them.

## Next static-analysis steps

1. Decode the APK manifest and record SDK levels and activity declarations.
2. Decompile both DEX files with a compatible JADX release.
3. Search decompiled code for `DisplayManager`, `Presentation`, `Media3`, `MediaCodec`, `ServerSocket`, and the remote endpoint strings.
4. Trace the activity/service lifecycle and identify the actual playback and remote-server owners.
5. Compare findings with device logs from one RK3128 and one H3 device.

## Evidence boundary

This note records class and string references observed in the compiled DEX. It deliberately distinguishes those references from runtime behavior that still requires decompilation or physical-device tests.
