# Habitat Companion V4 — Release Notes

## Slice 3.6 (`v0.1.0-dev`)
- **Customizable Page Transitions:** 5 GPU-only transition presets (`Shared Axis Depth`, `Spring Carousel`, `Iris Focus`, `Tactile Lift`, `Blocky Shutter`) synced 1:1 across the new 4-tab `HorizontalPager`, drill-down Settings, and live Preview mini-deck.
- **3-Layer Global Icon Morph Engine:** Tonal backing squircle morph + semantic icon swap (with ~1.2s confirmation revert) + 10 GPU-only physics families controlled by `Icon Morph Engine`, `Passive Status Morph`, `motionScale`, and `simpleMode`, plus an interactive Morph Playground in Settings.
- **IME & CameraX Hardening:** Floating pill smoothly hides when the keyboard opens or on CameraX/modal routes. CameraX adds Torch/Flash toggle, Front/Rear lens flip with fallback, clean lifecycle unbind, and pure-Kotlin EXIF orientation helper.
- **Automated Direct APK CI:** `.github/workflows/debug-apk.yml` builds and publishes `habitat-v4-latest.apk` directly on pushes to `main`.
- **No new permissions:** Keeps `INTERNET`, `POST_NOTIFICATIONS`, and `CAMERA` only. Zero gallery uploads or external camera intents.
