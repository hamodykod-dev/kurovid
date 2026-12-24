# KUROVID

A sleek, **AMOLED Black** Android video player inspired by YouTube's UI/UX and powered by **AndroidX Media3 (ExoPlayer 1.5.1)** + **Jetpack Compose**.

## Key Features
- **True OLED Black UI (`#000000`)** with customizable accent colors (`Crimson Red`, `Pure White`, `Cyber Cyan`, `Cinema Amber`, `Neon Rose`).
- **YouTube-Style Watch Experience**: 16:9 edge-to-edge portrait watch page with action pills bar and Up Next queue, seamless landscape fullscreen, and swipeable docked Mini-Player.
- **Interactive Seekbar**: Expanding scrubber thumb, live preview frame thumbnails (local videos), buffered progress, and timestamp bookmark markers.
- **Power Touch Gestures**:
  - Double-tap left/right with accumulating seek ripple (`5s`–`30s`)
  - Double-tap center to play/pause
  - Long-press anywhere for instant `2x` speed boost
  - Vertical swipe left/right halves for brightness & volume HUD (+ loudness boost up to `200%`)
  - Horizontal swipe for precision scrubbing
  - Pinch-to-zoom toggle (`Fit` / `Zoom`)
  - Screen lock mode
- **Full Track & Format Support**: Local videos (`MP4`, `MKV`, `WebM`, `MOV`, etc.) + direct network streams (`HLS .m3u8`, `DASH .mpd`, progressive HTTP/HTTPS) with custom `User-Agent` / `Referer` headers.
- **Subtitles**: Embedded + external `.srt`, `.vtt`, `.ass`/`.ssa` picker with timing sync delay (`-5s` to `+5s`) and live style preview.
- **Background Playback & PiP**: `MediaSessionService` notification controls, lock screen controls, and automatic Picture-in-Picture.
- **Bilingual**: Full **English** & **Arabic (RTL)** support.
- **Library & Organization**: Home feed with YouTube filter chips, Continue Watching carousel, Folders browser, Watch History, Favorites, Custom Playlists, and Timestamp Bookmarks.

## Build
Requires JDK 17+, Android SDK 35, and Gradle 8.8+.

```bash
gradle testDebugUnitTest --no-daemon
gradle assembleRelease --no-daemon
```
