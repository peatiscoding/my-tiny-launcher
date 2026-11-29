# My Tiny Launcher

A minimal, clean home screen launcher for Sony Bravia 4K TVs running Android 9.

## Features

- Horizontal app row with favorite apps (Netflix, YouTube, Plex, TrueVisions)
- Utility row with quick access to All Apps and Settings
- Randomized gradient backgrounds
- Chromecast/media route status indicator
- Focus-based navigation optimized for TV remotes
- Frosted glass card style with subtle transparency

## Requirements

- JDK 17+
- Android SDK with API 28+
- ADB

## Build & Deploy

Connect your TV over ADB, then:

```sh
./gradlew deploy
```

This builds the debug APK, installs it on the TV, and launches the app.

> `JAVA_HOME` is auto-detected from Homebrew OpenJDK 17 in `gradlew`.

## Tech Stack

- Kotlin
- AndroidX Leanback
- RecyclerView
- MediaRouter (cast detection)
- Min SDK 28, Target SDK 28

## License

Personal project. Use at your own risk.
