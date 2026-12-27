# OSS References — Habitat V4

Exact upstream versions and documentation references verified for Slice 4.6 (`v0.1.8-dev`).

## Directly Integrated Dependencies

| Library | Artifact | Version | License | Reference |
| --- | --- | --- | --- | --- |
| Material 3 Expressive | `androidx.compose.material3:material3` | `1.5.0` | Apache-2.0 | https://developer.android.com/jetpack/androidx/releases/compose-material3 |
| CameraX Compose | `androidx.camera:camera-compose` (+ core/camera2/lifecycle/view) | `1.5.0` | Apache-2.0 | https://developer.android.com/jetpack/androidx/releases/camera |
| Graphics Shapes | `androidx.graphics:graphics-shapes` | `1.1.0` | Apache-2.0 | https://developer.android.com/jetpack/androidx/releases/graphics |
| Reorderable | `sh.calvin.reorderable:reorderable` | `3.0.0` | Apache-2.0 | https://github.com/Calvin-LL/Reorderable |

## Evaluated Reference Libraries (Not Bundled in Single-DEX Build)

| Library | Latest Verified Version | License | Note |
| --- | --- | --- | --- |
| MaterialKolor | `material-kolor-material3:6.1.0` (legacy `5.0.1`) | MIT | Dynamic seed scheme reference; Habitat keeps custom WCAG-checked `HabitatPalette`. |
| Haze | `dev.chrisbanes.haze:haze:2.2.0` | Apache-2.0 | Glass/blur reference; skipped to keep GPU budget low on mid-range & tablet devices. |
| Konfetti Compose | `nl.dionsegijn:konfetti-compose:2.2.0` | ISC | Celebration particle reference; Habitat uses zero-alloc pooled `CelebrationBurstOverlay`. |
| Kizitonwose Calendar | `com.kizitonwose.calendar:compose-multiplatform:2.10.1` | MIT | Calendar layout reference; Habitat uses lightweight custom grid + overlap column packer. |
