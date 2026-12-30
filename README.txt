MOUSSAID 8K ULTRA - 100% Native Kotlin + Jetpack Compose (vNATIVE1 / versionCode 16)
====================================================================================
- Zero WebView, zero external web URLs, zero Google Play Services required.
- Android 8.0 (API 26) to Android 15/17 (compileSdk 35, targetSdk 35), universal APK.
- Landscape TV / Android Box + Portrait & Landscape Phone / Tablet + overscan safeDrawing.
- Low-RAM (1GB/2GB) image cache (RGB_565, 320px downsample, max 4 concurrent, 2 MB stream cap).
- Frame-0 horizontal gold logo -> <=450ms Splash -> Playlist screen (opens offline).
- Built-in light Media3 ExoPlayer with lifecycle pause/resume, fast zapping, auto-reconnect,
  TS<->HLS failover & live subtitle styling.

Static Review Fixes Included:
- Theme.kt: Removed duplicate .focusable() before .clickable(); added 2 MB cap on image downloads.
- CatalogScreen.kt: Fixed TV D-pad double focus stops; indexed lazy keys to avoid duplicate-key
  crashes; bumped top bar (64dp) and search box (52dp) heights to prevent clipping.
- PlayerScreen.kt: Added LifecycleEventObserver pause/resume; replaced Key.Info with
  KEYCODE_INFO + added Key.NumPadEnter; synced subtitleView visibility with subtitle toggle.
- XtreamClient.kt: Precompiled regexes, safe getOrNull(1), errorStream closing, JSON prefix check,
  and guarded "null" string IDs.
- app/build.gradle: Updated archivesName to base { archivesName = ... } and added explicit
  androidx.annotation:annotation:1.8.0 dependency.

Gradle Wrapper Included:
- gradlew (executable 0755), gradlew.bat
- gradle/wrapper/gradle-wrapper.properties (Gradle 8.7)
- gradle/wrapper/gradle-wrapper.jar (official Gradle v8.7.0 wrapper JAR)

Build APK with GitHub Actions (No Local Android Studio Required):
1. Extract this ZIP and push its contents to a GitHub repository (branch main or master).
2. Open the repository Actions tab -> "Build Android Debug APK" runs automatically (or click
   "Run workflow").
3. Uses JDK 17 + Android SDK 35 + ./gradlew assembleDebug --no-daemon.
4. Download the generated APK from the workflow Artifacts section
   (MOUSSAID_8K_ULTRA_vNATIVE1-debug-apk).

Build in Android Studio:
1. Extract this ZIP and open MOUSSAID_8K_ULTRA_Native in Android Studio.
2. Wait for Gradle sync, then click Build > Build Bundle(s) / APK(s) > Build APK(s).
