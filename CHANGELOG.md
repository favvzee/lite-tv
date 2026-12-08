# Changelog

## [0.3.0] - 2026-12-08

### Added

- Dedicated twilight mosque backdrop (`bg_dream_prayer.jpg`) and Corner Ambient layout (Chromecast/Google TV style) for the Prayer Times Screensaver.
- Three scenic 16:9 landscape artwork presets (`Alpine Dusk`, `Kyoto Night`, `Ocean Moon`) with a full-bleed bottom shadow scrim (`bg_home_scrim`) over the home app rows.
- Offline Prayer Times Screensaver (`PrayerDreamService`) with astronomical calculation (`PrayerTimeCalculator`), 38 Indonesian cities across WIB/WITA/WIT (`PrayerCity`), selectable calculation methods (`PrayerMethod`: Kemenag RI, Muhammadiyah, MWL), ±5 minute time offset, Hijri date, countdown progress, and burn-in pixel shift.
- Prayer city, calculation method, time offset, and Screensaver shortcut in Quick Settings.
- `Most Used` (`FREQUENT`) app sorting mode, optional date display on home clock, and Clear Recent History action.
- Android UI / instrumentation tests (`HomeActivityTest`) for header rendering, D-pad focus navigation, filter toggling, and Quick Settings / Search dialogs.

### Removed

- File-picker-dependent features (Custom Backdrop, Export Settings, Import Settings) that are unsupported on many Android TV devices without `DocumentsUI`.
- Stray nested `mipmap-anydpi/mipmap-anydpi-v26` resource directory.

## [0.2.0] - 2026-12-02

### Added

- Pinned, Recently Used, and All Apps rows with D-pad focus wrap-around.
- App search dialog with debounced filtering, result ranking, and optional voice input.
- Sorting modes: Manual, A–Z, and Recently Used.
- Quick settings for artwork, ambient tint, accent color, screen margins, clock, Live TV app, hidden apps, language, Wi-Fi, default launcher, and reset.
- App actions: pin/unpin, reorder, hide confirmation, app info, and uninstall for non-system apps with result feedback.
- Loading, empty, error, and retry states.
- Indonesian (`values-in`) translations and per-app language support.
- Adaptive launcher icon with monochrome layer, unit tests, baseline profile, and GitHub Actions CI.

### Changed

- `compileSdk` 36 and `targetSdk` 36.
- Upgraded AndroidX and coroutines dependencies through a Gradle version catalog.
- Gradle wrapper 9.9.3 and AGP built-in Kotlin; removed deprecated Gradle properties.
- Extracted pinned/recent list rules into testable, Android-free helpers.
- Release builds can be signed with a real keystore via `keystore.properties`.

### Fixed

- Focus restoration and initial focus when returning from launched apps.
- Accent color now refreshes on the focused card immediately.
- Unused resources, root overdraw, and launcher icon shape warnings.
