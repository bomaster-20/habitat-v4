# Habitat Companion V3 — Design Bible (Living Specification)

> **Status:** Wave 0 baseline (`1.0.0-rc1`, `versionCode = 10`, Room v5).  
> **AI Agents Warning:** Do **NOT** auto-start or chain into future waves. Execute **only** the single wave explicitly requested by the user, keep documentation in sync, and stop.

This document is the authoritative, living design and architecture specification for **Habitat Companion V3 (`com.habitat.companion.v3`)**. Every implementation wave (`Wave 1` through `Wave 12E`) updates this file with verified progress, decisions, and audit deltas.

---

## 1. Identity, Primary Devices & Engine-First Architecture

- **App / Package:** Habitat Companion V3 (`com.habitat.companion.v3`) — installs cleanly side-by-side with companion apps and never shares runtime storage with legacy V2.
- **License:** `GNU AGPL-3.0-or-later`. Upstream attributions remain preserved in `NOTICE.md`.
- **Toolchain Baseline:** AGP `9.1.1`, Gradle `9.3.1`, Kotlin `2.2.21`, KSP `2.3.4`, JDK `21`, Room `2.7.1` (schema v5), `material3:1.5.0`, `kizitonwose/Calendar:2.10.1`, `health-connect:1.1.0`, `zxing:core:3.5.3`, `minSdk = 26`, `targetSdk = 36`, `compileSdk = 37`. No `org.jetbrains.kotlin.android` plugin.
- **Primary Devices:**
  - **Phone:** Samsung Galaxy S21 FE (`SM-G990E/DS`) — compact vertical cockpit, One UI battery considerations.
  - **Tablet:** Honor Pad 10 PaperMatte — wide adaptive rail/list-detail layouts, MagicOS background guidance, Wi-Fi-only safe (`android.hardware.telephony` `required="false"`).
- **Local-First & Zero-Backend Privacy:** Zero cloud backend, zero auth server, zero ads, zero Play Billing, zero analytics/Crashlytics, zero dynamic DEX loading. Foreground-only sync across companion spokes.
- **Strict Dependency Boundaries (single `:app` module):**
  - `core/domain/` — **pure Kotlin ONLY** (zero `android.*` imports). Models, engines, parsers, deduplicators, RNG, validation, and contracts.
  - `core/data/` — Room DB, DataStore preferences, encrypted backups (`HBTENC1` + allow-list JSON with poison-key guards), LAN QR sync crypto/merge/transport, `AndroidKeyStore` vault, opt-in Gemini REST client.
  - `core/design/` — Material 3 Expressive (`80%`) + restrained Curbox geometry (`20%`: AMOLED `#000000` / warm Paper light, `1px` hairlines, tabular numerals), cached `StippleCanvas`, reduced-motion-safe motion tokens.
  - `integration.*` (never `.int.*`) — dormant-by-default spoke adapters depending only on `core/domain/` contracts (`curbox`, `tasks`, `calendar`, `anki`, `healthconnect`, `fitness`, `financealerts`).
  - `feature/*` & `ui/*` — thin Compose screens bound to immutable state flows.
- **Engine-First, UI-Last Rule:**
  - **Waves 1–11:** Domain math, Room migrations, IPC/provider gateways, parsers, security, negative tests, and minimal wiring only.
  - **Waves 12A–12E:** Visual redesign, navigation/IA cleanup, animated expressive chrome, custom quote studio, and accessibility/RTL polish.
- **Repo Hygiene:**
  - Zero copyrighted story text anywhere in the repo (original dark-fantasy default pack + local JSON story pack importer).
  - Zero real bank SMS, balances, API keys, credentials, or `.keystore`/`.jks` files committed.
  - Zero broad storage permissions (`READ_EXTERNAL_STORAGE`, `READ_MEDIA_*`), zero `CAMERA`, zero `RECEIVE_SMS`, zero `READ_HEALTH_DATA_IN_BACKGROUND`.

---

## 2. Per-Integration Onboarding & Celebrations

Every spoke is **opt-in and defaulted OFF** so new users start with a calm, uncluttered app and unlock capabilities progressively.

1. **Progressive Discovery:**
   - Each integration card presents a clear plain-language purpose, exact permission scope (read-only vs opt-in write), and accurate install status.
   - Android 14+ system APEX detection must be respected (e.g., Health Connect must query `HealthConnectClient.getSdkStatus(context)` rather than assuming Play Store package `com.google.android.apps.healthdata` exists).
   - openGym links and package detection must reflect current official distribution rather than stale hardcoded guesses.
2. **Guided Setup States:**
   - Canonical state machine per spoke: `DISABLED` → `APP_MISSING` / `UPDATE_REQUIRED` → `PERMISSION_MISSING` → `READY` → `SYNC_ERROR`.
   - Sideloaded Android 13–16 guidance surfaces One UI / MagicOS battery and "Allow restricted settings" steps right when needed for `READ_SMS` or Notification Access.
3. **Grounded Celebrations:**
   - First successful spoke connection, first earned Time Bank block, first weekly boss clear, and major PR milestones emit subtle haptic + cached-canvas celebratory feedback.
   - Celebrations strictly honor `animator_duration_scale == 0` / reduced-motion preferences and never block user actions or rely on noisy popups.
   - **No dead-end affordances:** Unwired or unsupported features must be hidden or clearly marked unavailable until implemented.

---

## 3. Anti-Bum-Time Friction Gate, Quotes/Warnings, Curbox Tamper Watch & Emergency Override

Habitat protects deep focus without degrading into punitive dark patterns or fake security theater.

1. **Anti-Bum-Time Friction Gate (Wave 1 / Wave 2):**
   - Leisure/distraction spending draws from earned **Time Bank** balance (`Long` integer minutes/seconds — never floating-point drift).
   - Attempting to spend beyond available earned budget triggers an intentional, calm friction gate (brief pause/reflection prompt, configurable quote/warning, and clear opportunity-cost display) rather than guilt-tripping language.
2. **Customizable Quotes & Warnings:**
   - Users author, curate, toggle, and categorize personal grounding quotes and friction warnings locally (stored in Room/DataStore, included cleanly in allow-list backups, zero copyrighted bundles).
   - Default pack ships strictly original, concise stoic/dark-fantasy reflections.
3. **Curbox Tamper Watch — Verified API v7 Capabilities & Limits:**
   - Habitat binds to Curbox over `ICurboxApi.aidl` (API v7) and never exposes stop, pause, disable, or bypass controls in Curbox integration UI or domain logic.
   - **Exact detection (Focus Groups):** `list("FOCUS_GROUP_DETAILS")` returns sorted `packages` and sorted `websites` lists alongside `blockMode` and `exitable`. Combined with `ICurboxListener.onChanged("FOCUS_GROUPS")` (plus slow fallback polling), Habitat can compute a deterministic SHA-256 baseline hash and detect exact additions, removals, swaps, or rule changes.
   - **Count/State detection only (Standalone Groups):** `APP_BLOCKER_GROUPS`, `KEYWORD_GROUPS`, and `GRAYSCALE_GROUPS` expose only `id`, `name`, `isActive`, and integer `apps`/`keywords` counts (no package/keyword arrays). Habitat can detect active-state flips, renames, deletions, and count changes — **not** 1-for-1 swaps inside those standalone groups.
   - **Honest UI requirement:** Tamper-watch status surfaces must transparently distinguish exact Focus Group hashing from count-only monitoring on standalone groups.
   - **Mutation guardrail:** Although AIDL v7 exposes `SAVE_FOCUS_GROUP` and `DELETE_FOCUS_GROUP`, Habitat must never invoke weakening mutations.
4. **Emergency Override Policy:**
   - **Curbox Goal-Locks:** Strictly immutable from Habitat — zero "Turn Off Locks", pause, or bypass API/UI in `integration/curbox/` or `feature/*`.
   - **Habitat Soft Friction Gates (Time Bank / non-lock habits):** Must explicitly distinguish *soft self-regulation friction* (e.g., exam-week kindness reset, deliberate cooldown-logged manual override with transparent ledger entry and zero HP/XP debt) from Curbox hard locks.

---

## 4. Core Economy & All 8 Dedicated Integrations (Waves 1–9)

### Wave 1 — Core Time Bank Engine
- **Not yet implemented** in `1.0.0-rc1` (`grep` for `TimeBank` / `TIME_BANK` = 0 hits).
- Pure-Kotlin ledger under `core/domain/` with immutable append-only earn/spend entries (`Long` minor time units), deterministic balance fold, daily/weekly rollover caps, soft friction-gate evaluator, and exam-week reset kindness (zero negative debt).
- Backed by Room schema migration (advancing cleanly beyond v5 with exported schema JSON and migration tests).

### Wave 2 — Curbox Deepening (`integration/curbox/`)
- Upgrade `CurboxContract.kt` and `AndroidCurboxGateway.kt` beyond one-shot `FOCUS_ACTIVE` / `FOCUS_GROUPS` queries.
- Add `FOCUS_GROUP_DETAILS` SHA-256 baseline hashing, `APP_BLOCKER_GROUPS` / `KEYWORD_GROUPS` / `GRAYSCALE_GROUPS` metadata/count snapshots, lifecycle-aware `ICurboxListener` registration for `onChanged("FOCUS_GROUPS")`, and reconnect backoff while keeping **zero** lock-weakening calls.

### Wave 3 — Optional BYOK Gemini Vault & AI (`core/data/security/`, `core/data/ai/`)
- Harden `LocalSecretVault` (`AndroidKeyStore` AES-256-GCM) and `GeminiRewardEvaluator` (default **OFF**, HTTPS-only to `generativelanguage.googleapis.com`, strict timeout & offline fallback, poison-key guarantee ensuring API keys never enter backups or logs).
- Audit prompt/response schemas for deterministic integer bounds so AI evaluation can never corrupt core ledger or boss HP math.

### Wave 4 — Tasks.org Integration (`integration/tasks/`)
- Harden foreground-only `org.tasks.opentasks` `ContentProvider` sync (`READ_TASKS` only), recurrence/priority mapping, incremental delta sync, and clean separation of `TASKS` destination routing (fixing the current `MainActivity.kt:1280` route alias to `TodayScreen`).

### Wave 5 — Device Calendar Integration (`integration/calendar/`)
- Harden read-only `CalendarContract.Instances` queries (`READ_CALENDAR` only), multi-calendar filtering, all-day/DST timezone correctness, and eliminate duplicate Calendar display on `TodayScreen` (`TodaySpokeCards` vs `TodayTimelineStrip`).

