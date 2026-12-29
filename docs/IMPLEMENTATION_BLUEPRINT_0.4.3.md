# Daymark 0.4.3 — Daily-Use Reliability & Universal Record Management Blueprint

**Revision:** 1.2  
**Maintained:** 28 December 2026  
**Repository:** NeoZIL/Daymark-Android  
**Planning branch:** plan/daymark-0.4.3-daily-use-record-management  
**Implementation branch:** work/daymark-0.4.3-daily-use-record-management  
**Source baseline:** plan/daymark-0.4.2-daily-use-reliability-color-picker at 6f28eb4292c0908123c24e70a8f1a527f0f3efbd  
**Scope:** Approved implementation and verification specification for the 0.4.3 work branch. Source changes are tracked in the implementation ledger and Git history.  
**Approval state:** Approved by the user on 27 December 2026; implementation is underway on the dedicated work branch. The actual-device backup and safe-cutover gates remain mandatory.

This document is the execution contract for Daymark 0.4.3. It turns the daily-use observations into ordered implementation phases, testable acceptance criteria and a maintained evidence ledger. It is deliberately conservative: preserve real user data, reuse the existing 0.4.2 foundation, make the smallest necessary UI changes, and do not build a second competing data system.

---

## 1. Release objective

Daymark 0.4.3 should make daily tracking safer and easier to manage without changing the product's established identity.

The release focuses on:

1. Complete backup and restore, including safe validation and recovery.
2. One consistent record-management system across every tracking module.
3. Explicit Include / Exclude, Edit and Permanent Delete behaviour for individual records.
4. A clear, temporary post-save Undo interaction with an 8-second action window and confirmation before deletion.
5. Reliable active timed sessions after app removal from Recents, process death and device restart, without a background timer service.
6. A global Activity Centre within the existing History destination.
7. Removal of exactly two Sleep Settings input fields and no other visual or functional changes from that request.
8. Data integrity, migration, regression and physical-device verification.

### Product principles

- Local-first and offline-first. Core tracking must not require an account or network.
- Persisted data is the source of truth; Compose state is presentation only.
- Never report a save before the durable write succeeds.
- Existing user records must survive the update, schema migration, restore and app restart.
- Include / Exclude is non-destructive. Permanent Delete is separate and confirmation-protected.
- One shared management experience, with typed module-specific fields and validation.
- Keep the current Material 3 Expressive identity, cobalt/periwinkle direction, supporting accents, motion restraint and four primary destinations.
- No new fifth navigation destination.
- No continuous background timer, foreground service, wake lock or polling loop just to count session seconds.
- Do not redesign unrelated screens or alter unrelated controls.
- A feature is not Verified merely because code exists or a build passes.

---

## 2. Audited source baseline — verified observations

The source audit was performed against the exact 0.4.2 branch and commit listed above. The branch head was checked before planning. The 0.4.2 branch is separate from main; main must remain untouched.

### 2.1 Current persistence and ownership

The running app currently reads and writes through four separate SQLiteOpenHelper stores and SharedPreferences:

| Store | Source file | Current role |
|---|---|---|
| Habits and dated habit logs | app/src/main/java/dev/neozil/daymark/data/HabitStore.kt | daymark.db, schema version 5 |
| Sleep and nap sessions | app/src/main/java/dev/neozil/daymark/data/SleepStore.kt | daymark_sleep.db, schema version 3 |
| Timed activity sessions | app/src/main/java/dev/neozil/daymark/data/ActivitySessionStore.kt | daymark_activity_sessions.db, schema version 2 |
| Calories and body weight | app/src/main/java/dev/neozil/daymark/data/WellnessStore.kt | daymark_wellness.db, schema version 1 |
| App preferences | daymark_preferences SharedPreferences | Theme, sleep goals/density, insights preferences and saved palettes |

The application root in app/src/main/java/dev/neozil/daymark/ui/DaymarkApp.kt still instantiates these four legacy stores for live reads and writes.

### 2.2 Existing Room migration work is a shadow target, not yet the live source of truth

The branch contains:

- app/src/main/java/dev/neozil/daymark/data/room/DaymarkDatabase.kt
- DaymarkEntities.kt
- DaymarkDaos.kt
- LegacyRoomImporter.kt
- instrumentation tests for the shadow database and legacy importer.

The Room database is named daymark_room_shadow.db. Its source comments explicitly say it is a shadow destination and must not become authoritative until the real-device backup, importer idempotency, record parity, integrity and restore rehearsal pass.

The live UI still uses the four legacy stores. The shadow Room entities currently cover habits, logs, sleep sessions, activity sessions, wellness entries, palettes, operation receipts, migration metadata/issues and preferences. The shadow DAOs are primarily read-all/count/insert operations. The existing entities do not yet have an Include / Exclude field.

**Planning consequence:** 0.4.3 must complete and verify the already-planned migration path or stop at a migration blocker. It must not create another parallel Room database, a fifth data store, or a new generic record database alongside the existing stores.

### 2.3 Existing record support

- HabitStore stores individual timestamped habit log rows. Totals and History are derived from these rows. Its existing undoLastLog method deletes the latest row matching a habit and date; the caller does not identify the exact row created by the action.
- SleepStore stores timestamped sleep and nap sessions. It already supports start, finish, edit and deletion of completed history.
- ActivitySessionStore stores an active session with a stable string ID, habit ID, type, start timestamp, nullable end timestamp and note. A row with end_at NULL represents an active session. It has a unique index preventing more than one active session per habit. It supports edit and delete.
- WellnessStore stores individual calorie and body-weight records with date, amount/value, unit, note and logged timestamp. It supports edit and delete.
- These stores do not yet expose one shared record-management contract or Include / Exclude state.

### 2.4 Timed-session completion uses a durable, idempotent handoff

The live app uses separate legacy SQLite stores for timed sessions and habit progress, so one SQLite transaction cannot cover both database files safely.

The completion path uses an outbox-style handoff:

