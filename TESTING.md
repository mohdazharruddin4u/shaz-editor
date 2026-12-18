# SHAZ Editor device acceptance testing
Use two sample clips and one sample audio file, or your own media. Copy them to the phone before importing.
1. Launch on Android 16. Verify SHAZ Editor icon, monochrome home, no permission prompt for all photos.
2. New project → select clip-a.mp4 and clip-b.mp4. Verify duration around 7 seconds, thumbnails, both clips.
3. Play/pause, seek to 1 seconds, split the first clip. Verify 3 clips and total length unchanged.
4. Trim a clip using valid start/end milliseconds; ensure invalid bounds are rejected.
5. Duplicate, reorder, delete, undo, redo. Ensure expected clip count and ordering.
6. Apply each of the 16 Filters presets; test intensity 0%, 50%, 100% and Apply all. Apply brightness/contrast, caption, mute, rotate, 0.5× and 2×. Verify actual preview and export independently. Add two clips, tap their diamond cut marker or Transitions button, test each of the six transitions and multiple durations. Confirm clips under the full duration clamp correctly, apply all, verify selected boundary and preview, then export and inspect frames around cuts. Transitions do not overlap adjacent clips.
7. Import test-audio.m4a. Check soundtrack preview, export audio, and mute behaviour.
8. Change canvas to 9:16; export at 720p. Inspect gallery, play entire H.264/AAC MP4, compare clip order, duration, frame shape, audio/video sync, captions and effects. Share using Android chooser.
9. Export at 1080p and 4K if supported. Cancel one export; confirm progress closes and no gallery junk remains. Test incompatible media/low storage. Test photo duration, photos mixed with video, and silent videos.
10. Rotate phone, background/resume, leave editor and reopen draft; verify edits persisted. Reboot and reopen the same draft. Delete only the draft and confirm originals still exist.
11. Test on Android 10, 13, 15, 16, low-memory hardware, OnePlus and Samsung/Pixel. Test network offline, ad consent, consent denial and test ad displays.
12. Verify the Privacy policy link loads from Settings and contains the correct support email. Verify TalkBack, large text settings, 16:9 and portrait screens. Do not release until critical crashes, exports, and data loss are cleared.

## Automated check
`scripts/test-model.sh`: PASS in development environment (trim/split duration and disk persistence). Filter matrices, intensity, all transition types, settings persistence, boundaries and easing: PASS. Gradle debug/release build: PASS. APK uses the same debug certificate and the new branded package; it installs separately from 0.2.0. Bundletool validation: PASS. Android vital lint: PASS. No connected Android phone/emulator was available for end-to-end UI, playback, export or AdMob verification.

### Public-source checkout

The example media bundle is not shipped in this repository. Substitute your own short MP4 and M4A clips for any fixture names in this guide.
