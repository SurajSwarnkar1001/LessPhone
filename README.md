# LessPhone

A personal, distraction-free, typography-based Android HOME launcher built with **Kotlin** and **Jetpack Compose** for **OnePlus 12R (OxygenOS)**.

> Minimal design. Local-first privacy. Zero ads, zero tracking, zero internet permission.

## Complete Feature List

### 1. Minimalist Home Screen
- **Large Clock** — Tap to open Clock / Alarms.
- **Date & Day** — Tap to open Calendar (toggleable).
- **Subtle Battery %** — Pure text battery level & charging indicator next to the date (toggleable).
- **Text-Only Favourite Apps** — Custom pinned list & ordering with clean typography.
- **Active Focus Mode Badge** — Live countdown pill when a focus session is running.
- **Daily Screen Time Goal Line** — Optional subtle progress readout on Home.
- **4-Way Configurable Swipe Gestures** — Customize Swipe Up, Down, Left, and Right (`App Drawer`, `Quick Search`, `Notifications`, `Focus Mode`, `Digital Wellbeing`, or `None`).
- **Quick Search & Settings Shortcuts** — Right from the bottom navigation row.

### 2. App Drawer & Management
- **Live Instant Search** — Filter installed apps as you type.
- **Recent Searches** — Saved locally (up to 8 deduplicated terms) and displayed as chips **only when the search bar is focused with an empty query**, with individual remove (`×`) and **Clear** all.
- **A–Z Fast-Scroll Index** — Jump straight to any letter on the right edge.
- **Auto-Open Single Result** *(Setting)* — Launches immediately when search narrows down to 1 app.
- **Pin / Unpin & Custom Ordering** — Move favourites up/down (`↑` / `↓`).
- **Custom App Renaming** — Hold any app to set a custom label (e.g., `WhatsApp` → `Chats`) or reset it.
- **Hide / Unhide Apps** — Keep distracting apps out of Home and the main App Drawer.
- **Quick App Actions** — Open App Info or Uninstall non-system apps.

### 3. Mindful Breathing Pause
- Assign a calm **3–15 second countdown pause screen** to any distracting app (long-press app → **Add Mindful Breathing Pause**).
- Animated progress bar asking *"Do you really need to open X right now?"* before unlocking the open button.

### 4. Digital Wellbeing *(Requires optional Usage Access)*
- **Today's Total Screen Time** — Local `UsageStatsManager` tracking.
- **7-Day Weekly Bar Chart** — Daily usage trend at a glance.
- **Per-App Breakdown** — Sorted daily usage with minimalist progress bars.
- **Daily Screen Time Goal** — Configurable `30–480 min` goal with progress bar (and optional Home line).

### 5. Focus Mode
- **Preset & Custom Sessions** — `25m`, `45m`, `60m`, or custom `1–240 min` with custom session label.
- **Foreground Countdown Notification** — Keeps your active timer visible with a quick **End Session** action.
- **Distracting Apps List** — Selected apps are paused with a reminder when launched from LessPhone during an active session.
- **Strict Focus Mode** *(Setting)* — Requires a 5-second cooldown confirmation before ending a session early.
- **Focus Mode Quiet Reminders** *(Setting)* — Gentle notification if you tap a distracting app during an active focus session.
- **Session Stats & History** — Tracks completed sessions, total focus time, and recent session logs.

### 5b. Smart Usage Notifications (`v1.2.0`–`v1.2.1`)
- **Daily Screen Time Goal Alerts** — Notifies once at **80%** and **100%** of your daily screen-time goal.
- **Overuse / Break Reminders** — Optional milestone notification every **30 / 45 / 60 / 90 min** of daily screen time.
- **Nonstop Usage Alert** — Optional continuous screen-on session alert (**10 / 20 / 30 / 45 / 60 min**); resets cleanly when the screen turns off for > 30s.
- **Ultra-Low Battery Scheduling** — Uses inexact `AlarmManager` checks (only while the screen is on) instead of a persistent background service.

### 6. App Limits *(Requires optional Usage Access)*
- **Per-App Daily Budgets** — `5–180 min/day` slider per app.
- **Warning Notifications** — Alerts at 80% and 100% of your daily budget (once per day per app).
- **Optional Pause Screen in Launcher** — Shows a reminder screen if you tap a limited app after hitting the limit (with optional bypass).