1. ActivitySessionStore commits the session end timestamp, local completion date and pending-progress marker in one write transaction.
2. ActivitySessionProgressReconciler writes or updates the corresponding HabitStore row using the completed session's stable ID as a unique source key.
3. Only after the habit-log write succeeds does the activity store mark the handoff as synchronized.
4. Reconciliation runs during app data refresh. If the process stops before the habit-log write, the pending marker is retried. If it stops after the habit-log write but before acknowledgement, the unique source key makes the retry update the same log row instead of inserting a duplicate.
5. A failed reconciliation leaves the marker pending and does not erase the completed session.

The ActivitySessionStore v1→v2 migration defaults existing completed sessions to already synchronized. This avoids replaying historical completed sessions and duplicating their existing habit logs. It cannot retrospectively detect a crash in the old split-write window before this upgrade; that legacy gap requires a separate data audit.

This is a recoverable two-store handoff, not a cross-database atomic commit. It still needs its instrumentation tests and a physical-device interruption test before it can be marked Verified.

 
Restore compatibility is part of this change: the restore validator now accepts HabitStore schema v5 and ActivitySessionStore schema v2, while retaining support for earlier supported versions. The restore instrumentation test asserts both current schema versions. Session completion-date derivation uses java.time APIs available at the app's API 26 minimum.

### 2.5 Current timer display and recovery

The active activity session is persisted immediately with its start timestamp and nullable end timestamp. On reload, active sessions are reconstructed from rows whose end timestamp is null. The session duration method calculates elapsed time from the saved start timestamp and current time.

This is already the correct basic shape for process-death recovery. The remaining requirement is to verify the full lifecycle and ensure the UI does not imply the session was paused.

DaymarkApp currently has a Compose LaunchedEffect loop that refreshes currentTimeMillis every 30 seconds while the composition is active. This is a UI clock refresh, not the persisted source of truth. It should be made foreground/lifecycle-aware and must never become a background service or the thing keeping a session alive.

### 2.6 Backup exists, Restore does not

app/src/main/java/dev/neozil/daymark/data/LegacyBackupManager.kt implements a legacy export and verification path:

- Creates a ZIP-based .daymarkbackup archive.
- Includes four database files and the user preferences payload.
- Writes a manifest with schema/count/checksum information.
- Performs SHA-256 checks and reads the selected destination back before reporting file verification.
- Stores metadata for the most recently verified backup and source fingerprint.
- Verifies an archive again before legacy migration rehearsal.

The current Settings Data safety surface in SupportingScreens.kt presents Create verified backup and Verify migration safely. There is no user-facing restore selector, restore preview or restore execution path in this source baseline. LegacyBackupManager has no restore operation.

**Planning consequence:** restore is a new missing capability, not merely a hidden Settings button. It must support validation, preview, pre-restore protection, a safe all-or-nothing apply and post-restore verification.

### 2.7 Existing Undo is not the required interaction

The current quick-progress Undo calls undoLastLog(habitId, date). This finds and deletes whichever row is latest for that habit/date. It does not retain the exact ID returned by the successful insert, does not ask for confirmation and does not implement an eight-second snackbar lifecycle.

The new design must target the exact inserted record ID. It must not accidentally delete a later entry if the user logs again before acting on the earlier notification.

### 2.8 Exact Sleep Settings fields to remove

The exact controls are in TodayScreen.kt, inside SleepSettingsSection:

- Bedtime target · HH:mm
- Wake-up target · HH:mm

The same stored values are also passed into the Sleep card's routine summary. The user requested removing only the two editable input controls and explicitly said not to change anything else.

**Scope lock:** remove only those two input controls from the Sleep Settings UI. Do not change the sleep goal, nap goal, Include sleep in daily goal, Compact / Comfortable density, save behaviour, history, timestamps, sleep/nap actions, routine summary, typography, colours, unrelated spacing or any other UI. Do not delete the stored preference keys or rewrite existing values as part of this UI-only change. Preserve any other existing display that uses the legacy values unless the user separately asks to change it.

### 2.9 CI baseline and development/release workflows

Every push and pull request runs fast validation: unit tests, debug APK assembly and Android UI-test source compilation. The release job runs after fast validation when the workflow is manually dispatched with `build_release`, or when a push to the dedicated 0.4.3 work branch has `[build-release]` in its commit message. Emulator runtime tests remain manual-dispatch-only and require `run_instrumentation`. The release and emulator jobs are independent of each other.

Keep the separated Gradle invocations that resolved the Room/KSP variant collision. Do not put emulator boot or release signing on every ordinary push. Do not repeatedly rerun a workflow without inspecting the failed task/log and fixing its root cause.

---

## 3. Locked product decisions

These decisions are approved for the blueprint. They must not be silently changed during implementation.

### 3.1 One system-wide Record Management system

The same record lifecycle must be available for every current and future tracking type:

- Water
- Steps
- Calories
- Body Weight
- Workout
- Sleep and naps
- Study
- Reading
- Meditation
- Walking and other timed activity habits
- Check-in habits
- Counter habits
- Amount habits
- Duration / timed-session habits
- Measurement habits
- Any future module using the same record model.

This is one shared management system, not one generic form that discards the special properties of each module.

### 3.2 Record Manager entry points

1. Opening a tile's management/detail area opens the Record Manager filtered to that module.
2. The existing History destination contains the Global Activity Centre for all modules.
3. The Global Activity Centre is part of History. It is not a fifth bottom-navigation destination.
4. Keep the existing four main destinations and their order: Today → Habits → History → Insights.

### 3.3 Record information and display

Every record must expose the information appropriate to its type:

| Record type | Information shown |
|---|---|
| Water | Amount, unit, date and time |
| Steps / counter | Count, unit, date and time |
| Calories | kcal, date and time, optional note |
| Body Weight | Value, kg/lb, measurement date/time |
| Workout | Activity, duration, timestamps, optional note |
| Sleep / nap | Start, end, duration, type and date |
| Study / reading / meditation | Habit/activity, start, end or active state, duration and note |
| Check-in | Habit, outcome, date/time and optional note |
| Other amount/measurement | Recorded value, canonical unit, timestamp and module-specific details |

