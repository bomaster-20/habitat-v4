# Habitat V4 — Strict Engineering Rules (`com.habitat.companion.v4`)

## 1. Execution Lock & Priority Stack
- **Execute ONLY the single slice requested by the user**, verify it, update `RELEASE_NOTES.md` and `CHANGELOG.md`, and **STOP**. Never auto-chain future slices.
- **Vertical slices ONLY** (zero headless-only purgatory): every slice ships Screen + ViewModel + Repository interface + Fake (preview) / Real (device).
- **Priority stack:**
  1. T1: Time Bank ↔ Curbox Option C + BYOK Gemini Auto-Tag & Proof Verification
  2. T2: Tasks.org (+ Google Tasks metadata bridge, nested subtasks, `RecognizerIntent` STT, auto-categories/tags)
  3. T3: Calendar (big events only: exams, labs, lectures, breaks; `.ics`/`.csv`/`.json` cap 2,000)
  4. T3.5: AnkiDroid nested `::` accordion (`READ_WRITE_DATABASE` required even for read-only; explain honestly in UI)
  5. T4 (optional): Egypt Finance Alerts (Wave 9 parser only, real merchants visible locally) & Health Connect / Diet
  6. Bonus (last): Lean RPG XP/streak/pixel module (never bypasses Time Bank caps)

## 2. Real Single-Module Layout (`:app` — no multi-module fiction)
- `app/` — `MainActivity.kt`, `AppNavHost.kt`, `AppContainer.kt`, release wiring
- `core/design/` — `HabitatPalette.kt`, `HabitatDesignTokens.kt`, `HabitatTheme.kt`, `HabitatExpressiveMotion.kt`, reusable M3E components
- `core/domain/` — **pure Kotlin ONLY** (zero `android.*` imports): `timebank/`, `friction/`, `economy/`, `ai/`, `tasks/`, `calendar/`, `anki/`, `curbox/`
- `core/data/` — 1 `app_settings` DataStore, 1 `habitat.db` Room DB with separate daughter packages (`tasks/`, `timebank/`, `proofs/`, `calendar/`, `anki/`, `curbox/`), `LocalSecretVault`, backups
- `integration/` — `curbox/`, `tasks/`, `calendar/`, `anki/`, `healthconnect/` (explicit projections; add manifest permissions ONLY in the slice that uses them)
- `feature/` — `today/`, `focus/`, `tasks/`, `calendar/`, `anki/`, `settings/`, `studio/` (plus optional T4/Bonus later)

## 3. Architecture, Storage & Hygiene Laws
- **File caps:** `app/AppNavHost.kt` **≤ 120 lines** (1 line per slice; zero feature `StateFlow`s collected at root). Every other `.kt` file **≤ 300 lines** (split cleanly around ~270 lines).
- **One-way imports:** `feature/*` imports `core/*` only — NEVER another `feature/*`. No `DROP_OLDEST` event loss for real user transactions.
- **1 DataStore (`app_settings`):** tiny flags/configs only (`HabitatThemeConfig`, `EconomyMode`, rates, `Fri–Sat` weekends, `motionScale`, `CelebrationStyle`, `selectedCurboxPackage`, Gemini model ID, module toggles). Zero lists, logs, ledgers, or hash rings.
- **1 Room DB (`habitat.db`) with daughter tables/DAOs/repos:** separate `@Entity`, `@Dao`, and `Repository` per feature. Use `database.withTransaction { ... }` for multi-table updates (e.g., Gemini `PASS` + task complete + `TimeBankLedger` credit). Real explicit migrations + exported schema JSON; zero `fallbackToDestructiveMigration()`. Bump backup `schemaVersion` properly whenever schemas change.
- **1 `ModuleRegistry.kt`:** single source of truth for modules. Zero double-gating: once an OS write permission is granted via user tap, write mode is ON (with one visible toggle to disable).
- **Delete-as-you-replace:** delete superseded files/parsers immediately in the same slice. Zero unconsumed hooks or parked flags. Zero manual `.json`/SAF snapshot sync workflows (e.g., no manual openGym exports).

