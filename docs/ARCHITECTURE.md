# Architecture

## Direction

Daymark is an Android-first, offline-first application. The four existing local SQLite stores plus SharedPreferences currently provide the live source of truth for structured records and app preferences. Remote services must never be required for basic tracking.

## Current implementation

- `ui/`: Compose application shell, four primary destinations, secondary routes, screens and presentation state.
- `ui/theme/`: Material 3 Expressive colour, typography, shape, density, motion and Theme Studio settings.
- `core/`: habit records, tracking types, sleep accounting and pure progress/streak calculations.
- `data/HabitStore.kt`: live `SQLiteOpenHelper` for habits and dated progress logs (`daymark.db`, schema v6).
- `data/SleepStore.kt`: live sleep/nap sessions (`daymark_sleep.db`, schema v4).
- `data/ActivitySessionStore.kt`: live timed activity sessions (`daymark_activity_sessions.db`, schema v3).
- `data/WellnessStore.kt`: live calorie and body-weight entries (`daymark_wellness.db`, schema v2).
- SharedPreferences: live appearance, sleep-goal and Insights preferences.
- `data/LegacyBackupManager.kt` and `LegacyRestoreManager.kt`: verified backup export, restore preview/apply, rollback protection and bounded archive/entry validation.
- `data/room/`: Room entities, DAOs, schema migrations, legacy importer, typed record lifecycle and repository. This is currently the `daymark_room_shadow.db` migration target, not the live source of truth.
- `data/LegacyRecordManagerRepository.kt`: typed live adapter over the four legacy stores for Record Manager operations.
- `ui/screens/ActivityCentreScreen.kt`: global chronological History feed with category/date/search/Include-Exclude filters, exact linked-session de-duplication, module-specific Record Manager routing and scoped bulk actions. Record management currently targets the live legacy stores; Room remains disconnected from normal app reads/writes.
- `MainActivity.kt` and `ui/DaymarkApp.kt`: lifecycle-aware elapsed-time refresh. Active session timestamps persist in SQLite; no background timer service is used.

**Important persistence boundary:** the four legacy SQLite stores plus SharedPreferences remain authoritative for the running application. The Settings migration rehearsal imports into a disposable in-memory Room database after backup verification; it does not switch writes or make the persistent Room shadow database authoritative. Do not wire UI reads/writes to the shadow database or delete/rename legacy files before the external backup, disposable restore/import rehearsal and exact data-parity gate pass on the installed device.

The Room layer already contains an atomic completion lifecycle for timed sessions and linked progress, but live timed-activity completion still writes to the activity and habit legacy databases separately. This crash window remains an explicit 0.4.3 blocker until a verified canonical-store cutover.

## Target boundaries

- `core/`: pure domain models, measurement rules, schedule evaluation, streaks and use cases.
- `data/`: Room entities, DAOs, migrations, repository implementations, JSON backup and export.
- `ui/`: navigation, screen state, components and accessible interaction patterns.
- `ui/theme/`: colour, typography, shape, density and motion tokens, plus persisted Style settings.
- `widgets/`: Glance widget presentation and action adapters.
- `notifications/`: reminder scheduling, receivers, actions and reboot rescheduling.
- `backup/`: versioned export/import, validation and optional Drive AppData integration.

## Data rules

- A habit definition is separate from its dated progress records.
- Each log uses a stable identity, habit ID and local date.
- Editing a habit definition must not erase its dated logs.
- Archiving preserves the habit and all history.
- Permanent deletion explicitly removes the habit and its associated data.
- Future schedule rules are evaluated against the habit's intended local calendar, not a naive consecutive-day counter.
- Skipped, rest-day, missed, partial and completed states remain distinct.
- Historical edits recalculate derived analytics.
- Streaks, goal journeys and habit strength are derived values, not the only persisted source of truth.

## Cloud boundaries

Google sign-in and Google Drive access are separate user decisions. Drive backup is snapshot-based. Multi-device synchronization is a later capability with explicit change tracking, deletion markers and conflict resolution.

## Reliability

Database migration tests, transactional deletes/restores, backup checksums, restore validation, time-zone tests, schedule edge-case tests, accessibility tests and physical-device review are required before a stable release.

## 0.4 tracking and wellness additions

- `core/TrackingModels.kt` contains reusable tracking modes, daily goal eligibility, widget/progress styles, measurement cadence, unit compatibility helpers, the symbol catalogue and appreciation content.
- `data/ActivitySessionStore.kt` stores reusable timed sessions for Reading, Walking, Workout, Study and other custom activities. It permits one active session per habit and rejects completed sessions shorter than one minute.
- `data/WellnessStore.kt` stores manual calorie-intake entries and body-weight measurements locally.
- `data/SleepStore.kt` uses database version 2 and removes completed invalid zero/negative-duration rows during upgrade. Sleep history supports correction and deletion.
- Daily goal completion is derived only from unarchived habits with an enabled goal, explicit daily-goal participation and a schedule matching the selected date. Long-term habit history is separate.
- The body-weight cadence selector updates a current-period entry rather than accumulating duplicate entries for the same daily, weekly or monthly period.
- Core tracking remains offline-first; no remote nutrition API or automatic sensor collection is required.
