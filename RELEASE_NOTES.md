# Habitat V4 — Release Notes

## Slice 1 (`0.0.1-dev`) — Curbox Option C, Time Bank Ledger, Friction Gate & Tamper Watch
- **Curbox AIDL v7 integration:** Exact `ICurboxApi.aidl` / `ICurboxListener.aidl` contracts, `<queries>` visibility for `BIND` / `REQUEST_PERMISSION`, dual-install package picker, async `ServiceConnection`, `Dispatchers.IO` Binder calls, `apiVersion()` gates (v3–v7), and `CurboxCommandGuard` throwing `SecurityException` on all 9 forbidden mutating commands.
- **Lane 1 (Time Bank Gatekeeper):** Permissionless exported `CheckRequirementActivity` verifying `action`, `callingPackage == selectedCurboxPackage`, `condition_id`, `request_id`, and 10m elapsed window before atomically debiting Room `time_bank_ledger` (`habitat.db` v2, explicit `MIGRATION_1_2`, exported `2.json`). Includes Early Re-Lock & Refund and blunt Friction Gate sheet.
- **Lane 2 (Hard Focus Lock):** `FocusScreen` with `FOCUS_GROUPS` picker, duration chips, Pomodoro v7+ rounds + `FOCUS`/`BREAK` phase awareness, unbreakable `exitable = false` warning, and `STOP_FOCUS` gated strictly on `exitable == true`.
- **Stats & Tamper Watch:** Live `SCREENTIME_TODAY` / `REELS_TODAY`, expandable 28-day `USAGE_HISTORY` (v5+), SHA-256 `FOCUS_GROUP_DETAILS` baselines (v7+) vs honest count-only standalone group monitoring, blunt callout banner, and runtime-guarded `POST_NOTIFICATIONS` tamper alerts.
- **Optional Hosting & Settings:** Exported `HabitatCompanionService` (declines bind when disabled), opt-in early re-lock snap-back focus, and opt-in DND on hard lock.

## Slice 0 (`0.0.1-dev`) — Walking Skeleton, Theme/Motion Root & Storage Spine
- Single-module `:app` shell (`com.habitat.companion.v4`), adaptive phone/tablet chrome, 4 WCAG presets + `AMOLED_DARK` + `PER_TAB_ACCENT`, GPU-only motion, `app_settings` DataStore, Room v1 (`1.json`), and non-secret JSON backup export/import.
