# LessPhone

A personal, distraction-free, typography-based Android HOME launcher built with **Kotlin** and **Jetpack Compose** for **OnePlus 12R (OxygenOS)**.

> Minimal design. Local-first privacy. Zero ads, zero tracking, zero internet permission.

## Features

- **Minimalist Home Screen** — Large clock (tap for Alarms), date (tap for Calendar), subtle battery %, text-only favourites, minimal notification dots, and 4-way configurable swipe gestures.
- **App Management** — Live search with Recent Searches (shown on search bar focus), A–Z fast-scroll index, optional auto-open on single search result, custom app renaming, favourites reordering, and hidden apps.
- **Mindful Breathing Pause** — Optional 3–15s calm countdown before opening distracting apps.
- **Digital Wellbeing** — Daily screen time, 7-day bar report, per-app breakdown, and daily screen time goal progress bar via `UsageStatsManager`.
- **Focus Mode** — 25/45/60-minute or custom focus sessions with a foreground countdown notification, distracting-app pause list, optional Strict Mode (5s cooldown), and session history.
- **App Limits** — Per-app daily time budgets with 80% / 100% warning notifications and an optional pause screen inside the launcher.
- **Personalization** — Dark/Light themes, Sans/Serif/Mono typography, font size & spacing sliders, 12/24-hour clock, and centered tablet-friendly layout.
- **Smooth Launcher Resume (`v1.1.1`–`v1.1.3`)** — `excludeFromRecents="true"`, `alwaysRetainTaskState="true"`, `configChanges`, throttled `onResume` refreshes on `Dispatchers.IO`, `collectAsStateWithLifecycle()`, and lightweight Home `Column` layout.
- **Double-Tap to Lock (`v1.1.4`)** — Optional minimal Accessibility action (`GLOBAL_ACTION_LOCK_SCREEN`) to turn off the screen on Home double-tap while preserving fingerprint unlock.

## Tech Stack

- **Language:** Kotlin 2.0.21
- **UI:** Jetpack Compose (Material 3)
- **Architecture:** Clean MVVM (`ViewModel` + `StateFlow`)
- **Storage:** AndroidX DataStore Preferences (100% on-device)
- **Android APIs:** `PackageManager`, `UsageStatsManager`, `NotificationListenerService`, Foreground Service
- **Target:** `minSdk 26` · `compileSdk 35` · `targetSdk 35` · JDK 17

## Project Structure

```text
app/src/main/java/com/lessphone/launcher/
├── data/
│   ├── model/         # Data classes & enums
│   ├── preferences/   # DataStore persistence
│   └── repository/    # PackageManager & UsageStatsManager repos
├── service/           # FocusModeService & NotificationListener
├── ui/
│   ├── components/    # Reusable minimalist UI pieces
│   ├── screens/       # Home, Drawer, Wellbeing, Focus, Limits, Settings
│   └── theme/         # Dark/Light palettes & typography
└── viewmodel/         # MainViewModel state coordinator
```

## Build & Install

```powershell
# Build debug APK
gradle assembleDebug

# Install on connected device via ADB
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

After installing, set it as your default launcher via **Settings → Apps → Default apps → Home app → LessPhone** (or directly inside LessPhone **Settings → Default Home Launcher**).

## Optional Permissions

All special permissions are optional — LessPhone stays usable even if you skip them:

- **Usage Access** — Powers Digital Wellbeing and App Limits.
- **Notification Access** — Powers subtle notification dots next to apps.
- **Notifications** — Displays Focus Mode countdown and App Limit warnings.

> On Android 13+, sideloaded APKs may show **Restricted settings**. Unlock once via: **App Info → `⋮` (top-right) → Allow restricted settings**.

## Known Platform Behavior (Recent Apps / OxygenOS)

- On Android 13–15 / OxygenOS, the **Recent Apps (Overview)** screen and gesture animation are owned by the system **Quickstep / System Launcher**. A brief glimpse of the system wallpaper while Recents is open or dismissing apps is controlled by Android itself and cannot be replaced by third-party launchers without modifying the OS.
- LessPhone minimizes resume lag and flicker via `excludeFromRecents="true"`, `configChanges`, opaque `#000000` window background (`windowShowWallpaper="false"`), throttled resume refreshes, and scoped `StateFlow` collection.

### Verify Lifecycle Logs

```powershell
adb logcat -s LessPhoneLifecycle
```

## Privacy & Security

See [SECURITY.md](SECURITY.md) for details on permissions, local-only data handling, and personal-use safety notes.

## License

Personal project — built for personal use.
