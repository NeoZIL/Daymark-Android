# Changelog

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
