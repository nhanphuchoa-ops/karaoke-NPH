# Karaoke NPH — implementation plan based on the original APK

## Decision

Karaoke NPH will be developed by modifying/reconstructing the supplied APK's behavior, not by replacing it with an unrelated karaoke application. The original APK remains immutable and is retained at the repository root as the reference binary.

## What we will preserve

The packaged phone remote demonstrates these existing user-facing capabilities:

- Current song and playback timeline.
- Search and add to waiting queue.
- Play a queued song immediately, prioritize it, or remove it.
- Pause/resume, next and seek.
- Tone adjustment.
- Audience reaction buttons and scoring.
- Direct video-link addition.
- Token-based phone-to-TV connection and disconnect/reconnect.

No feature is to be removed just because it is inconvenient to reimplement. Where the original behavior cannot yet be recovered, mark it as unknown and investigate rather than silently omitting it.

## Proposed reconstruction layers

### 1. Original application shell
Recover the original manifest, launcher/activity/service declarations, resources, assets and dependency metadata. Preserve package/component behavior where licensing and technical constraints allow.

### 2. Playback engine
Trace the embedded Media3 1.4.1 usage and reproduce its source selection, player lifecycle, audio processing, buffering and error handling. Verify Android 4.4 API compatibility before reusing any dependency version.

### 3. Display routing
Trace DisplayManager and presentation-related call sites. Separate display discovery from video-surface attachment so the primary display and HDMI secondary display can be tested independently.

### 4. Local control server
Reconstruct the actual server routes, port, bind address, token generation/validation and state model from DEX. The remote HTML is the client-side contract only; it is not sufficient evidence of server implementation details.

### 5. User interface and assets
Retain the original remote HTML and app resources as reference. Changes should be additive and should not break the phone remote or TV interface.

## Hardware compatibility policy

- First target: Android 4.4 / API 19 on 32-bit ARMv7.
- Devices: Rockchip RK3128 and Allwinner H3.
- Do not assume that two devices with ARMv7 CPUs expose the same hardware decoder, HDMI display behavior, TLS provider or vendor firmware APIs.
- Use runtime capability detection and fallback behavior instead of hard-coded SoC assumptions.
- Test playback, audio, HDMI output, phone remote and long-duration stability on each physical target.

## Work sequence

1. Static recovery: manifest, resources, DEX classes and native library inventory.
2. Behavior tracing: player, display, server and queue.
3. Reproducible source project: document toolchain and dependency versions.
4. Minimal validation build: install and launch on API 19 before adding features.
5. Feature-by-feature parity tests against the original APK.
6. Hardware tests on RK3128 and H3.
7. Only then create a release APK.

## Current limitations

The current analysis environment has the original APK and extracted DEX/assets, but does not currently have JADX or apktool installed. Therefore full Java source reconstruction and decoded manifest inspection have not yet been performed. The next code-recovery step requires a compatible decompiler/toolchain. No claim is made that a new APK can be built at this stage.