## 4. Theme Lock & Full Root Customization
- **ONLY `core/design/theme/HabitatPalette.kt`** may contain `Color(0x...)`, `Color.Black`, or `Color.White`. Every screen, `Dialog`, `ModalBottomSheet`, and popup reads `MaterialTheme.colorScheme` + `LocalHabitatDesignTokens`.
- **Base modes:** `SYSTEM`, `LIGHT`, `DARK`, `AMOLED_DARK`.
- **`Color Scope` setting (both supported):**
  - `UNIFIED` (default): one palette across the entire app.
  - `PER_TAB_ACCENT`: distinct accent tint per tab while strictly obeying the active Light/Dark/AMOLED base mode.
- Root token slots ready from Slice 0: color source (Preset / Dynamic / DIY + WCAG check), corner roundness, density, font pairing, `motionScale`, `simpleMode`, background style, nav bar style/order, `CelebrationStyle` (`EXPRESSIVE_MASCOT` vs `ABSTRACT_M3E_BURST`).
- Keep `LocalHabitatCardNestingDepth` dev check to flag nested cards.

## 5. Animation, Vibe & Easter Egg Contract
- **GPU-layer only:** press, bounce, shake, sheet backdrop depth (`0.94f`), and swipe-back parallax (`0.35f`) live inside `Modifier.graphicsLayer { ... }`. Never animate `Dp` padding/height/offset on hot frames.
- **Zero `onDraw` allocations:** precompute `Brush`, `Path`, `PathEffect`, and `TextLayoutResult` inside `remember(...)`.
- **Master `motionScale`:** `0x` / `simpleMode` / system `animator_duration_scale == 0` collapse springs to `snap()` via `LocalReducedMotion`. Pause all infinite loops off-screen / on `ON_STOP`.
- **Caps & finish:** `<= 28–40` celebration particles, transitions `<= 350–450ms` and mid-animation interruptible, `tabular` numerals (`tnum`) on all timers/counters, subtle haptics at meaningful snap points (toggleable), and stylus hover lift on Honor Pad 10.
- Easter eggs stay cosmetic/zero-cheat (double-tap nav pill search bubble, 5-tap secret mascot/quote reaction, deadpan `0m` bum-task roast, midnight-oil `2:00–5:00 AM` greeting, 40ms-staggered Gemini auto-tag pop).

