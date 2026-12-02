# HabitFlow

A native, offline-first Android application for tracking daily habits, structured academic & organizational book study, Salah, personal journaling, and analytics—built with Kotlin, Jetpack Compose, Material 3, Room Database, DataStore, and WorkManager.

## Key Features

- **Spendly-Inspired Dark Forest Green Design**: Deep Black Green (`#080D0A`), Dark Forest Green (`#151D17`), Charcoal Green (`#202A22`), Border Green (`#28372B`), Soft Mint (`#BFECC9`), and Vibrant Green (`#32D583`), plus a matching Light theme and System mode.
- **Floating Animated Capsule Navigation**: 72dp fully rounded capsule bottom bar with spring-animated active pill expansion, 5 destinations (`Home`, `Habits`, `Study`, `Salah`, `Insights`), navigation-bar inset support, and optional haptic feedback.
- **Habit Management**: Custom icons, 6 categories, Daily / Selected Days / Weekly frequencies, optional numeric targets, streaks, weekly/monthly consistency, historical editing, and optional reminders.
- **Structured Study Tracker**:
  - **TES (Textbook Study)**: Manual academic study hour logs, daily & weekly targets, multiple sessions/day, subject-wise breakdown.
  - **OBS (Organizational Book Study)**: Strictly separated **From Syllabus (SLY)** and **Other (ETC)** collections with page logs, remaining pages, progress %, and independent **BOOK COMPLETED** buttons with confirmation.
  - **SEI (Self Improvement)**: Separate **Quran** (Surah, inclusive Start–End Ayat calculation or manual entry) and **Hadis** (book, chapter, count) daily/weekly/monthly/lifetime trackers.
- **Salah Tracker**: Five daily prayer cards (`Fajr`, `Dhuhr`, `Asr`, `Maghrib`, `Isha`) with bottom-sheet selection (`Jamaat`, `Alone`, `Qaza`, `Missed`), notes, historical editing, and daily/weekly/monthly analytics.
- **Daily Journal & Monthly Calendar**: Mood-tagged reflections, monthly 4-category indicator dots, full daily summary, and historical editing.
- **Native Fitness & Android Health Connect**: Official Android Health Connect SDK (`1.1.0`) integration with Daily Activity Overview (steps, walking/cycling/running distance, exercise duration, calories, heart rate, honest Heart Points availability), 4 Activity Categories (`Walking`, `Cycling`, `Running`, `Other Exercises`), unit-separated charts (`Today`, `This Week`, `This Month`, `Custom Date Range`), pull-to-refresh + incremental Changes API sync, cross-source overlap deduplication, and optional periodic WorkManager refresh.
- **Optional Google Sign-In**: Jetpack Credential Manager (`GetSignInWithGoogleOption`) under Settings for optional account identity only—strictly decoupled from Health Connect and never storing passwords or raw OAuth/ID tokens.
- **Native Notification & Reminder System**: Optional master toggle, 4 separate notification channels, WorkManager scheduling, optional AlarmManager exact clock-time mode with clear permission transparency, and automatic rescheduling across boot/timezone/time changes.
- **Backup & Export**: Zero-permission Android Storage Access Framework JSON backup/restore and CSV study history export.

## Architecture

- `com.habitflow.app.data.local` — 16 Room entities (including Fitness tables with non-destructive `MIGRATION_1_2`), DAOs, foreign keys, indexes, and `HabitFlowDatabase`
- `com.habitflow.app.data.fitness` — `HealthConnectManager` (official Health Connect SDK, aggregation, Changes API, availability & settings intents)
- `com.habitflow.app.data.auth` — `GoogleAuthManager` (optional Jetpack Credential Manager Google Sign-In)
- `com.habitflow.app.data.preferences` — DataStore `UserPreferencesManager`
- `com.habitflow.app.data.repository` — `HabitFlowRepository` single source of truth
- `com.habitflow.app.ui` — Compose Theme, Floating Capsule Nav, Canvas Charts, Screens (`FitnessScreen`, `ConnectFitnessScreen`, etc.), Navigation, `HabitFlowViewModel`, and `FitnessViewModel`
- `com.habitflow.app.worker` — `ReminderScheduler`, `ReminderWorker`, `FitnessSyncWorker`, `FitnessSyncScheduler`, and BroadcastReceivers
- `com.habitflow.app.util` — `DateUtils`, `AnalyticsCalculator`, `FitnessAnalyticsHelper`, and `BackupManager`

## Optional Google Sign-In Configuration

Set `GOOGLE_WEB_CLIENT_ID` in the AI Studio **Secrets panel** (matching `.env.example`) with your Google Cloud OAuth 2.0 **Web application** Client ID, and register an Android OAuth 2.0 Client ID for package `com.aistudio.habitflow.vktrnq` with your signing SHA-1 fingerprint. HabitFlow remains fully usable offline without configuring Google Sign-In.

## Build & Test

```bash
gradle :app:assembleDebug
gradle :app:testDebugUnitTest
```
