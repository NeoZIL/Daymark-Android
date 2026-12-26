# Daymark 0.4.2 — Daily-use Data Reliability, Custom Colour Picker & Shape-safe Feedback Blueprint

**Revision:** 1.0  
**Prepared:** 26 December 2026  
**Repository:** [NeoZIL/Daymark-Android](https://github.com/NeoZIL/Daymark-Android)  
**Planning branch:** `plan/daymark-0.4.2-daily-use-reliability-color-picker`  
**Source baseline:** `plan/daymark-0.4.1-expressive-interaction-refinement` at `daac2e9975b1ff40b70e3dd20aee09d6e69985a0`  
**Scope:** Planning/documentation only. No application source files have been changed for this 0.4.2 plan.  
**Priority order:** 1) preserve user data, 2) make saves observable and recoverable, 3) eliminate the square tap artefact, 4) deliver the full custom colour picker.

This blueprint is a prerequisite to implementation because Daymark is moving from experimentation to daily personal use. Data integrity and recovery take precedence over new visual features. Do not start the application-code phase until this plan is reviewed and the real installed-device data has a verified pre-migration backup.

---

## 1. Product decisions that are locked for this phase

1. **Local-first remains the product model.** Core tracking must work offline and must not require an account, network connection or cloud service.
2. **The database is the source of truth.** Compose state is a presentation of committed data, never the only copy of a log, session, measurement or preference.
3. **A save is successful only after durable local persistence reports success.** A tap, optimistic animation, in-memory state update or queued coroutine is not proof of a saved record.
4. **No destructive migration without a verified pre-migration backup.** Never clear application data, uninstall the existing app, call destructive Room migration, silently recreate a failed database, or delete the legacy databases as part of this work.
5. **One canonical Room database will own all structured Daymark records.** This fulfils the existing Product Blueprint requirement that Room be the source of truth and permits atomic transactions across habits, logs, sleep, activity sessions and wellness entries.
6. **Preferences remain local and become atomic/versioned.** Migrate existing SharedPreferences values safely; use DataStore for scalar app preferences and structured persistence for saved palettes.
7. **Backups are user-controlled and verifiable.** Android Auto Backup may be an extra recovery layer, but must never be described as a guaranteed substitute for an export the user has actually created and checked.
8. **No silent data loss.** Failed writes, failed migrations, invalid backups and integrity errors must be visible, recoverable and logged without exposing personal data.
9. **The colour picker is a real bidirectional colour editor.** RGB, HSV, HEX and alpha inputs all represent the same colour state; no decorative-only sliders or fields.
10. **Touch feedback remains.** Correct its bounds and shape. Do not remove all ripple/press feedback merely to hide the square rectangle.

## 2. Audited source baseline — actual implementation today

The audit was performed against the latest pushed 0.4.1 planning branch head, not an older screenshot or stale local copy.

### 2.1 Existing persistence inventory

The current application does **not** yet have one Room database. It uses four independent `SQLiteOpenHelper` databases plus one SharedPreferences file:

| Existing file / store | Current schema version | Data held |
|---|---:|---|
| `daymark.db` / `HabitStore` | 4 | Habit definitions and dated habit logs |
| `daymark_sleep.db` / `SleepStore` | 3 | Sleep and nap sessions |
| `daymark_activity_sessions.db` / `ActivitySessionStore` | 1 | Timed activity sessions |
| `daymark_wellness.db` / `WellnessStore` | 1 | Calorie and body-weight entries |
| `daymark_preferences` / SharedPreferences | key/value | Theme, appearance, sleep goals/density, insights preferences and saved custom palettes |

The existing stores are local/offline, and the habit store correctly derives totals and history from dated records. Several operations already use explicit SQLite transactions. This foundation must be preserved, not dismissed or replaced blindly.

### 2.2 Confirmed reliability gaps to address

