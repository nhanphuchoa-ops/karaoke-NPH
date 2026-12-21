# Android 4.4 / API 19 Media3 compatibility decision

## Decision

Keep the playback dependency family aligned to the original reference application's Media3 1.4.1 unless a later release is proven compatible by its published minimum SDK and a device test. Do not upgrade the API 19 build to Media3 1.5.0 or later as a routine dependency update.

## Evidence from the official Media3 release notes

- Media3 1.3.0 (released March 6, 2024) explicitly raised the Common library's minSdk to 19 (Android KitKat).
- Media3 1.4.1 was released August 27, 2024 and is the playback version identified in the reference APK.
- Media3 1.5.0 (released November 27, 2024) explicitly raised minSdk to 21 (Android Lollipop).

Official release notes: https://developer.android.com/jetpack/androidx/releases/media3

This establishes why 1.4.1 is the compatibility-preserving starting point for API 19, while 1.5.0+ must not be used in the KitKat variant without a separate compatible playback implementation. It does not by itself prove every transitive dependency, manifest merge, or runtime playback path works on every vendor firmware.

## Build checks required

1. Set the TV-box variant's minSdk to 19 and retain 32-bit ARM support via `armeabi-v7a`.
2. Pin Media3 modules to the same 1.4.1 version; do not allow mixed Media3 artifact versions.
3. Run Gradle's dependency and manifest checks, including `checkDebugAarMetadata` where supported, and inspect the merged manifest for an effective minimum SDK above 19.
4. Inspect the resolved dependency graph for transitive AndroidX artifacts whose minimum SDK exceeds 19.
5. Build the APK and verify its manifest, DEX, native ABI contents, and signature before sharing it.
6. Test actual playback, seeking, audio output, pitch fallback and HDMI output on both RK3128 and Allwinner H3 devices. A successful build is not hardware validation.

## Scope and limitations

This is a dependency-selection guardrail, not a claim that the full Karaoke NPH Android app currently builds. The repository still needs a reproducible Android Gradle project and a complete source reconstruction from the exact supplied reference APK. The user's original APK remains immutable; the different repository APK must not be substituted silently.
