# Archived exploratory prototype — not the product baseline

**This folder is not the main Karaoke NPH application. Do not continue feature work here.**

The user has explicitly confirmed that the main project must be developed from the exact original APK:
- File: `VXM-Karaoke-1.4.3-kitkat_01(1).apk`
- SHA-256: `ea17de70810a3c5f4a17e256d97263dc12774f89e9ebd9e6fe95cd890889f8d8`
- Package: `com.vxm.karaoke`

The standalone app in this folder was used only as an exploratory test to verify that pasting a YouTube link and starting playback could work in an embedded WebView on the test TV Box. The user confirmed that direct-link playback worked in prototype 0.1.0.

It is not a replacement for the supplied original APK and does not preserve the original phone remote, pitch processing, scoring/reactions, original search flow or other app-specific features. The prototype build workflow has been removed to avoid further CI use.

Keep this folder only as historical reference for the isolated embedded-player experiment. All future product patches must start from the exact original APK and must be kept separate from the immutable reference binary.
