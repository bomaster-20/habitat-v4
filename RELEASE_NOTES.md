# Habitat Companion V4 — Release Notes

## Slice 3.7 (`v0.1.1-dev`)
- **Repair-First Codebase Cleanup:** Fixed `pageTransitionStyle` stale pager capture, repaired Tasks.org live provider discovery (`READ_TASKS`/`WRITE_TASKS` + dual authority probe + `pullTasks()`), fixed midnight rollover in `TimeBankRepositoryImpl`, and deleted 9 superseded files in place.
- **V2-Perfected Shell & Tasks Powerhouse:** 4-pill bottom navigation (`Home`, `Tasks`, `Proofs`, `Ledger`) with detached Settings gear, clean 6-row Settings Hub, full-screen Focus Dial (`5m–180m` + Pomodoro rounds), Room v5 (`isFrog`, `aiProofRequired`, `sourceList`), Task Detail sheet, and `.json` backup importer.
- **Interactive Theme Studio:** Live preview card, HSV color wheel, `#HEX` input, 12 curated themes, Reroll/Lock/Undo, harmony & rotation modes, animated drifting radial backdrop (pauses on `ON_STOP`), and Smart Auto-Hide Chrome toggle.
- **Smart Auto-Hiding Status Strip & CameraX Studio:** Calm scroll-hiding 26dp strip (`CB · GM · TK`) that morphs into a ticking micro-pill during Focus/Unlock sessions, plus an edge-to-edge CameraX Proof Studio and 5-node Setup Wizard.
- **`minifiedDebug` R8 Auto-APK:** Adds R8-minified debug build type and optional persistent signing secret support in `.github/workflows/debug-apk.yml`.

## Slice 3.6 (`v0.1.0-dev`)
- **Customizable Page Transitions:** 5 GPU-only transition presets (`Shared Axis Depth`, `Spring Carousel`, `Iris Focus`, `Tactile Lift`, `Blocky Shutter`) synced 1:1 across the new 4-tab `HorizontalPager`, drill-down Settings, and live Preview mini-deck.
- **3-Layer Global Icon Morph Engine:** Tonal backing squircle morph + semantic icon swap (with ~1.2s confirmation revert) + 10 GPU-only physics families controlled by `Icon Morph Engine`, `Passive Status Morph`, `motionScale`, and `simpleMode`, plus an interactive Morph Playground in Settings.
- **IME & CameraX Hardening:** Floating pill smoothly hides when the keyboard opens or on CameraX/modal routes. CameraX adds Torch/Flash toggle, Front/Rear lens flip with fallback, clean lifecycle unbind, and pure-Kotlin EXIF orientation helper.
- **Automated Direct APK CI:** `.github/workflows/debug-apk.yml` builds and publishes `habitat-v4-latest.apk` directly on pushes to `main`.
- **No new permissions:** Keeps `INTERNET`, `POST_NOTIFICATIONS`, and `CAMERA` only. Zero gallery uploads or external camera intents.