## 6. Curbox Option C & Core Economy Contract (`CURBOX_API.md` v7)
- **Lane 1 (Time Bank Gatekeeper):** `REGISTER_UNLOCK_CONDITION` (`apiVersion >= 3`, immutable ID e.g. `habitat_timebank_v1`) pointing to exported, permissionless `CheckRequirementActivity` verifying `callingPackage == selectedCurboxPackage`, `condition_id`, and `request_id` (`<= 10m` elapsed, single-use, never unconditional approve). Zero `SET_APP_BLOCKER_GROUP(false)` bypass hacks (avoids 24h Change Delay).
- **Lane 2 (Hard Focus Lock & Early Re-Lock):** `START_FOCUS` (`exitable = false` for unbreakable focus, `ends_at` v4+, optional Pomodoro v7+ checking `focus_phase` so `BREAK` isn't mistaken for blocking). `STOP_FOCUS` allowed ONLY when `exitable == true`.
- **Bonus reads & hosting:** `SCREENTIME_TODAY`, `REELS_TODAY`, `USAGE_HISTORY` (v5, 28 days), `FOCUS_GROUP_DETAILS` SHA-256 tamper watch (v7; standalone groups honest count-only), `ICurboxListener` (v6+), `HOST_COMPANION` (v6+), opt-in `SET_DND`.
- **Forbidden commands (throw `SecurityException`):** `SAVE_FOCUS_GROUP`, `DELETE_FOCUS_GROUP`, `SET_APP_BLOCKER_GROUP`, `SET_KEYWORD_GROUP`, `SET_KEYWORD_BLOCKER`, `SET_REEL_BLOCKER`, `SET_REEL_COUNTER`, `SET_UI_HIDER`, `SET_GRAYSCALE_GROUP`.
- **Dual install safety:** discover via `queryIntentServices("neth.iecal.curbox.api.BIND")`; let user choose between release and debug builds and pin both binding + `REQUEST_PERMISSION` + callback validation to that single package. Remember `query()` = string JSON, `list()` = typed JSON.
- **Economy Modes:** `EXAM_BOTTLENECK` (stricter earn + high proof + protected small micro-break drips), `NORMAL`, `POST_EXAM_RELEASE` (looser recovery buffer). Single `TimeBankLedger` — zero side-door minute printing.

## 7. Security, Durability, IPC & R8
- API keys strictly in `LocalSecretVault` (`AndroidKeyStore` AES-256-GCM, `noBackupFilesDir`, `x-goog-api-key` header, excluded from backups/sync). Default Gemini model `gemini-3.5-flash-lite` + selectable presets + **free-text custom model ID**.
- Retry proof photos/drafts live in **`filesDir`** (NEVER `cacheDir`).
- Ban `projection = null` in every `ContentResolver.query(...)`. Guard `NotificationManagerCompat.notify` with explicit runtime permission check (no `[MissingPermission]` lint errors).
- Add wildcard `-keep` rules in `app/proguard-rules.pro` for every new `@Serializable` package in the same slice. No `org.jetbrains.kotlin.android` plugin (AGP 9.x built-in Kotlin).

## 8. 2-Speed Loop & Mandatory Reply Receipt
- **Inner loop (every slice):** `./gradlew :app:compileDebugKotlin` + hygiene check (line counts, banned colors outside `HabitatPalette.kt`) + targeted `--tests` ONLY for changed parsers/math.
- **Milestone gates (Slice 3 & Slice 6):** full `:app:testDebugUnitTest`, `:app:lintDebug`, and R8 `:app:assembleRelease` (single-DEX check: `classes*.dex == 1`).
- **End every slice with 4 sections:** `Changed` (files + line counts), `How & Why`, `Auto-Fixed`, `Verify` (2–3 preview taps + grep result). Update `RELEASE_NOTES.md` and 4-column `CHANGELOG.md` (`Feature | Code Written | Visible & Tappable | Tested on Device`). Never mark "Tested on Device" yourself.

## 9. Standing Slice 4.6+ Hygiene Laws
- **Tasks.org SQL Safety:** Never reference bare `deleted` inside `TasksOrg*` query projections or `WHERE` clauses (`Task_View` filters `_deleted=0` internally). Resolve columns dynamically via `cursor.columnNames` and return typed `HabitatResult`.
- **Zero Bottom Snackbars:** Zero `SnackbarHost`, `Snackbar`, or `showSnackbar` calls anywhere in the app. Use in-place morphing pill feedback (`HabitatInlinePillFeedback` / `HabitatUndoHost` pill overlay, ~1.8s auto-dismiss).
- **Precomputed Shape Morphs:** Never allocate `RoundedPolygon(` or `Morph(` inside `onDraw`/`drawBehind`/`drawWithContent` — cache in `ShapeMorphCache` / `remember(...)`.
- **Refactor In Place:** Zero parallel `*V2`/`*New`/`*Legacy`/`*Overhaul`/`*Temp` files. Keep `habitat.db` on explicit migrations and zero new `<uses-permission>` entries unless explicitly requested.

## 10. Standing Slice 4.7+ Engineering Rules
- **Live Docs First:** Before editing external IPC/API/Compose boundaries (`Curbox`, `Tasks.org`, `Compose BOM`, `Material 3`), check live upstream documentation or installed SDK platforms so unavailable targets (`android-37.1`) are cleanly tracked as `FALLBACK` rather than silently guessed.
- **OSS-First & Clean Vendoring:** Prefer well-licensed, zero-bloat OSS libraries or small vendored patterns under `core/oss/` (e.g., `ShardBurstCanvas.kt`, ISC pattern) and log every borrowed pattern/library in `THIRD_PARTY_NOTICES.md` with zero license/R8 bloat.
- **M3E Showcase Discipline:** Use connected `HabitatLiquidButtonGroup` bars, pure static multi-role gradient backdrops (`AMOLED` obsidian at `0%`), zero-alloc `Canvas` morphs (`800ms` pure 8-tooth gear morph with no outer ring), deferred `Activity.onStop()` launcher icon switching, and honest `IntegrationStateResolver` badges that never falsely display `Connected`.
