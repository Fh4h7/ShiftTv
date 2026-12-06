# ShiftTV (phase 1)

Android TV / Google TV IPTV player: Kotlin, Jetpack Compose, Media3 (ExoPlayer).

Phase 1 has: M3U links, Xtream login (domain / user / password), group list, search,
a live player with remote control (Up/Down = previous/next channel, CH+/CH-, OK = info, Back = list).

## Build the APK with GitHub Actions
1. Create a new GitHub repository and upload everything in this folder (keep the `.github` folder).
2. Push to `main`. The "Build APK" workflow runs by itself (or run it from the Actions tab).
3. Open the finished run and download the `ShiftTV-debug-apk` artifact. Unzip it to get `app-debug.apk`.
4. Install on the TV from a USB drive, or with `adb install -r app-debug.apk`.

If the build fails, open the failed run and send the log of the "Build debug APK" step.
