# Changelog

## 0.4.3-dev — Daily-use reliability and record management (in development)

- Added lifecycle-aware elapsed-time refresh. Persisted timestamps remain the source of truth; refresh runs only while the Activity is resumed and while a sleep/timed session is active.
- Serialized active sleep/timed-activity session checks and inserts in SQLite write transactions; added store-reopen persistence instrumentation tests.
- Replaced the fragile timed-activity split write with a durable pending marker and idempotent session-ID-keyed habit-progress reconciliation; added retry and legacy-schema-upgrade instrumentation tests.
- Preserved timed-activity-to-habit-log source links in the Room shadow schema and importer; imports are blocked while a handoff is pending.
- Added instrumentation fixtures for current HabitStore v5 / ActivitySessionStore v2 import-link preservation and for rejecting imports with pending progress handoffs; these compile in CI but still need emulator execution.
- Split CI into fast push/PR validation and independent manual release-signing and emulator checkpoints.
- Updated backup-restore schema allow-lists for HabitStore v5 and ActivitySessionStore v2, with assertions in the restore instrumentation test; kept session date conversion compatible with minSdk 26.
- Added a read-only Global Activity Centre inside History using live legacy-store records, with module, text-search and 7/30/90/365-day/all-time filters.
- Added exact-ID 8-second Undo with confirmation for newly inserted calorie, body-weight and manually added completed sleep records; habit progress retains exact-ID Undo.
- Bounded backup archive/manifest/database/preferences verification and reject unexpected/duplicate ZIP entries and size mismatches.
- Added Activity Centre filter/builder/date-boundary tests, bounded habit-log query tests, and exact-ID wellness deletion tests.
- Updated app version metadata to 0.4.3-dev (versionCode 6) and refreshed architecture, CI and project status documentation.

**Important limitations:** Room remains a shadow migration target, not the live source of truth. Full Record Manager and Include/Exclude are not connected to live navigation until an external verified backup, disposable restore/import rehearsal and exact data parity pass on the installed device. The timed-session handoff is retry-safe in code but still needs emulator execution and physical-device interruption testing. This development build is not yet migration-certified or production-ready.

**Validation:** Consult the GitHub Actions run for this commit. Unit-test success, signed artifact upload and device-level test execution must be reported separately.

## 0.4.0 — Flexible tracking and expressive refinement (development build)
- Added reusable check-in, counter, amount, timed-session and measurement tracking modes.
- Added optional goals, weekday schedules, daily-goal participation, three card layouts and four progress displays per habit, with a SQLite v2→v3 migration.
- Added expandable habit-editor sections, Water/Steps/Workout/Reading starter templates, a searchable symbol picker and horizontally swipe-selectable quick-add values.
- Added offline timed activity sessions for session-mode habits; saved session duration contributes to daily history.
- Refined Sleep & Rest with an 8 PM–8 AM accounting window, configurable sleep/nap goals, wake-date attribution, editable/deletable history and invalid zero-duration cleanup.
- Added offline manual calorie and body-weight entries, optional calorie target, and daily/weekly/monthly weight cadence with weekly/monthly summaries.
- Added scheduled-goal-aware History percentages, 7/30-day Insights comparisons, schedule-aware streaks and no-data states.
- Added temporary appreciation messages, rounded navigation, destination transitions and reduced-motion-aware celebration visibility.
- Added app back-stack handling and reduced completed-card layout shifts.

**Validation:** CI is running for this development branch. This is not yet a verified release or a physical-device-tested build.


## 0.1.0 — Foundation prototype
- Initial Daymark Android project structure.
- Botanical Material 3 visual foundation.
- Today dashboard and progress ring.
- Sample habit cards with completion toggles.
- Create-habit dialog.
- Habits, Calendar, Insights and Settings destinations.
- Light and dark appearance switch.
- Initial Android GitHub Actions build workflow.
- Unit tests for shared progress calculations.

**Known limitation:** habit data is currently in-memory and the calendar/insights contain preview data. Persistent storage and real historical analytics are not implemented yet.