Use a responsive, mobile-first Material 3 Expressive list/card layout with expandable record rows. Do not force a cramped desktop-style table onto a phone. The collapsed row should stay compact and show the core value, timestamp and current status. Expanded details show management controls and the module-specific fields.

### 3.4 Include and Exclude — both options always visible

For every eligible record, show both choices side by side:

- Include
- Exclude

Use a Material 3 single-choice segmented control or similarly clear paired selection. Keep both choices visible in both states. The currently applied option is visibly selected. Do not hide the alternative in an overflow menu or replace both with a context-dependent single button.

- Included: the record contributes to the relevant module's totals and derived metrics.
- Excluded: the record remains saved and visible but is ignored by the relevant calculations.
- Switching between the two states is reversible and non-destructive.
- Exclusion is never implemented by deleting the row.
- The record retains its stable ID, value, original timestamp and module data.
- Exclusion must not remove the record from unrelated features or unrelated calculations.

For a currently active timed session, disable or defer Include / Exclude and Edit until the session is finished. Never mutate an active timer in a way that silently stops it.

### 3.5 Edit and permanent delete

- Edit one selected record at a time using a form tailored to that module.
- Preserve the original timestamp by default. Change it only when the user explicitly edits the timestamp.
- Validate values, units, date/time ordering and duration.
- Permanent Delete is separate from Exclude.
- Permanent Delete requires a calm confirmation dialog showing what is being deleted.
- A permanent deletion must not be presented as recoverable through Redo.
- If a deletion audit event is retained, it must not retain a hidden copy of the deleted personal payload or imply that the item can be restored.

### 3.6 Eight-second post-save Undo

The exact interaction is:

1. Save the new entry to durable local storage immediately.
2. Only after the insert transaction succeeds, show a temporary snackbar containing the record's concise details and an Undo action.
3. The snackbar action window lasts exactly 8 seconds.
4. If the user does nothing, the entry remains a normal active saved record. The snackbar disappears automatically.
5. If the user taps Undo within the window, show a small, calm confirmation dialog before deletion.
6. If the user chooses Cancel / Keep entry, leave the record unchanged.
7. If the user confirms Delete, permanently delete that exact newly created record by its stable ID.
8. No Redo is promised for this operation because the deletion is permanent.
9. A failed save must never show an Undo snackbar or a false success message.
10. If another entry is saved while a snackbar is visible, replace/dismiss the previous snackbar rather than stacking a queue. The newest snackbar must refer to the exact newest record. Older records remain available through Record Manager / History.

Suggested confirmation wording:

**Delete this entry?**  
This entry will be permanently deleted.

Actions: **Cancel** and **Delete**.

Keep the dialog visually calm and consistent with Material 3 Expressive. Do not make this warning dramatic or frightening.

### 3.7 Timed sessions continue logically without background work

- Starting a timed session immediately persists a stable session ID, habit/module ID, start timestamp, active status and required metadata.
- Active means the persisted end timestamp is null (or the equivalent canonical active state).
- The elapsed duration is derived from saved timestamps when the UI is visible and when the user finishes the session.
- Leaving the app, clearing it from Recents, process death and device restart must not silently stop, pause or discard the session.
- On manual relaunch, show the same session as **Active**, with the updated elapsed duration and a Stop / Finish action.
- Never show Resume unless the user explicitly paused the session through a separately approved pause feature. The user did not pause it merely because Android closed the process.
- Do not run a foreground service, WorkManager job, wake lock, polling loop or background second-by-second timer merely to keep the session's duration.
- Refresh the on-screen elapsed display only while the app is foregrounded. It may update in coarse intervals or when the UI resumes; it need not update when the app is not visible.
- Persist completion once. Finishing a timed activity and updating its related habit progress must be atomic or use one clearly defined source of truth with idempotent projection, so a crash/retry cannot omit or double-count the duration.
- Handle manual clock changes conservatively and never fabricate a completed session merely because the app was closed.

### 3.8 Restore the backup system

- Add a visible Restore option next to the existing backup capability in Data safety.
- Let the user choose a .daymarkbackup file through Android's Storage Access Framework.
- Validate the whole archive before changing the live dataset.
- Check application identity, format version, schema compatibility, manifest, required files, checksums, record fields, IDs, relationships, dates and numeric values.
- Show a restore preview with backup date and counts for habits, logs, sleep sessions, timed activity sessions, wellness entries and saved preferences/palettes.
- The first reliable Restore mode is **Replace existing Daymark data**. Do not implement Merge in this phase unless a complete conflict model is separately designed and approved.
- Create and verify a fresh pre-restore backup before replacing anything.
- Restore through a staging dataset and a single authoritative commit/cutover. If validation, write, migration or post-restore verification fails, preserve the original dataset.
- Verify record counts, IDs, timestamps, totals and integrity before reporting success.
- Keep support for existing 0.4.2 legacy backup archives (format daymark-legacy-backup v1) where feasible. If a backup format is unsupported, say so clearly before any data changes; never silently skip files or records.
- Do not rely on copying a live SQLite main file while a WAL may contain committed pages.
- Do not claim that a backup is verified merely because the export button was pressed.

---

## 4. Proposed architecture

### 4.1 One canonical source of truth

Complete the already-started 0.4.2 legacy-to-Room migration safely before building the full system-wide record manager on top of it.

- First audit the existing shadow entities, importer, backup archive and tests.
- Use the existing Room shadow database and importer as the starting point; do not create another database.
- Validate a real-device backup and restore rehearsal before cutover.
- Import the four existing SQLite stores and preferences with preserved IDs, values, dates, timestamps, active sessions and custom settings.
- Compare row counts and key sets per table; compare totals and derived summaries.
- Use an explicit Room migration when adding Include / Exclude columns and other required fields.
- Preserve original legacy files read-only throughout the rollback window.
- Only switch live repositories to Room after the full migration gate passes.
- Remove legacy writable paths only after parity and rollback requirements are met.
- No destructive migration fallback, no database reset-on-error and no silent data loss.