### 7. Personalization & Settings
- **Themes** — Dark (AMOLED `#000000`) & Light.
- **Typography** — `Sans`, `Serif`, and `Mono`.
- **Font Size Slider** — `85%` to `130%`.
- **Home Item Spacing Slider** — `10 dp` to `32 dp`.
- **12-Hour / 24-Hour Clock Toggle**.
- **Show Date & Day Toggle**.
- **Show Battery Percentage Toggle**.
- **Show Daily Screen Goal on Home Toggle**.
- **Minimal Notification Dots Toggle** *(Requires optional Notification Access)*.
- **Double-Tap Empty Space to Lock Toggle** *(Requires optional Accessibility Service)* — Uses `GLOBAL_ACTION_LOCK_SCREEN` while preserving fingerprint unlock.
- **Auto-Open Single Search Result Toggle**.
- **Strict Focus Mode Toggle**.
- **Mindful Pause Delay Slider** — `3s` to `15s`.
- **Daily Screen Time Goal Slider** — `30 min` to `480 min`.
- **Direct Setup Shortcuts** — Default Home Launcher, Usage Access, Notification Access, Double-Tap Lock (Accessibility), and **Unlock Restricted Settings (App Info)**.
- **Responsive Tablet Layout** — Centered max-width layout on wide/tablet screens.

### 8. Performance & Stability (`v1.1.1`–`v1.1.6`)
- **Smooth Launcher Resume** — `excludeFromRecents="true"`, `alwaysRetainTaskState="true"`, `configChanges`, throttled `onResume` refreshes on `Dispatchers.IO`, `collectAsStateWithLifecycle()`, opaque `#000000` window background (`windowShowWallpaper="false"`), and lightweight Home `Column` layout.
- **Minified Release APK (`R8` + `shrinkResources`)** — Compact **`~1.28 MB`** release build (down from `9.2 MB` debug) for fast startup and smooth 120Hz rendering on OnePlus 12R.

## Tech Stack

- **Language:** Kotlin 2.0.21
- **UI:** Jetpack Compose (Material 3)
- **Architecture:** Clean MVVM (`ViewModel` + `StateFlow`)
- **Storage:** AndroidX DataStore Preferences (100% on-device)
- **Android APIs:** `PackageManager`, `UsageStatsManager`, `NotificationListenerService`, `AccessibilityService` (`GLOBAL_ACTION_LOCK_SCREEN`), Foreground Service
- **Target:** `minSdk 26` · `compileSdk 35` · `targetSdk 35` · JDK 17

## Project Structure

```text
app/src/main/java/com/lessphone/launcher/
├── data/
│   ├── model/         # Data classes & enums
│   ├── preferences/   # DataStore persistence
│   └── repository/    # PackageManager & UsageStatsManager repos
├── service/           # FocusModeService, NotificationListener & LockService
├── ui/
│   ├── components/    # Reusable minimalist UI pieces
│   ├── screens/       # Home, Drawer, Wellbeing, Focus, Limits, Settings
│   └── theme/         # Dark/Light palettes & typography
└── viewmodel/         # MainViewModel state coordinator
```

## Build & Install

```powershell
# Build minified Release APK (recommended — ~1.28 MB, fastest)
gradle assembleRelease

# Install on connected device via ADB
adb install -r app\build\outputs\apk\release\app-release.apk
```

After installing, set it as your default launcher via **Settings → Apps → Default apps → Home app → LessPhone** (or directly inside LessPhone **Settings → Default Home Launcher**).

## Optional Permissions & Setup

All special permissions are optional — LessPhone stays usable even if you skip them:

- **Usage Access** — Powers Digital Wellbeing and App Limits.
- **Notification Access** — Powers subtle notification dots next to apps.
- **Notifications (`POST_NOTIFICATIONS`)** — Displays Focus Mode countdown and App Limit warnings.
- **Double-Tap Lock (Accessibility)** — Powers double-tap empty Home space to lock the screen without reading any screen content.

> On Android 13+, sideloaded APKs may show **Restricted settings**. Unlock once via **LessPhone → Settings → Unlock Restricted Settings** → tap `⋮` (top-right) → **Allow restricted settings**, then enable the permission.

## Known Platform Behavior (Recent Apps / OxygenOS)

- On Android 13–15 / OxygenOS, the **Recent Apps (Overview)** screen and gesture animation are owned by the system **Quickstep / System Launcher**. A brief glimpse of the system wallpaper while Recents is open or dismissing apps is controlled by Android itself and cannot be replaced by third-party launchers without modifying the OS.
- Verify launcher lifecycle events on device:
  ```powershell
  adb logcat -s LessPhoneLifecycle
  ```

## Privacy & Security

See [SECURITY.md](SECURITY.md) for details on permissions, local-only data handling, and personal-use safety notes.

## Creator

Built by **[Suraj Swarnkar](https://www.linkedin.com/in/suraj-swarnkar-596b3820b/)** · Personal project (`v1.2.1`)
