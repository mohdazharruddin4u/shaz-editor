# SHAZ Editor — Android Video Editor
Version 0.2.1 • Closed-test release candidate • Native Android (Java + Android Media3)

SHAZ Editor is an original video editing project, with independently designed monochrome visual identity and its own geometric SHAZ icon. It is not affiliated with any other video editor.

## Implemented
- Start a project from videos and photos using Android's system document picker; add media later.
- Local editable drafts with project names, persisted URI access, save/reopen/rename/delete.
- Sequential clip timeline with thumbnail previews, scrubbing, selected clip and music track.
- Trim in milliseconds, split at playhead, duplicate, reorder, delete; photos have editable duration.
- Playback, per-clip rotation, mirror, mute, speed, brightness/contrast, 16 colour presets with adjustable intensity and apply-to-all and a static clip caption.
- Dedicated Filters panel featuring live thumbnail swatches; filter matrices also applied to video preview and export.
- Dedicated Transitions panel and tappable timeline cut markers: Dip to Black, Dip to White, Zoom In, Zoom Out, Slide Left, Slide Right, and Cut. Select 0.2–1.6 seconds, apply to one or all boundaries, preview through cut. Transitions are non-overlap dip/zoom/slide effects, not a two-clip cross-dissolve; transition spans clamp to short clips.
- Original, 9:16, 16:9, 1:1 and 4:5 canvases; audio import, looping soundtrack, removal.
- Undo/redo (30 in-session snapshots); Media3 Transformer composition export to MP4 H.264/AAC, gallery saving and Android sharing.
- Select 480p/720p/1080p/2160p short-side export; actual resolution and support depend on source and device codec limits.
- AdMob home-screen banner and Google UMP consent integration. Test IDs are used by default; test ads do not earn money.

## Build and install on Mac
1. Install Android Studio and open this folder as a project.
2. In Android Studio's SDK Manager install Android SDK Platform 36, Android SDK Build-Tools 36, and Platform-Tools. Sync Gradle. JDK 17+ and Gradle 8.13 are required. Internet is needed to download dependencies.
3. For a debug APK: Android Studio > Build > Build APK(s), or run:
   ```sh
   ./gradlew :app:assembleDebug
   ```
4. APK path: `app/build/outputs/apk/debug/app-debug.apk`. Install via USB debugging and adb, or transfer the APK to the phone and grant installation permission for your file manager.
5. Optional automated build/install: `./scripts/build-mac.sh --install`.
6. Create an unsigned release bundle with `./gradlew :app:bundleRelease`. For production, use Android Studio's Generate Signed Bundle/APK workflow to sign an Android App Bundle using **your own upload key**, and retain that key securely. Do not publish the debug APK.

The branded application ID is `com.shazeditor.mobile`. This differs from the earlier development package, so 0.2.1 installs separately and previous drafts do not automatically transfer. Confirm package and SHAZ Editor trademark/name availability in Play Console before the first submission. The app links to the public privacy policy at https://shaz-editor-privacy.neathoopoe32.chatgpt.site.

## Ads
- Default AdMob app ID and banner are Google's published test identifiers. Keep them for development. Advertising revenue is not enabled.
- For real monetization, create the real app and banner unit in your own AdMob account and set these Gradle properties in your private user Gradle properties file or your CI environment:
  ```properties
  cutcapAdMobAppId=ca-app-pub-YOUR_PUBLISHER~YOUR_APP
  cutcapBannerId=ca-app-pub-YOUR_PUBLISHER/YOUR_BANNER
  ```
  Run `./gradlew :app:assembleRelease` or `bundleRelease` with release signing configured.
- Configure consent/privacy messaging in AdMob and verify region-specific consent behaviour. Use test devices with live IDs during pre-release testing. Never click on your own ads.
- Ads are requested only when the UMP SDK allows it; banner is on the draft/home screen, not the editing controls.

## Tests and known limitations
Run the standalone model test using `./scripts/test-model.sh` with JDK and internet access. It verifies trimmed duration, split duration, duplicate state, JSON round trip, and saved file round trip.
Use your own non-sensitive MP4 and M4A clips for local QA. The development media bundle is not included.

The app is an early development version, not a production-ready full editor. The debug APK and unsigned AAB were built with Gradle and validated; the current APK uses the same development signing certificate, package com.shazeditor.mobile and version code 3. Model tests verify filter strength, transition settings, easing and disk persistence. The release bundle passed bundletool validation and vital lint checks. Physical Android device, hardware encoding and ad-serving behaviour still require real-device testing. The editor uses a single sequential video/photo track plus background audio. Text is static per clip; image preview effects may differ from the exported effect. Preview plays the selected clip, then advances through subsequent clips; it is not a full multi-layer composition preview. Very large media and 4K encoding may be constrained by device memory/codec support. Output currently has no selectable FPS control. Background export, visual trim handles, keyframes, true overlapping cross-dissolves, picture-in-picture, timed multi-layer overlays, waveform editing, stickers, templates, AI captions, text-to-speech and background removal still require implementation. Do not advertise these as shipped.

## Next milestones
- 0.2: SHAZ rebrand, filter preset gallery and intensity, six animated cut-boundary transitions.
- 0.3: visual drag handles, scalable timeline, precise touch gestures, true overlapping cross-dissolves, adjustable audio volume and fades, proper error handling and lifecycle robustness, complete composition preview.
- 0.4: draggable timed captions, overlay layers, picture-in-picture, motion keyframes, audio extraction, waveform and voice recording.
- 0.5: reusable original templates, on-device or consented cloud speech recognition, background-removal inference, selected frame-rate/bitrate and hardware export diagnostics.
- 1.0: thorough device QA, accessibility, localisation, media/storage lifecycle tests, privacy policy and Play listing, closed testing, signed AAB, release and monitoring.

See TESTING.md and RELEASE.md for the launch checklist.

## Branding
The original black-and-white geometric S logo is supplied in `branding/`: white-on-black wordmark, black-on-white wordmark and square app icon. The Android launcher uses the matching vector. No third-party editor logo or screen artwork is included.

## Downloads and support

- [Download the Android beta](https://shaz-editor.neathoopoe32.chatgpt.site) or visit [GitHub Releases](https://github.com/mohdazharruddin4u/shaz-editor/releases).
- [File a bug](https://github.com/mohdazharruddin4u/shaz-editor/issues). Include Android version, phone model, and reproduction steps, but not private media or personal data.
- [Privacy policy](https://shaz-editor-privacy.neathoopoe32.chatgpt.site).

## License

Original application source is available under the [MIT License](LICENSE). Third-party build tooling and dependencies retain their own licenses; see [THIRD_PARTY.md](THIRD_PARTY.md). SHAZ names and branding are not licensed for use as trademarks.
