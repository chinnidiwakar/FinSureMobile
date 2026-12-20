# FinSureMobile

The Android client for **FinOS**, a self-hosted personal finance server. It shows your accounts, spending, bills and net worth, and lets you log cash transactions, reconcile wallet balances and forward bank SMS to your own server.

**Stack:** Kotlin · Jetpack Compose (Material 3) · Hilt · Retrofit + kotlinx.serialization · OkHttp · DataStore · Navigation Compose

## Requirements

- Android 8.0+ (minSdk 26), built against API 35
- JDK 17
- A running FinOS backend (enter its URL on the login screen, or change it anytime in Settings → FinOS Server)

## Build

```powershell
.\gradlew.bat :app:assembleRelease
```

The APK lands in `app\build\outputs\apk\release\app-release.apk`. The release build is minified and signed with the debug keystore, which is fine for sideloading but **not** suitable for the Play Store.

## Test

```powershell
.\gradlew.bat :app:testReleaseUnitTest
```

71 JVM unit tests, no device needed. There are no instrumentation tests yet.

## What it does

| Area | Screens |
|---|---|
| Overview | Home dashboard: net worth hero, 12-month spend chart, cards & accounts, recent activity |
| Money in/out | Transactions (search, filters, detail sheet, per-row category/notes), Quick-Add sheet |
| Insights | Spend breakdown, Wealth (portfolio + net worth history) |
| Recurring | Bills and recurring series (including Rent and inline reclassification) |
| Settings | Server URL, theme (light / dark / AMOLED black), privacy mask, haptics, sound effects, reduced motion awareness, SMS backfill |

Notable behavior:

- **Quick-Add** logs an expense, income or transfer to any bank account or wallet with animated mode transitions, amount preview, and error/success feedback. A transfer is one request with a destination account; the server creates both legs and moves the balances.
- **Swipe actions** on transactions let you swipe right to edit or swipe left to delete manual entries (with confirmation).
- **Local notifications** check periodically via `JobScheduler` (no FCM) and post native notifications when new statements or transactions arrive.
- **Sound effects (`FinSoundEngine`)** provide optional, offline-bundled `SoundPool` audio cues (navigation tick, selection, transaction confirm, bill paid, refresh, error) controlled in Settings and respecting silent mode.
- **Motion & AMOLED theme** use a true-black neutral AMOLED palette (`#000000` canvas, `#101114`/`#17191D` elevated surfaces), progressive chart reveals, and dynamic reduced-motion detection via `ANIMATOR_DURATION_SCALE`.
- **Reconcile** compares a wallet's recorded balance with the real one and can log the difference as unlogged spend or income.
- **SMS backfill** (Settings → Connections & Data) reads recent bank SMS on your tap and forwards them to your server. It asks for `READ_SMS` at that moment, sends only bank-sender messages, filters out OTPs, and never forwards anything from other senders.
- **Privacy mask** hides amounts across the app for screenshots and shoulder-surfing.

## Security notes

- No API key is bundled in the APK. The SMS ingest key is minted by your FinOS server and fetched at use time; it is held in memory only and never logged.
- The session cookie is stored through `PersistentCookieJar`; credentials use `SecureCredentialStore` (Android Keystore).
- Release builds do not permit cleartext HTTP. The server URL is whatever you configure, so point it at a host you trust.

## Project layout

```
app/src/main/java/com/finsure/mobile/
├── core/          design system, haptics, sound, notifications, networking, session, SMS, utilities
├── data/          models and repositories (one per backend area)
├── feature/       accounts, auth, bills, dashboard, settings, spend, transactions, wealth
├── navigation/    routes and the nav graph
├── FinSureShell.kt  bottom nav + screen host
└── MainActivity.kt
```

Conventions live in [CLAUDE.md](CLAUDE.md); the haptic vocabulary is in [HAPTIC_DESIGN_SYSTEM.md](HAPTIC_DESIGN_SYSTEM.md).

## Contributing

- Dependencies are declared in `gradle/libs.versions.toml`; repositories only in `settings.gradle.kts`.
- Haptics go through `HapticEngine`, and respect the Tactile Haptics toggle and Haptic Feel scale.
- New logic gets a unit test; pure state classes (e.g. `QuickAddState`, `HoldingFormState`, `ReconcileState`) are where UI rules live so they can be tested without a device.