If the actual-device backup or parity check fails, stop the migration phase. Do not proceed by creating a second competing record store.

### 4.2 Typed records behind one common management API

Use a common record-management contract for operations and UI behaviour, while retaining typed tables/entities and typed edit forms for the different modules.

Do not flatten sleep sessions, weight measurements, calorie entries, counter logs and workout sessions into an untyped JSON blob. Preserve their structured fields and constraints.

The repository layer should expose common actions such as:

- list records for a module and date range
- search/filter/sort/group
- get a record by stable ID
- update the included state
- edit a type-specific record
- permanently delete a record
- bulk update include state
- bulk delete after confirmation
- observe relevant data changes for History, Today and Insights.

Each typed DAO/repository adapter maps its record type into a common presentation model while sending mutations back to the correct typed table.

### 4.3 Included state and calculation rules

Add an explicit persisted included-in-calculations state to every eligible record type. Existing legacy rows default to included=true so the update does not reduce any current totals silently.

The exact Room schema migration must be versioned and tested. No new user data field may default to Excluded.

Module-specific calculation contracts:

| Module | Effect of Exclude |
|---|---|
| Water | Excluded amount removed from water totals and goal progress |
| Steps / counters | Excluded count removed from the relevant period total and progress |
| Calories | Excluded kcal removed from daily totals and calorie insights |
| Body Weight | Excluded measurement omitted from latest-value/trend/average calculations |
| Workout / duration habits | Excluded session omitted from duration totals and relevant habit progress |
| Sleep / naps | Excluded session omitted from the relevant sleep, nap and daily-goal calculations |
| Check-in habits | Excluded outcome does not count as a completed contribution for that habit/date |
| Other amount/measurement habits | Excluded value omitted from module-specific totals and trends |

The implementation must define exactly how scheduled-day streaks and consistency treat a date whose only record is excluded. Make the rule explicit and cover it with tests before enabling it. Never let an exclusion silently create a fabricated missed day or alter unrelated habits.

### 4.4 No duplicate counting for timed sessions

The current app writes both a completed activity session and a duration amount to HabitStore. Once Room is authoritative, use one defined relationship:

- Keep the activity session as the authoritative timed record.
- Link any habit progress projection to the session using a stable source-session ID or derive its contribution directly from the session.
- Ensure a given session contributes at most once.
- Complete the session and its linked projection atomically.
- Editing or excluding the session updates the same contribution.
- Deleting a session cannot leave an orphaned duration contribution.

The exact projection model must be chosen after inspecting the existing Room entities and calculations. Do not store two independent editable truths for one session.

### 4.5 Backup and restore persistence model

Choose one documented persistence authority for all restored information. Existing Room includes an app_preferences entity and the earlier blueprint also discussed DataStore. Resolve that design before implementation; do not write the same setting to two stores and risk a partial restore.

Recommended restore pipeline:

1. Open selected archive read-only.
2. Validate manifest and checksums.
3. Parse into a staging model / staging database.
4. Validate every row and relationship.
5. Show preview.
6. Create and verify pre-restore backup.
7. Begin one controlled restore transaction/cutover.
8. Verify restored counts, IDs, checksums and derived totals.
9. Publish success and refresh all screens.
10. On failure, rollback and retain the pre-restore dataset.

### 4.6 Time source and UI refresh

Keep persisted epoch timestamps as the record of when a session started and ended. Time-zone changes affect formatting, not the stored instant. A manual device clock change may affect wall-clock-derived duration, so test and document the chosen policy.

Do not use a Compose timer as the persisted source of truth. If a visible elapsed label needs periodic refresh, scope that refresh to the foreground lifecycle and stop it when the UI is not visible. Reopening the app re-derives the duration from stored timestamps.

---

## 5. Material 3 Expressive interaction and visual contract

### 5.1 Record Manager layout

- Full-screen Record Manager for an individual tile/module.
- Global Activity Centre embedded in History.
- Compact summary at the top: included totals and excluded count where those values apply.
- Search and filters below the summary.
- Date-grouped record list.
- Expandable rows; collapsed rows stay compact.
- Expanded row reveals module-specific detail, the two Include / Exclude options side by side, Edit and Permanent Delete actions.
- Use semantic M3 surface/container roles and the existing Daymark theme.
- Avoid nested card-on-card-on-card styling.
- Use status text/icon and selected state; colour must not be the only signal.
- Respect TalkBack, 48dp touch-target intent, large font scaling, keyboard/focus and reduced-motion settings.

### 5.2 Search, filter, sort and grouping

- All / Included / Excluded filters.
- Newest first / Oldest first sort.
- Today / Yesterday / Earlier date groups.
- Date-range selection.
- Search by habit/module name, note and relevant value text where useful.
- Empty search, no records and read-error states must be distinct.

### 5.3 Bulk management

- Enter selection mode explicitly.
- Select multiple records from the current filtered set.
- Bulk Include and Bulk Exclude are reversible and update only applicable records.
- Bulk Permanent Delete requires one clear confirmation including the number of records.
- No bulk edit in this release; edit one record at a time.
- Prevent a filtered selection from accidentally acting on hidden records.
- Report partial failures accurately; prefer one database transaction for a bulk action.

### 5.4 Duplicate suggestions

- Show only a subtle suggestion when two entries look plausibly duplicated.
- Never automatically delete, merge, exclude or rewrite records.
- Show enough context for the user to decide.
- Allow keeping both records.
- Avoid false-positive suggestions becoming intrusive prompts.

### 5.5 Global Activity Centre

Add it inside History, maintaining the existing four-destination navigation.

