# Habitat V4 — Changelog

| Feature | Code Written | Visible & Tappable | Tested on Device |
| --- | --- | --- | --- |
| Slice 0 Walking Skeleton (`:app`, adaptive chrome, icons, tests) | [x] | [x] | [ ] |
| Theme Engine (`SYSTEM` / `LIGHT` / `DARK` / `AMOLED_DARK`, 4 presets, `PER_TAB_ACCENT`) | [x] | [x] | [ ] |
| Expressive Motion, Celebration Overlay & Wiggly Progress | [x] | [x] | [ ] |
| Allow-Listed Non-Secret JSON Backup (SAF + inline copy/paste sheet) | [x] | [x] | [ ] |
| Curbox AIDL v7 Contracts (`ICurboxApi.aidl`, `ICurboxListener.aidl`, `<queries>`) | [x] | N/A | [ ] |
| Curbox Discovery, Dual-Install Picker, `ServiceConnection` & `CurboxCommandGuard` | [x] | [x] | [ ] |
| Room v2 Migration (`MIGRATION_1_2`, `2.json`, `time_bank_ledger`, tamper tables) | [x] | N/A | [ ] |
| Lane 1 Time Bank Unlock Check (`CheckRequirementActivity`, atomic debit) | [x] | [x] | [ ] |
| Early Re-Lock & Refund + Blunt Friction Gate Bottom Sheet | [x] | [x] | [ ] |
| Lane 2 Hard Focus Lock (Pomodoro v7+ `FOCUS`/`BREAK` phase, `exitable` guard) | [x] | [x] | [ ] |
| Stats & Tamper Watch (SHA-256 focus hash, count-only standalone, 28d history) | [x] | [x] | [ ] |
| `HabitatCompanionService` & Guarded `POST_NOTIFICATIONS` Tamper Notifier | [x] | [x] | [ ] |
| Slice 1 JVM Unit Tests (guard, parser, tamper detector, refund math, quotes) | [x] | N/A | [ ] |
| `LocalSecretVault` (`AndroidKeyStore` AES-256-GCM, `noBackupFilesDir`, `x-goog-api-key`) | [x] | [x] | [ ] |
| BYOK Gemini v1beta REST Client (`gemini-3.5-flash-lite` default, `MINIMAL` thinking) | [x] | [x] | [ ] |
| Room v3 Migration (`MIGRATION_2_3`, `3.json`, `proof_records`, atomic `proof_pass_{id}`) | [x] | N/A | [ ] |
| Zero-Permission Proof Capture (`TakePicture` + `FileProvider` `filesDir/proofs/`, `PickVisualMedia`) | [x] | [x] | [ ] |
| Quick Proof Sheet (live `BumTaskRoast` wobble, 40ms-staggered `PASS`, `PENDING_RETRY`) | [x] | [x] | [ ] |
| Proof Gallery Vault (`Saved` / `Pending` / `Failed` tabs, `inSampleSize` thumbs, retry all) | [x] | [x] | [ ] |
| Habitat Wrapped Story Cards (`Weekly` / `Monthly` / `Yearly`, 9-photo collage, share) | [x] | [x] | [ ] |
| Adjustable Economy & Friction Guard (`FrictionWarningDialog` on every loosening change) | [x] | [x] | [ ] |
| Slice 2 JVM Unit Tests (request builder, response parser, payouts, wrapped builder) | [x] | N/A | [ ] |
| Room v4 Migration (`MIGRATION_3_4`, `4.json`, `tasks` & `subtasks` cascading FK) | [x] | N/A | [ ] |
| Offline-First Voice & Text Dump (`RecognizerIntent`, `LocalTaskDumpParser`, chip cascade) | [x] | [x] | [ ] |
| Optional Gemini Task Dump Refiner (`GeminiTaskRefinerContract`, local fallback) | [x] | [x] | [ ] |
| Tasks Screen (`TaskCard`, wiggly subtask bar, search/filters, Undo Snackbar, tablet 2-col) | [x] | [x] | [ ] |
| Verify-with-Proof Morph (`TasksScreen` -> `SubmitProofSheet` prefill) & Today Up Next Card | [x] | [x] | [ ] |
| Optional Tasks.org Bridge (`TasksOrgBridgeImpl`, explicit projection, `Cursor.use{}`) | [x] | [x] | [ ] |
| Tasks Settings Card (`FrictionWarningDialog` on subtask micro-payouts) | [x] | [x] | [ ] |
| Slice 3 JVM Unit Tests (`LocalTaskDumpParser`, `TaskProgressCalculator`, `GeminiTaskRefiner`) | [x] | N/A | [ ] |
