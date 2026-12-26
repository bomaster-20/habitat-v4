# ADR-0001: Clean-Base Repository, Side-by-Side Package ID & AGPL-3.0-or-later

- **Status:** Accepted (Pre-Slice 0, 2026-12-25)
- **Context:** `habitat-companion-V2` carries accumulated architecture debt and a failing Debug APK CI workflow (Dec 24, 2026). Rewriting in place risks breaking the active daily setup.
- **Decision:**
  1. Create a brand-new repository `habitat-v3`; freeze `habitat-companion-V2` as read-only reference.
  2. Ship with side-by-side applicationId `com.habitat.companion.v3` (`minSdk 26`, `targetSdk 36`).
  3. License under `AGPL-3.0-or-later` and maintain `NOTICE.md` for all upstream integrations.
- **Verified Compatibility:** PennyWise (`AGPL-3.0`), openGym JSON contract (`AGPL-3.0`), Curbox (`GPL-3.0-or-later`), Tasks.org (`GPL-3.0`) / OpenTasks (`Apache-2.0`), AnkiDroid `FlashCardsContract.kt` (all-permissive; `AddContentApi` is `LGPL-3.0`), `kizitonwose/Calendar` (`MIT`).
- **Consequences:** Zero risk to V2 during rollout. All future code ports must pass license review before merge.