- All modules in one chronological feed.
- Filter by module and Included / Excluded.
- Search and date filtering.
- Tap a row to open its module-specific Record Manager with the record selected.
- Recent edits and include/exclude changes may appear as lightweight activity events.
- Permanent deletion must not retain a hidden recoverable copy of the personal record.
- Do not add another bottom-navigation item.

---

## 6. Ordered implementation phases

Phases are sequential. A phase cannot be marked complete until its exit gate is satisfied. If a hard gate fails, stop dependent phases and report the blocker rather than building on an unsafe foundation.

**Checklist notation:** a checked item means its implementation/source work is present. It does not automatically mean `Verified`; runtime, build, regression and device evidence must still meet Section 7.

### Phase 0 — Freeze baseline and protect real user data

**Goal:** Prove the exact source and data starting point before changing persistence.

Checklist:
- [x] Confirm repository and 0.4.2 planning branch.
- [x] Record source baseline commit 6f28eb4.
- [x] Inspect live data stores, Room shadow database and importer source.
- [x] Inspect backup export implementation and confirm no restore path exists.
- [x] Inspect timed-session start/stop and current Undo implementation.
- [x] Inspect exact Sleep Settings fields and their call path.
- [ ] Confirm installed app versionCode/versionName and matching source on the user's device.
- [ ] User creates a fresh verified .daymarkbackup using the installed 0.4.2 app and stores a copy outside app-private storage.
- [ ] Reopen and verify that exact backup archive.
- [ ] Rehearse import/restore into a disposable database and compare every table count, ID set, date range and total.
- [ ] Record a baseline of the actual device's record counts and active sessions.
- [x] Run the baseline unit tests and Android UI-test source compilation from the checked-out baseline.
- [ ] Record the latest CI run URL and distinguish compilation from device-level tests.

**Exit gate:** The user's current data has an externally stored, checksum-verified backup and a successful disposable restore/import rehearsal. Original databases remain untouched. If this gate fails, no destructive migration or database cutover proceeds.

### Phase 1 — Finish one authoritative persistence layer

**Goal:** Complete the existing shadow Room migration safely and eliminate split writes.

Checklist:
- [ ] Audit every Room entity, DAO, migration, importer path and test.
- [ ] Confirm the Room shadow schema matches every currently persisted legacy field.
- [ ] Add missing DAO methods/observation flows and repository boundaries required for live operation.
- [x] Add explicit, exported schema migrations; no destructive fallback.
- [x] Import all four legacy stores and preferences idempotently.
- [x] Preserve every stable ID, timestamp, note, unit, active/completed state, schedule, archive state and palette.
- [ ] Verify row parity, relationships, calculated totals, active-session counts and database integrity.
- [x] Make timed activity completion and its habit contribution one transaction or one authoritative projection.
- [ ] Add operation IDs/idempotency for retryable writes.
- [ ] Make repository writes return typed committed success/failure results.
- [ ] Show Saved only after the transaction commits.
- [ ] Retain old databases read-only through the approved rollback window.
- [ ] Switch live reads/writes to Room only after all gates pass.
- [ ] Verify app reopen, process death and upgrade with a copy of real user data.

**Exit gate:** Room is the single live source of truth; parity is proven; a retry cannot duplicate a user action; the old source remains recoverable through the rollback window; no unexplained count/value mismatch remains.

### Phase 2 — Complete Backup and add Restore

**Goal:** Make backup and restore a real round-trip, not a one-way export.

Checklist:
- [x] Preserve and document compatibility with existing legacy backup format v1.
- [ ] Define the next versioned backup format for the canonical database and preferences.
- [x] Add Restore to the Data safety screen beside backup.
- [x] Add SAF file selection for .daymarkbackup archives.
- [x] Validate app identity, format, schema, files, checksums and record structure before applying.
- [x] Reject truncated, corrupted, malformed, unsupported or incompatible archives before touching live data.
- [x] Show preview counts and creation date.
- [x] Make Replace existing data the initial restore policy; Merge remains out of scope.
- [x] Create and verify a pre-restore snapshot.
- [x] Restore through a staging dataset and controlled transaction/cutover.
- [x] Roll back fully on interrupted/failed restore.
- [x] Verify restored IDs, counts, timestamps, relationships and derived totals.
- [x] Refresh Today, Habits, History and Insights only after successful restore verification.
- [ ] Test restoring a 0.4.2 legacy backup into the new canonical format.
- [ ] Test a new-format backup restored into a clean disposable database.

**Exit gate:** Export → clean database → Restore reproduces all records and relevant preferences. Invalid or interrupted restores leave the pre-restore dataset intact.

### Phase 3 — Shared record lifecycle and calculation engine

**Goal:** Provide one consistent, typed repository contract for all tracking records.

Checklist:
- [x] Define shared record operations and common presentation models without flattening typed data into an untyped blob.
- [x] Add included-in-calculations state to each eligible record entity.
- [x] Migrate all existing records to included=true.
- [x] Add stable-ID lookup, update, include/exclude and delete operations to each typed DAO.
- [ ] Define module-specific calculation rules.
- [ ] Define scheduled-day/streak behaviour when all records for a date are excluded.
- [x] Ensure excluded values are omitted from totals, progress and insights.
- [x] Ensure excluded records remain visible and searchable.
- [x] Ensure Include restores the same record to calculations.
- [x] Ensure exclusion never changes unrelated modules.
- [x] Ensure active timed sessions cannot be destructively edited or excluded while running.
- [x] Add validation for values, units, dates, durations and session overlaps.
- [x] Ensure historical edit recalculates affected metrics from the source records.
- [x] Add tests for all module calculation adapters.
- [x] Verify backup/restore preserves Include / Exclude state.

**Exit gate:** Every module's calculations can be reproduced from persisted typed records and the included state. No duplicate or cross-module contribution is possible.

### Phase 4 — Exact 8-second Undo and safe deletion

**Goal:** Make the post-save Undo predictable and target the exact inserted record.