- The four databases cannot participate in one SQLite transaction. A multi-record action can therefore commit in one database and fail in another.
- The timed-activity stop path finishes a session in `daymark_activity_sessions.db` and then writes its elapsed minutes to `daymark.db`. Those writes are not atomic together. A process failure between them can leave a finished session without its corresponding habit log.
- `ActivitySessionStore.onUpgrade` and `WellnessStore.onUpgrade` are currently no-op implementations. They need explicit future schema migration handling and tests before either schema evolves.
- The app's `refreshAfter` helper launches a coroutine, performs the change and refreshes the UI, but does not provide one central, typed save result or a consistent user-visible error/retry state.
- Some store methods return Boolean/null to signal failure, while UI call sites may not consistently expose that result. A returned failure must never look like a successful save.
- App preferences are written with SharedPreferences `apply()`. Theme data and sleep density are saved separately from database records.
- Custom palettes are encoded as delimiter-separated strings in a SharedPreferences string set. Palette names containing the delimiter can be parsed incorrectly; the representation has no schema version or strong validation.
- AndroidManifest currently declares `allowBackup="true"`, but there are no explicit extraction/backup rules or in-app export/restore flow in the audited source.
- The Product Blueprint already requires Room, versioned export/import, validation, pre-restore backup and transactional restore; the source has not yet delivered those requirements.

### 2.3 Current custom colour editor

The current Appearance > Custom palette section has three six-digit HEX text fields: Primary, Secondary and Accent. It provides a three-swatch preview and a contrast hint. It has no colour wheel, RGB channels, HSV channels, alpha/opacity control or synchronised numeric selector.

### 2.4 Exact source of the square Settings tap feedback

The circled Appearance section header is implemented by `ThemeStudioSection` as a full-width `Row` with a plain `Modifier.clickable(onClick = onToggle)`. It has no shape-bounded interactive surface or local clipping. The default rectangular indication can therefore appear as a flat square/rectangular state layer across the header.

This is the direct source to fix first. The fix must be applied to the shared section-header component, not by adding isolated patches to only “Gradients & styles”. Audit other custom clickable headers using the same pattern.

### 2.5 Existing CI baseline

At source baseline `daac2e9`, the latest available CI run reports:
- JVM unit tests: passed.
- Debug APK assembly: passed.
- Release APK assembly: passed.
- `compileDebugAndroidTestKotlin`: failed because both existing UI test files import unresolved `assertExists`, and the sleep test also imports unresolved `assertDoesNotExist`.
- Emulator UI tests were skipped on ordinary pushes by design to avoid the previous noisy emulator-start retry loop.

Fix the UI-test API/import issue before relying on instrumentation results. A green APK build does not mean the Android UI test source compiles.

---

## 3. Highest priority — data safety and save-engine architecture

### 3.1 Phase 0: protect the data already on the user's device

This phase happens before any database migration or schema-changing application release.

1. Confirm the installed application ID/version and the exact database schema versions on the user's physical device.
2. Inventory all four existing SQLite databases and the SharedPreferences keys listed in Section 2.1.
3. Create a consistent, versioned export of the actual installed data. Do not copy a live SQLite main file alone while WAL may contain newer committed pages.
4. Include active and archived habits, every dated log, completed and active sleep sessions, completed and active activity sessions, wellness entries, theme appearance, saved palettes and all sleep/insights preferences.
5. Include identifiers and original timestamps so history, session relationships and ordering survive round-trip.
6. Generate a manifest with app/source schema versions, export timestamp, table/record counts, payload size and SHA-256 checksums.
7. Validate the generated archive by reopening it, checking every checksum and parsing every record. Restore it into a disposable test database and compare counts, IDs, date ranges and totals.
8. Keep an untouched copy of the original legacy databases until migration verification is complete and a current user export has been confirmed.

**Hard stop:** if a consistent export cannot be created and independently verified, do not migrate, rename, overwrite, delete or upgrade the live databases. Continue using the existing data path while the backup issue is resolved.

### 3.2 Canonical persistence architecture

Move structured data into one Room database, with explicit entities and DAOs. The initial entity set should cover:

- `HabitEntity`
- `HabitLogEntity`
- `SleepSessionEntity`
- `ActivitySessionEntity`
- `WellnessEntryEntity`
- `SavedPaletteEntity`
- `OperationReceiptEntity` (or equivalent idempotency ledger)

Use stable primary keys and preserve legacy IDs during import. Define foreign keys and indices deliberately. In particular, activity sessions must reference their habit when applicable, and permanent habit deletion must apply the product's declared child-record policy atomically. Historical data must not silently become orphaned.

