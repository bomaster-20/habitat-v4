# Changelog — Habitat Companion V4 (`com.habitat.companion.v4`)

**Build Line:** `v0.2.1-dev` (Slices `0` – `4.7`, `A`, `B`)  
**Toolchain:** `compileSdk 37` • `targetSdk 36` • `minSdk 26` • AGP 9.x built-in Kotlin • JDK 21  
**Verification Legend:** `[x]` Verified by code/JVM/lint/build • `[ ]` Not yet tested on physical device (strictly manual QA)

---

## Slice B — Gemini Restore, Photo Compression, Honest RPD Meter, Tasks.org Removal, 3-Card Hub & Nav/Edge-to-Edge Fixes

| Feature | Code Written | Visible & Tappable | Tested on Device |
| :--- | :---: | :---: | :---: |
| Gemini Restore & Compression (`GeminiImageCompressor` 384px/768px, EXIF strip, `mediaResolution`, late-Dec 2026 presets & promo notes, clipboard `Paste`, HTTP ping readout) | `[x]` | `[x]` | `[ ]` |
| Honest RPD Quota Meter (`GeminiQuotaTracker` PT DST-safe rollover, editable budget default `20`, HTTP `429` exhaustion tracking, `AppSettingsGeminiExtCodec`, `SettingsGeminiQuotaSection`) | `[x]` | `[x]` | `[ ]` |
| `VoiceYapSheet` `"Configure Gemini key"` action (routes directly to `Settings -> Integrations -> gemini_card`; parser untouched) | `[x]` | `[x]` | `[ ]` |
| Delete `Tasks.org` Live Bridge (`TasksOrgBridgeImpl`, `TasksOrgCursorReader`, `TasksOrgQuerySpec`, `SettingsTasksDiagnosticCard`, `TasksOrgImportDelegate`, `TasksOrgBridgeQueryTest` deleted; `TaskSyncAdapter` / `LocalRoomOnly` sole source) | `[x]` | `[x]` | `[ ]` |
| Calm 3-Card Integrations Hub (`1 · Gemini & AI`, `2 · Curbox`, `3 · Calendar` + bottom `OS Permissions` strip; `CB · GM · CL` top pills; zero `"Option C"` jargon) | `[x]` | `[x]` | `[ ]` |
| Search Deck/Anchor Wiring (`targetDeck`/`focusAnchorId` + `BringIntoViewRequester` + `1.2s` highlight), Floating Pill kept visible on `Settings -> Integrations`, `Settings -> Calendar` `pendingTab` fix | `[x]` | `[x]` | `[ ]` |
| `MainActivity` Pre-Split (`HabitatRootShell.kt`) + Theme-Synced Edge-to-Edge Seam Fix (`SystemBarStyle.auto`, `isNavigationBarContrastEnforced = false`, `navigationBarsPadding()` + `imePadding()`) | `[x]` | `[x]` | `[ ]` |
| Expanded `:app:habitatCheck` Anti-Orphan Gate + 5 New JVM Unit Test Suites (`GeminiImageCompressorTest`, `GeminiQuotaTrackerTest`, `SettingsSearchRouteWiringTest`, `SettingsToCalendarNavigationTest`, `TasksOrgRemovalGuardTest`) | `[x]` | `[x]` | `[ ]` |

### Security & Privacy
- **Permissions reduced 9 -> 7.** Removed `org.tasks.permission.READ_TASKS`, `org.tasks.permission.WRITE_TASKS`, and `org.tasks`/`org.dmfs.tasks` `<queries>` entries. Zero new `<uses-permission>` entries; zero `play-services-auth`.
- Room stays strictly at `v6` (`1.json`–`6.json` untouched; zero schema bump).
- Proof images are re-encoded locally in `ProofPhotoStore` to strip EXIF metadata before upload.

---

## Slice A — Curbox Dual-Mode Engine (Option 3 + Option 2), Integrity Watchdog, Real Teeth & 4-Section Curbox Screen