Checklist:
- [x] Change insert operations to return the stable ID of the created record.
- [x] Do not show the snackbar before a successful commit.
- [x] Show the record value/module details and Undo action for exactly 8 seconds.
- [x] Replace/dismiss an older snackbar when a new entry is successfully saved; do not queue snackbars.
- [x] Store the exact record ID as the active Undo target.
- [x] On Undo tap, show the calm confirmation dialog before deleting.
- [x] Cancel leaves the record unchanged.
- [x] Confirm permanently deletes only the targeted row.
- [x] Never delete a different or later record because it is now the latest row.
- [x] No Redo promise after confirmed permanent deletion.
- [x] Expiry without action leaves the entry normally saved.
- [x] Failed writes never produce Undo.
- [ ] Test rapid successive entries and concurrent/double-tap behaviour.
- [x] Integrate the pattern for eligible habit, wellness and session records with correct type-specific deletion semantics.

**Exit gate:** All tested Undo flows act on the exact inserted ID; confirmation cancellation preserves it; confirmed deletion removes only the intended record; expiry is a no-op.

### Phase 5 — Per-module Record Manager

**Goal:** Let users manage all records from inside the relevant tile.

Checklist:
- [x] Add the shared full-screen Record Manager route/component.
- [ ] Open it pre-filtered to the tapped module.
- [x] Add compact top summary and record count.
- [x] Add All / Included / Excluded filters.
- [x] Add newest/oldest sort and date grouping.
- [x] Add search and date filtering.
- [x] Build responsive expandable rows with appropriate timestamps, value, unit and type-specific details.
- [x] Show Include and Exclude side by side on every expanded eligible record.
- [x] Clearly indicate which option is currently selected.
- [x] Add type-specific Edit forms.
- [x] Preserve timestamp and other original fields unless explicitly edited.
- [x] Add Permanent Delete with concise confirmation.
- [x] Keep Exclude non-destructive and separately labelled.
- [x] Handle active timed sessions safely.
- [ ] Show loading, empty, no-results and storage-error states.
- [ ] Test on narrow screens and large font scale.
- [ ] Keep the History/Record Manager controls and records in one scrollable surface; scrolling must not be limited to a small nested record viewport.
- [ ] Apply page horizontal insets once at the History container; Record Manager must not add a second side margin.
- [ ] Replace the clipped multi-chip module strip with one compact module selector.
- [ ] Keep search, visibility filters and sort in a compact control group.
- [ ] Hide custom date inputs behind an optional Date range control until requested.
- [ ] Show the visible result count and Included / Excluded counts once, without duplicate count labels.
- [ ] Keep expanded record actions wrap-safe: Include / Exclude together, Edit and Delete on a separate row.
- [ ] Keep the History view switcher on one line at narrow phone widths.
- [ ] Add TalkBack labels and touch-target checks.
- [x] Verify that every mutation updates tiles, summaries, History and Insights.

**Exit gate:** Every listed record type can be opened and managed without a separate inconsistent implementation. All management actions survive app restart and restore.

### Phase 6 — Global Activity Centre, bulk actions and quality-of-life improvements

**Goal:** Add a system-wide view without changing the four-destination navigation.

Checklist:
- [x] Add Global Activity Centre inside History.
- [x] Show records from all modules chronologically.
- [x] Add module and Included / Excluded filters.
- [x] Add search and date filters.
- [x] Open the correct module-specific Record Manager from an activity row.
- [x] Add explicit multi-select mode.
- [x] Add bulk Include and bulk Exclude.
- [x] Add bulk Permanent Delete with one count-aware confirmation.
- [x] Prevent hidden/filtered-out rows from entering a bulk selection unintentionally.
- [ ] Add a minimal activity/change trail for record edits and include/exclude operations.
- [x] Ensure delete events do not retain a hidden recoverable copy of deleted personal values.
- [x] Add subtle duplicate-entry suggestions; never auto-merge or auto-delete.
- [x] Allow user to keep both potentially duplicate records.
- [ ] Test bulk operations as transactions and verify recalculated totals.
- [x] Confirm no fifth bottom-navigation destination was added.

**Exit gate:** History remains the only global destination; Activity Centre works across every module; bulk operations are atomic, scoped and verified.

### Phase 7 — Timed-session lifecycle hardening and exact Sleep UI removal

**Goal:** Verify active sessions survive Android lifecycle events and remove only the two requested input controls.

Timed-session checklist:
- [x] Confirm a saved active row exists immediately after Start.
- [x] Confirm active status is reconstructed from persisted state, not Compose memory.
- [x] Confirm no Resume action or paused state appears after app closure.
- [ ] Clear app from Recents; reopen and verify the same session remains Active.
- [ ] Kill the app process; relaunch and verify elapsed duration from timestamps.
- [ ] Force-stop and manually relaunch; verify persisted active state is recovered.
- [ ] Reboot; manually launch and verify the active session remains active with sensible elapsed calculation.
- [ ] Change timezone; verify displayed local timestamps adjust without changing the stored instant.
- [ ] Test manual wall-clock changes and document the supported duration policy.
- [x] Finish once; verify exactly one completed session and one habit contribution.
- [ ] Crash/retry around completion; verify no missing or duplicate contribution.
- [x] Verify there is no foreground timer service, wake lock or background polling loop.
- [x] Make any display-only clock refresh foreground/lifecycle-aware.

Sleep Settings exact removal checklist:
- [x] Remove only the Bedtime target · HH:mm input control.
- [x] Remove only the Wake-up target · HH:mm input control.
- [x] Do not alter any other control, text, setting, spacing token, typography, colour, shape, action or screen.
- [x] Keep Nightly sleep goal unchanged.
- [x] Keep Daytime nap goal unchanged.
- [x] Keep Include sleep in daily goal unchanged.
- [x] Keep Compact / Comfortable density unchanged.
- [x] Keep Save settings and all sleep/nap actions unchanged.
- [x] Keep history, session edit/delete, summary and calculations unchanged.
- [x] Preserve existing preference keys/values; no data migration or clearing for these two UI controls.
- [ ] Verify a screenshot comparison shows only the two requested input controls removed.

