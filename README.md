# MediaBook (Android Native)

A 100% free, offline-first Link Notebook & Auto-Media Player app built with **Kotlin + Jetpack Compose + Room DB + Media3/ExoPlayer + Coil Video + Jsoup**.

## Features
- **Chrome Direct Share (`ACTION_SEND`)**: Share any link from Chrome or any app straight into MediaBook.
- **Auto-Sort Engine**: Automatically classifies `MP4/MKV/M3U8` (Video), `MP3/WAV/M4A` (Audio), `JPG/PNG/WEBP` (Images), `PDF`, and `Web` links using URL extensions and HTTP `HEAD` `Content-Type` detection.
- **Auto Title & Thumbnail**: Scrapes `og:title` / `<title>` and `og:image` with Jsoup for web links, and extracts video frame thumbnails for direct `.mp4` links via Coil Video.
- **2 / 5 Column Thumbnail Grid**: Portrait default 2-column grid with a 1-tap toggle to 5-column compact grid (and automatic 5-column grid in landscape).
- **Advanced In-App Video Player (Media3 / ExoPlayer)**:
  - Left-side vertical swipe: Brightness control
  - Right-side vertical swipe: Volume control
  - Double-tap left/right: `-10s` / `+10s` seek
  - Playback speed selector (`0.5x` - `2.0x`)
  - Aspect ratio toggle (`Fit`, `Fill`, `Zoom`)
  - Screen Lock, Repeat/Loop, Fullscreen Landscape, Next/Prev playlist
- **Built-in Viewers**: Mini audio player bar, pinch-to-zoom image viewer, native `PdfRenderer` PDF reader, and WebView.
- **Free JSON Backup & Restore**: Export/import all links anytime without a server or storage permissions.

## Build APK via GitHub Actions (Free)
Push this project to GitHub (`main` branch). The workflow `.github/workflows/build-apk.yml` builds `app-debug.apk` automatically and uploads it under **Actions → Artifacts**.
