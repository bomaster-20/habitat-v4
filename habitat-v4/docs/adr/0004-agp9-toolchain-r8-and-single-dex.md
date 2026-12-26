# ADR-0004: AGP 9.x Built-In Kotlin, CI Hygiene & Release-Only Single-DEX Gate

- **Status:** Accepted (Pre-Slice 0, 2026-12-25)
- **Context:** AGP 9.0+ changed plugin wiring and CI defaults shifted in late 2026; unshrunk debug builds naturally exceed 64k method refs and cannot pass single-DEX gates.
- **Decision:**
  1. Use **AGP 9.5.x** (requires Gradle 9.6.0+, JDK 21, Android Studio Rabbit 2/3; fall back to AGP 9.0–9.2 only if local Studio lags) with **built-in Kotlin**—do NOT apply `org.jetbrains.kotlin.android` or legacy `applicationVariants` DSL.
  2. Centralize versions in `gradle/libs.versions.toml` and build rules in `build-logic/`.
  3. Pin stable libraries: `material3:1.5.0`, `connect-client:1.1.0`, `kizitonwose/Calendar:2.10.1`.
  4. Gate **R8 full-mode** (zero missing rules) and **exact single-DEX (`classes.dex` count == 1)** on `:app:assembleRelease` ONLY inside GitHub Actions.
  5. Use `actions/checkout@v7`, `actions/setup-java@v6`, `gradle/actions/setup-gradle@v6` with `cache-provider: basic` (MIT license, avoiding v6's proprietary default), and `actions/upload-artifact@v7`.
- **Consequences:** Fast, reproducible CI from Commit #1 with zero signing secrets required until Slice 5.
- **Status Note (Slice 6, 2026-12-25):** Verified release candidate (`1.0.0-rc1`, `versionCode = 10`) on the existing AGP `9.1.1` / Kotlin `2.2.21` / KSP `2.3.4` / Room `2.7.1` / `material3:1.5.0` / `health-connect:1.1.0` / `kizitonwose:2.10.1` + `zxing-core:3.5.3` stack with hardened R8 full-mode rules (`app/proguard-rules.pro`) and resource shrinking. `./gradlew :app:assembleRelease --no-daemon` produced `app-release-unsigned.apk` at **3,348,101 bytes (3.19 MiB / 3.35 MB)** with **`classes.dex` count == 1** (uncompressed `4,798,928` B, compressed `2,237,375` B; bundled fonts `154 KB`). `./gradlew :app:lintDebug --no-daemon` passed with **0 errors** (58 warnings, 1 hint). `.github/workflows/ci.yml` uses `actions/checkout@v7`, `actions/setup-java@v6` (Temurin JDK 21), `gradle/actions/setup-gradle@v6` (`cache-provider: basic`), `actions/upload-artifact@v7`, `chmod +x gradlew`, and the release-only single-DEX gate.