Use Room's schema export and explicit versioned migrations. Do not use `fallbackToDestructiveMigration`, `clearAllTables()` as an upgrade shortcut, or an automatic reset-on-corruption fallback. Configure supported WAL journaling and foreign-key enforcement intentionally.

The existing product requirement says Room is the source of truth. Do not add a fifth parallel database or keep the old four stores as competing writable sources after cutover.

### 3.3 Safe legacy migration and rollback

The migration must be staged:

**Stage A — Read-only inventory**
- Open the four legacy stores read-only for migration.
- Record source schema versions and pre-migration counts.
- Validate IDs, foreign-key-like relationships, dates, active-session uniqueness and numeric ranges.
- Quarantine invalid rows in a migration report; never discard them silently.

**Stage B — Import into a new Room database**
- Build a new Room database without overwriting the four source files.
- Import the legacy records in a controlled transaction.
- Preserve IDs, timestamps, archive states, schedules, custom units, widget dimensions, progress style, sleep kind/manual classification and wellness notes.
- Migrate SharedPreferences through a versioned preferences migration; migrate saved palette records with a parser that does not assume palette names cannot contain a delimiter.
- Make the importer idempotent with a migration marker and source fingerprint so retrying after interruption cannot duplicate rows.

**Stage C — Verify**
- Compare row counts and primary keys per table.
- Compare dated totals, sleep-session counts/durations, activity-session counts, wellness values and active-session counts.
- Run SQLite `quick_check` or `integrity_check` on the new database.
- Load the imported data through the app repositories and verify that Today, Habits, History and Insights agree with the pre-migration source.
- Test a full backup/export from the new database and restore it to a disposable database.

**Stage D — Cut over**
- Switch repositories to Room only after all verification gates pass.
- Retain the legacy databases as read-only recovery copies for at least the defined rollback window (minimum one stable release cycle) and until a successful user export is confirmed.
- If any stage fails, leave the old databases intact, report the failure and continue using the last known good data path. No partially imported data may be presented as complete.

### 3.4 One write pipeline and truthful save states

All user mutations must go through repositories with typed, observable results.

- Use suspend write APIs on an IO dispatcher.
- Return explicit outcomes such as Saved, ValidationError, Conflict and StorageFailure.
- Show “Saved” or update the UI's committed state only after the Room transaction commits.
- While a write is in progress, disable only the relevant duplicate action or show a small pending state. Do not block unrelated navigation.
- On failure, preserve the user's unsaved input, show a useful retry action and keep the previous committed data visible.
- Do not silently swallow database exceptions or convert every exception into `false` without a user-facing recovery path.
- Centralise write error handling and diagnostics. Logs must not contain user-entered notes, health measurements, backup contents or other personal payloads.
- Avoid fire-and-forget UI writes whose errors cannot be observed.

### 3.5 Atomic multi-record operations

The following must be a single database transaction:

- Finish a timed activity session **and** record its elapsed minutes in the corresponding habit log.
- Start/finish/recover any operation that changes both session state and related habit progress.
- Edit a habit definition and any dependent metadata that must stay consistent.
- Delete a habit and all child rows according to the explicit permanent-delete policy.
- Restore a backup, including related entities and preference/palette references represented inside the database.
- Any future operation that writes to more than one table and represents one user intent.

Add a unique operation ID/idempotency key to retryable commands. Retrying the same operation after an uncertain result must not create duplicate logs or sessions. Use unique constraints for invariants such as one active session per habit and one active sleep session.

### 3.6 Preferences and palette persistence

- Migrate appearance, sleep settings, density, Insights options and other app preferences to DataStore Preferences or another single, documented atomic preference store.
- Keep structured saved palette definitions in Room as named records, not delimiter-packed SharedPreferences strings.
- Preserve existing keys and values during migration. Unknown or malformed legacy values are reported and retained in a recovery record rather than silently replacing the user's choice with defaults.
- Do not make palette/theme preview state the only copy of a saved value.
- Preferences must be included in the versioned backup bundle.

### 3.7 Integrity, corruption and low-storage behaviour

