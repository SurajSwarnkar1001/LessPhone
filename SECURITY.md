# Security & Privacy Policy

**LessPhone** is a personal, local-first Android launcher designed to run completely offline.

## Privacy Guarantees

- **No Internet Permission:** The app does not declare `android.permission.INTERNET` and cannot transmit any data off your device.
- **No Analytics, Ads, or Trackers:** Zero third-party SDKs, crash reporters, or telemetry.
- **On-Device Storage Only:** Settings, favourites, custom labels, app limits, and focus history are stored locally using AndroidX DataStore Preferences.

## Permissions Used & Why

| Permission | Required? | Purpose |
| :--- | :--- | :--- |
| `QUERY_ALL_PACKAGES` | Yes (launcher) | Lists installed launchable apps on Android 11+. |
| `PACKAGE_USAGE_STATS` | Optional | Reads local screen time for Digital Wellbeing and App Limits. |
| `BIND_NOTIFICATION_LISTENER_SERVICE` | Optional | Detects active notifications only to render a dot indicator (never reads notification content). |
| `BIND_ACCESSIBILITY_SERVICE` | Optional | Used exclusively for `GLOBAL_ACTION_LOCK_SCREEN` when double-tapping empty Home space (reads zero screen content). |
| `POST_NOTIFICATIONS` | Optional | Shows active Focus Mode timer and App Limit warning notifications. |
| `FOREGROUND_SERVICE` / `SPECIAL_USE` | Optional | Keeps the active Focus Mode countdown running reliably. |
| `EXPAND_STATUS_BAR` | Optional | Supports the swipe-down gesture to open the notification shade. |

## Sideloading & Android Warnings

Because LessPhone is a personal APK installed outside Google Play:
- **Google Play Protect** may warn about sensitive permissions (`Usage Access`, `Notification Access`, `QUERY_ALL_PACKAGES`). This is expected for custom launchers installed via APK.
- **Restricted Settings (Android 13+):** You can unlock once via **Settings → Apps → LessPhone → `⋮` → Allow restricted settings**, or install directly via `adb install`.

## Secrets & Signing Safety

- Never commit `.jks`, `.keystore`, `keystore.properties`, `local.properties`, or built `.apk` / `.aab` files to Git.
- These patterns are excluded by `.gitignore`.

## Reporting Issues

This is a personal repository. If you fork or find a security concern, please open a private report or contact the repository owner directly rather than posting sensitive details publicly.