### Wave 6 — AnkiDroid Integration (`integration/anki/`)
- Keep vendored `FlashCardsContractSubset.kt` strictly **read-only** (`ContentResolver.query` only; zero writes even though AnkiDroid's platform permission string is named `READ_WRITE_DATABASE`).
- Add graceful "Enable AnkiDroid API" state detection, deck-level review delta extraction, and Time Bank / RPG synergy event emission.

### Wave 7 — Health Connect Integration (`integration/healthconnect/`)
- Keep `HealthConnectClient.getSdkStatus(context)` as the single source of truth for availability on Android 14+ APEX devices (fixing `ExternalAppLauncher.isInstalled(HEALTH_CONNECT)` false negative).
- Strictly foreground-only reads (`READ_STEPS`, `READ_SLEEP`, `READ_EXERCISE`, `READ_HEART_RATE`, `READ_NUTRITION`, `READ_TOTAL_CALORIES_BURNED`; zero background read permission).

### Wave 8 — openGym Integration (`integration/fitness/`)
- Verify and update official install link and actual Android package IDs in `ExternalAppLinks.kt` and `ExternalAppLauncher.kt` (replacing stale GitHub-only URL and guessed `com.opengym` / `io.opengym` IDs).
- Harden zero-permission SAF `OpenDocument` JSON backup importer (`OpenGymImporter.kt`) with PR delta extraction and malformed-file negative tests.

### Wave 9 — Egypt Finance Alerts (`core/domain/finance/`, `integration/financealerts/`)
- Fix `AndroidFinanceSmsScanner.kt` hard limits (`LOOKBACK_MS = 14 days`, `MAX_MESSAGES = 200`) with configurable lookback windows, cursor pagination, and clear scan-window status reporting.
- Fix `EgyptFinanceAlertParser.kt` BiDi/Unicode isolate stripping (`\u200E`, `\u200F`, `\u202A`–`\u202E`, `\u2066`–`\u2069`), greedy Arabic merchant regex truncation (`16 يوم`, `Cai`, `PAYMOB-` leaks), and transaction-amount vs fee/balance disambiguation.
- Verify `FinanceAlertNotificationListenerService` `android:exported` attribute against Android 12+ system binding rules (`exported="false"` currently declared in `AndroidManifest.xml:97`).
- Add comprehensive negative test suites (OTPs, declines, negations, unconfirmed refunds, BiDi mixed-direction strings, SMS+push deduplication). Raw alert text is never persisted.

---

## 5. Bolted-On RPG Module & Synergy Bus (Waves 10–11)

The RPG module bolts cleanly onto core productivity & Time Bank events via pure-Kotlin domain contracts so disabling RPG never breaks Today, Tasks, Calendar, Finance, or Curbox.

### Wave 10 — Content Depth, Story Pack Importer, Pixel Dungeon, Skill Tree & Economy
- **52 Weekly Bosses:** Annual rotation of 52 distinct bosses with deterministic scaling, themes, and exam-week reset kindness (zero HP/XP debt).
- **Local Story Pack Importer:** Zero copyrighted text bundled in-app or in Git. Ships an original dark-fantasy default pack + validated JSON importer (schema check, size cap, poison/script-field rejection) for user-authored or community local packs.
- **Pixel / Hairline 2D Dungeon:** Evolves `DungeonMapCanvas` with optional crisp stepped/pixel geometry, minimal glowing player dot (no cartoon hero sprite), branching procedural paths, scattered loot caches, shrines, camps, and boss finale.
- **5-Branch Skill Tree:** Expand from the current Slice 5C 3-branch catalog (`FOCUS`, `DISCIPLINE`, `RESILIENCE`, 12 nodes) to a full **5-branch** Skill Tree with dual Visual Graph + List views.
- **Shop & Relic Forging:** Deterministic crafting/forging sinks converting duplicate relics and earned shards into non-pay-to-win cosmetics, boss themes, and balanced boon upgrades.
- **5 Gambling / Risk-Reward Modes:** Five transparent, purely virtual, deterministic RNG mini-modes (zero real money, zero ads, strict loss caps protecting exam-week morale and core productivity stats).

### Wave 11 — Synergy Bus, Wrapped & Setup Builder
- **7 Cross-Integration Synergies:** Event-driven pure-Kotlin synergy bus linking verified habits across spokes (e.g., Focus + Anki review, Sleep + Morning Frog, openGym PR + Boss Crit, Calendar Block + Focus Streak, Finance No-Spend + Time Bank Bonus, Tasks Clear + Loot Cache, Multi-Spoke Daily Combo).
- **Period Wrapped (Local Recap):** On-device weekly/monthly/annual recap generated purely from persisted Room records (exportable as redacted local summary image/text, zero cloud upload).
- **Setup Builder:** Declarative wizard/preset builder letting users compose which spokes, RPG depth, synergy rules, and Time Bank policies are active for a given season (e.g., *Exam Mode*, *Deep Build*, *Minimalist*).

---

## 6. Phase D — Flagship UI Waves (Waves 12A–12E)

Executed **only after** Waves 1–11 engines and tests are verified:

- **Wave 12A — Navigation, IA & Bug Cleanup:**
  - Give `Tasks` its own dedicated screen instead of aliasing `TodayScreen` (`MainActivity.kt:1280`).
  - Deduplicate `Today Agenda` (`TodaySpokeCards.kt`) vs `Today Timeline` (`TodayTaskComponents.kt`) on `TodayScreen`.
  - Fix `JourneyScreen` third sub-tab clipping (`Story & Relics` → `Story &`) on compact phone widths (`Modifier.weight(1f)` + `maxLines = 1` without ellipsis/shorter label).
  - Audit `HubScreen` `AnimatedContent` transitions for any overlapping frame flicker across `HubCategoryId` rows.
  - Ensure pure AMOLED `#000000` stays truly un-tinted when `BackgroundStyle.SOLID` is active and clarify/retune `TINTED` radial glow strength so PaperMatte/AMOLED presets never produce muddy olive/gold tints accidentally.
- **Wave 12B — Adaptive Canvas & Pixel/Stipple Visual Craft:** Refine `StippleCanvas` offscreen caching, `DungeonMapCanvas` clarity across phone/tablet, and tabular numeral density.
- **Wave 12C — Animated Expressive Tab Icons & Chrome:** Spring-driven animated Material 3 Expressive tab icons for `HabitatFloatingPillNavBar` (phone) and `HabitatWideNavigationRail` (tablet), respecting `animator_duration_scale == 0`.
- **Wave 12D — Custom Quote & Friction Warning Studio:** Full local editor, pack manager, preview card, and category tagging for anti-bum-time quotes and warnings.
- **Wave 12E — Flagship Polish, RTL, Accessibility & Release Gate:** Arabic/BiDi RTL layout verification, `48.dp` minimum touch targets, `contentDescription` / `testTag` completeness, frame-budget audit, full R8 single-DEX release verification.

---

## 7. 29-Wave Progression Status Table (Locked Core-First Plan)

| Wave | Phase | Scope | Status |
| --- | --- | --- | --- |
| **0** | Baseline | Design Bible, Re-Import Guard & Read-Only Audit (`HabitatDatabase` v5; Curbox `FOCUS_GROUP_DETAILS` vs count-only standalone groups; `SkillTreeModels.kt` 3 branches / 12 nodes, no `Urge-Parry`/`Deep Current`) | `[x]` |
| **1A** | Phase 1 — Cores | 29-Wave Doc Sync, De-Spaghetti Refactor & Typed `HabitatEventBus` Spine | `[x]` |
| **1B** | Phase 1 — Cores | Time Bank & Customizable Anti-Bum Friction Core (rotating quotes, emojis, `"Am I choosing to be a bum?"`, consequences, Dev Lab hooks) | `[x]` |
| **1C** | Phase 1 — Cores | Integration Intro, Selectable Celebrations (**puppy/mascot vs. M3E burst**) & `SynergyRegistry` Core | `[x]` |
| **2** | Phase 2 — Integrations | Curbox (`FOCUS_GROUP_DETAILS` hash watch + `onChanged("FOCUS_GROUPS")`, standalone counts/state only) | `[ ]` |
| **3** | Phase 2 — Integrations | BYOK Gemini AI (`LocalSecretVault`, offline fallback, strict bounds) | `[ ]` |
| **4** | Phase 2 — Integrations | Tasks.org (Read+Write) | `[ ]` |
| **5** | Phase 2 — Integrations | Calendar (Read+Write + Movie `-1h/+1h` Auto-Pass) | `[x]` |
| **6** | Phase 2 — Integrations | AnkiDroid (Read-only + nested tree model) | `[x]` |
| **7** | Phase 2 — Integrations | Health Connect `1.1.0` (`getSdkStatus` fix, foreground-only reads) | `[x]` |
| **8** | Phase 2 — Integrations | openGym (Play Store/GitHub parity + SAF folder + HC bridge) | `[x]` |
| **9** | Phase 2 — Integrations | Egypt Finance Engine (EN/AR minor-unit parser, BiDi fix, `exported="true"` listener, `±5m` dedup & Cinema hook) | `[x]` |
| **10A** | Phase 3 — RPG Engines | Shared RPG Core & Economy Spine (zero UI yet) | `[x]` |
| **10B** | Phase 3 — RPG Engines | 52-Boss / Acts / Mega Boss / JSON Story Pack Importer | `[x]` |
| **10C** | Phase 3 — RPG Engines | Procedural Dungeon Graph & Movement (synced tasks, zoom-out path log) | `[x]` |
| **10D** | Phase 3 — RPG Engines | Dungeon Combat, Critters & 2-Day Permadeath | `[x]` |
| **10E** | Phase 3 — RPG Engines | 5-Branch Skill Tree DAG | `[x]` |
| **10F** | Phase 3 — RPG Engines | Shop, Relic Shards & Forging | `[x]` |
| **10G** | Phase 3 — RPG Engines | Isolated Virtual Gambling (all 5 modes; Bum Time when RPG OFF, Gold + Bum Time when RPG ON) | `[x]` |
| **10H** | Phase 3 — RPG Engines | Weekly 7-stat + Yearly 14-page Wrapped Engine | `[x]` |
| **11** | Phase 4 — Glue | All 7 Cross-Integration Synergies + Live `ON_RESUME` Setup Builder State (only Curbox + AI Proof default ON) + `habitatv3://pair` QR sync extension | `[ ]` |
| **12A** | Phase 5 — UI & Craft | Design System, Pure AMOLED / Warm Paper, V2 Theme Editor, Chrome, Flexible 3–8+ Tab Bar & Double-Tap Search Bubble | `[x]` |
| **12B** | Phase 5 — UI & Craft | Morphing Animated Tab Icons, Selectable Celebration Overlay, Wiggly Downloading Bar, 20s Friction Gate, Quote Studio & `?` Hints | `[x]` |
| **12C** | Phase 5 — UI & Craft | Core Screens, Setup Builder, Finance Overhaul, Nested Anki Browser, Profile+Heatmap, Settings Overhaul & Dev Lab UI | `[x]` |
| **12D** | Phase 5 — UI & Craft | Stipple Bosses & 5-Branch Skill Tree Canvas | `[x]` |
| **12E** | Phase 5 — UI & Craft | Shop, Forging, Gambling Animations & Wrapped UI | `[x]` |
| **12F** | Phase 5 — UI & Craft | **Pokémon R/S/E Pixel Art Asset & Sprite Pipeline** | `[x]` |
| **12G** | Phase 5 — UI & Craft | **Pixel Dungeon Canvas, Stone-Brick Frame, Wipe & Zoom-Out Map** | `[x]` |
| **12H** | Phase 5 — UI & Craft | True Tablet Multi-Pane Scaling & Final S21 FE / Honor Pad 10 QA | `[x]` |

---

## Appendix A — Wave 0 Read-Only Audit Baseline (Verified Paths)

All findings below were verified directly against files on disk during Wave 0 (`1.0.0-rc1`, `versionCode = 10`, Room v5). Zero source files were modified in Wave 0.

1. **Curbox AIDL v7 (`app/src/main/aidl/neth/iecal/curbox/api/ICurboxApi.aidl:5-13`, `ICurboxListener.aidl:3-5`, `integration/curbox/AndroidCurboxGateway.kt:54-108`):**
   - Current gateway performs one-shot binds only (`apiVersion`, `isGranted`, `query(FOCUS_ACTIVE)`, `list(FOCUS_GROUPS)`, `execute(CMD_START_FOCUS)`) and unbinds immediately; `ICurboxListener` is unused.
   - `docs/reference/curbox/CURBOX_API.md` confirms `FOCUS_GROUP_DETAILS` (line 568) exposes sorted `packages` + `websites`, and `onChanged("FOCUS_GROUPS")` (lines 334–335) fires on group edits. Standalone `APP_BLOCKER_GROUPS`, `KEYWORD_GROUPS`, and `GRAYSCALE_GROUPS` (lines 569–579) expose counts/state only — not selected contents.
2. **Manifest Permissions (`app/src/main/AndroidManifest.xml:8-25, 46-47, 57-68, 95-103`):**
   - Exact 12 `<uses-permission>` entries (`INTERNET`, `ACCESS_NETWORK_STATE`, `READ_CALENDAR`, `org.tasks.permission.READ_TASKS`, `com.ichi2.anki.permission.READ_WRITE_DATABASE`, `READ_SMS`, and 6 read-only Health Connect permissions), plus `android.hardware.telephony` `required="false"`.
   - `FinanceAlertNotificationListenerService` currently sets `android:exported="false"` (line 97) — flagged for Wave 9 verification on Android 12+.
3. **Screenshot Bugs Traced to Code:**
   - `MainActivity.kt:1280` aliases `UiDestinationId.TASKS.name` directly to `TodayScreen(...)` — **fixed in Wave 1A** (`feature/tasks/TasksScreen.kt`).
   - `TodayScreen.kt:305, 322` renders both `CalendarSpokeCard` (`Today Agenda`, `TodaySpokeCards.kt:340`) and `TodayTimelineStrip` (`Today Timeline`, `TodayTaskComponents.kt:142`) — **fixed in Wave 1A** (`TodayTimelineStrip` deleted).
   - `JourneyScreen.kt:96, 298-318` places `"Story & Relics"` inside `Modifier.weight(1f)` with `maxLines = 1` and no ellipsis/short label — **fixed in Wave 1A** (shortened to `"Relics"` with `TextOverflow.Ellipsis`).
   - `HubScreen.kt:681-718` iterates `HubCategoryId.entries` once; duplicate rows and repeated `No Weekly Boss yet` / `DAILY RECAP` cards on `JourneyScreen` (`lines 458-596`) are stitching artifacts or brief `AnimatedContent` transition overlaps — Wave 1A added explicit `contentKey` on `HubScreen`'s `AnimatedContent`.
   - `HabitatLiquidBackground.kt:66-119` overlays gold/positive radial gradients over `#000000` when `BackgroundStyle.TINTED` or `ANIMATED_LIQUID_GRADIENT` is selected (`Solid` draws nothing) — deferred to Wave 12A.
4. **SMS Scanner & BiDi Parser (`integration/financealerts/AndroidFinanceSmsScanner.kt:32-33, 56-65`, `core/domain/finance/EgyptFinanceAlertParser.kt:74-79, 223-227`):**
   - Hardcoded 14-day lookback (`LOOKBACK_MS = 14L * 86_400_000L`) and `MAX_MESSAGES = 200` cap with no pagination.
   - Greedy mixed Arabic/Latin merchant regex (up to 36 chars) and narrow stop-word strip leak fragments (`16 يوم`, `Cai`, `PAYMOB-`); BiDi isolates are not stripped, and amount regexes pick the first match unconditionally.
5. **openGym & Health Connect Detection (`core/domain/integration/ExternalAppLinks.kt:48, 82-84, 224`, `integration/ExternalAppLauncher.kt:24-35, 63`, `integration/healthconnect/AndroidHealthConnectGateway.kt:51-56`, `core/domain/ui/SetupStatusResolver.kt:156`):**
   - openGym uses GitHub Releases URL with `packageName = null` and guessed `com.opengym`/`io.opengym` IDs.
   - `ExternalAppLauncher.isInstalled(HEALTH_CONNECT)` checks Play Store package `com.google.android.apps.healthdata`, causing false "App Missing" status on Android 14+ where Health Connect is a system APEX module despite `AndroidHealthConnectGateway` calling `HealthConnectClient.getSdkStatus(context)`.
6. **Skill Tree Baseline (`core/domain/rpg/SkillTreeModels.kt`):**
   - Current Slice 5C catalog contains 3 branches (`FOCUS`, `DISCIPLINE`, `RESILIENCE`, 12 nodes). Legacy draft names (`Urge-Parry`, `Deep Current`) do not exist in the codebase.

---

## Appendix B — Wave 1A Spaghetti Inventory & Event Bus Baseline

- **Typed Pure-Kotlin Event Bus (`core/domain/bus/`):**
  - `HabitatEvent.kt` (`EventSource` enum + sealed interface `HabitatEvent` with 33 primitive/value-typed events; zero `android.*` imports).
  - `HabitatEventBus.kt` (`HabitatEventBus`, `ofType<T>()`, `DefaultHabitatEventBus` with `replay = 0`, `extraBufferCapacity = 64`, `BufferOverflow.DROP_OLDEST`).
  - Unit tests: `app/src/test/kotlin/com/habitat/companion/v3/core/domain/bus/HabitatEventBusTest.kt` (`113/113` total unit tests passing).
- **Extracted App Spine (`app/`):**
  - `HabitatAppContainer.kt` (process-scoped singletons + single `HabitatEventBus` instance).
  - `HabitatSpokeCoordinator.kt` (foreground `ON_RESUME` spoke sync, Curbox start, openGym SAF import, SMS scan + event emissions).
  - `HabitatBackupCoordinator.kt` (SAF JSON/`.hbtenc` backup, UI preset, Tier-2 extension manifest I/O).
  - `HabitatNavigationHost.kt` (route host, adaptive `Scaffold` chrome, task/boss/dungeon/sync event emissions).
- **Top 10 Largest `.kt` Files (Before → After Wave 1A):**
  - `MainActivity.kt`: `1,713` → `311` lines (de-god-filed into `app/`).
  - `HubCategoryDetailScreen.kt`: `1,116` lines (split target in Phase 5 / Wave 12C).
  - `HabitatNavigationHost.kt`: `1,092` lines (new extracted host; candidate for route-group splitting in Waves 11–12C).
  - `JourneyScreen.kt`: `962` → `965` lines.
  - `TodayTaskComponents.kt`: `888` → `689` lines (redundant `TodayTimelineStrip` removed).
  - `HubScreen.kt`: `815` → `816` lines.
  - `RoomHabitatRepository.kt`: `730` lines.
  - `LanSyncAndBackupSection.kt`: `716` lines.
  - `SettingsSearchCatalog.kt`: `708` lines.
  - `DungeonMapCanvas.kt`: `548` lines / `SkillTreeScreen.kt`: `546` lines.
- **Exported Room Schemas (`app/schemas/com.habitat.companion.v3.core.data.db.HabitatDatabase/`):** `2.json`, `4.json`, `5.json` (`HabitatDatabase` untouched at `version = 5`).
- **`habitatv3://pair` LAN QR Sync Files (preserved untouched):** `MainActivity.kt`, `app/HabitatNavigationHost.kt` (wiring), `core/domain/sync/LanPairingModels.kt`, `core/data/sync/LanSyncCrypto.kt`, `core/data/sync/LanSyncMerger.kt`, `core/data/sync/LanSyncTransport.kt`, `core/data/sync/QrCodeRenderer.kt`, `feature/hub/LanSyncAndBackupSection.kt`, `feature/budget/HubScreen.kt`, `feature/hub/HubCategoryDetailScreen.kt`.
- **Deferred Unreferenced `*Port.kt` Files (kept untouched for Waves 2–9):** `AnkiPort.kt`, `CalendarPort.kt`, `CurboxPort.kt`, `FinanceAlertsPort.kt`, `FitnessPort.kt`, `HealthConnectPort.kt`, `TasksPort.kt`.

---

## Appendix C — Wave 1B Finalized Economy & Friction Defaults

- **Time Bank Economy (`core/domain/timebank/`):**
  - Focus reward math: `<15m -> 0`, `25m -> +5m`, `50m -> +10m`, `90m -> +18m` (generic `1m per 5m` rounded down for `15..180m`).
  - Rewards: AI Proof `+5m`, Anki S1 `+15m`, Anki S2 `+10m`, Boss Defeat `+45m`, Gold Exchange `30 Gold -> +10m`.
  - Daily Category Caps (`00:00` local reset): `LABS = 30m`, `LECTURES = 20m`, `TASKS_MISC = 40m`, `ANKI = 25m` (`FOCUS`, `BOSS`, `GOLD_EXCHANGE` uncapped by category caps).
  - Weekend default: `FRIDAY` & `SATURDAY` (Egypt Fri–Sat; configurable for users abroad). Hard cap: `1` auto free weekend + max `1` earned extra/week.
  - Free Weekday Pass: max `2/month` (blocked during exam week, incomplete weekly required tasks, active rule-break cooldown, weekend/already active, or active override debt).
  - Early Re-Lock Refund: whole unused minutes returned (`10m` started, re-locked at `60s` → `+9m`; `10m+` → `0m`; backwards clock skew clamped; no double refund).
- **Anti-Bum Friction Core (`core/domain/friction/`):**
  - Minimum countdown floor: hard `20s` breathing countdown (lowering below 20s is clamped and classified `SEVERE`).
  - Consequences: `24h` default cap-raise / rule-loosening cooldown, `15m` default `OVERRIDE_DEBT`, `25` suggested RPG Gold penalty emitted via event bus for Wave 10A, permanent `rule_break_records` audit ledger.
  - Built-in editable quote pools (with fallback safety nets so pools can never be emptied):
    - `GATE_REALITY_CHECK`: **15** distinct quotes with emojis.
    - `TYPED_VERIFIER`: **5** rotating confessions led by **`"Am I choosing to be a bum?"`**.
    - `CURBOX_TAMPER_CALLOUT`: **5** distinct blunt callouts led by `"What the fuck are you doing? Why are you being a bum?"`.
- **Persistence (`HabitatDatabase` v5 → v6, `MIGRATION_5_6`, `6.json`):**
  - Added `time_bank_entries`, `active_bum_sessions`, `free_weekday_passes`, `friction_quotes`, `rule_break_records`, and `friction_cooldowns` (zero `fallbackToDestructiveMigration()`).
  - Additive optional fields added to `HabitatBackupDto` preserving `schemaVersion = 1` backward compatibility and poison-key guard.
- **Headless Dev Lab (`app/HabitatDevLabController.kt`):** Guarded by `devLabEnabled` (defaults `false`); synthetic rows marked `isSyntheticDev = true` and cleared selectively.

---

## Appendix D — Wave 1C Finalized Onboarding, Celebrations & SynergyRegistry Contracts

- **`HabitatModuleId` (11 modules — `core/domain/onboarding/OnboardingModels.kt`):**
  - Default **ON** (`defaultEnabledInSetup = true`): **`CURBOX`**, **`GEMINI_AI`**.
  - Default **OFF** (`defaultEnabledInSetup = false`): `TASKS_ORG`, `CALENDAR`, `ANKI_DROID`, `HEALTH_CONNECT`, `OPEN_GYM`, `FINANCE_ALERTS`, `LAN_SYNC`, `RPG_ENGINE`, `GAMBLING_STAKES`.
  - Bridges 1:1 with Tier-1 `IntegrationId` via `toIntegrationIdOrNull()`, `fromIntegrationId()`, and `fromEventId(raw)` (zero duplicate Tier-1 spoke enums).
- **`IntegrationIntroCatalog`:** 11 complete, honest `IntegrationIntroSpec` entries grounded strictly in verified capabilities (Anki read-only, Calendar zero Gmail OAuth, openGym Play Store + GitHub parity, Curbox `FOCUS_GROUP_DETAILS` exact hash vs standalone counts-only).
- **`CelebrationStyle` (toggleable):** `EXPRESSIVE_MASCOT` (default — cute animated puppy/badge) and `ABSTRACT_M3E_BURST` (icon/relic/confetti burst).
- **`CelebrationEventKind`:** `INTEGRATION_ACTIVATED`, `SYNERGY_UNLOCKED`, `BOSS_DEFEATED`, `RELIC_CHEST_OPENED`, `RELIC_FORGED`, `GAMBLING_JACKPOT`, `WRAPPED_MILESTONE`.
- **`ActivationSimulationPlan`:** 4 honest local steps (~`1,600ms` total, cancellable, zero fake MB/DEX downloads); collapses to 1 instant step when `reducedMotionEnabled == true`.
- **`SynergyId` (7 synergies — `core/domain/synergy/`):**
  1. `ANKI_REVIEW_SHIELD_AND_RECALL_CHAIN` (`ANKI_DROID`, `CALENDAR`, `RPG_ENGINE`)
  2. `FITNESS_RECOVERY_COMBAT_LOOP` (`OPEN_GYM`, `HEALTH_CONNECT`, `RPG_ENGINE`)
  3. `FINANCE_BUDGET_DIVIDEND_AND_CINEMA` (`FINANCE_ALERTS`, `CALENDAR`; enhanced by `RPG_ENGINE`)
  4. `EXAM_WEEK_AUTO_LOCKDOWN` (`CALENDAR`, `CURBOX`; enhanced by `RPG_ENGINE`)
  5. `VOICE_TO_PROOF_PIPELINE` (`GEMINI_AI`, `TASKS_ORG`, `CALENDAR`, `CURBOX`)
  6. `SENSOR_AND_WAR_ROOM_SPLIT` (`LAN_SYNC`; enhanced by `HEALTH_CONNECT`, `FINANCE_ALERTS`, `RPG_ENGINE`)
  7. `SYNERGY_DISCOVERY_AND_INFOGRAPHIC` (`CURBOX`, `GEMINI_AI` — active on default setup)
- **Persistence & Coordination:** Isolated `habitat_onboarding` DataStore (`DataStoreOnboardingRepository`, keeping Room untouched at **`version = 6`**), process-scoped `HabitatOnboardingCoordinator` (loop-free `IntegrationActivated` → `SynergyUnlocked`), additive optional `onboardingState: OnboardingBackupDto? = null` (`schemaVersion = 1` preserved), and Dev Lab hooks (`simulateIntegrationIntro`, `simulateIntegrationCelebration`, `simulateSynergyCelebration`, `simulateRpgCelebration`).

---

## Appendix E — Wave 2 Finalized Curbox AIDL v7 & Tamper Watcher Contract

- **Verified AIDL v7 Surface (`CurboxContract.kt`, `AndroidCurboxGateway.kt`):**
  - Permitted queries (all string-typed JSON): `FOCUS_ACTIVE`, `SCREENTIME_TODAY`, `REELS_TODAY`.
  - Permitted lists (typed JSON): `FOCUS_GROUPS`, `FOCUS_GROUP_DETAILS` (v7+ with sorted `packages` and `websites` arrays), `APP_BLOCKER_GROUPS`, `KEYWORD_GROUPS`, `GRAYSCALE_GROUPS`, and `STATUS`.
  - Permitted listener events (`ICurboxListener.onChanged`, v6+/v7+): `"FOCUS"` and `"FOCUS_GROUPS"`, debounced by `500ms` with safe `ServiceConnection` and `RemoteException`/`DeadObjectException` handling.
  - Permitted command: **`START_FOCUS` only** (optional `ends_at` v4+). `CurboxContract.requirePermittedCommand()` throws `SecurityException` for every forbidden command (`SAVE_FOCUS_GROUP`, `DELETE_FOCUS_GROUP`, `STOP_FOCUS`, blocker toggles, DND, unlock condition commands, `HOST_COMPANION`).
  - Dormant `integration/curbox/CurboxPort.kt` deleted.
- **Honest Tamper Detection (`core/domain/curbox/CurboxTamperEngine.kt`):**
  - Deterministic, order-invariant SHA-256 `computeGroupHash()`.
  - Focus groups with v7 `FOCUS_GROUP_DETAILS` report exact removed/added packages and websites (`exactDiffAvailable = true`).
  - Older Curbox builds (`< v7`) and standalone groups (`APP_BLOCKER`, `KEYWORD`, `GRAYSCALE`) report counts/active-state changes only (`exactDiffAvailable = false`) — zero fabricated item names.
  - Initial baseline (`null`) and package switches (`neth.iecal.curbox` ↔ `neth.iecal.curbox.debug`) silently reset baseline without false alerts.
  - `alertOnAdditions = false` by default; early focus lock exit past a `60s` grace window emits `ACTIVE_FOCUS_ENDED_EARLY_SUSPECT`.
  - Baseline reset requires passing the Anti-Bum Friction Gate for `MODIFY_CURBOX_ALLOWLIST_SETTINGS`.
  - Disabling the Curbox check routes through `HabitatSpokeCoordinator.requestDisableCurboxCheck()` (`DISABLE_SPOKE` friction gate).
- **Persistence, Notifications & Permissions:**
  - Dedicated **`habitat_curbox`** DataStore (`DataStoreCurboxPreferencesStore`) keeps `HabitatDatabase` frozen at **`version = 6`** (`6.json` untouched).
  - Manifest adds **`android.permission.POST_NOTIFICATIONS`** only (`12 -> 13`), guarded at runtime on Android 13+ with graceful in-app alert queue fallback if denied. Zero `QUERY_ALL_PACKAGES`.
  - Background limitation: Android restricts persistent background service binds for non-FGS companion apps, so `ICurboxListener` binds during active/foreground lifecycle and `checkNow()` reconciles on foreground Curbox syncs.
  - Pure-JVM `CurboxJsonParser` uses `kotlinx.serialization.json` (`148/148` unit tests green).

---

## Appendix F — Wave 3 Finalized BYOK Gemini AI & Voice Task Contract

- **Configurable Model Presets (`core/domain/ai/AiConfigModels.kt`, zero `gemini-2.5-*` defaults):**
  - Default: **`gemini-3.5-flash-lite`** (fast structured multimodal verification).
  - Presets: **`gemini-3.8-flash`** (harder reasoning / exam gap filling) and **`gemini-4-hydrogen`** (thinking-enabled Gemini 4; `maxOutputTokens >= 2048` accounts for thinking tokens).
  - Custom model IDs supported with path-injection sanitization; HTTP `404` surfaces `MODEL_DEPRECATED_OR_404` explicitly without silently swapping the user's selected model.
- **Vault & Transport Security:**
  - API key lives strictly inside `LocalSecretVault` (`AndroidKeyStore` AES-256-GCM, `noBackupFilesDir`, atomic temp-file write, excluded from backups & LAN sync).
  - Outbound calls hit `https://generativelanguage.googleapis.com/v1beta/models/{modelId}:generateContent` strictly via **`x-goog-api-key`** header (`instanceFollowRedirects = false`, zero `?key=` query params).
  - Every HTTP/network error string is scrubbed via `AiKeyRedactor.sanitizeErrorMessage()`.
- **Strict Study Proof & 10-Min Offline Grace Queue:**
  - Anti-duplicate SHA-256 check rejects reused images over a 24h / 50-proof rolling window before any network call.
  - Zero silent auto-pass: `FAIL`, `DEFERRED_GRACE_WINDOW`, offline/timeout, HTTP `401/403/404/429/5xx`, missing key, `MAX_TOKENS`, `SAFETY_BLOCKED`, or missing `reason` **always pay `0m`**.
  - Queued photo metadata lives in **`habitat_ai`** DataStore (`DataStoreAiPreferencesStore`, keeping Room frozen at **`version = 6`**) while compressed image bytes live in `cacheDir/habitat_proof_drafts/` (auto-deleted on `PASS`, `FAIL`, or 10-minute expiry).
- **Non-Study, Voice & Exam Gap Contracts (Wave 4/5 Ready):**
  - `NonStudyEstimator`: 8 presets first, hard AI clamps (`5..240m` duration, `0..15m` reward), offline fallback.
  - `VoiceTaskParserModels` / `VoiceTaskValidator`: max `12` tasks/batch, preserves `proofContextTag` for Study Proof, ISO hint check, offline basic delimiter splitter.
  - `SpeechRecognizerIntentHelper`: delegates capture via `RecognizerIntent.ACTION_RECOGNIZE_SPEECH` (**zero `RECORD_AUDIO`**; manifest remains **`13`** permissions).
  - `ExamGapFillerValidator`: validates ISO dates, caps at `20` items, marks offline placeholders `needsManualConfirmation = true`.
  - Disabling AI Proof routes through `HabitatSpokeCoordinator.requestDisableAiProofCheck()` (`FrictionRuleId.DISABLE_AI_PROOF`, `SEVERE` gate).
  - Test baseline: **`158/158`** unit tests passing.

---

## Appendix G — Wave 4 Finalized Tasks.org Opt-In Read+Write Contract

- **Verified Provider Surface (`integration/tasks/TasksContract.kt`, `AndroidTasksGateway.kt`):**
  - Authority & Package: `org.tasks` / `content://org.tasks.opentasks/tasks` (`list` URI: `tasklists`).
  - Core baseline columns: `_id`, `title`, `status` (`STATUS_NEEDS_ACTION = 0`, `STATUS_COMPLETED = 2`), `due`.
  - Optional OpenTasks columns (`_uid`, `list_id`, `description`, `priority`, `rrule`, `completed`, `deleted`, `last_modified`) read defensively via `projection = null` and `getColumnIndex(col) >= 0` so schema drift across Tasks.org builds never crashes.
  - Lazy `Uri` initialization keeps `TasksContract` constants and RRULE helpers pure-JVM testable.
  - Dormant `integration/tasks/TasksPort.kt` deleted; `pullReadOnlyTasks()` preserved for existing callers (`Slice3SpokesTest`, `TodaySpokeCards`).
- **Opt-In Write Safety & Permissions:**
  - Manifest adds **`org.tasks.permission.WRITE_TASKS`** only (`13 -> 14`).
  - **`writeEnabled` in `habitat_tasks` DataStore defaults strictly to `false`**: even when Android grants `WRITE_TASKS`, zero inserts/updates occur unless the user explicitly enables write mode (`READ_WRITE_DISABLED_BY_USER` vs. `READ_WRITE_READY`).
  - When STT tasks arrive while write mode is OFF, denied, or Tasks.org is absent, they persist safely in `pendingLocalSttTasks` and merge cleanly into `GroupedTasksSnapshot` without duplicating once synced (matched via SHA-256 `idempotencyKey`).
- **Pure-Kotlin Domain (`core/domain/tasks/`):**
  - Separates `DAILY_HABIT`, `RECURRING_TASK`, `GOAL_HIGH_LEVERAGE`, and `ONE_OFF_TASK` (explicit `taskKindOverride` always wins).
  - Defaults to Egypt **Fri–Sat** weekend (`WEEKDAYS` → `MO,TU,WE,TH,SU`, `WEEKENDS` → `FR,SA`); accepts custom `weekendDays`.
  - Midnight daily-reset rollover (`evaluateDailyResets`) flips `isCompletedToday` → `false` for `DAILY_HABIT` items while preserving historical `completedEpochMs` and leaving non-habits completed.
  - Bridges directly into Wave 3 (`buildStudyProofRequest`, preserving exact title and `proofContextTag` with `listName` fallback) and carries `calendarStartIsoHint` / `calendarDurationMinutes` forward for Wave 5 (Calendar).
  - Disabling Tasks routes through `HabitatSpokeCoordinator.requestDisableTasksSpokeCheck()` (`DISABLE_SPOKE` friction gate).
- **Persistence & Verification:**
  - Isolated **`habitat_tasks`** DataStore (`DataStoreTasksPreferencesStore`) keeps `HabitatDatabase` frozen at **`version = 6`** (`6.json` untouched).
  - Test baseline: **`167/167`** unit tests passing.

---

## Appendix H — Wave 5 Finalized Calendar Opt-In Read+Write, Exam Detector & Auto-Pass Contract

- **Verified Provider Surface (`integration/calendar/CalendarContractConstants.kt`, `AndroidCalendarGateway.kt`):**
  - Uses `CalendarContract.Instances` (`[now - 7d, now + 60d]`) for reads so **recurring lectures/exams expand accurately**, `CalendarContract.Calendars` for visibility/writable discovery (`CALENDAR_ACCESS_LEVEL >= 500`), and `CalendarContract.Events` strictly for opt-in writes.
  - Lazy `Uri` initialization keeps constants pure-JVM testable; defensive `getColumnIndex >= 0` guards all cursor reads.
  - Dormant `integration/calendar/CalendarPort.kt` deleted; `fetchTodayAgenda()` preserved for existing callers (`Slice3SpokesTest`).
- **Privacy, Zero Gmail OAuth & Opt-In Write Safety:**
  - Manifest adds **`android.permission.WRITE_CALENDAR`** only (`14 -> 15`). Zero Gmail OAuth, zero `GET_ACCOUNTS`, zero `QUERY_ALL_PACKAGES`, zero network calls.
  - **`writeEnabled` in `habitat_calendar` DataStore defaults strictly to `false`**: even if Android grants `WRITE_CALENDAR`, writes return `SkippedWriteDisabled` and fall back into `localScheduledBlocks`.
  - Write dedup checks `[habitat:task=<taskKey>]` tags and matching normalized title + start ±5m before inserting.
- **Pure-Kotlin Domain & File Parser (`core/domain/calendar/`):**
  - `CalendarDomainEngine`: cross-calendar dedup (±5m / `sourceUid` / `habitatTaskKey`), editable exam/auto-pass/negation keywords, exam-week detection (`[today, today+7d]`, module codes like `NEU205`/`PAT210`) mapped to Wave 3's `KnownExamModule`, and `planEventFromTask` consuming Wave 4 hints (clamped `15..240m`, default `45m`).
  - **`-1h / +1h` Movie / Booking Auto-Pass:** Expands `[eventStart - 60m, eventEnd + 60m]` with strict safety filters — skips `isAllDay`, `isCancelledOrDeclined`, negated titles (`cancelled`/`refunded`/`watch later`), and overly long events (`> 6h` movie/booking, `> 16h` transit).
  - `ExamScheduleFileParser`: pure-JVM `.ics` (RFC-5545 folded lines, UTC `Z`, `VALUE=DATE`, skips `STATUS:CANCELLED`), `.csv` (quoted commas), and `.json` array parser, capped at `100` entries and never throwing on malformed input.
- **Coordination & Persistence:**
  - Isolated **`habitat_calendar`** DataStore keeps `HabitatDatabase` frozen at **`version = 6`** (`6.json` untouched).
  - Thin `CalendarSyncCoordinator` dedups `ExamWindowChanged` & `MovieWindowDetected` emissions (bounded `100`-key rolling set) and isolates Dev Lab simulations so `HabitatSpokeCoordinator` & `HabitatDevLabController` stay concise.
  - Disabling Calendar routes through `HabitatSpokeCoordinator.requestDisableCalendarSpokeCheck()` (`DISABLE_SPOKE`).
  - Test baseline: **`180/180`** unit tests passing.

---

## Appendix I — Wave 6 Finalized Strictly Read-Only AnkiDroid Contract

- **Verified Read-Only Contract (`integration/anki/AnkiContractConstants.kt`, `AndroidAnkiGateway.kt`):**
  - Aligned verbatim with vendored `com.ichi2.anki.HabitatFlashCardsContract` (`FlashCardsContractSubset.kt`).
  - Uses lazy `Uri` initialization for pure-JVM testability:
    - `DECKS_ALL_URI` = `content://com.ichi2.anki.flashcards/decks` (`deck_id`, `deck_name`, `deck_count` JSONArray `[learn, review, new]`).
    - `CARDS_URI` = `content://com.ichi2.anki.flashcards/cards` (`deck_id`, `reps`).
  - AnkiDroid exposes only one permission string: `com.ichi2.anki.permission.READ_WRITE_DATABASE` (**zero new manifest permissions**; total stays **`15`**).
  - **Strictly Read-Only Guardrail:** Only `contentResolver.query(...)` is called anywhere in `integration/anki/`; zero `insert`, `update`, `delete`, or `bulkInsert` calls exist. Dormant `integration/anki/AnkiPort.kt` deleted.
- **Zero-Fabrication `reviewedToday` Baseline Delta:**
  - Because `FlashCardsContract` provides cumulative lifetime `Card.REPS` and no `revlog` / `reviewed_today` column, `AndroidAnkiGateway.readDeckRows()` derives `reviewedToday` strictly from increases over the day's first persisted `Card.REPS` baseline stored in `habitat_anki` DataStore (`dailyBaselineDateIso` + `dailyBaselineRepsByDeckId`).
- **Nested `::` Deck Tree & Tracking Defaults (`core/domain/anki/AnkiDeckTreeBuilder.kt`):**
  - Arbitrary `::` nesting with canonical path normalization and implicit parent nodes (`deckId = null`).
  - **All decks unchecked by default** (`AnkiTrackingConfig`). Group tracking uses boundary-safe `prefix::` matching (`isPathInGroup`), exact non-double-counted rollups, and top-most root target summation.
  - Exam-module matching uses token boundaries `(?<![A-Z0-9])CODE(?![A-Z0-9])` against Calendar's `lastExamModuleCodes`, exposing `reviewShieldReady` for Wave 11 synergy glue.
- **Two-Stage Payout & Crash-Safe Idempotency (`core/domain/anki/AnkiStagePayoutEngine.kt`, `AnkiSyncCoordinator.kt`):**
  - Target presets: `25` / `50` (default) / `100` / `150`.
  - Stage 1 (`+15m`, `anki:<date>:s1`) and Stage 2 (`+10m`, `anki:<date>:s2`), daily cap `25m`.
  - Anti-cheat zero-review guard blocks payout when `reviewedToday == 0`. Small-backlog fairness handles `totalWorkload in 1 until configuredTarget`.
  - Double-checked idempotency checks BOTH `habitat_anki` DataStore stage markers AND `timeBankRepository.observeEntries()` `referenceId` so repeat syncs or crashes never double-credit or re-emit `AnkiStageCleared`.
- **Persistence & Test Baseline:**
  - Isolated **`habitat_anki`** DataStore keeps `HabitatDatabase` frozen at **`version = 6`** (`6.json` untouched).
  - Thin `AnkiSyncCoordinator` isolates bus dedup, payouts, and Dev Lab simulations from `HabitatSpokeCoordinator` (`550`) and `HabitatDevLabController` (`598`).
  - Test baseline: **`190/190`** unit tests passing.

---

## Appendix J — Wave 7 Finalized Strictly Read-Only Health Connect Contract

- **SDK & Availability Fix (`integration/ExternalAppLauncher.kt`, `core/domain/health/HealthAvailabilityResolver.kt`):**
  - Uses installed **`androidx.health.connect:connect-client:1.1.0`** (`gradle/libs.versions.toml`, unchanged).
  - Replaced hardcoded `com.google.android.apps.healthdata` `isInstalled()` / launch checks with `HealthConnectClient.getSdkStatus(context)` mapped via `HealthAvailabilityResolver`:
    - Android 14+ (`sdkInt >= 34`) `AVAILABLE` / `UPDATE_REQUIRED` → `OPEN_HEALTH_CONNECT_SETTINGS` (never false "App Missing").
    - Android < 14 (`sdkInt < 34`) `UPDATE_REQUIRED` → `OPEN_PLAY_STORE_UPDATE` (only place `LEGACY_PLAY_STORE_PACKAGE` is used).
    - `UNAVAILABLE` → `SHOW_UNAVAILABLE`.
- **Strictly Read-Only Aggregate Strategy & Permissions (`AndroidManifest.xml`, `AndroidHealthConnectGateway.kt`):**
  - Added **`android.permission.health.READ_ACTIVE_CALORIES_BURNED`** only (**`15 -> 16`** total `<uses-permission>`). Existing `HealthConnectRationaleActivity` (`ACTION_SHOW_PERMISSIONS_RATIONALE`) and `ViewPermissionUsageActivity` alias (`VIEW_PERMISSION_USAGE`) kept intact.
  - Zero `WRITE_*` Health permissions, zero `READ_HEALTH_DATA_IN_BACKGROUND`, zero `READ_HEALTH_DATA_HISTORY`, zero `QUERY_ALL_PACKAGES`, and **zero** `insertRecords()`/`updateRecords()`/`deleteRecords()` calls anywhere in `integration/healthconnect/`. Dormant `HealthConnectPort.kt` deleted.
  - Uses `HealthConnectClient.aggregate(...)` for `StepsRecord.COUNT_TOTAL`, `ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL`, `TotalCaloriesBurnedRecord.ENERGY_TOTAL`, `SleepSessionRecord.SLEEP_DURATION_TOTAL`, and `HeartRateRecord.BPM_AVG` to prevent Watch + phone double-counting.
  - Uses `readRecords(...)` for `NutritionRecord` (recording `metadata.dataOrigin.packageName` for Cronometer detection) and `ExerciseSessionRecord`, tolerating partial permissions cleanly (`PARTIAL_PERMISSIONS` vs `ALL_GRANTED`).
- **Recovery Score, Cronometer Targets & Wave 8 Bridge (`core/domain/health/`):**
  - `HealthTargetsConfig` user-editable defaults (not medical prescriptions): `8,000` steps, `420m` sleep, `2,600` kcal (`0` disables), `140g` protein (`0` disables), `cronometerRequireBothCaloriesAndProtein = true`, `calorieToleranceRatio = 0.90`.
  - `HealthRecoveryEngine.evaluateProgress()` re-normalizes weighted `recoveryScore` (`0..100`: sleep `35`, nutrition `30`, steps `25`, workout/active `10`) across available active signals only; returns `NO_DATA` on zero-signal/ungranted days.
  - Emits `HealthSnapshotSynced` (SHA-256 diff-key deduped) and `CronometerTargetReached` strictly once per local day; **zero automatic Time Bank inflation in Wave 7** (reserved for Waves 10A/11).
  - **Wave 8 `openGym` Bridge:** `HealthExerciseSession` records (rolling 14-day store via `HealthConnectSyncCoordinator.getRecentExerciseSessions()`) plus `HealthRecoveryEngine.deduplicateExerciseSessions()` (`±5m` overlap merge preserving richest title/calories and `mergedSourcePackages`).
- **Persistence & Test Baseline:**
  - Isolated **`habitat_health`** DataStore keeps `HabitatDatabase` frozen at **`version = 6`** (`6.json` untouched), storing targets, rolling 90-day history, 14-day exercises, and dedup markers.
  - Thin `HealthConnectSyncCoordinator` isolates bus dedup and Dev Lab hooks from `HabitatSpokeCoordinator` (`561`) and `HabitatDevLabController` (`625`).
  - Test baseline: **`201/201`** unit tests passing.

---

## Appendix K — Wave 8 Finalized Zero-Permission openGym Contract

- **Verified Export Formats & Reference (`docs/reference/opengym/docs/MOBILE.md`, `INTEGRATIONS.md`):**
  - Auto-backup JSON (`Documents/openGym/opengym-backup-YYYY-MM-DD.json` or custom SAF folder) supporting wrapper containers (`workouts`, `history`, `data.workouts`, `state.workouts`, `workout`), top-level arrays `[...]`, and single workout objects with `kg`/`lb` conversion.
  - Spreadsheet CSV export (quoted-comma safe, grouped by `(localDateIso, title)`, skips malformed numeric rows into `skippedMalformedRows`).
  - Binary/SQLite `.db` magic bytes and payloads `> 5 MB` return `UNSUPPORTED` safely without crashing; capped at `500` sessions per import.
- **Distribution Parity (`integration/fitness/FitnessContractConstants.kt`, `ExternalAppLauncher.kt`):**
  - Upstream docs record bundle ID `ch.opengym.app` (GitHub APK `https://github.com/DuarteSantos8/openGym/releases/latest`, web `https://opengym.ch`, and Play Store build sharing the same signing key).
  - Discovery checks `listOf("ch.opengym.app", "com.opengym", "io.opengym")` via `resolveInstalledOpenGymPackage()` with zero `QUERY_ALL_PACKAGES`.
  - Dormant `integration/fitness/FitnessPort.kt` deleted.
- **Epley e1RM, PR Baseline & Cross-Source Merge (`core/domain/fitness/FitnessDomainEngine.kt`):**
  - Warmup sets are excluded from working set counts, total volume (`kg`), and PR detection.
  - Epley e1RM formula: `weightKg` when `reps == 1`, `0.0` when `weightKg <= 0 || reps <= 0`, else `weightKg * (1.0 + min(reps, 30) / 30.0)`.
  - **PR baseline rule:** First logged working set for an unseen exercise silently seeds `ExerciseBestRecord` (no false PR spam on historical imports); strict improvements over a positive baseline emit `PersonalRecordHit` (`MAX_WEIGHT_KG`, `ESTIMATED_1RM_KG`, `MAX_SINGLE_SET_VOLUME_KG`).
  - **Wave 7 Health Connect Merge:** Maps `OpenGymWorkoutSession` → `HealthExerciseSession`, delegates overlap detection (`±5m`) directly to `HealthRecoveryEngine.deduplicateExerciseSessions()`, and re-attaches rich `openGym` sets/volume/title while keeping all `mergedSourcePackages`.
- **Persistence, Permissions & Test Baseline:**
  - **ZERO new manifest permissions** (`OPEN_DOCUMENT` / `OPEN_DOCUMENT_TREE` SAF only; total stays **`16`**; zero `READ_EXTERNAL_STORAGE` / `MANAGE_EXTERNAL_STORAGE` / `QUERY_ALL_PACKAGES`).
  - Isolated **`habitat_fitness`** DataStore persists SAF URI, channel/package, bounded `100`-hash SHA-256 ring, `365`-workout history, PR bests, and bounded `300`-key emitted PR ring; Room stays frozen at **`version = 6`** (`6.json` untouched).
  - Thin `FitnessSyncCoordinator` preserves Wave 1A active-boss targeting compatibility via `WorkoutBossDamageSummary` + `HabitatSpokeCoordinator.importOpenGymFromUri()` with zero automatic Time Bank inflation.
  - Test baseline: **`211/211`** unit tests passing.

---

## Appendix L — Wave 9 Finalized On-Device Egypt Finance Alerts Contract

- **Manifest & Opt-In Privacy Contract (`AndroidManifest.xml`, `integration/financealerts/`):**
  - `FinanceAlertNotificationListenerService` updated from `android:exported="false"` → **`android:exported="true"`** while strictly preserving **`android:permission="android.permission.BIND_NOTIFICATION_LISTENER_SERVICE"`** for Android 12+ OS-only binding.
  - **ZERO new `<uses-permission>` entries** (total remains **`16`**; existing `READ_SMS` remains optional and **zero `RECEIVE_SMS`**, **zero `QUERY_ALL_PACKAGES`**).
  - Notification-listener-first: `FinanceBudgetConfig.smsScanEnabled` strictly defaults to **`false`**; `AndroidFinanceSmsScanner` only queries `Telephony.Sms.Inbox` when opted in **and** `READ_SMS` is granted.
  - **Zero raw text retention or logging:** Notification extras and SMS cursor strings are parsed strictly in memory and discarded immediately; zero IBANs, phone numbers, card tails, OTP codes, or raw bodies enter DataStore, Room, backups, `HabitatEventBus`, or Logcat.
  - **Zero network / cloud calls** in `integration/financealerts/`.
  - Deleted dormant `integration/financealerts/FinanceAlertsPort.kt` (**7/7** `*Port.kt` interfaces now removed across `integration/*`).
- **Pure-Kotlin EN/AR Minor-Unit Parser (`core/domain/finance/FinanceAlertParser.kt`):**
  - Strips BiDi/Unicode isolate controls (`\u200E`, `\u200F`, `\u202A`–`\u202E`, `\u2066`–`\u2069`, `\uFEFF`) and normalizes Arabic-Indic digits (`٠-٩`, `۰-۹`, `٫`, `٬`).
  - Hard-skips OTP / verification / `كود` / `رمز` / `تحقق` / 3DS, declined/failed, insufficient-balance, and promotional noise **before** amount extraction; skips balance-only notices only when no transaction verb is present (so purchase alerts with trailing available balance still parse).
  - Parses `EGP`, `USD`, `SAR`, `EUR`, and `AED` strictly into `Long` minor units via `BigDecimal` (zero `Double`/`Float` money math; `1 EGP = 100L`; max sanity cap `100_000_000_00L`).
  - Sanitizes `sanitizedMerchantLabel` (strips `PAYMOB-`, IBANs, card tails, ref numbers, phones, 4+ digit runs; max 48 chars) and builds opaque `SHA-256` `fingerprintSha256` over 5-minute bucket + currency + exact `amountMinor` + direction + normalized merchant token.
- **Cross-Source Dedup, Budget Engine & Cinema Cross-Check (`FinanceBudgetAndDedupEngine.kt`):**
  - Merges overlapping Notification + SMS alerts matching exact `amountMinor`, `currencyCode`, and `direction` within **`±5m`** (`mergedSources = {NOTIFICATION, SMS}`), keeping distinct transactions >5m apart separate.
  - Isolates non-primary currencies in `foreignCurrencySpendMinor`, excludes `TRANSFER_INTERNAL` from spend/income, subtracts `REFUND_REVERSAL` from gross spend (`netSpend >= 0L`), and computes `dividendEligible` strictly when a cap `> 0L` is configured and net spend stays `<= cap` (hook for Wave 11 Synergy #3).
  - Links `EXPENSE` transactions within `±2h` of Wave 5 `AutoPassWindow`s (`linkedAutoPassWindowKey`, upgrading `UNCATEGORIZED` → `CINEMA_ENTERTAINMENT`).
- **Persistence & Test Baseline:**
  - Isolated **`habitat_finance`** DataStore keeps `HabitatDatabase` frozen at **`version = 6`** (`6.json` untouched), storing config, bounded `500`-tx sanitized ledger, bounded `500`-key fingerprint ring, and cursors while preserving Wave 1A `FinanceSmsScanResult` and Room ledger compatibility.
  - Thin `FinanceAlertsSyncCoordinator` isolates ingestion, dedup, `AutoPassWindow` linking, and Dev Lab simulations from `HabitatSpokeCoordinator` (`601`) and `HabitatDevLabController` (`675`).
  - Test baseline: **`222/222`** unit tests passing (Phase 2 Integrations **Waves 2–9** complete).

---

## Appendix M — Wave 10A Finalized Shared RPG Core & Economy Contract

- **Engine-First & Untouched UI Boundary:** Zero edits to `feature/rpg/*` Compose screens (`JourneyScreen.kt`, `DungeonMapCanvas.kt`, `SkillTreeScreen.kt`), zero new UI chrome/animations/themes, and zero edits to any Phase 2 spoke or protected files.
- **Opt-In Gate & Fair-Play Guarantees (`HabitatModuleId.RPG_ENGINE`):**
  - Defaults to **`false`** (Wave 1C). While disabled, `RpgCoreCoordinator` strictly no-ops on incoming `HabitatEvent`s and Gold exchanges (zero silent XP/Gold accumulation, zero Time Bank side effects, zero emitted RPG events).
  - Virtual-only earned stats (XP, Gold, HP, Mana): zero IAP, zero ads, zero real-money conversions, zero automatic Time Bank inflation.
  - **ZERO new manifest permissions** (stays at **`16`**); zero Firebase, telemetry, or analytics.
- **Pure-Kotlin Domain (`core/domain/rpg/RpgCoreModels.kt`, `RpgCoreEngine.kt`):**
  - Strictly monotonic quadratic leveling curve: `xpForNextLevel(level) = 100 + (level - 1) * 50 + (level - 1)^2 * 10` (`1→2: 100`, `2→3: 160`, `3→4: 240`, `4→5: 340`).
  - Scaling max pools: `maxHpForLevel(level) = 100 + (level - 1) * 10`, `maxManaForLevel(level) = 50 + (level - 1) * 5`. Level-ups expand and heal by the exact gained pool delta before applying any HP/Mana delta on the same entry.
  - `RpgRewardConfig` defaults: Task `20 XP / 10 G`, Daily Habit `15 XP / 8 G`, High-Leverage Goal `35 XP / 18 G`, Focus `15 XP / 8 G`, Study Proof PASS `30 XP / 15 G`, Anki S1 `35 XP / 15 G`, Anki S2 `25 XP / 12 G`, Workout Sync `40 XP / 20 G`, Gym PR `25 XP / 15 G`, Cronometer Target `20 XP / 10 G`, Finance Dividend `30 XP / 15 G`, Friction HP penalty `10 HP`, Emergency Override HP penalty `15 HP`, `goldExchangeCost = 30`, `goldExchangeRewardMinutes = 10`, `allowNegativeGold = false`, multipliers `xpMultiplier = goldMultiplier = penaltyMultiplier = 1.0`.
  - Append-only fold (`computeSnapshot` / `computeFoldState`) with `RpgSnapshotAnchor` compaction (`compactEntriesIfNeeded`, `maxEntries = 1_000`) preserving exact totals, lifetime Gold earned/spent invariant (`lifetimeGoldEarned - lifetimeGoldSpent == goldBalance` when `!allowNegativeGold`), today counters, and streak continuity across anchor gaps.
- **Isolated Persistence & Process-Scoped Coordinator (`core/data/rpg/`):**
  - **`habitat_rpg`** DataStore (`DataStoreRpgPreferencesStore`, pure-Kotlin `kotlinx.serialization.json`, bounded `1_000`-entry ledger + FIFO `1_000`-key `seenReferenceIds` ring) keeps `HabitatDatabase` frozen at **`version = 6`** (`6.json` untouched).
  - `resetRpgProgress()` wipes ONLY RPG ledger & seen keys inside `habitat_rpg` (never touches Time Bank or any spoke).
  - `RpgCoreCoordinator` subscribes directly to `HabitatEventBus` (zero extra `HabitatSpokeCoordinator` plumbing): handles `TaskCompleted` (`task:<id>`), `StudyProofEvaluated` (only `approved == true`, using `RpgRewardConfig` rather than placeholder `payoutMinutes`), `AnkiStageCleared` (`anki:<date>:s1|s2`), `WorkoutSynced` (`workout:<sessionId>`), `GymPrLogged` (`gym_pr:<sessionId>`), `CronometerTargetReached` (`cronometer:<date>:<targetKey>`), `FrictionGateBypassed`, and `EmergencyOverrideUsed` (using `FrictionConsequencePolicy.rpgGoldPenaltySuggested`, default `25`).
  - Emits minimal additive `HabitatEvent.RpgStatsChanged` and `HabitatEvent.RpgLeveledUp` (loop-free; never re-emits source events).
- **Atomic Gold → Bum Time Exchange:**
  - Serialized by `Mutex`, validates `RPG_ENGINE` enabled + `requestId` idempotency (`rpg:gold_exchange:<requestId>`) + `TimeBankEngine.exchangeGoldForBumMinutes` (`30 Gold -> +10m`), credits `TimeBankRepository.earn(GOLD_EXCHANGE_EARN, GOLD_EXCHANGE, ...)` FIRST, and commits the `-30 Gold` debit ONLY after Time Bank credits non-zero value (supports debt paydown / piggy routing safely; never debits Gold on rejection).
- **Backup Compatibility, Dev Lab & Test Baseline:**
  - Added optional defaulted `rpgCoreState: RpgCoreBackupDto? = null` to `HabitatBackupDto` (`schemaVersion = 1` preserved, poison-key guard intact, `isSyntheticDev` stripped on export).
  - Added 3 thin 1-line Dev Lab delegations in `HabitatDevLabController` (`706` lines): `simulateRpgXpBurst`, `simulateRpgGoldExchange`, `simulateRpgFrictionPenalty` (isolated strictly in memory) + synthetic RPG cleanup in `resetSyntheticDevData()`.
  - Wave 10B+ hooks ready: `awardCustom(...)` (`BOSS_DEFEAT_REWARD`, `CHEST_REWARD`, `FINANCE_DIVIDEND_REWARD`), `isDowned`, and `xpMultiplier`/`goldMultiplier`/`penaltyMultiplier`.
  - Test baseline: **`234/234`** unit tests passing (`+12` new Wave 10A tests).

## Appendix N — Wave 10B Finalized 52-Boss, Acts, Mega-Boss & Story Pack Contract

- **Engine-First & Untouched UI/Core Boundaries:** Zero edits to `feature/rpg/*` Compose screens, `RpgCoreCoordinator.kt` (`592` lines), `HabitatSpokeCoordinator.kt` (`601` lines), any Phase 2 spoke, or protected files (`MainActivity.kt`, `RoomHabitatRepository.kt`, `HabitatNavigationHost.kt`, `TimeBankEngine.kt`, `FrictionGateEngine.kt`). `HabitatDatabase` remains frozen at **`version = 6`** (`6.json` untouched).
- **Opt-In Gate & Fair-Play Guarantees (`HabitatModuleId.RPG_ENGINE`):**
  - Strictly gated by `HabitatModuleId.RPG_ENGINE` (`false` by default). While disabled, `RpgBossCoordinator` no-ops on incoming `HabitatEvent`s, Mega-Boss promotion, and missed-habit retaliation (zero silent boss damage, zero Time Bank bounty credits, zero retaliation HP loss).
  - **ZERO new manifest permissions** (stays at **`16`**); zero Firebase, telemetry, ads, or Play Billing; zero copyrighted boss names.
- **Original 52-Boss Roster & Acts (`DefaultBossCatalog.kt`):**
  - *"Chronicles of Quiet Iron"*: **52 unique bosses** organized across **4 Acts × 13 weeks** (`default_act{1..4}_w{01..52}`): *Foundations of Focus*, *Trials of Endurance*, *Crucible of Mastery*, and *Citadel of Discipline*.
  - Weeks `13`, `26`, `39`, and `52` are `ACT_FINALE_BOSS` encounters with a **`45m`** Time Bank bounty matching Wave 1B `TimeBankConfig.bossDefeatRewardMinutes` verbatim. Weekly bosses grant **`20–35m`** Time Bank bounties escalating per Act.
  - Sequential advancement through `weekIndex` order; completing all bosses flips `allBossesCompleted = true` and unlocks `startNextPrestigeCycle()` (`+15%` HP scaling per cycle, capped at `10` scaling cycles, `:c<cycle>` bounty ref suffix for `cycle > 0`).
- **Idempotent Dual Bounties & Mega-Boss Promotion (`BossEngine.kt`, `RpgBossCoordinator.kt`):**
  - Damage is strictly idempotent by `referenceId` (`seenDamageRefs` bounded FIFO `500`), floors HP at `0`, and flips `defeatedNow = true` strictly once.
  - Defeating a boss credits **`RpgLedgerEntryType.BOSS_DEFEAT_REWARD`** (`ref = "boss:<bossId>"` / `":c<cycle>"`) via `RpgCoreCoordinator.awardCustom(...)` AND **`TimeBankEntryType.BOSS_DEFEAT_EARN`** (`TimeBankCategory.BOSS`, `ref = "boss_timebank:<bossId>"` / `":c<cycle>"`) via `TimeBankRepository.earn(...)` **strictly once** per boss ID / cycle.
  - `ExamWindowChanged(active = true, label)` promotes the active boss to `BossTier.MEGA_BOSS` (`1.5×` max HP and rewards, proportional HP % preserved, Time Bank bounty hard-capped at **`90m`**) strictly once without stacking.
- **Missed-Habit Retaliation & Friction-Gated Boss Deletion:**
  - `evaluateMissedHabitRetaliation(...)` runs strictly once per local day (`lastRetaliationDateIso`), dealing **`5 HP` per miss** capped at **`25 HP/day`** via `RpgCoreCoordinator.awardCustom(HP_DAMAGE, ...)` with **zero Time Bank penalty**.
  - Zero silent skip/delete exists: deleting/skipping the active boss routes exclusively through Wave 1B **`FrictionRuleId.DELETE_BOSS`** (`FrictionSeverity.SEVERE`, non-blank `typedQuoteUsed` verifier required).
- **Validated JSON Story Pack Importer (`BossStoryPackParser.kt`):**
  - Pure-JVM `kotlinx.serialization.json` (zero `android.*`, zero `org.json`, zero code execution).
  - Hard rejects empty/malformed JSON, payloads `> 512 KB`, `< 1` or `> 52` bosses, duplicate `bossId`s, out-of-range `weekIndex` (`1..52`) / `actIndex` (`1..4`), and URLs/HTML-script/JS-URI payloads.
  - Strips BiDi/control chars and angle brackets, caps string lengths, and clamps stats with explicit warnings (`baseMaxHp 50..50_000`, `baseXpReward 10..2_000`, `baseGoldReward 5..1_000`, `baseTimeBankRewardMinutes 0..90`).
- **Isolated Persistence, Backup, Dev Lab & Test Baseline:**
  - **`habitat_rpg_boss`** DataStore (`DataStoreBossPreferencesStore`, bounded `100`-entry `recentDamageLog` + `500`-key `seenDamageRefs` ring) + additive optional `rpgBossState: RpgBossBackupDto? = null` (`schemaVersion = 1` preserved, zero poison keys, synthetic state excluded).
  - Thin 1-line Dev Lab delegations in `HabitatDevLabController` (`745` lines): `simulateBossDamage`, `simulateMegaBossPromotion`, `simulateStoryPackImport`, `simulateMissedHabitRetaliation` + synthetic cleanup in `resetSyntheticDevData()`.
  - Test baseline: **`248/248`** unit tests passing (`+14` new Wave 10B tests).

## Appendix O — Wave 10C Finalized Procedural Dungeon Graph, Fog-of-War & Movement Contract

- **Package & Untouched Boundaries:** Pure-Kotlin dungeon models/generator/movement reside under **`core/domain/rpg/dungeon/`** (avoiding collision with legacy Slice 5C `DungeonMapModels.kt`). Zero edits to `feature/rpg/*` Compose screens, `RpgCoreCoordinator.kt` (`592`), `RpgBossCoordinator.kt` (`711`), `HabitatSpokeCoordinator.kt` (`601`), any Phase 2 spoke, or protected files (`MainActivity.kt`, `RoomHabitatRepository.kt`, `HabitatNavigationHost.kt`, `TimeBankEngine.kt`, `FrictionGateEngine.kt`). `HabitatDatabase` remains frozen at **`version = 6`** (`6.json` untouched).
- **8 Node Types & Fog-of-War States (`DungeonModels.kt`):**
  - `DungeonNodeType`: `START`, `COMBAT`, `CRITTER`, `TREASURE_CHEST`, `SHRINE_REST`, `SHOP`, `TRAP_HAZARD`, `ACT_BOSS_GATE`.
  - `DungeonFogState`: `HIDDEN`, `REVEALED`, `CURRENT`, `CLEARED`, `SKIPPED` (with `revealFullMapForScout` hook ready for Wave 10E Skill Tree).
- **Deterministic Layered Forward-DAG Invariants (`DungeonGraphGenerator.kt`):**
  - Uses explicit seeded `kotlin.random.Random(seed)` with `deriveFloorSeed(actIndex, prestigeCycle, salt)` (zero `Math.random`, zero unseeded `Random`, zero `android.*`, zero `org.json`).
  - Default `floorTiers = 7` (configurable `5..12`), `2..4` nodes per branch tier, normalized `[0.0, 1.0]` coordinates ready for Wave 12C `DungeonMapCanvas`.
  - Crossing-free monotone bipartite cover + planar diagonal branches (`out-degree <= 2`), guaranteeing strict tier monotonicity (acyclic DAG), 100% forward & reverse reachability, zero orphans/dead ends, safe tier-1 opener (`COMBAT`/`CRITTER`), pre-boss `SHRINE_REST`/`SHOP`, max 1 `TREASURE_CHEST` per tier, zero consecutive `TRAP_HAZARD` edges, and guaranteed floor diversity (`TREASURE_CHEST`, `SHRINE_REST`, `SHOP`, `CRITTER`). Verified across **50 seeds** in `DungeonGraphGeneratorTest`.
- **Earned-Action Move Points & Opt-In Gate (`DungeonMovementEngine.kt`, `RpgDungeonCoordinator.kt`):**
  - Strictly gated by `HabitatModuleId.RPG_ENGINE` (`false` by default). Zero Time Bank side effects and zero pay-to-win.
  - `starterMovePointsPerAct = 2`, `maxStoredMovePoints = 12`, `moveCostPerStep = 1`.
  - Idempotent stamina grants (`dungeon_mp:*`): `TaskCompleted +1`, `StudyProofEvaluated(approved=true) +2` (failed `0`), `AnkiStageCleared S1 +2 / S2 +1`, `WorkoutSynced +2`, `GymPrLogged +1`, `CronometerTargetReached +1`.
  - Mid-Act `BossDefeated` preserves exact floor & player position; a fresh floor generates only when `(currentActIndex, prestigeCycle)` advances.
- **Room Hooks & `PendingNodeTrigger` Handoff (Waves 10D / 10F):**
  - Stepping onto `COMBAT`, `CRITTER`, `TREASURE_CHEST`, `SHOP`, `TRAP_HAZARD`, or `ACT_BOSS_GATE` records `PendingNodeTrigger(nodeId, nodeType, rewardSeed, actIndex, prestigeCycle, triggeredAtEpochMs, resolved)` and emits additive `HabitatEvent.DungeonMoved` + `DungeonNodeTriggered`.
  - Blocking encounter gate prevents walking past unresolved `COMBAT`/`CRITTER`/`ACT_BOSS_GATE` nodes until `resolvePendingRoomHook()` (or Wave 10D combat resolution) runs.
  - Lightweight Wave 10C handlers: `resolveShrineRest()` (`+25%` `maxHp` via `HP_HEAL`, ref `"shrine:<graphId>:<nodeId>"`) and `resolveTrapHazard()` (non-lethal `-10%` `maxHp` sting leaving `>= 1 HP`, ref `"trap:<graphId>:<nodeId>"`).
- **Isolated Persistence, Backup, Dev Lab & Test Baseline:**
  - **`habitat_rpg_dungeon`** DataStore (`DataStoreDungeonPreferencesStore`, bounded `50`-move history, `500`-key seen stamina ring, `100`-key completed floor keys) + additive optional `rpgDungeonState: RpgDungeonBackupDto? = null` (`schemaVersion = 1` preserved, zero poison keys).
  - Thin 1-line Dev Lab delegations in `HabitatDevLabController` (`778` lines): `simulateDungeonGenerate`, `simulateDungeonGrantMovePoints`, `simulateDungeonStep`, `simulateDungeonResolvePendingRoom` + synthetic cleanup in `resetSyntheticDevData()`.
  - Manifest `<uses-permission>` count remains **`16`** (0 added); test baseline: **`260/260`** unit tests passing (`+12` new Wave 10C tests).

## Appendix P — Wave 10D Finalized Dungeon Combat, Critters, Shard Hints & 48h Permadeath Contract

- **Package & Untouched Boundaries:** Pure-Kotlin combat, critter, and permadeath modules reside under **`core/domain/rpg/combat/`** (`CombatModels.kt`, `EnemyAndCritterCatalog.kt`, `CombatEngine.kt`, `PermadeathEngine.kt`), avoiding collision with legacy Slice 5C types in `core/domain/rpg/`. Zero edits to `feature/rpg/*` Compose screens, `RpgCoreCoordinator.kt` (`592`), `RpgBossCoordinator.kt` (`711`), `RpgDungeonCoordinator.kt` (`598`), `HabitatSpokeCoordinator.kt` (`601`), any Phase 2 spoke, or protected files (`MainActivity.kt` `311`, `RoomHabitatRepository.kt` `730`, `HabitatNavigationHost.kt` `1092`, `TimeBankEngine.kt` `635`, `FrictionGateEngine.kt` `313`). `HabitatDatabase` remains frozen at **`version = 6`** (`6.json` untouched).
- **Enemy Roster & Deterministic Turn Actions (`EnemyAndCritterCatalog.kt`, `CombatEngine.kt`):**
  - `EnemyKind`: `STANDARD_MONSTER` (`12` Act 1–4 templates), `ELITE_MONSTER` (`4`), `CRITTER` (`4`), `ACT_BOSS_GUARDIAN` (`4`), with `+15%` prestige cycle scaling capped at `10` cycles.
  - `CombatAction`: `ATTACK`, `SKILL_POWER_STRIKE` (`10` Mana, `1.9×`), `SKILL_GUARD_PULSE` (`8` Mana, `0.65×` + `18` shield), `SKILL_MENDING_SPARK` (`12` Mana, `25%` max HP heal), `DEFEND` (`+8` Mana, `0.45×` incoming dmg), `FLEE` (guaranteed at `<= 20%` HP or `turn >= 3`, otherwise `70%`).
  - Seeded RNG keyed by `rewardSeed + turnNumber * 7919L` (zero `android.*`, zero `Math.random`, zero unseeded `Random`, zero `org.json`, zero wall-clock calls).
  - Single-owner Time Bank guardrail: `ACT_BOSS_GUARDIAN` encounters award combat XP/Gold and resolve the gate node **only** — `RpgBossCoordinator` remains the sole owner of `TimeBankRepository.earn(BOSS_DEFEAT_EARN)`.
- **Critter Escape Countdown & Relic-Shard Hint Hook (Ready for Wave 10F):**
  - `CRITTER` encounters start with `escapeTurnsRemaining = 3`. If un-defeated after the countdown expires, status transitions to `CombatStatus.CRITTER_ESCAPED`, awarding `25%` consolation XP, `0` Gold, and `0` relic shards.
  - Victories bank `relicShardHint` into `pendingRelicShardsBanked: Int` inside `habitat_rpg_combat` strictly as a handoff counter for **Wave 10F** (no shop inventory, forging recipes, shard spending, or relic equip bonuses yet).
- **Fair 2-Day (48h) Non-Destructive Permadeath (`PermadeathEngine.kt`):**
  - Reaching `0 HP` arms `DownedRecoveryStatus.DOWNED_RECOVERY_WINDOW` with a one-time `48h` deadline (`DEFAULT_DOWNED_GRACE_WINDOW_MS = 48h`, never reset on repeated downed events).
  - Completing **`3`** idempotent real-world recovery actions (`TaskCompleted`, approved `StudyProofEvaluated`, `AnkiStageCleared`, `WorkoutSynced`, `CronometerTargetReached`) revives the hero to **`50%` maxHp** with **zero** floor reset or Gold fee.
  - If the deadline expires, `evaluatePermadeathDeadline` resets **only the dungeon floor** (`rpgDungeonCoordinator.resetDungeonProgress()`) and applies a capped Gold fee (`25%`, max **`100 Gold`**, clamped `0..goldBalance`, routed through `RpgCoreCoordinator.awardCustom` with `applyMultipliers = false`). Never deletes lifetime XP/Level, defeated bosses, study/task/health/fitness/finance history, or real Time Bank minutes.
- **Isolated Persistence, Backup, Dev Lab & Test Baseline:**
  - **`habitat_rpg_combat`** DataStore (`DataStoreCombatPreferencesStore`, bounded `50`-record history, `500`-key seen combat/recovery rings + in-memory synthetic isolation) + additive optional `rpgCombatState: RpgCombatBackupDto? = null` (`schemaVersion = 1` preserved, zero poison keys).
  - Thin 1-line Dev Lab delegations in `HabitatDevLabController` (`816` lines): `simulateCombatStart`, `simulateCombatTurn`, `simulateDownedRecoveryWindow`, `simulatePermadeathDeadlineCheck` + synthetic cleanup in `resetSyntheticDevData()`.
  - Manifest `<uses-permission>` count remains **`16`** (0 added); test baseline: **`271/271`** unit tests passing (`+11` new Wave 10D tests).

## Appendix Q — Wave 10E Finalized 5-Branch Skill Tree DAG, Anti-Compound Composer & Respec Contract

- **Package & Untouched Boundaries:** Pure-Kotlin Skill Tree models, 25-node DAG catalog, Kahn cycle validator, and modifier composer reside under **`core/domain/rpg/skills/`** (`SkillTreeModels.kt`, `DefaultSkillTreeCatalog.kt`, `SkillTreeEngine.kt`), avoiding collisions with legacy Slice 5C types in `core/domain/rpg/`. Zero edits to `feature/rpg/*` Compose screens, `RpgCoreCoordinator.kt` (`592`), `RpgBossCoordinator.kt` (`711`), `RpgDungeonCoordinator.kt` (`598`), `RpgCombatCoordinator.kt` (`581`), `HabitatSpokeCoordinator.kt` (`601`), any Phase 2 spoke, or protected files (`MainActivity.kt` `311`, `RoomHabitatRepository.kt` `730`, `HabitatNavigationHost.kt` `1092`, `TimeBankEngine.kt` `635`, `FrictionGateEngine.kt` `313`). `HabitatDatabase` remains frozen at **`version = 6`** (`6.json` untouched).
- **25-Node 5-Branch DAG Topology (`DefaultSkillTreeCatalog.kt`):**
  - 5 branches (`FOCUS_STUDY`, `ANKI_RECALL`, `FITNESS_RECOVERY`, `DISCIPLINE_FINANCE`, `DUNGEON_TACTICS`) × 5 nodes each = **`25` nodes** (`6 SP`/branch, `30 SP` total across Levels `2..31`).
  - Each branch uses a branching diamond shape: Tier 1 root (`1 SP`) → Tier 2 Left & Right forks (`1 SP` each, `ALL`) → Tier 3 bridge (`1 SP`, **`ANY`**) → Tier 4 Diamond Capstone (`2 SP`, **`ALL`** of both Tier 2 forks + Tier 3).
  - `validateSkillTreeInvariants()` checks exact branch/node counts, unique IDs, valid `[0.0, 1.0]` layout coords, positive costs, **Kahn topological acyclicity**, Tier-1 reachability, and cap sanity.
- **Skill Point Economy, Anti-Compound Composition & Hard Safety Clamps (`SkillTreeModels.kt`, `SkillTreeEngine.kt`):**
  - `1 SP` per hero level above `1` (`level 1 -> 0 SP`, `level 5 -> 4 SP`, reserved `bonusSkillPoints = 0` hook for Wave 10F/prestige).
  - **CRITICAL anti-compound rule:** `RpgSkillModifierSnapshot.applyTo*Config(base)` functions are pure and idempotent — NEVER write multiplied outputs back into another coordinator's persisted base config.
  - Hard safety clamps: `xpMultiplier <= 1.60`, `goldMultiplier <= 1.60`, `penaltyMultiplier >= 0.50` (virtual RPG penalties only — zero Friction Gate/Curbox/Time Bank bypass!), `bossDamageMultiplier <= 1.80`, `attackMultiplier <= 1.75`, `defenseMultiplier <= 1.75`, `critChance <= 0.45`, `critMultiplier <= 2.50`, `fleeSuccessChance <= 0.95`, `shrineHealPercent <= 50`, `trapDamagePercent >= 3`, `permadeathGoldFeeRatio >= 0.05`.
  - Flags exposed for Wave 10C / Wave 11: `revealFullMapForScout` (flipped by `dun_t3_pathfinder` / `dun_t4_war_cartographer`), `ankiMasteryTag`, `studyProofMasteryTag`, and `financeDividendTag`.
- **Atomic Respec, Opt-In Gate, Persistence & Backup (`habitat_rpg_skills`, `RpgSkillTreeCoordinator.kt`):**
  - Strictly gated by `HabitatModuleId.RPG_ENGINE` (`false` by default). When OFF, rejects unlocks/respecs and emits strictly neutral modifiers (`1.0x`, `revealFullMapForScout = false`).
  - `respec` costs **`50 Gold`** (debited first via `RpgCoreCoordinator.awardCustom(type = RpgLedgerEntryType.SKILL_RESPEC, baseGold = -50, applyMultipliers = false)` — clears unlocked nodes and increments `respecCount` only after Gold debit succeeds).
  - **`habitat_rpg_skills`** DataStore (`DataStoreSkillTreePreferencesStore`, in-memory synthetic isolation) + additive optional `rpgSkillTreeState: RpgSkillTreeBackupDto? = null` (`schemaVersion = 1` preserved, zero poison keys).
  - Thin 1-line Dev Lab delegations in `HabitatDevLabController` (`840` lines): `simulateSkillUnlock`, `simulateSkillRespec`, `simulateSkillModifierPreview` + synthetic cleanup in `resetSyntheticDevData()`.
  - Manifest `<uses-permission>` count remains **`16`** (0 added); test baseline: **`281/281`** unit tests passing (`+10` new Wave 10E tests).

## Appendix R — Wave 10F Finalized Shop, Relic Shards, Chests & Forging Contract

- **Package & Untouched Boundaries:** Pure-Kotlin shop economy, consumable effects, deterministic treasure chests, 9-relic catalog, forging/salvage, and combined anti-compound modifier composition reside under **`core/domain/rpg/shop/`** (`ShopAndRelicModels.kt`, `DefaultShopAndRelicCatalog.kt`, `ShopAndRelicEngine.kt`), avoiding collisions with legacy Slice 5C types in `core/domain/rpg/`. Zero edits to `feature/rpg/*` Compose screens (`4` files untouched), prior coordinators (`HabitatSpokeCoordinator.kt` `601`, `RpgCoreCoordinator.kt` `592`, `RpgBossCoordinator.kt` `711`, `RpgDungeonCoordinator.kt` `598`, `RpgCombatCoordinator.kt` `581`, `RpgSkillTreeCoordinator.kt` `343`), any Phase 2 spoke, or protected files (`MainActivity.kt` `311`, `RoomHabitatRepository.kt` `730`, `HabitatNavigationHost.kt` `1092`, `TimeBankEngine.kt` `635`, `FrictionGateEngine.kt` `313`). `HabitatDatabase` remains frozen at **`version = 6`** (`6.json` untouched).
- **Shop Catalog & Consumables (`DefaultShopAndRelicCatalog.kt`, `ShopAndRelicEngine.kt`):**
  - `6` original virtual-Gold shop items (`item_hp_potion`, `item_mana_draught`, `item_full_elixir`, `item_scout_torch`, `item_combat_tonic`, `item_shard_pouch`) — **zero** Bum Time purchases, **zero** Play Billing, **zero** real-money monetization.
  - `purchaseItem` debits Gold atomically via `RpgCoreCoordinator.awardCustom(type = RpgLedgerEntryType.SHOP_PURCHASE, baseGold = -cost, applyMultipliers = false)` **before** granting inventory/shards.
  - `computeConsumableEffect` prevents wasting potions/elixirs when HP/Mana are already full, and caps active combat tonic charges at `5`.
- **Relic Catalog, 3-Slot Equip Cap, Directed & Mystery Forging:**
  - `9` original forgeable relics: `3` `COMMON` (`4` shards: `rel_amber_vial`, `rel_steady_compass`, `rel_ironbound_signet`), `3` `RARE` (`7` shards: `rel_chalk_dust_compass`, `rel_echoing_metronome`, `rel_threshold_lantern`), `3` `EPIC` (`10` shards: `rel_sunlit_hourglass`, `rel_onyx_bookmark`, `rel_gilded_ledger`).
  - Maximum **`3` equipped relic slots** simultaneously; tiers **`1..3`** (`upgradeCostMultiplierPerTier = 1.5`); directed forge returns `AlreadyMaxTier` without wasting shards.
  - Mystery forge costs a flat **`6` shards**: auto-unlocks new relic, auto-upgrades Tier `1`/`2`, or auto-salvages maxed Tier `3` for **`50%`** of `baseShardCost`.
- **Deterministic Chests & Monotonic Combat Shard Watermark Sync:**
  - `rollChestLoot` uses seeded `Random(trigger.rewardSeed + 104_729L)` and idempotency ref `"chest:$graphId:${trigger.nodeId}"`, guarded by a bounded FIFO ring (`MAX_CLAIMED_CHEST_REFS = 500`); calls `RpgDungeonCoordinator.resolvePendingRoomHook()` after claim.
  - `RpgShopCoordinator` observes `CombatPreferencesStore.state` read-only and applies `syncCombatShardWatermark`: adds delta on increase, never double-claims, and preserves earned shards if combat counter resets lower.
- **Combined Anti-Compound Modifier Stacking & Hard Safety Ceilings:**
  - `composeCombinedModifiers(skillModifiers, relicModifiers)` combines Wave 10E skills and **equipped-only** Wave 10F relics purely without mutating any coordinator's persisted base config.
  - Hard combined ceilings: `xpMultiplier <= 1.80`, `goldMultiplier <= 1.80`, `penaltyMultiplier >= 0.45` (virtual RPG penalties only — zero Friction/Curbox/Time Bank bypass), `bossDamageMultiplier <= 2.00`, `attackMultiplier <= 1.95`, `defenseMultiplier <= 1.95`, `critChance <= 0.50`, `critMultiplier <= 2.75`, `fleeSuccessChance <= 0.95`, `shrineHealPercent <= 60`, `trapDamagePercent >= 2`, `permadeathGoldFeeRatio >= 0.05`.
  - Pure `applyToRewardConfig`, `applyToBossConfig`, `applyToDungeonConfig`, and `applyToCombatConfig` helpers + carried Wave 10E mastery tags ready for Wave 11 live synergy glue.
- **Opt-In Gate, Persistence, Events & Backup (`habitat_rpg_shop`, `RpgShopCoordinator.kt`):**
  - Strictly gated by `HabitatModuleId.RPG_ENGINE` (`false` by default). When OFF, rejects purchases/uses/forges/claims/equips and emits strictly neutral relic modifiers.
  - **`habitat_rpg_shop`** DataStore (`DataStoreShopPreferencesStore`, in-memory synthetic isolation) + optional `rpgShopState: RpgShopBackupDto? = null` (`schemaVersion = 1` preserved, zero poison keys).
  - Reuses existing `RelicShardEarned` and `RelicForged` events verbatim; adds `ShopItemPurchased` and `ChestClaimed` to `HabitatEvent.kt`, and `RpgLedgerEntryType.SHOP_PURCHASE` to `RpgCoreModels.kt`.
  - Thin delegations in `HabitatDevLabController` (`874` lines): `simulateShopBuyItem`, `simulateChestClaim`, `simulateRelicForge`, `simulateRelicEquipToggle` + `shopCleared` cleanup in `resetSyntheticDevData()`.
  - Manifest `<uses-permission>` count remains **`16`** (0 added); test baseline: **`291/291`** unit tests passing (`+10` new Wave 10F tests).

## Appendix S — Wave 10G Finalized Isolated Virtual Gambling Contract (5 Modes)

- **Package & Untouched Boundaries:** Pure-Kotlin 5-mode fair gambling engine, transparent RTP catalog, safety caps, and round models reside under **`core/domain/rpg/gambling/`** (`GamblingModels.kt`, `GamblingModeCatalog.kt`, `GamblingEngine.kt`). Zero edits to `feature/rpg/*` Compose screens (`4` files untouched), prior coordinators (`HabitatSpokeCoordinator.kt` `601`, `RpgCoreCoordinator.kt` `592`, `RpgBossCoordinator.kt` `711`, `RpgDungeonCoordinator.kt` `598`, `RpgCombatCoordinator.kt` `581`, `RpgSkillTreeCoordinator.kt` `343`, `RpgShopCoordinator.kt` `623`), any Phase 2 spoke, or protected files (`MainActivity.kt` `311`, `RoomHabitatRepository.kt` `730`, `HabitatNavigationHost.kt` `1092`, `TimeBankEngine.kt` `635`, `FrictionGateEngine.kt` `313`). `HabitatDatabase` remains frozen at **`version = 6`** (`6.json` untouched).
- **5 Fair, Deterministic Modes & Published RTP (`GamblingModeCatalog.kt`, `GamblingEngine.kt`):**
  - `COIN_FLIP`: 50/50 fair flip, `1.95x` integer-floor payout, theoretical RTP **`0.975`** (`minStake = 2`).
  - `DICE_OVER_UNDER`: fair `1..100` roll, target `5..95`, payout `floor(wager * 100 * (1 - edge) / winCount)`, theoretical RTP **`0.970`**.
  - `HIGH_LOW_CARD`: fair 52-card draw, exact tie (or impossible directional draw) = **`PUSH`** refund, payout `floor(wager * 48 * (1 - edge) / winCount)`, theoretical RTP **`0.972`**.
  - `LOOT_WHEEL`: 100-weight deterministic wheel (`22% 0x`, `24% 0.5x`, `24% 1x`, `16% 1.5x`, `10% 2x`, `4% 4x`), exact EV **`0.960`**.
  - `BLACKJACK`: single-hand classic 52-card deck persisted in `BlackjackHandState`, soft Ace `11->1`, dealer hits `< 17` and stands on all `17`s, natural `21` pays `3:2`, push refunds wager, theoretical RTP **`0.985`**.
  - Zero near-miss biasing, zero hidden rigging, zero loss-chasing nudges.
- **Opt-In Default OFF, Responsible Play Caps & Self-Exclusion:**
  - `gamblingEnabled = false` strictly default even when `RPG_ENGINE == true`.
  - Default caps: `maxSingleWagerGold = 50`, `maxDailyNetLossGold = 150`, `maxSingleWagerMinutes = 15`, `maxDailyNetLossMinutes = 30`, `maxDailyRounds = 10`, `cooldownBetweenRoundsMs = 3_000L`, `houseEdgeRatio = 0.03` (clamped `0.00..0.05`).
  - Daily net loss check blocks wagers where `(currentNetLoss + wager) > maxDailyNetLoss*` (prevents overshooting).
  - `pauseGamblingUntil(epochMs)` cannot shorten an existing active pause, and `resetGamblingStats()` preserves active self-exclusion pauses.
- **Strict Dual-Currency Isolation & Anti-Exploit Multiplier Exclusion:**
  - `RPG_ENGINE == true` -> **`RPG_GOLD` ONLY** (never touches `TimeBankRepository`); debits/credits strictly via `RpgCoreCoordinator.awardCustom(..., applyMultipliers = false)` using `RpgLedgerEntryType.GAMBLING_WAGER` and `GAMBLING_PAYOUT`.
  - `RPG_ENGINE == false` -> **`BUM_TIME_MINUTES` ONLY** (never touches `RpgCoreCoordinator`); debits/credits via existing `TimeBankRepository.appendEntry(...)` using `TimeBankEntryType.STAKE_LOCK` (`-wager`), `STAKE_WIN` (`+grossPayout`), and `STAKE_LOSS` (`0`-delta audit marker) under `TimeBankCategory.BONUS`.
  - Debit-before-settle atomicity on every round and Blackjack deal; zero coupling to `RpgShopCoordinator`, Relic Shards, Friction Gate, Curbox, or real money / Play Billing / Ads.
- **Persistence, Events, Backup & Dev Lab (`habitat_rpg_gambling`, `RpgGamblingCoordinator.kt`):**
  - **`habitat_rpg_gambling`** DataStore (`DataStoreGamblingPreferencesStore`, bounded `50`-entry history, `500`-key seen-request ring, in-memory synthetic isolation).
  - Reuses existing `HabitatEvent.GambleResolved` verbatim (zero `HabitatEvent.kt` edits needed).
  - Optional `rpgGamblingState: RpgGamblingBackupDto? = null` (`schemaVersion = 1` preserved, merges stricter `pausedUntilEpochMs` on restore).
  - Thin delegations in `HabitatDevLabController` (`906` lines): `simulateGamblingRound`, `simulateBlackjackHand`, `simulateGamblingSafetyCapCheck` + `gamblingCleared` cleanup.
  - Exposes `GamblingStatsSnapshot` ready for **Wave 10H Wrapped** analytics.
  - Manifest `<uses-permission>` count remains **`16`** (0 added); test baseline: **`304/304`** unit tests passing (`+13` new Wave 10G tests).

---

### Appendix T — Wave 10H Finalized Weekly 7-Stat & Yearly 14-Page Wrapped Contract (Final Phase 3 Wave)

- **Pure-Kotlin Domain (`core/domain/rpg/wrapped/`):**
  - `WrappedModels.kt`: `WrappedDataStatus` (`HAS_DATA`, `NO_DATA`, `MODULE_DISABLED`, `OPTED_OUT`), `WrappedWeeklyStatId` (**7 stats**: `FOCUS_MINUTES`, `TASKS_AND_PROOFS`, `ANKI_REVIEWS`, `FITNESS_AND_RECOVERY`, `BUM_TIME_DISCIPLINE`, `FINANCE_ADHERENCE`, `RPG_MOMENTUM`), `WrappedYearlyPageId` (**14 pages**: `P01_COVER_YEAR_OVERVIEW` .. `P14_YEAR_ARCHETYPE_AND_CLOSING`), `WrappedShareCardPayload`, `WeeklyWrappedReport`, `YearlyWrappedReport`, `WrappedInputBundle`, `WrappedSnapshot`.
  - `WrappedPrivacySanitizer.kt`: strips BiDi/control chars and HTML tags, redacts `Bearer`, `AIza...`, `sk-...`, emails, URLs (`http/https/content/file`), `/storage/`, `D:\`, IBANs, card groups/tails, grouped phone numbers, and 5+ digit runs while preserving normal metrics (`"420 min"`, `"1,250.50 EGP"`, `"2026"`). Exact integer-only `formatMinorUnitsCompact(Long, String)`.
  - `WrappedEngine.kt`: deterministic `buildWeeklyReport(bundle, weekEndDate)`, `buildYearlyReport(bundle, year, zoneId)`, and SHA-256 `computeContentDiffKey(weekly, yearly)`.
  - Zero `android.*`, zero wall-clock calls, zero unseeded `Random`, zero `org.json`, and zero `Double`/`Float` arithmetic in `core/domain/rpg/wrapped/`.
- **Strict Integrity, Zero Fabrication & Privacy Rules:**
  - Disabled modules report `MODULE_DISABLED` (`"Module turned off"`); empty windows report `NO_DATA` (`"No data yet"`); inactive gambling (`!gamblingEnabled && lifetimeRounds == 0`) reports `OPTED_OUT` with zero nudges.
  - Excludes `TimeBankEntryType.STAKE_LOCK`, `STAKE_WIN`, and `STAKE_LOSS` from all focus and Time Bank discipline totals.
  - Finance Wrapped pages aggregate strictly `Long` minor units + generic `FinanceCategory` enum labels ONLY (never merchant strings or raw SMS).
  - Archetypes resolve deterministically (`Quiet Scholar`, `Iron Builder`, `Steady Strategist`, `Balanced Chronicler`), falling back to **`"Fresh Chapter"`** when sparse.
- **Persistence, Coordinator, Events, Backup & Dev Lab (`habitat_rpg_wrapped`, `RpgWrappedCoordinator.kt`):**
  - `WrappedPreferencesStore.kt` & `DataStoreWrappedPreferencesStore.kt`: isolated `habitat_rpg_wrapped` DataStore (`kotlinx.serialization.json`), FIFO cap of **`12`** archived weekly reports, strictly in-memory synthetic isolation.
  - `RpgWrappedCoordinator.kt`: **strictly read-only** across all upstream repositories, stores, and prior RPG coordinators; `Mutex`-serialized; SHA-256 `lastDiffKey` deduplication skips redundant writes and event emissions even when timestamps advance.
  - `HabitatEvent.WrappedGenerated` (`periodKind`, `periodKey`, `dataCoverageCount`, `hasAnyRealData`).
  - Optional additive `rpgWrappedState: RpgWrappedBackupDto? = null` (`schemaVersion = 1` preserved, legacy v1 JSON defaults `null`).
  - Thin delegations in `HabitatDevLabController`: `simulateWeeklyWrapped(sparse)`, `simulateYearlyWrapped(year, sparse)`, and `wrappedCleared` cleanup in `resetSyntheticDevData()`.
  - Manifest `<uses-permission>` count remains **`16`** (0 added); Room frozen at **v6 (`6.json`)**; `feature/rpg/*` Compose UI untouched (`4` files); test baseline: **`317/317`** unit tests passing (`+13` new Wave 10H tests).

---

### Appendix U — Wave 11 Finalized Cross-Module Synergy Glue Contract

- **Pure-Kotlin Domain (`core/domain/synergy/` — reusing Slice 1C `SynergyId` & `SynergyRegistry` verbatim):**
  - `SynergyRuntimeModels.kt` (`223` lines): `SynergyRuntimeStatus` (`ACTIVE`, `STANDBY`, `MODULE_DISABLED`, `COOLDOWN`), `SynergyRuleSpec`, `Wave11CombinedCeilings`, `SynergyTransientBuffs`, `VoiceProofDraftCandidate` (`init { require(!autoApproved) }`), `SynergyActivationRecord`, `SynergyDiscoveryEntry`, `SynergyInfographicCard`, `SynergyInputSnapshot`, `SynergyEvaluationResult`, `SynergySnapshot`.
  - `SynergyCatalog.kt` (`86` lines): builds all 7 `SynergyRuleSpec` entries directly from `SynergyRegistry.specFor(id)` (single source of truth for canonical titles, descriptions, and dual-endpoint `HabitatModuleId` gates) + `validateSynergyCatalog()`.
  - `SynergyLiveEvaluator.kt` (`553` lines): pure deterministic evaluator for all 7 synergies (`ANKI_REVIEW_SHIELD_AND_RECALL_CHAIN`, `FITNESS_RECOVERY_COMBAT_LOOP`, `FINANCE_BUDGET_DIVIDEND_AND_CINEMA`, `EXAM_WEEK_AUTO_LOCKDOWN`, `VOICE_TO_PROOF_PIPELINE`, `SENSOR_AND_WAR_ROOM_SPLIT`, `SYNERGY_DISCOVERY_AND_INFOGRAPHIC`), `isSelfEmittedEvent()`, `buildRefKey()`, `buildInfographicCards()` (exact 7 sanitized cards via `WrappedPrivacySanitizer.sanitizeShareText`), `composeEffectiveConfigs()`, and SHA-256 `computeSynergyDiffKey()`.
  - Zero `android.*` imports, zero wall-clock calls, zero `org.json`, zero unseeded `Random`, and zero `.int.` segments.
- **1-Hop Loop Safety, Dual-Endpoint Gating & Privacy/Fair-Play Invariants:**
  - Deterministic dedup key `"synergy:<synergyId>:<sourceEventKey>"` tracked inside a bounded FIFO `seenSynergyRefs` ring (`MAX_SEEN_SYNERGY_REFS = 500`); self-emitted events (`EventSource.SYNERGY`, `SynergyTriggered`, `WrappedGenerated`) are ignored — max cascade depth = **1 hop**.
  - Duplicate triggers for an already-seen `refKey` preserve `SynergyRuntimeStatus.ACTIVE` so SHA-256 `lastDiffKey` stays stable and redundant writes are skipped; `COOLDOWN` applies only when a *new* distinct `sourceKey` is suppressed inside `rewardCooldownMs`.
  - If ANY required `HabitatModuleId` for a synergy is disabled, evaluation returns `MODULE_DISABLED` with zero writes, zero rewards, and zero emissions.
  - **Zero lock/friction bypass:** `EXAM_WEEK_AUTO_LOCKDOWN` is tightening/advisory only; `cinemaPassTokenEligible` is advisory only; `VOICE_TO_PROOF_PIPELINE` strictly stages `autoApproved = false` draft candidates.
  - **Zero gambling coupling:** `HabitatSynergyCoordinator` holds zero reference to `RpgGamblingCoordinator`; bonus RPG awards pass `applyMultipliers = false`.
  - **Privacy:** All 7 `SynergyInfographicCard` payloads pass through `WrappedPrivacySanitizer.sanitizeShareText` (merchant-free, no raw SMS/voice transcripts or secrets).
- **Anti-Compound Pure Buff Composition (`Wave11CombinedCeilings`):**
  - Never mutates upstream persisted base configs. Composes `(baseConfig, skillMods, relicMods, synergyBuffs) -> effectiveConfig` clamped under: `MAX_XP_MULTIPLIER = 1.85`, `MAX_GOLD_MULTIPLIER = 1.85`, `MIN_PENALTY_MULTIPLIER = 0.45`, `MAX_BOSS_DAMAGE_MULTIPLIER = 2.05`, `MAX_ATTACK_MULTIPLIER = 2.00`, `MAX_DEFENSE_MULTIPLIER = 2.00`, `MAX_CRIT_CHANCE = 0.50`, `MAX_CRIT_MULTIPLIER = 2.75`, `MAX_FLEE_SUCCESS_CHANCE = 0.95`, `MAX_SHRINE_HEAL_PERCENT = 60`, `MIN_TRAP_DAMAGE_PERCENT = 2`, `MIN_PERMADEATH_GOLD_FEE_RATIO = 0.05`.
  - Per-buff delta caps: `recallChainXpBonusDelta` `[0.0, 0.15]`, `fitnessCombatAttackDelta` / `fitnessDefenseDelta` `[-0.05, 0.15]`, `financeDividendGoldBonusDelta` `[0.0, 0.15]`.
- **Persistence, Coordinator, Events, Backup & Dev Lab (`habitat_synergy`, `HabitatSynergyCoordinator.kt`):**
  - `SynergyPreferencesStore.kt` (`60` lines) & `DataStoreSynergyPreferencesStore.kt` (`190` lines): isolated `habitat_synergy` DataStore (`kotlinx.serialization.json`), FIFO caps (`50` activations, `500` seen refs, `25` voice candidates), in-memory synthetic isolation.
  - `HabitatSynergyCoordinator.kt` (`675` lines): `Mutex`-serialized orchestrator reading upstream snapshots read-only and exposing `snapshot`, `effectiveRewardConfig`, `effectiveBossConfig`, `effectiveDungeonConfig`, `effectiveCombatConfig`, `isReviewShieldActive()`, `isExamLockdownRecommended()`, `isCinemaPassEligible()`, `evaluateNow()`, `resetSynergyState()`, and in-memory Dev Lab methods (`simulateSynergyEvaluation`, `simulateVoiceToProofDraft`, `simulateExamWeekLockdown`, `clearSyntheticSynergyState`).
  - `HabitatEvent.kt`: added `EventSource.SYNERGY` and `HabitatEvent.SynergyTriggered`.
  - `HabitatBackupDto.kt`: added optional `synergyState: SynergyBackupDto? = null` (`schemaVersion = 1` preserved; excludes `cinemaPassTokenEligible` to stay free of `BackupCodec.forbiddenKeyTerms` `"token"`).
  - `HabitatDevLabController.kt` (`959` lines): thin 1-line delegations + `synergyCleared` cleanup in `resetSyntheticDevData()`.
- **Optional Unwired Upstream Injection Hooks (Prior Coordinators Kept Frozen):**
  - `RpgCoreCoordinator`, `RpgBossCoordinator`, `RpgDungeonCoordinator`, and `RpgCombatCoordinator` do not yet accept optional `effective*ConfigProvider` lambdas to auto-consume live Wave 11 buffs; ready-to-wire providers live on `HabitatSynergyCoordinator` / `HabitatAppContainer`, alongside `isReviewShieldActive()`, `isExamLockdownRecommended()`, and `isCinemaPassEligible()` for Wave 12 UI/advisory consumers.
- **Verified Baseline:**
  - `compile_applet` green; **`327/327`** unit tests passing (`+10` new Wave 11 tests across `SynergyEngineTest`, `HabitatSynergyCoordinatorTest`, `BackupCodecTest`).
  - Room frozen at **v6 (`6.json`)**; manifest `<uses-permission>` count remains **`16`** (0 added); `feature/rpg/*` (`4` files) and all protected/prior coordinators untouched.

---

### Appendix V — Wave 12A Finalized Design System & Adaptive Shell Foundations Contract

- **Packages & Additive Reuse (zero breaking edits to legacy callers):**
  - `core/design/theme/`: `HabitatColorTokens.kt` (`299` lines), `HabitatShapeAndSpacing.kt` (`92` lines), `HabitatExpressiveMotion.kt` (`188` lines), `HabitatDesignRules.kt` (`152` lines). Existing `HabitatColors.kt`, `HabitatMotion.kt`, `HabitatTheme.kt`, `HabitatTypography.kt`, `HabitatStyleTokens.kt`, and `HabitatLiquidBackground.kt` remain untouched.
  - `core/design/components/`: `HabitatSurfaces.kt` (`190` lines), `HabitatPrimaryCta.kt` (`125` lines), `HabitatEmptyState.kt` (`161` lines), `HabitatStoppingCue.kt` (`122` lines), `HabitatFloatingNavBar.kt` (`233` lines), `HabitatAdaptiveLayout.kt` (`124` lines), `HabitatSheetFrame.kt` (`149` lines).
  - Reuses `ThemeRerollEngine.contrastRatio`, `HabitatMotion.isReducedMotion()`, `LocalHabitatStyleTokens`, `SpaceGrotesk`/`Inter`/`JetBrainsMono` local fonts, `WrappedDataStatus`, and `HabitatModuleId`.
- **Two-Mood RPG Palette (`LocalHabitatRpgPalette`, `HabitatRpgMoodSurface`):**
  - Original Habitat naming only (zero copyrighted IP names or ripped pixel assets).
  - **`TownSunlightPalette`** (Shop / Forge / Relics / Town hub): warm parchment/sandstone surfaces, sunlit amber/terracotta accents, high-contrast espresso ink — verified min **`5.90:1`**, max **`14.52:1`**.
  - **`TorchstoneCavernPalette`** (Dungeon / Boss / Combat rooms): deep slate/obsidian stone substrates, warm torch-gold highlights, emissive elemental accents (`ember`, `frost`, `arcane`, `verdant`, `shield`) — verified min **`7.41:1`**, max **`16.30:1`**.
  - **`HabitatCoreLightColorScheme`** (min **`6.10:1`**, max **`15.74:1`**) and **`HabitatCoreDarkColorScheme`** (min **`7.13:1`**, max **`18.62:1`**).
- **Spacing, Touch Targets, Shapes & Typography:**
  - `HabitatSpacing`: `4/8/12/16/20/24/32 dp` grid (`SectionGap = 24.dp`, `OneAxisHorizontal = 16.dp`, `MaxReadingWidth = 680.dp`, `TwoPaneDetailMinWidth = 360.dp`).
  - `HabitatTouchTargets`: `Minimum = 48.dp`, `PrimaryThumbCta = 56.dp`, `FloatingNavBarHeight = 64.dp`, `QuickActionSlot = 56.dp`.
  - `HabitatShapeTokens`: `Compact = 8.dp`, `Chip = 12.dp`, `Control = 16.dp`, `Card = 20.dp`, `Sheet = 28.dp`, `FloatingNav = 32.dp`, chamfered fallback via `shapeFor(radius, pixelShapesEnabled)`.
  - `HabitatTypeScale`: `15.sp`/`16.sp` base body defaults + `numeric(style)` (`tnum`) helper.
- **Tactile Spring Motion & Physics (`HabitatExpressiveMotion`, `HabitatMotionPhysics`):**
  - Named M3 Expressive springs (`spatialFast`, `spatialStandard`, `effectsFast`, `hitImpact`, `gentleFloat`) collapse cleanly to `snap()` when `LocalReducedMotion` or system `animator_duration_scale == 0` is active.
  - GPU-only `Modifier.graphicsLayer` helpers: `habitatTactilePress`, `habitatHitImpact` (`0f` when reduced motion is enabled), `habitatSheetBackdropDepth`.
  - Gesture/sheet constants: `SWIPE_BACK_PARALLAX_FRACTION = 0.35f`, `SHEET_BACKDROP_ZOOM_OUT_SCALE = 0.94f`.
- **Card Hygiene & Ethical UX Primitives:**
  - `HabitatSectionCard` (single-level tonal surface with `LocalHabitatCardNestingDepth` debug warning hairline/log against nested cards) + `HabitatWhitespaceGroup`.
  - `HabitatLazyThumbCta` (`>= 56.dp` bottom-thumb-zone primary button + optional single `>= 48.dp` secondary ghost link).
  - `HabitatEmptyStateCard` (`FirstRunEmpty`, `SearchNoResults`, `DataStatusEmpty(status: WrappedDataStatus)` — zero fabrication, zero Gambling nudges on `OPTED_OUT`).
  - `HabitatStoppingCueBanner` (`FOCUS_BLOCK_COMPLETE`, `TIME_BANK_CAP_REACHED`, `GAMBLING_DAILY_CAP_REACHED` — calm stop CTA, zero infinite-scroll dark patterns).
- **Adaptive Phone/Tablet Shell & Floating Navigation (`HabitatFloatingNavBar`, `HabitatAdaptiveScaffold`, `HabitatSheetFrame`):**
  - `HabitatFloatingNavRules`: hard `3..5` item guardrail (ideal `3..4`), pure opt-in visibility gating (`RPG` requires `RPG_ENGINE`; `GAMBLING` requires `gamblingEnabled && GAMBLING_STAKES`), pins `TODAY` & `HUB` so users can never lock themselves out.
  - `HabitatAdaptiveBreakpoints` (measured via `BoxWithConstraints`): `COMPACT` (`< 600 dp`) bottom floating bar, `MEDIUM` (`600..839 dp`) side navigation rail + bounded reading width, `EXPANDED` (`>= 840 dp`, 11-inch tablet class) side navigation rail + optional 2-pane split.
  - `HabitatSheetFrame`: drag handle, Close/Title/Confirm header (`>= 48.dp` targets), and `WindowInsets.navigationBars` padding.
- **Verified Baseline:**
  - Compose/M3 versions verified in `gradle/libs.versions.toml`: Compose BOM `2025.05.00`, Material 3 `1.5.0`, `material-icons-extended`. Zero new third-party dependencies added.
  - `compile_applet` green; **`336/336`** unit tests passing (`+9` new Wave 12A tests).
  - Room frozen at **v6 (`6.json`)**; manifest `<uses-permission>` count remains **`16`**; all Phase 1–4 engines/coordinators, `HabitatDevLabController.kt` (`959`), `MainActivity.kt` (`311`), `HabitatNavigationHost.kt` (`1092`), and `feature/rpg/*` (`4` files) untouched.

---

### Appendix W — Wave 12B Finalized Adaptive Shell & Core Screens Migration Contract

- **Pure-Kotlin Shell & Next-Action Resolvers (`core/ui/shell/`, zero `android.*`):**
  - `HabitatShellNavMapper.kt` (`143` lines): resolves `HabitatWindowSizeClass` (`COMPACT < 600 dp`, `MEDIUM 600..839 dp`, `EXPANDED >= 840 dp`) into `HabitatPaneMode` (`SINGLE_COMPACT`, `RAIL_SINGLE_BOUNDED`, `RAIL_TWO_PANE`), gates destinations against `enabledModules` (`RPG_ENGINE`, `FINANCE_ALERTS`, `ANKI_DROID`, `OPEN_GYM`, `HEALTH_CONNECT`) and explicitly hides any Gambling destination when `gamblingEnabled == false`, pins `TODAY` first and `HUB` last in Compact mode regardless of input order, and caps Compact floating tabs at `3..4` (hard guardrail `3..5`) and wide-rail destinations at `<= 7`.
  - `HabitatHomeNextActionResolver.kt` (`112` lines): deterministic Paved-Path priority (`RESUME_FOCUS_SESSION` -> `REVIEW_STAGED_VOICE_DRAFT` -> `CLEAR_ANKI_REVIEW_SHIELD` -> `COMPLETE_TOP_TASK` -> `START_FOCUS_BLOCK`; zero Gambling nudges when idle, manual proof check subtitle for `VOICE_TO_PROOF_PIPELINE` drafts), `resolveStoppingCue(...)` (`GAMBLING_DAILY_CAP_REACHED` -> `TIME_BANK_CAP_REACHED` -> `FOCUS_BLOCK_COMPLETE`), integer-only (`Long`) `formatSignedMinorUnits(...)` via `WrappedPrivacySanitizer.formatMinorUnitsCompact`, and merchant-free `formatSafeCounterpartyCategory(...)` via `WrappedPrivacySanitizer.sanitizeShareText`.
- **Auto-Hide Routes & Live Adaptive Shell:**
  - `AUTO_HIDE_ROUTE_KEYS`: `SYNERGY_OVERLAY`, `BOSSES_OVERLAY`, `FOCUS_SESSION`, `FRICTION_GATE`, `TYPED_QUOTE_LOCK`, `ACTIVE_WORKOUT`, `TASK_EDITOR` (plus `activeDeepFocusSession == true`).
  - `MainActivity.kt` (`317` lines): provides `LocalReducedMotion` driven by `uiConfig.simpleMode || uiConfig.motionScale <= 0.01f`.
  - `HabitatAdaptiveLayout.kt` (`126` lines): added optional `containerColor: Color = MaterialTheme.colorScheme.background` parameter so `HabitatLiquidBackground` shows through `HabitatAdaptiveScaffold`.
  - `HabitatNavigationHost.kt` (`1,121` lines): wired onto `HabitatAdaptiveScaffold(containerColor = Color.Transparent)` + `HabitatWideNavigationRail` (`Medium`/`Expanded`) + `HabitatFloatingNavBar` (`Compact`, auto-hiding), `HabitatMotionPhysics.SWIPE_BACK_PARALLAX_FRACTION` (`0.35f`, collapsing to `tween(0)` when reduced motion is enabled), and read-only Synergy/Gambling snapshot bindings.
- **Migrated Core Productivity & Spoke Screens:**
  - `TodayScreen.kt` (`549` lines): read-only Synergy advisory `HabitatSectionCard` (`examLockdownRecommended`, `warRoomSplitActive`, `stagedVoiceDraftCount`), `HabitatStoppingCueBanner` (`TIME_BANK_CAP_REACHED`), Paved-Path `HabitatLazyThumbCta` (`>= 56.dp`), single-level `HabitatSectionCard` surfaces, and `HabitatEmptyStateCard(FirstRunEmpty)`.
  - `TasksScreen.kt` (`252` lines): live search/filter input with clear button distinguishing `FirstRunEmpty` vs. `SearchNoResults` via `HabitatEmptyStateCard`.
  - `StandaloneSpokeScreens.kt` (`212` lines): replaced `EnableModuleCallout` with `HabitatEmptyStateCard(DataStatusEmpty(WrappedDataStatus.MODULE_DISABLED, moduleLabel))` + `Open Hub Settings`.
  - `HubSlice4Sections.kt` (`460` lines): removed double-nested `INFLOW`/`OUTFLOW` boxes, eliminated raw `merchantOrCounterparty` strings in ledger rows and dry-run preview in favor of `HabitatHomeNextActionResolver.formatSafeCounterpartyCategory(...)` + integer-only `Long` `formatSignedMinorUnits(...)`, and wrapped `FinanceDryRunSheet` inside `HabitatSheetFrame`.
- **Legacy Theme Coexistence:**
  - Existing `core/design/theme/` & `core/design/components/` primitives (`HabitatColors`, `HabitatMotion`, `HabitatTheme`, `HabitatTypography`, `HabitatStyleTokens`, `HabitatLiquidBackground`) remain referenced across `43` files while Wave 12A/12B components are layered additively; RPG/Wrapped/Gambling/Synergy screen migrations remain queued for Wave 12C+.
- **Verified Baseline:**
  - `compile_applet` green; **`346/346`** unit tests passing (`+10` new Wave 12B tests: `HabitatShellNavMapperTest` `6`, `HabitatHomeNextActionResolverTest` `4`).
  - Guardrails: `perms=16`, `android_in_domain=0`, `dot_int=0`, `destructive_mig=0`, `firebase_ads_billing=0`, `db_version=6`, `feature_rpg_files=4`, `float_money_wave12b=0`.
  - Frozen Phase 1–4 engines/coordinators and `HabitatDevLabController.kt` (`959`) remain 100% untouched. The 4 optional Wave 11 coordinator injection lambdas (`RpgCoreCoordinator`, `RpgBossCoordinator`, `RpgDungeonCoordinator`, `RpgCombatCoordinator`) remain ready to wire in a dedicated future turn.

---

### Appendix X — Wave 12C Finalized Two-Mood RPG, Wrapped, Gambling & Synergy UI Contract

- **Pure-Kotlin Display & Safety Mappers (`core/ui/`, zero `android.*`):**
  - `core/ui/rpg/RpgMoodAndScreenMapper.kt` (`150` lines): maps two-mood RPG screens verbatim, defines `WAVE_12C_AUTO_HIDE_ROUTES`, gates `shouldTriggerHitImpact(...)`, formats `enemyIntentLabel(...)`, checks `combatStoppingCueNeeded(...)`, and produces honest `synergyBuffBadges(..., liveHooksWired = false)` (`"Computed (pending live hook)"` vs `"Active"`).
  - `core/ui/wrapped/WrappedViewerStateMapper.kt` (`143` lines): deterministically maps `7` weekly stats and `14` yearly pages, keeps `NO_DATA` / `MODULE_DISABLED` / `OPTED_OUT` neutral with zero fabrication, and enforces `isSafeToShare == true` before exposing any share-card preview.
  - `core/ui/gambling/GamblingUiGuardMapper.kt` (`111` lines): neutrally blocks access when `gamblingEnabled == false` (zero upsells/nudges), surfaces the `applyMultipliers = false` fairness banner, requires explicit `HabitatSheetFrame` confirmation before wagering `BUM_TIME_MINUTES`, triggers `StoppingCueKind.GAMBLING_DAILY_CAP_REACHED` on caps/self-exclusion, and formats RTPs with exact integer basis-point math (`0.960 -> "96.0%"`).
  - `core/ui/synergy/SynergyBoardMapper.kt` (`142` lines): reads canonical definitions via public `SynergyCatalog.ruleFor(id)`, builds all `7` sanitized infographic cards + `discoveredCount / 7`, marks `VOICE_TO_PROOF_PIPELINE` drafts `"Draft — needs manual proof check"`, and exposes `UNWIRED_HOOK_NOTICE`.
- **Two-Mood RPG Assignment:**
  - **`TOWN_SUNLIGHT` (`TownSunlightPalette`):** `JOURNEY`, `SHOP`, `FORGE`, `RELICS`, `SKILL_TREE`.
  - **`TORCHSTONE_CAVERN` (`TorchstoneCavernPalette`):** `DUNGEON_MAP`, `BOSS_ARENA`, `COMBAT`, `RUN_RECAP`.
- **Wave 12C Auto-Hide Routes (`WAVE_12C_AUTO_HIDE_ROUTES`):**
  - Kept separate from Wave 12B's tested `HabitatShellNavMapper.AUTO_HIDE_ROUTE_KEYS` (`7` keys unchanged). Covers the `6` immersive Wave 12C routes via `RpgMoodAndScreenMapper.shouldAutoHideChrome(routeKey)` passed into `activeDeepFocusSession` in `HabitatNavigationHost.kt`.
- **Migrated & New Feature Screens:**
  - `feature/rpg/`: `RunRecapCard.kt` (`195`, exact `egpSpentTodayMinor: Long` replacing `Double`), `DungeonMapCanvas.kt` (`549`, `TorchstoneCavernPalette` stone/torch-gold/emissive node accents), `SkillTreeScreen.kt` (`548`, `TownSunlightPalette` header + `HabitatSectionCard`), `JourneyScreen.kt` (`1,108`, defaulted optional Wave 12C params, `MODULE_DISABLED` empty state, synergy buff pills, quick links, `habitatHitImpact`), `ShopAndForgeScreen.kt` (`406`, `TOWN_SUNLIGHT` tabs, `HabitatLazyThumbCta`, `HabitatSheetFrame` confirms), `CombatArenaScreen.kt` (`360`, `TORCHSTONE_CAVERN` roster/arena/combat, intent chips, 48h downed notice, `>= 48.dp` actions, `HabitatStoppingCueBanner`).
  - `feature/wrapped/WrappedViewerScreen.kt` (`396`): Weekly 7-stat feed + Yearly 14-page `HorizontalPager` (instant snap under `rememberEffectiveReducedMotion()`), `>= 48.dp` controls, visible `disclaimerNote`/`coverageNote`, sanitized `HabitatSheetFrame` share preview.
  - `feature/gambling/GamblingFairPlayScreen.kt` (`359`): neutral `OPTED_OUT` gate when disabled, published RTPs, `applyMultipliers = false` banner, single-round wager stepper (zero auto-spin), crash-safe Blackjack `Hit`/`Stand`, mandatory `HabitatSheetFrame` confirm for `BUM_TIME_MINUTES`, 24h non-shortenable self-exclusion pause.
  - `feature/synergy/SynergyDiscoveryScreen.kt` (`175`): read-only `discoveredCount / 7`, `UNWIRED_HOOK_NOTICE`, advisory cards, sanitized 7-card list, manual `evaluateNow` refresh trigger.
- **Thin Route Wiring:**
  - `app/HabitatWave12CRoutes.kt` (`223` lines) isolates coordinator adapters so `HabitatNavigationHost.kt` stays compact at **`1,192` lines** (`MainActivity.kt` untouched at `317` lines).
- **Verified Baseline & Parked Hooks:**
  - `compile_applet` green; **`357/357`** unit tests passing (`+11` new Wave 12C tests: `RpgMoodAndScreenMapperTest`, `WrappedViewerStateMapperTest`, `GamblingUiGuardMapperTest`, `SynergyBoardMapperTest`).
  - Guardrails: `perms=16`, `android_in_domain=0`, `dot_int=0`, `destructive_mig=0`, `firebase_ads_billing=0`, `db_version=6`, `copyrighted_ip_wave12c=0`, `float_money_wave12c=0`, `legacy_theme_files=42`.
  - All `14` frozen Phase 1–4 files remain untouched; the `4` optional Wave 11 coordinator injection lambdas (`RpgCoreCoordinator`, `RpgBossCoordinator`, `RpgDungeonCoordinator`, `RpgCombatCoordinator`) remain parked for a dedicated hook wave and disclosed honestly in UI copy. Phase 5 still has `12D–12H` open in `README.md`.

---

### Appendix Y — Wave 12D Finalized Procedural Stipple Boss & 5-Branch Skill Tree Canvas Contract

- **Procedural Stipple Boss Blueprints (`core/ui/rpg/StippleBossGenerator.kt`, `486` lines — zero `android.*`):**
  - Cross-runtime deterministic **FNV-1a 64-bit** seed (`"habitat_stipple_v1|$bossId|${tier.name}|${elementTag.lowercase()}"`) feeding `kotlin.random.Random(seed)` (zero `Math.random()`, zero `Random.Default`, zero wall-clock calls, zero `String.hashCode()` drift).
  - `6` original abstract geometric archetypes (`CROWN`, `HORN`, `SHIELD`, `WING`, `SPIRAL`, `MONOLITH`) derived deterministically from `(bossId, tier, elementTag)` matching all `52` canonical `DefaultBossCatalog` bosses and combat `EnemyKind`s with zero copyrighted IP silhouettes.
  - **Dot-budget caps:** `MAX_PORTRAIT_DOTS = 520` (hero portrait) and `MAX_THUMBNAIL_DOTS = 160` (deterministic importance-preserving stride prioritizing `ACCENT`/`EMBER_RIM`/`HIGHLIGHT` contour dots).
  - **`5` explicit visual states (`StippleBossState`):** `LOCKED` (muted low-alpha silhouette), `ACTIVE`, `LOW_HP` (`<= 30%` HP, high-contrast danger/ember rim), `DEFEATED` (subdued + diagonal strike glyph), and `DOWNED_RECOVERY` (cool subdued slate/frost tint).
- **Stipple Boss Canvas (`feature/rpg/StippleBossCanvas.kt`, `291` lines — `TORCHSTONE_CAVERN`):**
  - **Zero `onDraw` allocations:** Blueprint, tone alpha map, radial gradient brush, and reusable glyph `Path` are all precomputed via `remember(...)`.
  - Ambient breathing scale/aura pulse and `Modifier.habitatHitImpact` shake strictly gated behind `rememberEffectiveReducedMotion()` / `LocalReducedMotion`.
  - Explicit TalkBack `contentDescription` conveying boss name, tier, and status.
  - Wired into **`CombatArenaScreen.kt` (`404` lines):** hero portrait (`160.dp`) on active combat enemy card and responsive thumbnail/portrait (`64.dp`/`96.dp`) on active roster boss card.
- **5-Branch Radial Skill Tree Layout (`core/ui/rpg/SkillTreeCanvasLayout.kt`, `339` lines — zero `android.*`):**
  - Consumes canonical Wave 10E **`DefaultSkillTreeCatalog`** verbatim (`5` branches × `5` nodes = `25` nodes: `FOCUS_STUDY`, `ANKI_RECALL`, `FITNESS_RECOVERY`, `DISCIPLINE_FINANCE`, `DUNGEON_TACTICS` — zero duplicated enums or node IDs).
  - Symmetric **5-sector radial hub** (`72°` separation from `(0.50f, 0.50f)` starting at `-90°`): `TIER1_RADIUS = 0.135f`, `TIER2_RADIUS = 0.242f` (`±17.5°`), `TIER3_RADIUS = 0.340f`, `TIER4_RADIUS = 0.432f`, `HEADER_RADIUS = 0.484f`.
  - Zoom/pan bounds: `MIN_ZOOM = 0.85f`, `MAX_ZOOM = 2.60f`; `fitTransform(...)` and `clampTransform(...)` prevent losing the tree off-screen.
  - Hit-test guarantee: `findNodeAt(..., minHitRadiusPx = 24.dp)` reserves `>= 48.dp` effective touch target diameter even at minimum zoom.
  - Honest mastery-tag disclosures via `pendingHookNotesFor(node)` (`studyProofMasteryTag`, `ankiMasteryTag`, `financeDividendTag`).
- **Interactive Skill Tree Canvas & Accessible Screen (`feature/rpg/SkillTreeGraphCanvas.kt` `401`, `SkillTreeScreen.kt` `555` — `TOWN_SUNLIGHT`):**
  - **Zero `onDraw` allocations:** Pre-measured `TextLayoutResult` branch labels (`rememberTextMeasurer()`), precomputed `PathEffect.dashPathEffect`, and reusable diamond/check `Path` objects.
  - Pinch-to-zoom + drag pan (`detectTransformGestures`), double-tap reset, dedicated `>= 48.dp` **"Reset View"** button, explicit `>= 48.dp` **`Canvas` / `List` view toggle** for TalkBack/keyboard parity, and `UNLOCKABLE` pulse gated behind `rememberEffectiveReducedMotion()`.
  - **`ModalBottomSheet` + `HabitatSheetFrame`** node inspector displaying branch, tier, prerequisite checklist (`✓` / `○`), exact cost (`tnum`), honest pending-hook notices, and `>= 48.dp` unlock/close actions.
  - Keeps Slice 5C legacy 3-branch Room progress inside an explicit collapsible toggle so `JourneyScreen.kt` (`1,108`) and `HabitatNavigationHost.kt` (`1,192`) remain untouched.
- **Verified Baseline:**
  - `compile_applet` green; **`367/367`** unit tests passing (`+10` new Wave 12D tests: `StippleBossGeneratorTest` `5`, `SkillTreeCanvasLayoutTest` `5`).
  - Guardrails: `perms=16`, `android_in_domain=0`, `android_in_new_helpers=0`, `bad_rng_or_clock=0`, `dot_int=0`, `destructive_mig=0`, `firebase_ads_billing=0`, `db_version=6`, `copyrighted_ip_wave12d=0`.
  - All `14` frozen Phase 1–4 files, `MainActivity.kt` (`317`), `HabitatNavigationHost.kt` (`1,192`), and `JourneyScreen.kt` (`1,108`) untouched. Remaining Phase 5 waves: **`12E–12H`**.

---

### Appendix Z — Wave 12E Finalized Shop, Forging, Fair-Play Gambling & Wrapped Story UI Contract

- **Pure-Kotlin Motion Specs (`core/ui/`, zero `android.*`, zero unseeded RNG, zero wall-clock calls):**
  - `core/ui/rpg/ShopForgeMotionSpec.kt` (`456` lines): cross-runtime deterministic FNV-1a 64-bit spark blueprint (`MAX_FORGE_SPARKS = 28`), outcome timelines distinguishing `FORGED_NEW`, `UPGRADED`, `SALVAGED_MAX_TIER`, and `NO_CHANGE`, purchase/equip receipt pop curve (`receiptPopScale`), anvil hammer drop curve, and `effectiveDurationMs(baseMs, reducedMotion)` collapsing cleanly to `0L`.
  - `core/ui/gambling/GamblingAnimationSpec.kt` (`283` lines): **strict outcome-first** playback visualizer for all `5` canonical modes (`COIN_FLIP`, `DICE_OVER_UNDER`, `HIGH_LOW_CARD`, `LOOT_WHEEL`, `BLACKJACK`). Monotonic cubic-out `uniformSettleProgress` (`1f - (1f - t).pow(3)`, zero overshoot, zero near-miss slow-down tease), `MAX_ROUND_ANIM_MS = 900L`, strict anti-LDW `classifyFeedbackTone(wager, payout)` (`WIN_POSITIVE` strictly `payout > wager`, `PUSH_NEUTRAL` `payout == wager`, `LOSS_MATTE` `payout < wager`), `areControlsLocked(RESOLVING)` rapid-rebet prevention, and dead-center wheel wedge landing derived from `GamblingModeCatalog.lootWheelSectors`.
  - `core/ui/wrapped/WrappedStoryMotionSpec.kt` (`132` lines): overflow-safe exact integer `Long` `interpolateCountUp(...)`, `14`-page top segmented story progress state machine (`COMPLETED` / `ACTIVE` / `UPCOMING`), `parseIntegerMetricOrNull` explicitly skipping decimal/comma currency strings, cubic-out `revealBarFraction`, and `shareCardAccessibilitySummary` strictly refusing `isSafeToShare == false`.
- **GPU-Only, Zero-`onDraw`-Allocation Views & Upgraded Screens:**
  - `feature/rpg/ShopForgeEffects.kt` (`305` lines) + `ShopAndForgeScreen.kt` (`421` lines — `TOWN_SUNLIGHT`): anvil strike canvas + `<= 28` deterministic sparks + `Modifier.habitatHitImpact` + purchase/equip receipt banner (`tnum` delta labels, `LiveRegionMode.Polite`, double-tap busy guard).
  - `feature/gambling/GamblingMotionViews.kt` (`392` lines) + `GamblingFairPlayScreen.kt` (`377` lines): outcome-first settled visualizer for all `5` modes, calm matte `LOSS_MATTE` card (zero confetti/bounce/flash/LDW), controls disabled while `RESOLVING`, instant snap under `rememberEffectiveReducedMotion()`, zero auto-spin/upsells, unchanged `OPTED_OUT` gate.
  - `feature/wrapped/WrappedStoryVisuals.kt` (`329` lines) + `WrappedViewerScreen.kt` (`416` lines): `14`-segment top story progress bar, exact-`Long` count-up & reveal bars, and poster-framed `WrappedSharePosterCard` inside `HabitatSheetFrame` featuring an original geometric Habitat emblem and visible `disclaimerNote` gated strictly on `card.isSafeToShare == true`.
  - `app/HabitatWave12CRoutes.kt` (`324` lines): thin UI-local monotonic settled-outcome event adapters connecting existing `rpgShopCoordinator` and `rpgGamblingCoordinator` return values to Wave 12E visual states without modifying any coordinator.
- **Verified Baseline & Parked Hooks:**
  - `compile_applet` green; **`382/382`** unit tests passing (`+15` new Wave 12E tests: `ShopForgeMotionSpecTest` `5`, `GamblingAnimationSpecTest` `5`, `WrappedStoryMotionSpecTest` `5`).
  - Guardrails: `perms=16`, `android_in_domain=0`, `android_in_new_specs=0`, `dot_int=0`, `destructive_mig=0`, `firebase_ads_billing=0`, `db_version=6`, `float_money_wave12e=0`, `copyrighted_ip_wave12e=0`.
  - All `14` frozen Phase 1–4 files plus `MainActivity.kt` (`317`), `HabitatNavigationHost.kt` (`1,192`), `JourneyScreen.kt` (`1,108`), `CombatArenaScreen.kt` (`404`), and `SkillTreeScreen.kt` (`555`) remain untouched. All `5` parked hooks (`4` optional Wave 11 `effective*ConfigProvider` lambdas + `SkillTreeContent.onUnlockCanonicalNode`) remain intentionally parked. Remaining Phase 5 waves: **`12F–12H`**.

---

### Appendix AA — Wave 12F Original 4bpp Indexed Pixel-Art Asset & Sprite Pipeline Contract

- **Pure-Kotlin Codec & Autotile Helper (`core/ui/rpg/pixel/PixelSpriteModels.kt`, `315` lines — zero `android.*`):**
  - **4bpp discipline (`PixelPalette`):** enforces `2..16` ARGB colors per palette and strictly requires `colorsArgb[0] == 0x00000000L` (index `0` transparent).
  - **ASCII hex-nibble convention (`PixelSpriteCodec.decodeIndexedGrid`):** `'0'`/`'.'` transparent index `0`, `'1'..'9'` and `'A'..'F'`/`'a'..'f'` indexed colors; validates uniform row width, `8..32` dimensions, and palette bounds.
  - **Mirror & animation helpers:** `flipHorizontal(frame)` serves `LEFT` from `RIGHT` without duplicating grid data (strict involution); `resolveFrameIndex(count, durationMs, elapsedMs, reducedMotion)` deterministically wraps and strictly freezes on frame `0` when `reducedMotion == true`.
  - **Integer scaling (`PixelScaleMath`):** `computeIntegerScale` and `computeScaledBoundsPx` always return `>= 1` exact integer multiples (zero fractional mixels across phone `1080×2340` and tablet `2560×1600` viewports).
  - **4-bit cardinal wall autotiler (`DungeonWallAutotile`):** `NORTH=1`, `EAST=2`, `SOUTH=4`, `WEST=8` (`0..15`) mapping cleanly to `(variantSpriteId, flipX, rotationQuarterTurns)` using existing atlas tile IDs (`TILE_WALL_SOLID`, `TILE_WALL_FACE`, `TILE_WALL_TOP_EDGE`, `TILE_WALL_CORNER`, `TILE_STONE_BRICK_FRAME`), plus `computeBrickFrameBitmask(x, y, cols, rows)` returning `-1` for interior cells.
- **9 Original 4bpp Palettes (`HabitatPixelPalettes.kt`, `168` lines):**
  - Harmonized with `TownSunlightHex` and `TorchstoneCavernHex`: `CAVERN_STONE` (`10`), `TORCH_EMBER` (`9`), `TOWN_TIMBER` (`10`), `HERO_EXPLORER` (`10`), `EMISSIVE_ARCANE` (`9`), `EMISSIVE_FROST` (`9`), `EMISSIVE_VERDANT` (`9`), `GOLD_AND_RELIC` (`10`), `SLATE_SILHOUETTE` (`9`).
- **36 Original `16×16` Sprites / 48 Frames (`HabitatPixelSpriteTiles.kt` `902`, `HabitatPixelSpriteAtlas.kt` `552`):**
  - **Hero (`3` sprites × `3` frames = `9` frames):** `HERO_DOWN`, `HERO_UP`, `HERO_RIGHT` (`LEFT` via `flipHorizontal`).
  - **Dungeon Tiles & Frame (`12` sprites × `1` frame = `12` frames):** `TILE_FLOOR_PLAIN`, `TILE_FLOOR_CRACKED`, `TILE_FLOOR_MOSS`, `TILE_WALL_SOLID`, `TILE_WALL_FACE`, `TILE_WALL_TOP_EDGE`, `TILE_WALL_CORNER`, `TILE_STONE_BRICK_FRAME`, `TILE_DOOR_CLOSED`, `TILE_DOOR_OPEN`, `TILE_STAIRS_DOWN`, `TILE_FOG_SHROUD`.
  - **Props (`9` sprites, `12` frames):** `PROP_TORCH` (`2`), `PROP_CHEST_CLOSED`, `PROP_CHEST_OPEN`, `PROP_SHRINE` (`2`), `PROP_TRAP_IDLE`, `PROP_TRAP_ARMED`, `PROP_ANVIL` (`2`), `PROP_SHOP_COUNTER`, `PROP_LANTERN`.
  - **Entities & Items (`12` sprites, `15` frames):** `TOKEN_ENEMY_STRIKER` (`2`), `TOKEN_ENEMY_CASTER` (`2`), `TOKEN_ENEMY_GUARD`, `TOKEN_BOSS_SIGIL` (`2`), `ICON_POTION`, `ICON_BLADE`, `ICON_SHIELD`, `ICON_TOME`, `ICON_COIN`, `ICON_RELIC`, `ICON_KEY`, `ICON_SKULL`.
  - **Canonical Domain Enum Mappings:** `DungeonNodeType` (`8`), `EnemyKind` (`4`), `BossTier` (`4` + palette), `ShopItemKind` (`6`), `RelicSlotCategory` (`3`). `validateAtlas()` passes with `0` errors.
- **LRU Nearest-Neighbor Renderer (`feature/rpg/pixel/`):**
  - `PixelSpriteCache.kt` (`140` lines): thread-safe bounded `LinkedHashMap` LRU cache (`MAX_CACHED_BITMAPS = 128`), rasterizing `(spriteId, frameIndex, paletteId, flipX)` strictly once into `ARGB_8888` `ImageBitmap` (zero allocations on cache hit).
  - `PixelSpriteComposables.kt` (`257` lines): `PixelSpriteImage` enforcing `FilterQuality.None` + integer-snapped `dstSize`/`dstOffset` + explicit `contentDescription` semantics; `AnimatedPixelSprite` freezing cleanly on frame `0` under `rememberEffectiveReducedMotion()` or `playing == false`; preview-ready `PixelSpriteAtlasPreview` (not wired into `HabitatNavigationHost.kt`).
- **Verified Baseline:**
  - `compile_applet` green; **`395/395`** unit tests passing across **`91`** XML suites (`+13` new Wave 12F tests: `PixelSpriteCodecTest` `8`, `HabitatPixelSpriteAtlasTest` `5`).
  - Guardrails: `perms=16`, `db_version=6`, `android_in_domain=0`, `android_in_pixel_pure=0`, `bad_rng_or_clock_pixel=0`, `dot_int=0`, `destructive_mig=0`, `firebase_ads_billing=0`, `copyrighted_ip_wave12f=0`, `FilterQuality.None` enforced on every `drawImage`.
  - All `14` frozen Phase 1–4 files and all `9` untouched UI/shell files (`MainActivity.kt` `317`, `HabitatNavigationHost.kt` `1,192`, `HabitatWave12CRoutes.kt` `324`, `JourneyScreen.kt` `1,108`, `CombatArenaScreen.kt` `404`, `SkillTreeScreen.kt` `555`, `ShopAndForgeScreen.kt` `421`, `GamblingFairPlayScreen.kt` `377`, `WrappedViewerScreen.kt` `416`) remain untouched. Remaining Phase 5 waves: **`12G–12H`**.

---

### Appendix AB — Wave 12G Pixel Dungeon Canvas, Stone-Brick Frame, Room Wipe & Zoom-Out Floor Map Contract

- **Pure-Kotlin Specs (`core/ui/rpg/pixel/` — zero `android.*`, zero unseeded RNG/clock):**
  - `PixelDungeonRoomLayout.kt` (`345` lines): FNV-1a 64-bit deterministic `11×9` odd-dimension room generator built strictly on Wave 12F's `HabitatPixelSpriteAtlas` and `DungeonWallAutotile`. Handles intact stone-brick perimeter, cardinal open/closed door sockets (`TILE_DOOR_OPEN` / `TILE_DOOR_CLOSED`), flanking animated torches, all `8` canonical `DungeonNodeType` props/tokens (active vs. cleared swaps), hero facing (`LEFT` mirrored via `HERO_RIGHT` + `flipX`), TalkBack `accessibilitySummary`, and `validateRoomLayout(...)`.
  - `PixelRoomTransitionSpec.kt` (`126` lines): blocky integer-cell room wipe capped at `MAX_WIPE_DURATION_MS = 450L` (`DEFAULT_WIPE_DURATION_MS = 380L`), `CHECKER_BAND` & `HORIZONTAL_SHUTTER` patterns, `COVERING -> midpoint -> REVEALING -> IDLE`, `shouldSwapRoomContent(...)`, `100%` midpoint coverage at `progress == 0.5f`, and immediate `IDLE` / empty collapse under `reducedMotion`.
  - `DungeonZoomMapSpec.kt` (`124` lines): `ROOM_VIEW <-> FLOOR_MAP_OVERVIEW` mode state (`MAX_ZOOM_TRANSITION_MS = 320L`, `0L` reduced motion), `clampTransform` (`0.85f..2.40f`), strict fog-of-war `resolveNodeVisibility(...)` (`CURRENT`, `VISITED`, `REACHABLE`, `LOCKED_VISIBLE`, `FOG_SHROUDED`), `>= 48.dp`-safe `findDungeonNodeAt(...)`, and `toCanonicalNodeType(legacy)` bridge across all `7` legacy Slice 5C node types.
- **Nearest-Neighbor Zero-`onDraw`-Allocation Views (`feature/rpg/pixel/` & `feature/rpg/`):**
  - `PixelDungeonRoomCanvas.kt` (`372` lines): integer-scaled `FilterQuality.None` rendering from `PixelSpriteCache.shared`, integer-pivot `90°` autotile rotation, precomputed radial torch-glow `Brush`es, crisp pixel contact shadows, optional interactive door taps, TalkBack semantics, and frame-`0` reduced-motion freeze.
  - `PixelRoomWipeOverlay.kt` (`71` lines): integer-snapped solid grid-block wipe overlay with zero blur and zero `onDraw` allocations; renders nothing when `reducedMotion == true` or `progress` outside `(0f, 1f)`.
  - `PixelFloorMapCanvas.kt` (`418` lines): zoomable/pannable floor map (`detectTransformGestures` + double-tap reset), strict `TILE_FOG_SHROUD` masking on deep rooms (no spoiler icons or accents), stepped corridors muted/hidden in fog, `FilterQuality.None` node sprites, `>= 48.dp` hit testing, and zero `onDraw` allocations.
  - `DungeonMapCanvas.kt` (`395` lines, down from `549`): upgraded in place while preserving exact public signatures of both `DungeonMapCanvas` and `DungeonMiniPathBar` so `JourneyScreen.kt` (`1,108`) and `TodayScreen.kt` require zero edits. Provides `>= 48.dp` `Room View` / `Floor Map` toggle + `Reset` controls, midpoint-swapping wipe on `run.currentNodeId` changes, and smooth `ROOM_VIEW <-> FLOOR_MAP_OVERVIEW` switching (`0 ms` snap under reduced motion).
- **Verified Baseline:**
  - `compile_applet` green; **`408/408`** unit tests passing across **`94`** XML suites (`+13` new Wave 12G tests: `PixelDungeonRoomLayoutTest` `4`, `PixelRoomTransitionSpecTest` `4`, `DungeonZoomMapSpecTest` `5`).
  - Guardrails: `perms=16`, `db_version=6`, `android_imports_in_domain=0`, `android_in_pixel_pure=0`, `banned_rng_clock_pixel_pure=0`, `dot_int=0`, `destructive_mig=0`, `firebase_ads_billing=0`, `copyrighted_ip=0`, `FilterQuality.None` enforced on every `drawImage` (`6/6`).
  - All `14` frozen Phase 1–4 files and all `9` untouched UI/shell files (`13,591` total lines) remain untouched. Remaining Phase 5 wave: **`12H`**.












## Appendix AC — Wave 12G.5: 5-Hook Live Integration Pass

- **Scope:** Wired the `5` parked runtime hooks purely at assembly/bridge boundaries before Wave 12H tablet scaling & QA. Zero payout math, RNG, Room DAO, friction, manifest (`16`), or DB schema (`v6` / `6.json`) changes; zero new dependencies.
- **5 Wired Hooks:**
  1. `RpgCoreCoordinator` (`593`) ← `synergyHookBridge::effectiveRewardConfig` ← `HabitatSynergyCoordinator::effectiveRewardConfig`
  2. `RpgBossCoordinator` (`713`) ← `synergyHookBridge::effectiveBossConfig` ← `HabitatSynergyCoordinator::effectiveBossConfig`
  3. `RpgDungeonCoordinator` (`606`) ← `synergyHookBridge::effectiveDungeonConfig` ← `HabitatSynergyCoordinator::effectiveDungeonConfig`
  4. `RpgCombatCoordinator` (`582`) ← `synergyHookBridge::effectiveCombatConfig` ← `HabitatSynergyCoordinator::effectiveCombatConfig`
  5. `SkillTreeContent.onUnlockCanonicalNode` (`SkillTreeScreen.kt` `604` via `LocalCanonicalSkillTreeBinding`) ← `ProvideCanonicalSkillTreeBinding` (`HabitatWave12CRoutes.kt` `392`, wrapped in `HabitatNavigationHost.kt` `1,198`) ← `RpgSkillTreeCoordinator::unlockNode` (`343`)
- **Assembly & Safety Guarantees:**
  - `SynergyHookBridge` (`80` lines, pure Kotlin, `@Volatile` late-bound) breaks constructor cycles in `HabitatAppContainer.kt` (`444` lines) and returns `base.sanitized()` when unbound or when `isSynergyEnabledProvider()` / `isRpgEnabledProvider()` is `false`.
  - **Gambling Isolation:** `RpgGamblingCoordinator` (`641` lines) receives zero synergy hooks; `applyMultipliers = false` and `gamblingEnabled == false` default remain untouched.
  - **Skill Tree ID Separation:** Canonical Wave 10E 25-node IDs (`DefaultSkillTreeCatalog`) stay isolated in `RpgSkillTreeCoordinator` persistence; collapsible legacy 3-branch Room unlocks stay untouched. `JourneyScreen.kt` (`1,108` lines) remains untouched.
- **Per-Tag Downstream Consumer Truth:**
  - `ankiMasteryTag`: **LIVE** (`SynergyLiveEvaluator.kt:114,118` → Hook #1 `recallXpDelta` + `bonusXp`).
  - `financeDividendTag`: **LIVE** (`SynergyLiveEvaluator.kt:194,204` → Hook #1 `financeGoldDelta` + `bonusGold`).
  - `reviewShieldActive`: **LIVE** (`SynergyLiveEvaluator.kt:113` → Hook #1 `recallXpDelta` `+0.03`; read-only on `TodayScreen`).
  - `studyProofMasteryTag`: **PENDING CONSUMER** (forwarded at `HabitatSynergyCoordinator.kt:440`, never consumed in `SynergyLiveEvaluator.kt`).
  - `revealFullMapForScout`: **PENDING CONSUMER** (computed at `SynergyLiveEvaluator.kt:495`, not read by `PixelFloorMapCanvas.kt` / `DungeonMapCanvas.kt`).
  - `examLockdownRecommended` / `cinemaPassTokenEligible`: **ADVISORY ONLY** (zero Curbox lock bypass).
  - `stagedVoiceProofDraftsCount`: **MANUAL REVIEW ONLY** (`autoApproved = false`).
  - `warRoomSplitActive`: **READ-ONLY**.
  - Note: `JourneyScreen.kt:287` conservatively passes `liveHooksWired = false` to `RpgMoodAndScreenMapper.synergyBuffBadges(...)` because `JourneyScreen.kt` was kept untouched.
- **Verified Baseline:** `compile_applet` green; **`412/412`** unit tests passing across **`95`** XML suites (`+4` new tests: `SynergyHookBridgeTest` `3`, `SynergyBoardMapperTest` `+1`, plus expanded `SkillTreeCanvasLayoutTest` assertions). Remaining Phase 5 wave: **`12H`**.

---

## Appendix AD — Wave 12H True Tablet Multi-Pane Scaling & Final QA (Phase 5 Complete)

- **Shared Pure-Kotlin Spec:** `core/ui/layout/HabitatWindowLayoutSpec.kt` (`227` lines, zero `android.*` imports, zero new dependencies — uses Compose built-in `BoxWithConstraints`).
  - Breakpoints reuse `HabitatAdaptiveBreakpoints` (`COMPACT < 600 dp`, `MEDIUM 600..839 dp`, `EXPANDED >= 840 dp`) with `SHORT_HEIGHT_THRESHOLD_DP = 480`.
  - Role width caps: `GAMBLING_CARD = 560 dp`, `WRAPPED_POSTER = 540 dp`, `DETAIL_PANE = 720 dp`, `STANDARD_FEED = null/800/960 dp`, `MULTI_PANE_WORKSPACE = null` (unclamped on `EXPANDED`).
  - Navigation chrome: auto-hide always wins across all 3 width classes (all `7` Wave 12B + `6` Wave 12C route keys); `NavigationRail` collapses to `80.dp` on `MEDIUM` portrait/split via `forceCollapsed`.
- **Two Real Pre-Existing Shell Defects Fixed:**
  1. `HabitatAdaptiveScaffold` (`HabitatAdaptiveLayout.kt`) previously clamped single-child `EXPANDED` content to `680.dp` and `HabitatNavigationHost.kt` clamped all routes to `720.dp`; fixed via `allowFullWidthContent = true` and `MULTI_PANE_WORKSPACE`.
  2. On `COMPACT` (`360.dp` S21 FE), `HabitatAdaptiveScaffold` added an extra `16.dp` horizontal padding around screens that already apply `tokens.contentPaddingDp` (`32.dp` per side); fixed by using `0.dp` horizontal padding when `allowFullWidthContent = true`.
- **Multi-Pane Screen Upgrades:**
  - `JourneyScreen.kt` (`1,100` lines) + `JourneyAdaptiveLayout.kt` (`94` lines): `EXPANDED` two-pane (`0.44f` left Town Sunlight hub / `0.56f` right Torchstone Cavern map+boss, Skill Tree, or Relics); `JourneyTab` labels allow `maxLines = 2, softWrap = true` for `1.3x–1.5x` font scales. `JourneyScreen.kt:287` keeps `liveHooksWired = false`.
  - `CombatArenaScreen.kt` (`457` lines): `EXPANDED` two-pane (`0.38f` roster / `0.62f` arena) + hero summary card.
  - `SkillTreeScreen.kt` (`733` lines): `EXPANDED` `0.60f`/`0.40f` `Row` with persistent inline `HabitatSectionCard` inspector (no `fillMaxHeight()` inside `LazyColumn`); `COMPACT`/`MEDIUM` retains `ModalBottomSheet` + `HabitatSheetFrame`.
  - `ShopAndForgeScreen.kt` (`520` lines): `MEDIUM` (`>= 700.dp`, non-short-height) & `EXPANDED` two-pane (`0.58f`/`0.42f`) + responsive catalog grid.
  - `WrappedViewerScreen.kt` (`526` lines): Weekly `1`/`2`/`3`-col `HabitatResponsiveCardGrid`; Yearly `<= 540.dp` `HabitatReadableContainer` + `EXPANDED` side-by-side summary/page-jumper rail.
  - `GamblingFairPlayScreen.kt` (`394` lines): Centered `560.dp` `HabitatReadableContainer` (both `OPTED_OUT` and active list); zero upsells, zero auto-spin, `applyMultipliers = false`.
  - `SynergyDiscoveryScreen.kt` (`207` lines): `1`/`2`/`3`-col `HabitatResponsiveCardGrid` for synergy cards (`1`/`2` for advisories) with `weight(1f)` status label.
- **Code-Level QA & Read-Only Checks:**
  - `DungeonMapCanvas.kt` (`412` lines): Fixed mid-wipe rapid node-tap flash by resuming smoothly from `wipeProgress` and swapping strictly to the latest `targetNodeId`.
  - `FilterQuality.None`: verified across `6/6` `drawImage(` calls in `feature/rpg/`.
  - `lintDebug`: **`0` errors** in Phase 5 / Wave 12H files (`1` pre-existing error outside Phase 5: `integration/curbox/CurboxTamperNotifier.kt:109` `[MissingPermission]` on `NotificationManagerCompat.notify`; `60` warnings across report, mostly `GradleDependency`/`UnusedResources`/`UseKtx`).
  - R8 / ProGuard read-only note (`app/build.gradle.kts`, `app/proguard-rules.pro`): `release` enables `isMinifyEnabled = true` and `isShrinkResources = true`. `core.data.rpg.**` / `core.domain.rpg.**` / `core.data.synergy.**` / `core.domain.synergy.**` rely on generic `kotlinx.serialization` keep rules (`proguard-rules.pro:5-11`) rather than wildcard package keeps — verify with `assembleRelease` in future release QA (files untouched in Wave 12H).
  - Pending consumer honesty preserved: `studyProofMasteryTag` and `revealFullMapForScout` remain `PENDING CONSUMER`.
- **Verified Wave 12H Baseline:** `compile_applet` green; **`421/421`** unit tests passing across **`96`** XML suites (`+9` new tests in `HabitatWindowLayoutSpecTest`). All `14` frozen Phase 1–4 files, `SynergyHookBridge.kt` (`80`), `MainActivity.kt` (`317`), `HabitatDatabase.kt` (`368`, `version = 6`), and `AndroidManifest.xml` (`16` `<uses-permission>`) untouched.
- **Physical-Device 5-Minute Smoke-Test Checklist (S21 FE & Honor Pad 10 PaperMatte):** (1) 120 Hz scroll/wipe smoothness, (2) PaperMatte outdoor contrast & glare, (3) Honor Choice stylus tap accuracy on dungeon nodes & skill tree, (4) real TalkBack swipe focus order across two-pane splits, (5) gesture-bar & cutout edge taps in portrait/split/landscape.