- Run an integrity check after legacy migration, after restore, and through a user-invoked Data diagnostics screen. Do not run an expensive full check on every recomposition.
- Detect storage-full, write failure, schema mismatch, corruption and restore failure distinctly.
- Never automatically delete or recreate a damaged database.
- If integrity fails, stop further destructive writes, preserve the source files, create a recoverable diagnostic bundle where safe, and show the user how to export/contact support.
- Do not show fake zero values when a data read failed. A failed read is an error state, not “no activity”.
- Add a diagnostics view showing app/database schema versions, last successful write time, last integrity check and last successful backup.

---

## 4. Backup, restore and portability requirements

### 4.1 Versioned backup format

Use a single user-visible `.daymarkbackup` archive, internally a ZIP containing:

- `manifest.json`: format version, app version, created time, source schema, record counts, sizes and checksum algorithm.
- `data.json`: complete structured Daymark data and preferences in a versioned schema.
- Optional encrypted payload metadata when the user chooses password-protected export.

The export must include every active/archived habit, all dated logs, sleep sessions, activity sessions, wellness entries, saved palettes and settings. A backup is not complete if it omits a database or preference file.

Use stable IDs. Do not export transient Compose state, caches, temporary files or diagnostics that contain private payloads.

### 4.2 Export

- Use Android's Storage Access Framework so the user chooses a destination such as local files, USB, SD card or a cloud document provider they already use.
- Create the archive in a temporary location, flush and close it, verify it, then publish it as the final file. Never expose a partially written archive as a completed backup.
- Show export progress and a final success result with filename, timestamp, size and included record counts.
- Offer password-protected encryption as an explicit option using authenticated encryption and a vetted key-derivation approach. Explain that a forgotten password cannot be recovered. Never invent or store a backup password.
- Do not silently upload backups or user records to a Daymark server.

### 4.3 Restore

- Select and validate the archive before modifying app data.
- Verify format compatibility, checksum, record types, required fields, IDs, relationships, dates, numeric values and supported schema version.
- Show a restore preview: number of habits/logs/sleep/activity/wellness entries/palettes and the backup's creation date.
- Provide a clear Replace existing data confirmation. Merge is out of scope for this first reliable restore because conflict semantics need separate design.
- Create a fresh pre-restore backup before starting.
- Restore the entire dataset in one Room transaction. If any operation fails, roll back the transaction and leave the previous data intact.
- Verify integrity and record counts after restore before reporting success.
- Never clear existing data before the incoming backup has passed all validation.

### 4.4 Automatic local snapshots and platform backup

- Add an optional scheduled local snapshot using WorkManager after the canonical Room database and backup format are stable.
- Suggested retention: 7 daily, 4 weekly and 3 monthly snapshots, with size-aware cleanup that never deletes the only known-good snapshot.
- Create snapshots from a consistent database read transaction, not by copying a live main SQLite file while WAL may contain committed pages.
- Keep temporary/incomplete snapshots separate and delete them only after a verified replacement exists.
- Add explicit Android Auto Backup/data-extraction rules for the intended database/preferences/backups and exclude cache/temp files. Test the actual device backup/restore behaviour.
- Explain in Settings that local snapshots on the same device do not protect against uninstall, device loss or storage failure. Encourage an export to a separate location.
- Cloud sync is not part of this phase.

---

## 5. Remove the square interaction flash in Settings

### 5.1 Exact component to change

`SupportingScreens.kt` → `ThemeStudioSection` (currently around line 1519 in the audited source). The header is a full-width clickable `Row` using a default rectangular ripple/state indication.

### 5.2 Required implementation

- Replace the raw clickable header with a shape-aware Material 3 interactive surface, or apply shape clipping before a bounded ripple/clickable indication.
- Use a consistent named M3 shape token (medium/large as appropriate to the Appearance card) with the same visual bounds as the header's interactive region.
- Keep the header's resting background transparent or appropriately tonal; do not leave a permanent gray rectangle behind the label merely because the section is expanded.
- Preserve the arrow/expanded state, keyboard focus, TalkBack label and touch target.
- Preserve bounded press feedback. Do not disable all indication.
- Audit every reusable custom section header and any similar clickable rows in Settings for the same defect.
- Do not reintroduce the previously reported square flash in the bottom navigation dock or other rounded surfaces.

### 5.3 Acceptance criteria

