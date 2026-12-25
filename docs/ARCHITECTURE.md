# Architecture

## Direction

Daymark is an Android-first, offline-first application. The local database is the source of truth for habits and dated progress logs. Remote services must never be required for basic tracking.

## Current implementation

- `ui/`: Compose application shell, navigation, screens and presentation state.
- `ui/theme/`: botanical colour schemes, Material theme, shape tokens and typography.
- `core/`: habit records, tracking types and pure progress/streak calculations.
- `data/HabitStore.kt`: local `SQLiteOpenHelper` store for habit definitions and individual dated log entries. Database version 3 includes explicit migrations for archived state, sort order, tracking mode, optional goals, weekday schedules and widget presentation preferences.
- `ui/screens/`: Today, habit library, calendar, insights and settings surfaces.

The current store is intentionally a small functional foundation; it is **not Room**. Room, DAO/Flow-based observable repositories and ViewModels are planned before the product grows into reminders, widgets and backup. Avoid claiming Room or full Clean Architecture until those layers exist.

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
