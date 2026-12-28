# FinSureMobile

The Android client for **FinOS**, a self-hosted personal finance server. It shows your accounts, spending, bills, and net worth, and lets you log cash transactions, reconcile wallet balances, explore offline Demo Mode, and forward bank SMS to your own server.

**Stack:** Kotlin · Jetpack Compose (Material 3) · Hilt · Retrofit + kotlinx.serialization · OkHttp · DataStore · Navigation Compose · Haze (Liquid Glass) · AndroidX Biometric

## Requirements

- Android 8.0+ (`minSdk 26`), `compileSdk 35`, `targetSdk 36`
- JDK 17
- A running FinOS backend (enter its URL on the login screen, or tap **Explore Demo Mode** to try the app with offline sample data — no server required)

## Build & Sign

### Signed Release APK (recommended)
Configure signing credentials via `keystore.properties` (never committed) or environment variables (`RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`), then run:

```powershell
.\gradlew.bat :app:assembleRelease
```

The signed APK lands in `app\build\outputs\apk\release\app-release.apk` with native debug symbol tables (`debugSymbolLevel = "SYMBOL_TABLE"`) for Google Play Console crash analysis.

### Quick Compile & Unit Tests

```powershell
.\gradlew.bat :app:compileDebugKotlin :app:testDebugUnitTest
```

## Setup (First Launch)

1. Install the app on your device.
2. On the **Login** screen:
   - Enter your **FinOS Server URL** (e.g., `https://your-finos-server.example.com`) and sign in with your account, **or**
   - Tap **Explore Demo Mode** to browse the full app offline with sample data (ideal for previews and Google Play review).
3. *(Optional)* Enable **Biometric App Lock** in **Settings → Account & Security** (available for real accounts; hidden in Demo Mode).
4. *(Optional)* Enable **Live SMS Auto-Forwarding** in **Settings → SMS & Data Sync** (copy your SMS ingest key with one tap, allow unrestricted battery activity, and inspect every forwarded/retried message in the full-screen **SMS Activity Log**).

## What it does

| Area | Screens |
|---|---|
| Overview | Home dashboard: time-of-day greeting, net worth hero, 12-month spend chart, cards & accounts, recent activity |
| Money in/out | Transactions (search, filters, detail sheet, per-row category/notes, duplicate merge banner), Quick-Add sheet |
| Insights | Spend breakdown, Wealth (portfolio + net worth history, interactive chart scrubbing) |
| Recurring | Bills and recurring series (including Rent and inline reclassification) |
| Settings | Server URL, theme (light / dark / AMOLED black), privacy blur, haptics & intensity, sound effects, reduced motion, Biometric App Lock, Invite Codes & ZIP Backup/Restore (admin), Connections (Google, IndMoney, Groww, MFCentral, Zerodha Kite), SMS Activity Log |

Notable behavior:

- **Glass HUD navigation + adaptive tablet UI:** One app, two form factors. Phones keep the floating glass dock (equal icon+label tabs, a travelling glass selection pill you can drag across tabs, and a standalone circular `+` button that collapses on scroll). Tablets and unfolded foldables get a floating glass navigation rail (extended with labels on large windows), a two-column dashboard, master-detail Transactions/Wealth/Accounts panes, adaptive sheets that become centered dialogs, and foldable hinge spacing — all driven by the window size class (rotation, split-screen, freeform windows and fold/unfold preserve state).
- **Offline Demo Mode:** Powered by `DemoModeInterceptor` + `DemoDataStore` — zero network traffic, zero hardcoded server URLs, and a clean one-tap exit back to Login.
- **MFA Login Guard:** Gracefully detects `mfa_required` responses if TOTP MFA is enabled on your FinOS account (typed DTOs also added for Loans & Retirement).
- **Zerodha Kite Deep-Link Return:** `Sign in to Kite` passes `client=mobile` and returns straight back to the app via `finsure://connections` (no stuck expired-session states).
- **Quick-Add:** Logs an expense, income, or transfer to any bank account or wallet with animated mode transitions, amount preview, and error/success feedback.
- **Swipe actions:** Swipe right on transactions to edit, or swipe left to delete manual entries (with confirmation).
- **Live SMS Auto-Forwarding & Retry Queue:** Automatically forwards bank/wallet SMS (filtering out OTPs), retries failures via `JobScheduler`, and exposes a full-screen **SMS Activity Log**.
- **Local notifications:** Checks periodically via `JobScheduler` (no FCM) and posts native notifications for new statements, transactions, and daily bills due.
- **Sound effects (`FinSoundEngine`):** Optional, offline-bundled `SoundPool` audio cues respecting silent mode and controlled in Settings.
- **Theme & Motion:** Light, Dark, and true-black AMOLED (`#000000` canvas, `#101114`/`#17191D` elevated surfaces) with light-mode-adapted hero cards and dynamic reduced-motion awareness.
- **Admin Tools:** Invite Codes management (create/copy/revoke + global signup toggle), Category Rule Dry-Run Preview, Duplicate Merge Review, and Full ZIP Backup Export/Restore.
- **Privacy mask:** Blurs amounts across all screens for screenshots and shoulder-surfing.

## Security notes

- **No hardcoded personal servers or API keys** are bundled in the APK.
- The SMS ingest key is minted by your FinOS server and fetched at use time; credentials use `SecureCredentialStore` (Android Keystore) and session cookies use `PersistentCookieJar`.
- Never commit `FinSureMobileKeyStore/`, `keystore.properties`, or `app/release/`.
- Release builds do not permit cleartext HTTP — point the app at an HTTPS server you trust.

## Project layout

```
app/src/main/java/com/finsure/mobile/
├── core/          design system, demo mode, biometrics, haptics, sound, notifications, networking, session, SMS, utilities
├── data/          models and repositories (one per backend area)
├── feature/       accounts, auth, bills, dashboard, settings, spend, transactions, wealth
├── navigation/    routes and the nav graph
├── FinSureShell.kt  Liquid Glass bottom nav + screen host
└── MainActivity.kt
```

Conventions live in [CLAUDE.md](CLAUDE.md); the haptic vocabulary is in [HAPTIC_DESIGN_SYSTEM.md](HAPTIC_DESIGN_SYSTEM.md).

## Contributing

- Dependencies are declared in `gradle/libs.versions.toml`; repositories only in `settings.gradle.kts`.
- Haptics go through `HapticEngine`, and respect the Tactile Haptics toggle and Haptic Feel scale.
- Always build signed release APKs (`:app:assembleRelease`) when packaging; use `:app:compileDebugKotlin :app:testDebugUnitTest` for fast iteration.
- New logic gets a unit test; pure state classes (e.g., `QuickAddState`, `HoldingFormState`, `ReconcileState`) hold UI rules so they can be tested without a device.