- [ ] Pressing “Gradients & styles” produces no square/rectangular state layer outside its chosen rounded header shape.
- [ ] Releasing the press leaves no stuck gray rectangle.
- [ ] Expanded/collapsed state remains clear without using a permanent rectangular highlight.
- [ ] The same behaviour holds for Colour presets, Dual-tone palettes, Custom palette and Advanced controls.
- [ ] Touch, keyboard and TalkBack activation continue to work.
- [ ] No blanket ripple removal or decorative overlay is used as a workaround.
- [ ] Verify on the user's POCO F6 in both light and dark appearance and with the system gesture/navigation modes.

---

## 6. Native custom colour picker — RGB, HSV, HEX and Alpha

### 6.1 Picker layout inspired by the supplied reference

Build a native Compose/Material 3 Expressive colour editor, not a literal copy of the old desktop dialog.

Each custom palette role (Primary, Secondary, Accent) opens the same picker in a full-height or large modal bottom sheet with:

1. A large hue wheel or hue selector.
2. A two-dimensional saturation/value field with a visible selection handle.
3. An opacity/alpha slider rendered over a checkerboard transparency preview.
4. A live swatch and preview of the actual Daymark surfaces/text that will use the chosen colour.
5. A mode selector for RGB, HSV and HEX entry.
6. Numeric fields with clear ranges and validation.
7. Apply, Cancel and Reset controls.

### 6.2 Synchronized colour representations

Use one canonical ARGB colour state. Every edit updates all the other representations immediately.

| Mode | Inputs | Valid range |
|---|---|---|
| RGB | Red, Green, Blue | 0–255 each |
| HSV | Hue, Saturation, Value | 0–360°; 0–100%; 0–100% |
| HEX | Hex colour | `#RRGGBB` and `#AARRGGBB` |
| Alpha | Opacity | 0–255 and/or 0–100% |

Rules:
- Alpha 255 may be displayed as `#RRGGBB`; non-opaque values use `#AARRGGBB`.
- Invalid/incomplete text never crashes parsing or applies a partial colour.
- Clamp slider values to their stated ranges and normalize typed values consistently.
- H/S/V and RGB conversions must be central pure functions with round-trip tests and documented rounding tolerance.
- Keep an explicit selected colour role; do not accidentally overwrite Primary when editing Secondary or Accent.

### 6.3 Palette workflow

- Keep the existing Daymark preset palette selector.
- Add a colour-swatch button beside each custom role, opening the common picker.
- Keep the current palette preview live and representative of actual Daymark components, not only three decorative swatches.
- Keep contrast feedback. Calculate contrast against the colour after alpha compositing on the actual surface; do not claim a colour is accessible by checking only its uncomposited RGB value.
- Save named palettes as structured versioned records. Allow Apply, Rename, Duplicate and Delete with confirmation where appropriate.
- Preserve all currently saved custom palettes during migration. Parse the legacy `name|primary|secondary|accent` format defensively; names containing separators or malformed entries must be reported, not silently dropped.
- Existing preset selection, gradient mode, dual-tone mode, solid/tonal mode, gradient direction and intensity remain functional.
- The picker must remain usable with large font scaling and TalkBack. Provide accessible alternatives for the wheel and 2D field through numeric inputs/sliders.

### 6.4 Colour-picker acceptance tests

- [ ] Hue wheel, saturation/value field, alpha slider and numeric inputs all control the same colour state.
- [ ] RGB ↔ HSV ↔ HEX conversions round-trip within a defined one-channel rounding tolerance.
- [ ] Alpha 0, partial alpha and alpha 255 are represented correctly in preview and persistence.
- [ ] Malformed HEX, out-of-range values and empty fields cannot crash the app or change the applied palette.
- [ ] Primary, Secondary and Accent edits affect only the selected role.
- [ ] Apply, Cancel and Reset have distinct, predictable behaviour.
- [ ] Saved palettes survive process death, app restart and backup/restore.
- [ ] Contrast warning uses the composited colour and remains truthful.
- [ ] Light/dark modes, font scale and accessibility navigation are tested.

---

## 7. Delivery phases and hard gates

### Phase 0 — Baseline, CI and actual-device data protection