**Exit gate:** Active-session lifecycle tests pass without background work; the UI has no Resume affordance; Sleep settings visual comparison confirms only the two specified inputs were removed.

### Phase 8 — Release verification and build gate

**Goal:** Only move to the release build after every required checklist item is evidenced.

Checklist:
- [ ] Run all JVM unit tests.
- [ ] Compile Android UI-test sources.
- [ ] Run database migration tests.
- [ ] Run record calculation and included-state tests for every module.
- [ ] Run Undo timing/confirmation/exact-ID tests.
- [ ] Run restore validation, successful round-trip and interrupted-restore tests.
- [ ] Run timed-session process-death/reboot/clock tests.
- [ ] Run History and Record Manager UI tests.
- [ ] Run TalkBack, focus, large font and reduced-motion checks.
- [ ] Build debug APK.
- [ ] Build release APK.
- [ ] Verify APK signing certificate and zip alignment.
- [ ] Perform physical-device smoke tests on the user's daily-use device.
- [ ] Verify upgrade from the installed 0.4.2 build with a copy of actual data.
- [ ] Verify fresh install and restore from an external backup.
- [ ] Verify no regression in Today, Habits, History, Insights, Sleep, Wellness, theme settings and navigation.
- [ ] Confirm one verified backup exists outside app-private storage.
- [ ] Review APK size, startup, app responsiveness and battery behaviour.
- [ ] Update version/changelog/roadmap only after final test results are known.
- [ ] Produce the signed release build only after the user approves the release gate.

**Exit gate:** All P0 and P1 items are Verified; no unresolved data-loss, restore, timer or calculation blocker remains; debug/release and signing checks pass; physical-device smoke test succeeds.

---

## 7. Verification protocol — maintained checklist by the assistant

The assistant will maintain one status ledger throughout implementation. Every checkbox is updated individually after examining its evidence. No phase is marked complete because a pull request was merged or code was generated.

### Status vocabulary

| Status | Meaning |
|---|---|
| Not audited | Source or behaviour has not yet been inspected |
| Not started | Requirement is understood, but implementation has not begun |
| In progress | Work is actively being implemented |
| Implemented | Code exists and has been reviewed, but the required verification is incomplete |
| Verified | Source review, relevant automated tests, successful build and applicable runtime/regression checks all pass |
| Blocked | A concrete dependency, failure or missing test/data requirement prevents safe progress |

### Required evidence for every checklist item

For each implementation item, record:

1. **Source evidence:** files and functions changed; reviewer inspection confirms the intended behaviour and no unrelated changes.
2. **Unit/domain evidence:** named test(s) proving calculations, state transitions, validation or data rules.
3. **Database evidence:** migration/DAO/repository tests, including IDs, record counts, relationships and rollback where relevant.
4. **UI evidence:** Compose UI/instrumentation tests for the actual control, state, semantics and navigation.
5. **Build evidence:** exact Gradle task and CI run/commit; distinguish debug, release and Android-test compilation.
6. **Runtime evidence:** emulator or physical-device reproduction for lifecycle, persistence, restore and visual changes.
7. **Regression evidence:** the affected existing screens/modules still work.
8. **Result:** Verified, Blocked or the current intermediate status, with a short note.

If a test cannot be executed, say so and leave the item unverified. Never infer a device result from a JVM test or successful APK assembly.

### History full-page scrolling and density refinement — 29 December 2026

The device screenshot showed the previous refinement still left the History heading and destination tabs outside the Record Manager list. The implementation now moves the History header and section switcher into the same LazyColumn as module selection, search, filters and records. The Record Manager uses a single 12dp horizontal inset while the existing bottom navigation remains fixed. This is a source-level change only until fresh CI and runtime/device verification pass.

### Current status ledger — reconciled 28 December 2026

