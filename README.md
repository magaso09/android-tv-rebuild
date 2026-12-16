# Android TV Rebuild

A clean-room, independent Android TV and phone UI prototype inspired by the publicly described streaming-interface concepts in `husnainahmedrana/pov-rajput-android-tv`.

This project does **not** copy or vendor source code, branding, artwork, catalogs, API keys or proprietary assets from the target repository. It is an original sample implementation built with:

- Kotlin
- Jetpack Compose
- Android TV Material
- AndroidX Media3
- Android SDK 35

## Scope

The current version provides:

- Android TV Leanback launcher support
- D-pad focus and selection
- A cinematic home layout
- Featured-title and catalog-card sections
- Remote-friendly navigation
- A project scaffold ready for a real media backend

The sample intentionally contains no unlicensed third-party media, torrent, debrid or IPTV integration.

## Build

Requires JDK 17, Android SDK 35 and Gradle.

```sh
./gradlew assembleDebug
```

Install on a connected TV or emulator:

```sh
./gradlew installDebug
```