1. Recheck latest branch head and installed app version.
2. Repair the unresolved Compose UI test assertion imports and make `compileDebugAndroidTestKotlin` pass.
3. Add fixtures matching the current four database versions and SharedPreferences schema.
4. Implement and validate a consistent pre-migration export of the real installed-device data.
5. Verify the export by restoring to a disposable database and comparing record counts and totals.
6. Capture a protected baseline snapshot before any production data migration.

**Exit gate:** UI-test source compiles; the actual device's legacy data has a verified export and a restore rehearsal; original databases remain intact.

### Phase 1 — Canonical Room data layer and migration

1. Define Room entities/DAOs/repositories and schema export.
2. Implement idempotent import of all four legacy stores and preferences.
3. Preserve IDs, timestamps, active sessions, archived habits and all custom settings.
4. Add transactional cross-table operations and idempotent operation receipts.
5. Surface all write failures and add a real saved/pending/error state.
6. Verify migrations and rollback with fixture databases and the user's backed-up dataset.
7. Keep old databases read-only until the defined rollback window expires.

**Exit gate:** data parity is proven and no user-visible data loss occurs. Do not proceed if any record count, ID or calculated total differs without an explained and user-approved correction.

### Phase 2 — Backup, restore and diagnostics

1. Implement versioned complete `.daymarkbackup` export.
2. Implement validation, checksum and restore preview.
3. Implement pre-restore snapshot and all-or-nothing transactional restore.
4. Add optional encrypted export.
5. Add scheduled local snapshots and explicit Android backup rules.
6. Add Data diagnostics with last save/backup/integrity information.

**Exit gate:** export → clean install/disposable database → restore reproduces all records and totals; interrupted/invalid restores preserve the original dataset.

### Phase 3 — Shape-safe Settings feedback

1. Replace the shared Settings section header's rectangular clickable feedback with the shape-bounded M3 component.
2. Audit other custom section headers and rounded click surfaces.
3. Add UI interaction tests and visual device verification.

**Exit gate:** no rectangular highlight/flash appears on the targeted header or sibling sections.

### Phase 4 — Full custom colour picker

1. Add canonical ARGB state and tested RGB/HSV/HEX/alpha conversion utilities.
2. Build hue and saturation/value controls with numeric entry.
3. Add alpha/checkerboard preview and real theme preview.
4. Migrate saved palette storage to a structured model.
5. Add persistence, accessibility and backup/restore tests.

**Exit gate:** all picker representations stay synchronized; every colour and saved palette survives restart and round-trip restore.

### Phase 5 — Release-quality verification

1. Run the full JVM unit suite.
2. Compile Android UI tests on every push.
3. Run device-level Compose tests on a controlled emulator/manual workflow.
4. Build debug and release variants.
5. Run database migration, crash/process-death, backup/restore, interrupted-restore and low-storage tests.
6. Verify on the user's POCO F6 with the actual daily-use data copy.
7. Confirm no regression in habit tracking, sleep, activity sessions, wellness entries, History, Insights, navigation or theme presets.
8. Update the status ledger only with evidence.

**Exit gate:** all automated and physical-device acceptance tests pass; a verified user backup exists; debug/release builds pass; no unresolved data-integrity defect remains.

---

## 8. Required test matrix

### Persistence and migration
- [ ] Fresh install with empty databases.
- [ ] Import each legacy schema version (HabitStore 1–4; SleepStore 1–3; ActivitySessionStore 1; WellnessStore 1).
- [ ] Full migration with archived habits, logs, active/completed sessions, wellness entries and saved palettes.
- [ ] Interrupted migration and retry; no duplicates and no source mutation.
- [ ] Process kill immediately after a successful save; record remains after relaunch.
- [ ] Force-stop/reboot during a timed activity; no phantom completion and recoverable active-session state.
- [ ] Concurrent/double-tap attempts; no duplicate operation when the same intent is retried.
- [ ] Timed session completion plus habit log is all-or-nothing.
- [ ] Storage-full and simulated write exception; old committed data remains and failure is visible.
- [ ] Database integrity check, foreign-key check and orphan-record check.
- [ ] No automatic destructive database reset on corruption or unknown migration.

