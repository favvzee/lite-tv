# LITE TV

Standalone lightweight Android TV launcher built in Kotlin with a minimal fullscreen Apple tvOS-inspired dark interface, adaptive static artwork, and smooth D-pad navigation.

## Features

- Stacked **Pinned**, **Recently Used**, and **All Apps** rows with automatic focus wrap-around over a full-bleed scenic backdrop with bottom shadow scrim (`bg_home_scrim`)
- In-launcher **search** with optional speech recognition (when the device provides it)
- Sorting modes: **Manual**, **Most Used** (`FREQUENT`), **A–Z**, and **Recently Used**
- Quick settings: adaptive artwork, ambient focus tint, accent color, screen margins (overscan), clock visibility, date visibility, 24-hour format, prayer city/method/offset & screensaver settings, Live TV app picker, default-launcher shortcut, hidden-app restore, clear recent history, and full reset
- **Prayer Times Screensaver** (`PrayerDreamService`): dedicated twilight mosque backdrop (`bg_dream_prayer`), offline astronomical prayer schedule (38 Indonesian cities across WIB/WITA/WIT, Kemenag RI / Muhammadiyah / MWL methods, ±5 min offset), Hijri date, countdown to next prayer, pixel-shift burn-in protection, and ambient glow
- App actions: open, pin/unpin, reorder, hide (with confirmation), system app info, and uninstall for non-system apps
- Loading, empty, error, and retry states plus edge-case back navigation
- English and Indonesian (`values-in`) UI strings

## Screenshots

- [Home (Alpine Dusk)](docs/screenshots/home-alpine.png) · [Home (Midnight Sapphire)](docs/screenshots/home-midnight.png)
- [Prayer Times Screensaver](docs/screenshots/screensaver-prayer-times.jpg)
- [Quick Settings](docs/screenshots/quick-settings.png) · [Artwork Picker](docs/screenshots/artwork-picker.png)
- [Search](docs/screenshots/search.png) · [App Actions](docs/screenshots/app-actions.png)

## Architecture Overview

- **Language & UI:** Kotlin + Native Android Views (ViewBinding, RecyclerView, hardware-accelerated `ViewPropertyAnimator`)
- **Target Hardware:** Low-to-mid-range Android TV devices (verified against TCL BeyondTV, Android 11 / API 30, `armeabi-v7a`, 2 GB RAM)
- **Package Visibility:** Explicit `<queries>` intents in `AndroidManifest.xml` without `QUERY_ALL_PACKAGES`
- **Adaptive Artwork:** Dual-layer static image crossfade + cached dominant-color radial tinting (`LruCache` + downsampled `RGB_565` bitmaps, zero real-time blur or complex shaders)
- **Background Behavior:** No continuous background services; dynamic `BroadcastReceiver` only while `HomeActivity` is foregrounded

## Modules / Packages

- `core/model`: Data models for discovered TV apps, artwork/accent/overscan presets, prayer cities/methods, and launcher settings
- `core/data`: `AppDiscoveryRepository`, `ArtworkCacheManager`, `PreferencesStore`, `PreferenceRules`, `PrayerTimeCalculator`
- `core/system`: `AppLaunchHelper`, `PackageChangeReceiver`
- `ui/home`: `HomeActivity`, `HomeViewModel`, `AdaptiveBackdropView`, `AppDockAdapter`
- `ui/overlay`: `AppActionDialog`, `QuickSettingsPanel`, `ListChoiceDialog`, `SearchDialog`
- `ui/dream`: `PrayerDreamService`

## Requirements

- JDK 17
- Android SDK with platform 36 and build-tools 36
- Android TV device or emulator (API 26+)

## Install on Android TV (For Users)

1. Download the latest `app-release.apk` from **GitHub Releases** (or enter the Downloader short code in the **Downloader** app on your Android TV).
2. Enable **Install unknown apps** for Downloader / your file manager when prompted.
3. Install and open **LITE TV**.
4. To set it as your default Home screen, go to **Settings → Set Default Launcher** inside LITE TV (if your TV firmware hides the system Home picker, use a button-mapper app or ADB: `adb shell cmd package set-home-activity com.litetv.launcher/.ui.home.HomeActivity`).

### Quick PC Installer via Wi-Fi Debugging

If your Android TV has **Developer Options → USB / Network Debugging** enabled on the same Wi-Fi, run:

```powershell
.\scripts\install-to-tv.ps1
```

The script prompts for your TV's IP address, downloads the latest release APK (if no local APK is present), installs it, and optionally sets LITE TV as your default launcher.

## Build & Sideload

```powershell
.\gradlew.bat assembleDebug
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

## Quality Checks

```powershell
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug
```

The same command runs in GitHub Actions on every push and pull request.

To run Android UI / instrumentation tests on a connected Android TV device or emulator:

```powershell
.\gradlew.bat connectedDebugAndroidTest
```

## Release Signing

Release builds fall back to debug signing when no keystore is configured. To sign
properly, copy `keystore.properties.example` to `keystore.properties`, point it at
your release keystore, and keep both the keystore and the properties file out of
version control.

```powershell
Copy-Item keystore.properties.example keystore.properties
# edit keystore.properties
.\gradlew.bat assembleRelease
```

## UI Languages

English resources live in `values/`, Indonesian in `values-in/`. The build
generates a locale config automatically, so Android 13+ exposes per-app language
selection from system settings (also linked from the in-app settings panel).
