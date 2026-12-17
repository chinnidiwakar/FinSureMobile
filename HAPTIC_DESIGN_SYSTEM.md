# FinSureMobile — Haptic Design System (`HAPTIC_DESIGN_SYSTEM.md`)

**Engine:** `HapticEngine` (`com.finsure.mobile.core.haptics.HapticEngine`)  
**Implementation:** `AndroidHapticEngine` (API 30+ `VibrationEffect.Composition`, API 26–29 `VibrationEffect.createWaveform`, `View.performHapticFeedback` fallbacks)  
**Preferences:** OS `HAPTIC_FEEDBACK_ENABLED` + In-app **Tactile Haptics** toggle + **Haptic Feel** (`Subtle 0.65x`, `Balanced 1.0x`, `Expressive 1.25x`).

---

## Tactile Vocabulary & Interaction Matrix

| Interaction Name | Purpose | Triggering Event | Haptic Characteristics | Timing | Base Intensity | Fallback Behaviour |
|---|---|---|---|---|---|---|
| `softImpact()` | Subtle gesture/sheet engagement | Pull-to-refresh starts (`>= 6dp`), opening transaction/category detail sheet | `PRIMITIVE_LOW_TICK` (or `PRIMITIVE_QUICK_RISE`) | Single impulse (`0ms`) | `0.38–0.55` | `CLOCK_TICK` |
| `lightTap()` | Quiet secondary control | Expanding server URL, toggling Own/Gross chip, grabbing sparkline | `PRIMITIVE_TICK` | Single crisp tick (`0ms`) | `0.45` | `CLOCK_TICK` |
| `mediumTap()` | Deliberate primary control | Timeframe pills (`1M`–`ALL`), Sign In tap, Dismiss/Undo bill | `PRIMITIVE_CLICK` | Single click (`0ms`) | `0.68` | `CONTEXT_CLICK` |
| `heavyImpact()` | High-weight confirmation | Heavy modal/destructive confirmation | `PRIMITIVE_THUD` | Single deep thud (`0ms`) | `0.88` | `LONG_PRESS` |
| `selection()` | Discrete value/step change | Tapping 12M bar, scrubbing sparkline point, filter/period chips, theme mode pill | `PRIMITIVE_TICK` | Single tick (`0ms`) | `0.42` | `CLOCK_TICK` |
| `navigationSelection()` | Primary dock switching | Tapping an inactive tab in `FloatingBottomNav` (never fires on already-active tab) | `PRIMITIVE_CLICK` | Single soft click (`0ms`) | `0.52` | `CONTEXT_CLICK` |
| `toggle(enabled)` | Mechanical switch state change | Privacy Blur, Dark Mode, Screen Privacy, Auto-Sync, Tactile Haptics | Rising `TICK → CLICK` (`on`) / Falling `CLICK → TICK` (`off`) | `0ms → 22ms` | `0.40 → 0.72` | `TOGGLE_ON` / `TOGGLE_OFF` (API 34+) or `CONTEXT_CLICK` |
| `elasticPull(progress)` | Progressive rubber-band tension | Crossing quantized pull notches (`1..6`) in `TactilePullToRefreshBox`, min `34ms` cooldown | `LOW_TICK` (`< 0.45`) → `TICK` (`>= 0.45`) | Single quantized tick | `0.22 + 0.50 * progress` | `createWaveform(8ms)` / `CLOCK_TICK` |
| `elasticThreshold()` | Armed refresh detent | Crossing `progress >= 1.0f` (fires once per crossing) | `PRIMITIVE_CLICK` + `PRIMITIVE_THUD` settle | `0ms → 18ms` | `0.92 → 0.42` | `createWaveform` / `LONG_PRESS` |
| `elasticDisarm()` | Disarmed refresh feedback | Pulling back below `0.90f` hysteresis threshold | `PRIMITIVE_LOW_TICK` | Single soft tick (`0ms`) | `0.45` | `CLOCK_TICK` |
| `elasticRelease(armed)` | Elastic snap-back on release | Finger release in `TactilePullToRefreshBox` | `QUICK_FALL → LOW_TICK` (armed) / soft `QUICK_FALL` (unarmed) | `0ms → 36ms` | `0.72 → 0.35` (armed) / `0.35` (unarmed) | `createWaveform` / `CONTEXT_CLICK` |
| `magneticSnap()` | Settling onto anchor | Releasing sparkline scrub | `PRIMITIVE_CLICK` | Single snap (`0ms`) | `0.60` | `CONTEXT_CLICK` |
| `success()` | Positive completion | Refresh completes cleanly, saving holding/valuation/bill/rule | Rising `TICK → CLICK` | `0ms → 48ms` | `0.52 → 0.90` | `createWaveform` / `CONFIRM` |
| `transactionConfirmed()` | Financial action settled | Marking a bill **Paid** | 3-beat `QUICK_RISE → CLICK → LOW_TICK` | `0ms → 38ms → 83ms` | `0.50 → 0.95 → 0.35` | `success()` |
| `secureUnlock()` | Auth / security acceptance | Sign-in accepted, password updated | `CLICK → QUICK_RISE` | `0ms → 30ms` | `0.72 → 0.48` | `success()` |
| `warning()` | Restrained caution | Initiating delete/disconnect/sign-out | Double `PRIMITIVE_THUD` | `0ms → 65ms` | `0.55 → 0.45` | `createWaveform` / `LONG_PRESS` |
| `error()` | Validation or network rejection | Refresh failed, login error, invalid form input | Firm double `PRIMITIVE_THUD` | `0ms → 62ms` | `0.78 → 0.92` | `createWaveform` / `REJECT` |

---

## Supported Platforms & Fallbacks
- **Android 12+ (API 31+):** `VibratorManager` + `VibrationAttributes.USAGE_TOUCH` + full `PRIMITIVE_CLICK`, `PRIMITIVE_TICK`, `PRIMITIVE_LOW_TICK`, `PRIMITIVE_THUD`, `PRIMITIVE_QUICK_RISE`, `PRIMITIVE_QUICK_FALL`.
- **Android 11 (API 30):** `Vibrator` + `VibrationEffect.Composition` for supported primitives, waveform fallback for unsupported primitives.
- **Android 8–10 (API 26–29):** `VibrationEffect.createWaveform` with amplitude scaling and `View.performHapticFeedback` fallback.
- **Disabled / No Vibrator:** `NoOpHapticEngine` guarantees zero work and full UI functionality.