### Backup/restore
- [ ] Full data export includes every table and preference.
- [ ] SHA-256 mismatch, truncated ZIP, malformed JSON, unknown future version and invalid relationships are rejected before data changes.
- [ ] Password-protected backup decrypts only with the correct password.
- [ ] Restore preview counts match the archive.
- [ ] Successful restore reproduces all IDs, values, timestamps and totals.
- [ ] Forced interruption rolls back completely.
- [ ] Pre-restore snapshot can restore the previous dataset.
- [ ] Local snapshot rotation never deletes the only known-good backup.
- [ ] Auto Backup rules include intended user data and exclude temporary files.

### Settings and custom colour
- [ ] Section header ripple is clipped to its rounded shape with no persistent rectangle.
- [ ] Press/expanded/keyboard/TalkBack states are correct.
- [ ] RGB/HSV/HEX/Alpha conversions and validation.
- [ ] Palette save/use/rename/delete and legacy palette migration.
- [ ] Theme remains stable after process death and device restart.
- [ ] Backup/restore includes current appearance and all named palettes.

---

## 9. Non-goals for this phase

- No account system, cloud sync, social sharing or mandatory Google Drive connection.
- No server-side storage of habit, sleep, weight, calorie or note data.
- No redesign of the four main navigation destinations or the existing dashboard information architecture.
- No new habit types or analytics features.
- No replacement of Daymark's cobalt/teal/rose palette identity.
- No deletion of legacy database files before the rollback gate.
- No code reuse from third-party projects without an explicit licence review.
- No claim of “zero data loss” or “backup guaranteed”; report the precise guarantees and the user's last verified backup state.

---

## 10. Status ledger

Status vocabulary: **Not audited · Not started · In progress · Implemented · Verified · Blocked**. Code written does not equal Verified.

| Work item | Status | Evidence / note |
|---|---|---|
| Source baseline and persistence inventory | Verified | Audited 0.4.1 branch source at `daac2e9`; four SQLite databases plus SharedPreferences identified. |
| Theme section square-feedback cause | Verified | `ThemeStudioSection` uses a full-width plain `Row.clickable` without a shape-bounded indication. |
| Custom colour editor gap | Verified | Current editor exposes three HEX fields only; no RGB/HSV/alpha selector. |
| CI baseline UI-test compile issue | Blocked | Latest run fails on unresolved `assertExists` / `assertDoesNotExist` imports. |
| 0.4.2 blueprint | Implemented | Documentation written on the new planning branch; awaiting user review. |
| Real-device pre-migration backup | Not started | Must precede any Room cutover. |
| Room architecture and legacy importer | Not started | No application source changed for this blueprint. |
| Transactional save pipeline and error states | Not started | No application source changed for this blueprint. |
| Versioned export/restore and local snapshots | Not started | No application source changed for this blueprint. |
| Shape-safe Settings header interaction | Not started | Source fix is planned, not applied. |
| RGB/HSV/HEX/Alpha colour picker | Not started | Source implementation is planned, not applied. |
| Full migration/restore/device verification | Not started | Requires implementation, automated tests and physical-device QA. |

## 11. Definition of done

Daymark is ready for this daily-use reliability release only when:

- [ ] A verified export of the user's current installed data exists before migration.
- [ ] All four legacy databases and preferences are migrated with verified parity into the canonical Room store.
- [ ] All write paths report commit success/failure and multi-table user operations are atomic.
- [ ] A retry cannot duplicate the same user operation.
- [ ] Process death, reboot, low storage and failed writes are tested.
- [ ] Backup export/restore round-trips every record and preference.
- [ ] The app never silently deletes/recreates damaged or unknown-version data.
- [ ] The Settings section press feedback is correctly shape-bounded.
- [ ] The custom picker provides synchronized RGB, HSV, HEX and alpha controls.
- [ ] Saved palettes and appearance survive app restart and backup/restore.
- [ ] JVM and Android UI test sources compile; relevant tests pass.
- [ ] Debug and release APKs build successfully.
- [ ] Physical-device verification succeeds on the user's daily-use device.
- [ ] The user has at least one verified backup stored outside the app's private storage.

**Approval gate:** This blueprint is the complete planning deliverable. Do not begin Phase 0 application-code implementation until the user has reviewed and approved this 0.4.2 scope. The only permitted work before approval is clarification or documentation correction.