| Feature | Code Written | Visible & Tappable | Tested on Device |
| :--- | :---: | :---: | :---: |
| Unified Binder Spine (`SingleFlightBinderClient` + `CurboxBinderClient` + `TwoPhaseSpendCoordinator` across `CheckRequirementActivity`, `FocusViewModel`, `LedgerViewModel`, `SettingsIntegrationsCurboxSection`, `ON_RESUME` rebind, redacted 10-entry wire log) | `[x]` | `[x]` | `[ ]` |
| Option 3 Primary (`UNLOCK_PROVIDER`: `REGISTER_UNLOCK_CONDITION`, `REMOVE_UNLOCK_CONDITION`, `UNLOCK_CONDITIONS` verify, M3E `CheckRequirementActivity` Unlock Gate, dry-run preview `0m`, continuous timer + 60s warning notification) | `[x]` | `[x]` | `[ ]` |
| Option 2 Backup (`FOCUS_BACKUP`: `START_FOCUS`/`STOP_FOCUS`, `exitable` guard, Pomodoro `focus_phase` break awareness, continuous timer + 60s warning + instant `START_FOCUS` re-lock at `0:00`) | `[x]` | `[x]` | `[ ]` |
| Anti-Loophole Watchdog (`CurboxIntegrityMonitor`: sorted `packages`/`websites` diff, `USAGE_HISTORY` unapproved usage delta, Ledger audit entries, v7 non-weakening `Restore Group`) | `[x]` | `[x]` | `[ ]` |
| `Real Teeth` Policy (`Standard` vs `Strict` pause earn / freeze spend / wipe today's streak + next-rollover lock at `rolloverHour`, default `4` AM) | `[x]` | `[x]` | `[ ]` |
| Rebuilt 4-Section Curbox Control Center (`SettingsIntegrationsCurboxSection`, `SettingsCurboxWatchdogCard`, `SettingsCurboxDiagnosticsDrawer`) + honest status sync in `MainActivity`, `SettingsIntegrationsScreen`, `TodayHeroCard` | `[x]` | `[x]` | `[ ]` |
| Anti-orphan check in `:app:habitatCheck` + R8 `-keep` rules for Curbox enums, `integration.curbox.**`, exported components, and `neth.iecal.curbox.api.**` | `[x]` | `[x]` | `[ ]` |
| 5 Curbox JVM Test Suites (`CurboxDualModeEngineTest`, `TwoPhaseSpendRollbackTest`, `CurboxIntegrityWatchdogTest`, `RealTeethRolloverLockTest`, `CurboxFocusGroupExitableGuardTest` + `CurboxCommandGuardTest`, `CurboxJsonParserTest`, `CurboxTamperDetectorTest`) | `[x]` | `[x]` | `[ ]` |

### Security & Privacy
- **Zero new `<uses-permission>` entries.** Exact 9 permissions and `<queries>` preserved unchanged.
- Room stays strictly at `v6` (`1.json`–`6.json` untouched; watchdog baselines & unlock timer persist in `app_meta`).
- Confirmed live `CURBOX_API.md` v7 contract: Option 3 providers **cannot** return a custom unlock duration to Curbox; Curbox enforces its Warning Screen interval.

---

## Slice 4.7 — Core State/Safety Spine, Integrations Overhaul, Pure 800ms Gear Morph, AMOLED Static Mesh, Deferred Icons & Focused Unit Tests

| Feature | Code Written | Visible & Tappable | Tested on Device |
| :--- | :---: | :---: | :---: |
| Core State & Safety Spine (`IntegrationStateMachine`, `AppDbMeta`, `FeatureCapabilityRegistry`, `FeedbackEvent`/`UndoToken`, `TwoPhaseSpendCoordinator`, `SwipeLockCoordinator`, `SafeCursorProbe`/`DropStats`) | `[x]` | `[x]` | `[ ]` |
| Upgraded `:app:habitatCheck` (bans `getColumnIndexOrThrow`, stale `"Room v5"` literals, and string-prefix undo checks) + R8 `-keep` rules for `core.domain.yap.**` | `[x]` | `[x]` | `[ ]` |
| `SingleFlightBinderClient` (serialized AIDL queue, `3s` timeout, JSON-string `query()` decoder, 10-entry wire buffer) + `:apitester`-style Diagnostic Console in `SettingsIntegrationsCurboxSection` | `[x]` | `[x]` | `[ ]` |
| `TasksOrgCursorReader` on `SafeCursorProbe` (`Cursor.getType`, zero silent catches, `DropStats` + raw 3-row sample capture, permissive missing cols) | `[x]` | `[x]` | `[ ]` |
| Shattered `SettingsIntegrationsScreen` (connected `HabitatLiquidButtonGroup` filter & conflict bars, honest `IntegrationStateResolver` dots, removed duplicate `SettingsCurboxCard`, `tasksDiagnosticSlot` & `calendarSettingsSlot`) | `[x]` | `[x]` | `[ ]` |
| Searchable `Default Write Calendar` modal picker (`SettingsCalendarIntegrationCard`) + fixed clipped `"Test Ping"` row (`SettingsGeminiCard`) + dynamic `AppDbMeta.SCHEMA_LABEL` (`Room v6`) | `[x]` | `[x]` | `[ ]` |
| `Studio` Polish (un-squished `Undo`/`Reset`/hide row in `StudioLivePreviewCard`, concise 1-word deck rail tabs eliminating `"Fo"` clip) | `[x]` | `[x]` | `[ ]` |
| M3E Showcase Polish (pure `800ms` 8-tooth `HabitatGearSearchGlyph` with zero outer ring, AMOLED `0%` obsidian -> `45%` 4-role static mesh, directional nav pill mid-flight squash, hybrid squircle-to-circle `ActivityHeatmapSheet`, staggered `CalendarOverlapTimeline`) | `[x]` | `[x]` | `[ ]` |
| Deferred `Activity.onStop()` Launcher Icon Switcher (`AppIconSwitcher.queuePendingIcon`/`applyPendingIconIfQueued` + `"updates when you exit"` copy) | `[x]` | `[x]` | `[ ]` |
| Unified 4-corner `TaskCard` Implode -> Explode + vendored zero-alloc `ShardBurstCanvas`, `VoiceYapReviewStep` Split helper caption, `TaskDetailSheet` `RepeatFrequency` + Weekly Gain Bar, `SettingsSearchIndex` multi-token synonyms (`bar`, `progress`, `nav pill`, `gear`, `blur`, `repeat`, `yap`, `gradient`, etc.) | `[x]` | `[x]` | `[ ]` |
| Focused Slice 4.7 JVM Unit Tests (`Slice47CoreContractsTest`, `CalendarTimelineOverlapLayoutTest`) | `[x]` | `[x]` | `[ ]` |

### Security & Privacy
- **Zero new `<uses-permission>` entries.** Exact 9 permissions and `<queries>` preserved unchanged.
- Room stays strictly at `v6` (`1.json`–`6.json` untouched; zero destructive fallback).
- Added R8 `-keep` rules for `core.domain.yap.**` in `app/proguard-rules.pro`.
- Note: `android-37.1` SDK is not installed locally; `compose_113_blur` and `captured_av` are cleanly documented as `FALLBACK` inside `FeatureCapabilityRegistry`.

---

## Slice 4.6 — Zero Bottom Snackbars, App-Wide Liquid M3E Spine, 2-Step Voice Yap, 24 Tag Presets, Overlap Packer & Studio Multi-Tap

| Feature | Code Written | Visible & Tappable | Tested on Device |
| :--- | :---: | :---: | :---: |
| Zero Bottom Snackbars (`TasksScreen` migrated off `SnackbarHost`/`showSnackbar` to `LocalHabitatUndo` morphing pill with safe `undoCandidate` clearing) | `[x]` | `[x]` | `[ ]` |
| App-Wide Liquid M3E Spine (`HabitatLiquidButton`, `HabitatLiquidButtonGroup`, `HabitatLiquidToggle`, `HabitatLiquidSlider` across `Today`, `Ledger`, `Settings`, `Studio`, `Proof`, `Calendar`, `VoiceYap`) | `[x]` | `[x]` | `[ ]` |
| 2-Step `VoiceYapSheet` (Step 1: `HabitatVoiceYapOrb` + zero-alloc waveform + EN/AR/Auto + Local/AI selector; Step 2: `VoiceYapReviewStep` checkboxes, `30m` default, `Split ×1..×3`, reward preview) | `[x]` | `[x]` | `[ ]` |
| 24 Built-In Searchable Tag Presets (`HabitatTagPresets`, zero Room schema bump, indexed in Global Search, wired in `VoiceYapReviewStep` & `CalendarEventSheet`) | `[x]` | `[x]` | `[ ]` |
| Aggressive EN/AR Clause Splitter (`YapSplitParser` with `SPLIT_REGEX`, duration extraction, `30m` default, `splitFactor` & calendar routing) | `[x]` | `[x]` | `[ ]` |
| Opaque `TaskCard` Foreground (`alpha = 1f`), Emerald `+Xm` Bum Time Badge & Collapse-Then-Explode Scale Squeeze | `[x]` | `[x]` | `[ ]` |
| `CalendarOverlapPacker` Interval Sweep + Overlap Indicator & `ActivityHeatmapSheet` (`M/W/F` labels, current-week auto-scroll, metric cycle, animated cell breakdown) | `[x]` | `[x]` | `[ ]` |
| Bottom Drag-to-Expand CameraX Peek Overlap Fix (`showChallengeBanner` hidden in peek mode, tightened padding, `HabitatLiquidButton` verdict actions) | `[x]` | `[x]` | `[ ]` |
| Flattened Studio Workbench (zero nested accordions, merged `Feel & Test` `×1..×10` using monotonic `SystemClock.elapsedRealtime()`, Undo/Reset in pinned preview, faint `1..7` secret tap dots) | `[x]` | `[x]` | `[ ]` |
| `SettingsGeminiCard` Friction Badges (`PROOF_STRICTNESS`, `PROOF_VERIFICATION_TOGGLE`), `SettingsHomeScreen` status-bar gradient scrim, `SettingsNavHost` `v0.1.8-dev` secret tap row | `[x]` | `[x]` | `[ ]` |
| `Tasks.org` SQL Safety Verified (`TasksOrgCursorReader` + `TasksOrgQuerySpec` with zero bare `deleted`, dynamic `cursor.columnNames`, typed `HabitatResult`) | `[x]` | `[x]` | `[ ]` |
| Focused JVM Unit Tests (`YapParsingAndTagPresetsTest`, `CalendarOverlapPackerTest`, `ShapeMorphMultiTapTest`) | `[x]` | `[x]` | `[ ]` |

### Security & Privacy
- **Zero new `<uses-permission>` entries.** Existing `<queries>` preserved unchanged.
- Room stays strictly at `v6` (`1.json`–`6.json` untouched; zero destructive fallback).
- Added R8 `-keep` rules for `core.domain.tags.**` in `app/proguard-rules.pro`.

---

## Slice 4.5 — V2 Floating Chrome, Destroyed `Proofs` Tab, Floating CameraX Overlay, `Tasks.org` Overdue Bridge Fix, Adaptive Multi-Calendar & Overhauled Search/Studio

| Feature | Code Written | Visible & Tappable | Tested on Device |
| :--- | :---: | :---: | :---: |
| Transparent Smart Persistent Floating Top Chrome (`HabitatTopFloatingChrome`, ZERO big headers on `Home`/`Tasks`/`Calendar`/`Settings`) | `[x]` | `[x]` | `[ ]` |
| Morphing Bottom Pill (`Home | Tasks | Calendar`), Signed Directional Lean, Icon-Only Inactive -> Expanding Active, Slim Reveal Bar | `[x]` | `[x]` | `[ ]` |
| Precision 8-Tooth Trapezoidal Detached Settings Gear (Mechanical click spin, lens hold-progress ring, re-tap pops to Settings root) | `[x]` | `[x]` | `[ ]` |
| True Floating Transparent CameraX Proof Overlay (`ProofFloatingOverlay`: `X` close only, drag-resize `160dp..78%`, Last-5 drag-up snippet) | `[x]` | `[x]` | `[ ]` |
| Destroyed `Proofs` Tab & Moved Full History to `Settings -> Data & Proof Log` | `[x]` | `[x]` | `[ ]` |
| `Tasks.org` Overdue Import Bridge Fix (`<queries>` visibility, NULL-safe SQL, timestamp normalizer, amber `Overdue (N)` section, live diagnostic strip) | `[x]` | `[x]` | `[ ]` |
| Adaptive Multi-Calendar Event-Presence Filter (`CalendarPickerSheet`: active crisp top w/ count pill, 0-event grayed/strikethrough bottom) | `[x]` | `[x]` | `[ ]` |
| Aggregated Calendar Settings Moved Strictly to `Settings -> Integrations -> Calendar` (`SettingsCalendarIntegrationCard`) | `[x]` | `[x]` | `[ ]` |
| Overhauled `52dp` Pill Search Bar (`All | Settings | Tasks | Events | Guarded (30s) | Free | Needs Setup`, grouped headers, accurate badges) | `[x]` | `[x]` | `[ ]` |
| Tweaked 7-Tab Studio (`Colors & Vibes`..`Motion, Haptics & Sound`, `Playful Vibes & Easter Eggs` toggle, plain-English icon copy) | `[x]` | `[x]` | `[ ]` |
| Playful Vibes Catalog (`PlayfulVibesCatalog` — 30 zero-cheat vibes/Easter eggs gated by toggle) | `[x]` | `[x]` | `[ ]` |
| V4 Screenshot Sweep (`Ledger` horizontal `Exchange`, `Home` `Use Bum`/`Prove`, `TaskDetailSheet` 3-row actions, `Tasks` empty quick actions) | `[x]` | `[x]` | `[ ]` |

### Removed
- Deleted superseded files in place: `feature/proof/ProofCameraStudioScreen.kt`, `feature/calendar/SettingsCalendarScreen.kt`.

### Security & Privacy
- **Zero new `<uses-permission>` entries.** Added `<queries>` package/provider visibility only (`org.dmfs.tasks`, `org.tasks.tasksprovider`, `org.tasks.opentasks`).
- Room stays at `v6` (`1.json`–`6.json` untouched; zero destructive fallback).

---

## Slice 4 — 20-Hack Synced Architecture, Phase 1 Morph Engine, Full R/W Calendar, Activity Heatmap, 9 Icons Round 2 & 7 Screenshot Fixes

| Feature | Code Written | Visible & Tappable | Tested on Device |
| :--- | :---: | :---: | :---: |
| 20-Hack Sync Spine (`HabitatResult`, `HabitatMviHost`, `HabitatDomainEventBus`, `HabitatUndoHost`, `HabitatLayoutProfile`) | `[x]` | `[x]` | `[ ]` |
| Shared Morph Kit (`HabitatMorphButton`, `HabitatMorphIconButton`, `HabitatMorphChipRow`, `HabitatMorphFab`, `HabitatMorphSwitch`, `HabitatMorphDragMenu`) | `[x]` | `[x]` | `[ ]` |
| **Phase 1 Morph Migration:** `Calendar` + `Tasks` 100% migrated (zero bare `Icon`/`IconButton`/`Button`/`TextButton`/`FilterChip`) | `[x]` | `[x]` | `[ ]` |
| Full Read/Write `Calendar` Tab (`Agenda`, `Day`, `Week`, `Month`, recurring prompt, UTC all-day, `DTEND`-only, swipe reschedule/undo) | `[x]` | `[x]` | `[ ]` |
| `calendar_event_links` Room `v5 -> v6` (`6.json` exported) & Focus Dial auto-log subscriber | `[x]` | `[x]` | `[ ]` |
| Single Zero-Alloc `Canvas` Activity Heatmap (`ActivityHeatmapSheet`: `Month/Year`, metric chips, cell breakdown, streaks) | `[x]` | `[x]` | `[ ]` |
| 9 Minimal-Geometric Adaptive Launcher Icons (Round 2: `H-Matrix` default + 8 marks, `<monochrome>`, enable-first/disable-8-second switcher) | `[x]` | `[x]` | `[ ]` |
| Studio Workbench (`<= 240` lines/file, 7-tab Deck Rail, 9-Icon Picker, adaptive 2-pane, sticky dock) | `[x]` | `[x]` | `[ ]` |
| Overhauled `BumTimeBankSheet` (Hero Wallet, wavy gauge, piggy bank, friction-gated caps) & `SettingsIntegrationsScreen` (incl. `Kvaesitso` Upcoming) | `[x]` | `[x]` | `[ ]` |
| Special-Occasion `Wrapped` Gating (`Dec 26–Jan 3`, last 2 days of month, streaks 30/100, proofs 50/100) | `[x]` | `[x]` | `[ ]` |
| 7 Screenshot Fixes (Root `LocalContentColor`, friction badges/gates, backdrop glow boost, CameraX chrome slots, inline V2 cluster order, Boat-Tilt `Initial` pass, Dual Gear Morph) | `[x]` | `[x]` | `[ ]` |

### 3-Phase Animated & Morphing M3E Roadmap
- **Phase 1 (Slice 4):** `Calendar` + `Tasks` + Shared Morph Kit — `[x]` Code Written · `[ ]` Tested on Device
- **Phase 2 (Next):** `Home` + `Proofs` — `[ ]` Not Started
- **Phase 3 (Later):** `Settings` + `Focus Dial` — `[ ]` Not Started

### Security & Privacy
- Added `android.permission.READ_CALENDAR` and `android.permission.WRITE_CALENDAR` (explicit user runtime request on Calendar tab / Integrations; zero cloud sync).
- Retained `INTERNET`, `POST_NOTIFICATIONS`, `CAMERA`, `RECORD_AUDIO`, `VIBRATE`, `org.tasks.permission.READ_TASKS`, `org.tasks.permission.WRITE_TASKS`.
- Zero `SYNC_DATA` writes, zero `projection = null`, zero storage perms (`READ_MEDIA_*`, `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`), zero `QUERY_ALL_PACKAGES`, zero `PickVisualMedia`/`TakePicture`, zero Shizuku.

### Migrations & Schemas
- Explicit Room migration `MIGRATION_5_6` adding `calendar_event_links` with unique index `(entityType, entityId)` and exported `6.json` (`1.json`–`5.json` untouched; zero destructive fallback).

---

## Slice 3.8b — V2 Studio Overhaul, Permanent Morph + Skew Engine, Hardware Haptics, Boat-Tilt, Adaptive Tablet Shell & Bundled Fonts

| Feature | Code Written | Visible & Tappable | Tested on Device |
| :--- | :---: | :---: | :---: |
| Permanent Icon Morph + Skew Engine (`IconMorphCurve`, `iconMorphSkewStrength`, `NAV_TAB_POP`) | `[x]` | `[x]` | `[ ]` |
| Real Canvas Geometric Morphs (`HabitatGearSearchGlyph`, `HabitatCameraFlipGlyph`, `HabitatLockMorphGlyph`, `HabitatChevronMorphGlyph`) | `[x]` | `[x]` | `[ ]` |
| Hardware Haptics (`VIBRATE`, `startComposition()` primitives, 6 channels, Diagnostic Card, 6-Button Test Pad) | `[x]` | `[x]` | `[ ]` |
| GPU-Only 3D Boat-Tilt (`BoatTiltMath`, `WHISPER` default `2.2°`, `0.985f` sink) | `[x]` | `[x]` | `[ ]` |
| V2 Adaptive Phone/Tablet Shell (`>= 600dp` `NavigationRail`, 2-col Home cockpit, 2-pane Settings) | `[x]` | `[x]` | `[ ]` |
| Header Contractions (`CB`/`CB!` · `GM`/`GM!` · `TK`/`TK!`) & All-Tab Double-Tap / Long-Press Gestures | `[x]` | `[x]` | `[ ]` |
| Exact 5-Row Settings Hub & Keyed `LazyColumn` Customization Studio (6 collapsed sections, 24-Vibe `AA` Gallery Sheet, pinned hideable Preview) | `[x]` | `[x]` | `[ ]` |
| Dynamic Drag-Height 1:1 CameraX Proof Window (`COMPACT` / `SQUARE_1_1` / `FULL` + double-tap lens flip) | `[x]` | `[x]` | `[ ]` |
| 3-Preset `TodayHeroCard` (`Living Vault Arc`, `Editorial Serif Ticket`, `Compact Split Bento`) | `[x]` | `[x]` | `[ ]` |
| TaskCard Choreography (`HabitatCheckStrokeGlyph`, glow rim, customizable hold delay, true subtask accordion) | `[x]` | `[x]` | `[ ]` |
| Honest Tiered Celebrations (Tier 1 card pulse, Tier 2 zero-alloc kinetic burst, zero fake mascot toggles) | `[x]` | `[x]` | `[ ]` |
| 6 Bundled Open-Source `.ttf` Fonts (`inter`, `newsreader`, `jetbrains_mono`, `plus_jakarta_sans`, `space_grotesk`, `lora`) | `[x]` | `[x]` | `[ ]` |
| Animated Backdrop Fix & `HabitatSeasonalCorners` (`OFF`, `AUTO_BY_MONTH`, 4 seasonal motifs) | `[x]` | `[x]` | `[ ]` |

### Fixed
- Eliminated animated backdrop hot-frame allocations and recompositions via deferred `Canvas` drift reads + precomputed unit brushes with `withTransform`.
- Eliminated Studio lag/nested-scroll risk by moving `ThemeStudioScreen` to a keyed `LazyColumn` outside `verticalScroll`.
- Replaced stoplight header dots with honest `CB`/`GM`/`TK` contractions (zero Shizuku/`SZ`).
- Removed fake icon-morph ON/OFF toggle and mascot celebration toggles so every visible control produces a real visual/physical difference.
- Reconciled `SettingSpecRegistry` (8 sections: 6 Studio + `ECONOMY` + `INTEGRATIONS`) and updated enum fallback tests.

### Removed
- Deleted superseded studio files in place: `StudioVibeGallerySection.kt`, `StudioColorTypographySection.kt`, `StudioBackdropNavMotionSection.kt`, `StudioPlaygroundsSection.kt`, `StudioBehaviorSnapshotsSection.kt`.

### Security & Privacy
- Added silent normal permission `android.permission.VIBRATE` (required for `VibrationEffect.startComposition()` primitives).
- Retained `INTERNET`, `POST_NOTIFICATIONS`, `CAMERA`, `RECORD_AUDIO`, `org.tasks.permission.READ_TASKS`, `org.tasks.permission.WRITE_TASKS`.
- Zero storage permissions (`READ_MEDIA_*`, `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`), zero `QUERY_ALL_PACKAGES`, zero `PickVisualMedia`, zero external `TakePicture`, zero Shizuku.

### Migrations & Schemas
- No Room DB schema change (`habitat.db` remains at schema `v5`; `1.json`–`5.json` untouched).
- `BackupPayload` supports `v2` Slice 3.8b customization fields with backward-compatible `v1` decoding defaults.

---

## Slice 3.8 — Unified Theme Studio, Friction & Registry Spine, Voice Yap, Floating Camera & Global Search

| Feature | Code Written | Visible & Tappable | Tested on Device |
| :--- | :---: | :---: | :---: |
| Pure-Kotlin Spine (`HabitatClock`, `SingleFlightAction`, `SettingSpecRegistry`, `FrictionRuleRegistry`, `HabitatModuleManifest`, `PersonalityCopy`) | `[x]` | `[x]` | `[ ]` |
| Gradle `:app:habitatCheck` + `compose_compiler_config.conf` | `[x]` | `[x]` | `[ ]` |
| Inline Header Status Cluster (`HabitatInlineStatusCluster`, 0dp extra height) | `[x]` | `[x]` | `[ ]` |
| 3-Tab Default Floating Pill (`Home | Tasks | Proofs`) + Gear Double-Tap/Long-Press Search Morph | `[x]` | `[x]` | `[ ]` |
| Global Search (`HabitatSearchEngine` + `All / Guarded (30s) / Free` chips) | `[x]` | `[x]` | `[ ]` |
| Unified Theme Studio (`feature/settings/studio/*`, 24 Vibes, 8 Fonts + SAF TTF, 6 Progress Styles, 8 Celebrations, Snapshots/Vibe Code) | `[x]` | `[x]` | `[ ]` |
| Monotonic 30s Friction Gate (`FrictionGateController` + `FrictionCountdownSheet`) | `[x]` | `[x]` | `[ ]` |
| Focus Dial (`5..90m` default, configurable cap/ticks, `HabitatHaptics.tick()`, wavy Earn preview) | `[x]` | `[x]` | `[ ]` |
| Custom In-App `VoiceYapSheet` (`SpeechRecognizer` loop, `RECORD_AUDIO`, RMS bar, EN/AR/Auto) | `[x]` | `[x]` | `[ ]` |
| Floating CameraX Proof Window (Expand/Shrink + drag-up Vault handle) | `[x]` | `[x]` | `[ ]` |
| Tasks `SwipeToDismissBox`, `HabitatMorphIcon` check, `HabitatFrictionBadge`, Dual-Provider Probe & Conflict Winner | `[x]` | `[x]` | `[ ]` |

### Removed
- Deleted superseded files in place: `core/design/components/HabitatSmartStatusStrip.kt`, `feature/settings/SettingsThemeStudioCard.kt`, `feature/settings/SettingsMotionPlaygroundCard.kt`.

---

## Slice 3.7 — Repair-First Cleanup, V2-Perfected Shell & Tasks Powerhouse, Smart Chrome & `minifiedDebug` R8 Auto-APK

### Added
- Room schema v5 via explicit `MIGRATION_4_5` (`5.json` exported; `1.json`–`4.json` preserved) adding `isFrog`, `aiProofRequired`, and `sourceList` to `tasks`.
- Manifest permissions `org.tasks.permission.READ_TASKS` and `org.tasks.permission.WRITE_TASKS` for live Tasks.org bridging (`TasksOrgBridgeImpl` probes both `org.tasks.tasksprovider` and `org.tasks.opentasks` with explicit projections and `pullTasks()`).
- Pure-Kotlin engines: `TasksOrgBackupParser`, `HabitatSeedPaletteGenerator`, `TimeBankCapsAndPiggyBank`, `FocusDialMath`, `SmartChromeScrollState`, `SetupWizardReadiness`.
- Interactive **Theme Studio** (`SettingsThemeStudioCard.kt` + `SettingsColorWheel.kt`): live preview card, Canvas HSV wheel using `HabitatPalette.HueWheelColors`, `#HEX` input, 12 curated themes, Reroll/Lock/Undo, `HarmonyStyle`, `ThemeRotationMode`, animated gradient + intensity slider, and `smartChromeAutoHide`.
- **Smart Auto-Hiding Discreet Status Strip** (`HabitatSmartStatusStrip.kt` + `HabitatChromeScrollBehavior.kt`) with Curbox Option C dots (`CB · GM · TK`), scroll-hide, flick-reveal, 2.5s peek, and ticking `MICRO_PILL`.
- **Full-Screen Focus Dial** (`FocusDialScreen.kt` + `HabitatWigglyDialCanvas.kt`), **Full-Screen CameraX Proof Studio** (`ProofCameraStudioScreen.kt`), **TodayHeroCard** (`TodayHeroCard.kt`), **Settings Daily Caps** (`SettingsDailyCapsCard.kt`), and **5-Node Setup Wizard** (`SetupWizardScreen.kt`).
- `minifiedDebug` R8 build type in `app/build.gradle.kts` and automated CI publishing in `.github/workflows/debug-apk.yml` (with optional persistent keystore secrets and `if: always()` cleanup).
- 6 focused JVM unit test suites: `TasksOrgBackupParserTest`, `HabitatSeedPaletteGeneratorTest`, `TimeBankCapsAndPiggyBankTest`, `FocusDialMathTest`, `SmartChromeScrollStateTest`, `SetupWizardReadinessTest`.

### Changed
- Fixed root causes: `HabitatTabPager` stale `selectedTab` capture + lazy `pageOffsetProvider` + `pagerScrollSpec`; `TasksOrgBridgeImpl` missing manifest permissions / authority probe / `pullTasks()`; `TimeBankRepositoryImpl` midnight rollover via `todayStartFlow.flatMapLatest`; `FocusDialMath.touchOffsetToMinutes` IEEE-754 `-0.0f` edge case; `LedgerScreen` `NonObservableLocale` lint fix via `LocalLocale.current.platformLocale`.
- Reorganized `SettingsHomeScreen` into the clean 6-row V2 hub (`APPEARANCE`, `MOTION`, `LOCKDOWN`, `STUDY_AI`, `BACKUPS`, `WIZARD`) with live search and readiness dots.
- Promoted `PROOFS` to a first-class 4-pill tab (`HOME`, `TASKS`, `PROOFS`, `LEDGER`) with detached `SETTINGS` gear.
- Split `TodayHeroCard.kt`, `SettingsColorWheel.kt`, and `TasksUiModels.kt` to enforce strict `<= 300` line caps across all `.kt` files (`AppNavHost.kt` `<= 120`).
- Zero raw `Color(` / `Color(0x...)` outside `HabitatPalette.kt`; zero `tween/spring/Spring.` outside `core/design/motion/`.

### Removed
- Deleted superseded files in place: `feature/focus/FrictionGateSheet.kt`, `feature/today/TodayCards.kt`, `feature/focus/FocusHeroCard.kt`, `feature/focus/FocusHeroControls.kt`, `feature/focus/FocusStatsAndLockCards.kt`, `feature/focus/FocusScreen.kt`, `feature/tasks/TaskDumpBar.kt`, `feature/tasks/TaskEditDialog.kt`, `feature/proof/SubmitProofSheet.kt`.

---

## Slice 3.6 — Customizable Page Transitions, 3-Layer Icon Morph Engine, CameraX Hardening & Auto-APK CI

### Added
- `PageTransitionStyle` pure-Kotlin enum (`SHARED_AXIS_DEPTH`, `SPRING_CAROUSEL`, `IRIS_FOCUS`, `TACTILE_LIFT`, `BLOCKY_SHUTTER`) persisted in `app_settings` DataStore and backward-compatible `BackupPayload` (`schemaVersion = 1`).
- `HabitatPageTransitions` centralized motion engine inside `core/design/motion/` containing all `tween()`, `spring()`, and `Spring.*` specs across the entire codebase, plus 1:1 GPU-only `HorizontalPager` modifier `habitatPagerPageTransition(...)`.
- 3-Layer Global Icon Morph engine (`HabitatIconMotion.kt` with 10 semantic `IconMotionKind`s, `HabitatGlyphMorphCanvas.kt` zero-allocation-in-`onDraw` glyphs, `HabitatMorphIcon.kt` + drop-in `HabitatIconButton` and `HabitatLeadingIconBadge`).
- `HabitatTabPager.kt`: 4-tab `HorizontalPager` synced 1:1 with `HabitatFloatingPill` and tablet `NavigationRail`.
- `SettingsMotionPlaygroundCard.kt`: live 5-preset transition picker, interactive Preview Transition mini-deck, `iconAnimationsEnabled` / `passiveStatusMorphEnabled` toggles, and 7-icon interactive Morph Playground.
- `ProofRotationHelper.kt`: pure-Kotlin EXIF orientation mapping and upright downscale calculation.
- CameraX Torch/Flash toggle (`cameraControl.enableTorch`) and Front/Rear lens flip (`hasCamera` fallback) in `ProofCameraView.kt`.
- API key visibility toggle (`Visibility`/`VisibilityOff` morph) in `SettingsGeminiCard.kt`.
- Automated direct-APK workflow `.github/workflows/debug-apk.yml` publishing `habitat-v4-latest.apk` to rolling `latest-build` release tag.
- Unit tests: `PageTransitionStyleTest`, `IconMotionConfigTest`, `ProofRotationHelperTest`.

### Changed
- `AppNavHost.kt` delegates primary tabs to `HabitatTabPager` and applies centralized `HabitatPageTransitions` on modal routes (remains strictly `<= 120` lines).
- `MainActivity.kt` auto-hides `HabitatFloatingPill` when the software keyboard (`WindowInsets.ime`) is visible or on modal routes (`proof_submit`, `proof_gallery`, `wrapped`).
- `SettingsNavHost.kt` removes all raw `tween()` calls in favor of `HabitatPageTransitions.contentTransform(...)`.
- Split `FocusHeroCard.kt` -> `FocusHeroControls.kt` and `SettingsIntegrationsScreen.kt` -> `SettingsIntegrationsCurboxSection.kt` to maintain strict `<= 300`-line file caps.
- Rolled out `HabitatMorphIcon`, `HabitatIconButton`, `HabitatLeadingIconBadge`, and `HabitatCheckStrokeGlyph` across Navigation Pill/Rail, Focus Hero, Settings Home/Integrations/Gemini/Backup, Tasks cards, Today Up Next, and CameraX / Proof Recent Drawer.
- `ProofPhotoStore.kt` delegates EXIF orientation & scaled target math to `ProofRotationHelper`.

### Fixed
- Eliminated the last raw `tween()` call outside `core/design/motion/` (previously in `SettingsNavHost.kt`).
- Eliminated unchecked `InfiniteRepeatableSpec` cast in `HabitatGlyphMorphCanvas.kt`.
- Ensured CameraX cleanly unbinds and disables torch on `DisposableEffect` dispose and switches lenses via `LaunchedEffect(lensFacing, lifecycleOwner)`.

### Removed
- Raw `Checkbox` in `TaskCard.kt` (replaced with accessible 48dp touch target + `HabitatCheckStrokeGlyph`).
- Inline `IconButton` / raw `Icon` clutter in primary chrome, Focus Hero refresh, Settings row badges, backup close/copy, and CameraX controls.

### Security & Privacy
- Zero new `<uses-permission>` entries (remains `INTERNET`, `POST_NOTIFICATIONS`, `CAMERA` only; zero storage, mic, or `QUERY_ALL_PACKAGES`).
- `PickVisualMedia` / external `TakePicture` remain strictly `0`.
- Backup schema stays non-secret allow-list only; API keys remain strictly in `LocalSecretVault` (`AndroidKeyStore` AES-256-GCM, `noBackupFilesDir`).

### Migrations & Schemas
- No Room DB schema change (`habitat.db` remains at schema v4 with `1.json`–`4.json` untouched).
- `app_settings` DataStore adds optional `page_transition_style`, `icon_animations_enabled`, `passive_status_morph_enabled`; older backups decode safely via defaults.

### Known Issues
- Physical device CameraX torch brightness, lens switch latency, and Honor Pad 10 tablet 2-pane + stylus feel still require manual device QA.

### Real-Device Risks
- On emulators or devices lacking a flash unit or front camera, Torch and Flip buttons safely disable; verify fallback visually on real hardware.
- Verify `HorizontalPager` horizontal swipe does not conflict with horizontal chip rows inside Settings or Tasks.

---

## Slice 3.5 — M3E Visual Overhaul, Floating Pill, Drill-Down Settings & CameraX Live Proofs

### Added
- True transparent floating pill (`HabitatFloatingPill.kt`), expressive `HabitatArcGauge`, above-the-fold `TodayHeroCard` & `FocusHeroCard`.
- Drill-down `SettingsHomeScreen` with live search, category filter chips, and tablet 2-pane Master-Detail layout.
- Embedded CameraX `1.4.2` live anti-cheat proof capture (`ProofCameraView.kt`) + `ProofRecentDrawer.kt` + live anti-cheat challenge prompt.
- Less-aggressive task refiner heuristics and clean separation of Focus vs Curbox plumbing (`SettingsIntegrationsScreen`).

### Removed
- Deleted all `PickVisualMedia` / gallery upload flows and external `TakePicture` camera intents.

---

## Slice 3 — Local-First Tasks, Tasks.org Bridge, Voice Dump & Milestone 1 Gate

### Added
- Room schema v4 tasks & subtasks tables with explicit migrations, `TaskCard` with wiggly subtask progress, `RecognizerIntent` STT voice dump (zero `RECORD_AUDIO` permission), Tasks.org availability bridge, and Milestone 1 R8 single-DEX verification (`DEX_COUNT=1`).

---

## Slice 2 — BYOK Gemini Proof Verification, Proof Gallery Vault & Habitat Wrapped

### Added
- Direct HTTPS Gemini REST client (`x-goog-api-key`), `LocalSecretVault` (`AndroidKeyStore` AES-256-GCM in `noBackupFilesDir`), `ProofPhotoStore` in `filesDir/proofs/`, Proof Gallery Vault, Habitat Wrapped recaps, and adjustable economy/friction confirmation dialogs.

---

## Slice 1 — Curbox Option C Integration, Real Time Bank Ledger & Tamper Watch

### Added
- Curbox API v7 AIDL binding with dual-install package pinning, exported permissionless `CheckRequirementActivity` (`condition_id` + single-use `request_id` <= 10m), `HabitatCompanionService`, Lane 2 hard focus lock & early re-lock refund math, SHA-256 tamper watch, and single `TimeBankLedger`.

---

## Slice 0 — Walking Skeleton, Theme/Motion Root & Storage Spine

### Added
- Single-module `:app` layout, `HabitatPalette.kt` (sole source of color literals), `HabitatDesignTokens`, `HabitatTheme` (`SYSTEM`/`LIGHT`/`DARK`/`AMOLED_DARK` + `UNIFIED`/`PER_TAB_ACCENT`), `LocalReducedMotion`, `app_settings` DataStore, and `habitat.db` Room spine.

---

## Cumulative Verification Table

| Feature | Code Written | Visible & Tappable | Tested on Device |
| :--- | :---: | :---: | :---: |
| Slice 0: Theme/Motion Root & Storage Spine | [x] | [x] | [ ] |
| Slice 1: Curbox Option C, Time Bank & Tamper Watch | [x] | [x] | [ ] |
| Slice 2: BYOK Gemini Proofs, Vault & Wrapped | [x] | [x] | [ ] |
| Slice 3: Local Tasks, Tasks.org Bridge & Voice Dump | [x] | [x] | [ ] |
| Slice 3.5: M3E Overhaul, Drill-Down Settings & CameraX | [x] | [x] | [ ] |
| Slice 3.6: 5 Page Transitions + 1:1 Tab Pager + IME Hide | [x] | [x] | [ ] |
| Slice 3.6: 3-Layer Icon Morph Engine & Playground | [x] | [x] | [ ] |
| Slice 3.6: CameraX Torch, Lens Flip & EXIF Helper | [x] | [x] | [ ] |
| Slice 3.6: Auto Direct-APK Workflow (`debug-apk.yml`) | [x] | [x] | [ ] |
| Slice 3.7: Repair-First Cleanup & Dead File Deletion | [x] | [x] | [ ] |
| Slice 3.7: Room v4->v5 (`MIGRATION_4_5`) & Tasks.org Bridge | [x] | [x] | [ ] |
| Slice 3.7: V2 Shell, 6-Row Settings Hub & Theme Studio | [x] | [x] | [ ] |
| Slice 3.7: Smart Auto-Hiding Status Strip & Focus Dial | [x] | [x] | [ ] |
| Slice 3.7: Full-Screen CameraX Studio & 5-Node Setup Wizard | [x] | [x] | [ ] |
| Slice 3.7: `minifiedDebug` R8 BuildType & Auto-APK CI | [x] | [x] | [ ] |
| Slice 3.8: Unified Spine, Studio, Friction Gate, Voice Yap & Search | [x] | [x] | [ ] |
| Slice 3.8b: Permanent Morph + Skew, Haptics, Boat-Tilt & Bundled Fonts | [x] | [x] | [ ] |
| Slice 4: 20-Hack Sync, Phase 1 Morphs, R/W Calendar, Heatmap & 9 Icons | [x] | [x] | [ ] |
| Slice 4.5: Floating Chrome, Floating CameraX, Tasks.org Overdue & Studio Tweaks | [x] | [x] | [ ] |
| Slice 4.6: Zero Snackbars, Liquid M3E Spine, 2-Step Voice Yap, 24 Tags & Studio Multi-Tap | [x] | [x] | [ ] |
| Slice 4.7: Core State/Safety Spine, Integrations Overhaul, 800ms Gear Morph & Static Mesh | [x] | [x] | [ ] |
| Slice A: Curbox Dual-Mode Engine, Watchdog, Real Teeth & 4-Section Screen Rebuild | [x] | [x] | [ ] |
| Slice B: Gemini Restore, RPD Meter, Tasks.org Removal, 3-Card Hub & Nav/Edge-to-Edge Fixes | [x] | [x] | [ ] |
