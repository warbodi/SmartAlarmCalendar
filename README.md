# Smart Alarm Calendar

[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)
[![Latest Release](https://img.shields.io/github/v/release/warbodi/SmartAlarmCalendar?label=Release)](https://github.com/warbodi/SmartAlarmCalendar/releases/latest)
[![Android](https://img.shields.io/badge/Platform-Android_8.0%2B-green.svg)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Language-Kotlin_2.2-purple.svg)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/UI-Jetpack_Compose-blue.svg)](https://developer.android.com/jetpack/compose)

**Smart Alarm Calendar** is a modern, privacy-first, open-source Android app designed for people with flexible schedules, rotating shifts, or unconventional routines.

Unlike traditional alarm clocks tied to fixed weekdays (Monday–Friday), **Smart Alarm Calendar** lets you create reusable **Alarm Sets (Presets)** and assign them to **any calendar date** — individually, in multi-day selections, or through repeating and rotating shift patterns.

---

## Download

Download the latest signed APK from [**GitHub Releases**](https://github.com/warbodi/SmartAlarmCalendar/releases/latest) (`SmartAlarmCalendar-V1.2.2.apk`).

---

## Screenshots

<p align="center">
  <img width="210" alt="Calendar" src="docs/screenshots/01_calendar.png" />
  <img width="210" alt="Presets" src="docs/screenshots/02_presets.png" />
  <img width="210" alt="Today" src="docs/screenshots/03_today.png" />
  <img width="210" alt="Settings" src="docs/screenshots/04_settings.png" />
</p>

---

## Key Features

- **Interactive Calendar**:
  - Assign Presets to single dates or multiple days at once with **Multi-Select**.
  - **Repeat & Shift Rotation Patterns**: schedule weekdays (7–60 days) or build custom repeating shift sequences with optional **Rest** days.
  - Smooth horizontal month paging with color-coded preset dots on each date.
  - Clean portrait-first interface with quick jump to **Today**.

- **Customizable Alarm Sets (Presets)**:
  - Create reusable templates with multiple alarms (e.g., *Morning Shift*, *Afternoon Shift*, *Day Off*).
  - **Per-alarm optional labels** and **per-alarm enable/disable switches**.
  - Custom badge colors synced to the full-screen alarm background.
  - Delete confirmation dialog to prevent accidental removal of presets and their calendar assignments.
  - **JSON Backup & Restore** to export and import presets together with all scheduled alarms from the export date onward.
  - **Standalone Test Alarm (+1 min)**: triggers a temporary alarm without cluttering your presets or calendar, jumps to *Today*, and displays a cancellable banner with exact `HH:mm:ss` time.

- **Today Overview**:
  - Displays all active presets and alarms scheduled for today.
  - Live status updates every 30 seconds and on resume (*Already rung*, *Dismissed early*).
  - Quick per-alarm toggle switches and permission warning cards when required.

- **Home Screen Widget**:
  - Grouped list of upcoming alarms for **Today** and **Tomorrow**.
  - **Toggle switches** to disable or reactivate alarms right from your home screen.
  - Tap the widget header or empty view to launch the app directly.
  - Adaptive **Light and Dark Theme** support.

- **Full-Screen Lock Screen Alarm**:
  - Wakes the device and appears over the lock screen with Xiaomi/MIUI permission helper.
  - **Working Snooze button** synced with your configured snooze duration (5 / 10 / 15 min).
  - **Swipe-Up gesture** to dismiss and prevent accidental turn-offs.
  - Adaptive text contrast based on preset background luminance.
  - Looping alarm ringtone and optional vibration tied to the alarm audio stream.

- **Pre-Alarm Notification**:
  - Silent advance notification with configurable lead time (**15 / 30 / 60 min**) and one-tap **Dismiss** button.
  - Adaptive text colors for both Light and Dark system themes.

- **Organized Collapsible Settings**:
  - Grouped into *Alarm*, *Appearance*, and *System & Data* with active-value summaries.
  - **Themes**: Dynamic Material You, **Pure Black (Dynamic AMOLED)**, Ocean Blue, Emerald Green, Crimson Red, Sunset Orange, Light, and Dark.
  - **Customizable Floating Glassmorphism Navigation Bar**: adjust horizontal margin, corner radius, vertical margin, and bar thickness in real time.
  - **Ringtone picker with built-in Preview (Play / Stop)**, custom alarm message, vibration toggle, and snooze duration.
  - **In-app Language Switcher**: System default, English, and Italiano.
  - **Permissions & Reliability**: live status check for Overlay/Lock Screen, Exact Alarms, and Battery Optimization.

---

## Architecture & Tech Stack

- **Language**: Kotlin `2.2.10`
- **UI**: Jetpack Compose (BOM `2026.02.01`) with Material 3 & Edge-to-Edge layout
- **Database**: Room `2.6.1` (with KSP `2.3.6`)
- **Scheduling**: `AlarmManager.setAlarmClock` + `PowerManager.WakeLock`
- **Widget**: `AppWidgetProvider` + `RemoteViewsService`
- **Concurrency & State**: Kotlin Coroutines & `StateFlow`
- **CI/CD**: GitHub Actions automatically builds, signs (via GitHub Secrets), and publishes versioned releases on `v*` tags

---

## Build from Source

### Prerequisites
- Android Studio (latest stable supporting AGP `9.5.3`)
- JDK 17+
- Android SDK 35 (Android 15)

### Gradle Commands
```bash
# Clone the repository
git clone https://github.com/warbodi/SmartAlarmCalendar.git
cd SmartAlarmCalendar

# Build Debug APK
./gradlew :app:assembleDebug

# Build Release APK (unsigned locally unless keystore.properties is configured)
./gradlew :app:assembleRelease

# Run unit tests
./gradlew :app:testDebugUnitTest
```

### Local Release Signing
Create `keystore.properties` in the project root (ignored by Git) and place your keystore at `app/release-key.jks`:
```properties
storeFile=release-key.jks
storePassword=your_store_password
keyAlias=your_key_alias
keyPassword=your_key_password
```

---

## F-Droid & Open Source

Smart Alarm Calendar is **100% Open Source**, free of tracking, analytics, or mandatory proprietary services.
Store metadata follows the standard Fastlane layout in `fastlane/metadata/android/` (`en-US` and `it-IT`).

---

## License

Licensed under the **GNU General Public License v3.0 (GPL-3.0)**.
See the [LICENSE](LICENSE) file for details.
