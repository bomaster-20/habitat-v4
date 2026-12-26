# Changelog — Habitat Companion V4 (`com.habitat.companion.v4`)

**Build Line:** `v0.1.0-dev` (Slices `0` – `3.6`)  
**Toolchain:** `compileSdk 37` • `targetSdk 36` • `minSdk 26` • AGP 9.x built-in Kotlin • JDK 21  
**Verification Legend:** `[x]` Verified by code/JVM/lint/build • `[ ]` Not yet tested on physical device (strictly manual QA)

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