| Work item | Current status | Evidence / outstanding work |
|---|---|---|
| Repository, branch and implementation baseline | Verified | Dedicated work branch only. Source audit baseline was 6f28eb4; integrated code commits 3283595 and 47d70d7 follow it. Main remains untouched. |
| Four live SQLite stores and preferences | Verified | Current schemas: HabitStore v6, SleepStore v4, ActivitySessionStore v3, WellnessStore v2; SharedPreferences remains live for app preferences. |
| Room shadow database and legacy importer | Implemented | Room schema v3, typed DAOs, migrations and importer exist. Room remains a shadow/import target and is not wired as the live source of truth. |
| Existing backup export | Implemented | ZIP archive includes all four databases and preferences; manifest/count/checksum verification and destination read-back are implemented. An actual user-device external backup has not been confirmed. |
| Restore UI and restore engine | Implemented | SAF selection, pre-restore snapshot, validation/preview, replace path and interrupted-restore recovery exist. Instrumentation tests cover restore and rollback; those tests have not been executed in the current fast-CI workflow. |
| Timed-session persistence | Implemented | Active row and timestamps persist in ActivitySessionStore. Foreground elapsed-time refresh is lifecycle-aware. Process-death, force-stop and reboot behaviour still needs runtime verification. |
| Timed-session completion handoff | Implemented | Live legacy path uses a durable pending marker and idempotent HabitStore projection keyed by session ID. This is retry-safe across two stores, not a cross-database atomic transaction. Reconciler instrumentation source compiles; runtime execution is pending. |
| Universal Record Manager | Implemented; full-page scroll pending runtime verification | The History heading and Calendar / Activity / Records switcher now live inside the Record Manager LazyColumn together with module selection, search, status filters and record rows. A single 12dp side inset is used; date inputs are optional. Direct tile/detail entry points remain incomplete; emulator/physical-device scroll verification is pending. |
| Include / Exclude persistence and calculations | Implemented | Included state exists in all four live stores; habit totals/history use included rows, and sleep/activity/wellness display/calculation inputs filter excluded entries. Full regression coverage of every derived metric and streak edge case remains pending. |
| Record editing | Implemented | Live adapter supports typed edits for habit progress, sleep sessions, timed activity sessions and wellness entries. Runtime validation remains pending. |
| Permanent deletion | Implemented | Per-record deletion exists across types. Timed activity deletion uses a durable delete marker and exact linked-progress cleanup. Cross-store bulk deletion may partially succeed and reports failures. |
| Exact-ID 8-second Undo | Implemented | Habit, wellness, completed sleep and timed-activity save flows retain exact IDs and require confirmation before permanent deletion. Android runtime tests are still outstanding. |
| Search, filters, sort and date grouping | Implemented | Record Manager supports text search, module/visibility/date filters, ordering and date grouping. Activity Centre supports category, date-range, search and Include/Exclude filters. |
| Bulk actions | Implemented with limitation | Record Manager and Activity Centre expose multi-select Include/Exclude/Delete. Live actions span independent legacy SQLite files and are not globally atomic; partial success is surfaced. |
| Change/activity history | Not started | No dedicated change trail for edit/include/exclude operations. |
| Duplicate suggestions | Implemented | Non-destructive suggestions and Keep both exist in Record Manager. They do not automatically merge or delete records. |
| Global Activity Centre in History | Implemented | Feed covers all modules without the linked timed-session progress duplicate; it has category, date, search and Include/Exclude filters, module-specific Manager routing and bulk selection. Runtime UI verification remains pending. |
| Sleep Settings exact two-field removal | Implemented | Only the bedtime and wake-up editable inputs were removed; saved values/preferences and other sleep controls remain. Screenshot comparison/device review is pending. |
| Actual-device backup and restore rehearsal | Blocked | Requires the installed app's real data, an externally stored archive, archive re-open/verification, disposable restore and exact row/ID/total parity checks. |
| 0.4.3 phase progression | In progress | Core live-store and History features have been implemented. Room cutover, remaining activity/change trail and physical-device gates remain open. |
| Latest integrated CI verification | Verified (fast CI only) | GitHub Actions run #502 on commit 722428d passed unit tests, debug APK assembly and Android UI-test Kotlin compilation; the debug artifact uploaded successfully (5,008,348 bytes). Emulator runtime tests and signed-release build were skipped by the normal push conditions; no device-level UI result is inferred. |
| Final 0.4.3 release/device verification | In progress | A passing signed candidate build is not a substitute for the remaining emulator/device, data-parity and backup gates. |

---

## 8. CI and build discipline

### CI toolchain maintenance — 28 December 2026

- Updated Gradle from 9.3.1 to 9.9.4, the current supported Gradle release. AGP 9.1.1 requires Gradle 9.3.1 or newer.
- Updated `android-actions/setup-android` from v3 to v4.0.4 (Node 24 runtime).
- Updated `actions/upload-artifact` from v4 to v7.0.2 (Node 24 runtime).
- Retained JDK 17, AGP 9.1.1, sequential Gradle/KSP invocations and the existing debug/release/emulator job gates.
- These are CI toolchain changes only; no application source or database behaviour is changed.
- Revalidate unit tests, debug assembly, Android-test compilation and release signing on the updated toolchain before treating it as verified.

- Keep separate Gradle invocations for Room/KSP-sensitive variant tasks.
- Run unit tests, debug assembly and Android UI-test source compilation on every push and pull request.
- Release assembly/signing runs after fast validation when manually dispatched with `build_release` or when a push to the dedicated work branch includes `[build-release]` in its commit message. Connected emulator tests remain manual-dispatch-only via `run_instrumentation`.
- Ordinary development pushes upload only the debug artifact.
- Do not introduce simultaneous duplicate workflows for the same source change.
- Do not rerun a workflow repeatedly without inspecting the failed task/log and fixing the root cause.
- Before a final signed build, run the relevant local/CI tests once against the exact final commit.
- A green APK build does not mean an emulator UI test or physical-device test ran.

The signed 0.4.2 workflow run #444 is a baseline result, not proof that 0.4.3 features work.

---

## 9. Non-goals and explicit protections

- Do not touch main.
- Do not redesign the four primary destinations.
- Do not add a fifth navigation destination.
- Do not replace the Daymark visual identity.
- Do not add cloud sync, accounts or mandatory network dependencies.
- Do not add background timer services or wake locks for timed sessions.
- Do not replace all record types with an untyped JSON record blob.
- Do not build a parallel database or allow legacy and Room stores to become competing writable sources.
- Do not physically delete records when the user selects Exclude.
- Do not automatically merge/delete suspected duplicate entries.
- Do not promise Redo for a confirmed permanent Undo deletion.
- Do not change any Sleep Settings item other than the two specified target input fields.
- Do not clear or rewrite legacy bedtime/wake preferences as part of that UI-only removal.
- Do not report a backup as restored until post-restore parity and integrity checks pass.
- Do not mark an item Verified without the evidence described in Section 7.

---

## 10. Approval and implementation gate

This blueprint began as a planning deliverable. The user explicitly approved the 0.4.3 scope on 27 December 2026, so implementation is now authorised on the dedicated work branch only. The approval does not waive any data-protection, migration, test or release gate.

Implementation rules:
1. Keep `main` untouched and continue from the verified 0.4.2 source baseline.
2. Follow the ordered phases; do not skip a hard exit gate to reach later UI work.
3. Keep the legacy databases as the live source until the user has an externally stored verified backup, a successful disposable restore/import rehearsal, and exact parity evidence.
4. Do not switch production reads/writes to Room or delete legacy files merely because the shadow import succeeds.
5. Update the evidence ledger honestly. `Implemented` is not `Verified`; unavailable device tests remain pending.
6. Run one build/test cycle against a deliberate, reviewed commit. Do not create repeated CI runs without a source fix.

**Current state: approved for implementation; source changes are underway on the dedicated work branch. Room remains a shadow copy until the external-backup, parity and restore gates pass.**
