# Daymark product blueprint — multi-reference specification

**Revision:** 1.4  
**Research date:** 26 December 2026  
**Status:** Product requirements are established. The 0.4.2 reliability and colour-refinement blueprint is historical predecessor scope. Current 0.4.3 implementation is active on `work/daymark-0.4.3-daily-use-record-management`; its dedicated implementation blueprint governs phase order, data-protection gates and evidence status.

Daymark is an original Android habit and personal-progress product. No single reference app is the base. The uploaded videos, Habitual, Loop, Asusual, Kadam, Streak, Tsuzuku and Habitized are independent references for selected interactions, feature behaviours and design patterns.

## 1. Product principles

1. **A real tracker, not a checklist:** habits have a tracking type, target, schedule, dated logs, history and lifecycle.
2. **Progress without punishment:** missed days do not delete previous achievements; skip, rest and missed are separate outcomes.
3. **Local-first:** no account is required for any core workflow; Room is the source of truth; backup is opt-in.
4. **One habit, one clear interaction:** check-ins, counts, amounts, duration and quitting habits each have a tailored control.
5. **Material 3 Expressive, consistently:** use real M3 components, semantic colour roles, expressive typography, adaptive shapes, transitions and accessible touch targets. Avoid arbitrary card stacking and oversized rounded rectangles on every surface.
6. **Customisable, coherent:** users can personalise theme and each habit, while system spacing and accessibility remain consistent.
7. **Never hide destructive behaviour:** edit, archive, restore and permanent delete are always discoverable; deletion requires an explicit confirmation.
8. **No fake analytics:** every statistic must be traceable to persisted events and a clearly defined date range.

## 2. Main navigation and information architecture

### 2.1 Today
- Date header and a day/week/grid view selector.
- Large, animated dotted daily-completion indicator with a distinct 100% “Daily goal reached” state.
- A “Today’s Progress” section with completed-goal count and a compact progress bar.
- A vertically scrolling, responsive two-column habit grid. Each card keeps its type-specific controls and stable per-habit styling. Per-habit width and height settings determine whether a card occupies a half-width or full-width grid row and one or two grid-height units. This habit grid is separate from the horizontal pager used to move between the four primary app destinations.
- Each habit can choose its card density and dimensions independently: 1 or 2 rows and 1 or 2 content columns. These values persist with the habit, and the Today pager animates its card height when a different habit page is selected.
- The daily progress indicator is segmented by scheduled habit and the optional Sleep goal. Each segment represents actual partial progress; the row below exposes each contribution's percentage instead of treating every incomplete habit as zero.
- Habit editing offers a wider adaptive dialog, icon-only symbol chips with accessible names, and an expanded set of Material-friendly accent/container colour pairs.
- A prominent Sleep & Rest module near daily progress. Its two timestamp metrics are displayed chronologically: “Slept yesterday” (previous night's start time/date) first, then “Wake-up” (today's wake time/date). Keep both labels and their meanings unchanged. Retain the separate “Last night” duration summary and recent dated history.
- The primary Sleep & Rest action is state-dependent: show “Start sleep / nap” when there is no active session and “Wake up & save” during an active session. Both use a small, compact tonal capsule around the icon and label, with matching height, padding and typography. They are not full-width pill buttons. “Add past sleep” remains a quieter text action.
- Tapping the body of a configurable dashboard tile opens its expanded detail view. Its top-right settings icon opens that same expanded view directly at the settings section. Tapping the main tile body and its settings icon must not create two different configuration experiences. Embedded quick actions remain independently tappable and must not accidentally open the expanded view.
- The expanded Sleep & Rest view contains the complete sleep experience: sleep and nap summaries, active-session controls, goals, bedtime/wake-up preferences, daily-goal participation, card density, and complete recent history. The compact Today card remains a summary rather than carrying every control.
- Move sleep-history session management actions (Edit session and Delete session, currently exposed by the row's three-dot popup) into the expanded Sleep & Rest experience, within the relevant history/session details. Do not show an overlapping popup from the compact Today card. Keep deletion confirmation and safe recovery behaviour.
- Apply the same interaction pattern to configurable habit tiles: tap the tile body to open its expanded feature/detail view; tap the top-right settings icon to open that same expanded view at settings. Keep quick-add/check-in controls direct and independent.
- Core reference modules: Steps (count/progress graph), Water (amount/quick-adds), Workout (check-in), and Sleep (timestamped sleep/rest sessions).
- Optional Today's Tasks section, independent of recurring habits.
- Empty state with a clear create action.
- A compact bottom navigation for Today, Habits, Calendar and Insights; settings live in a top-level settings entry.

### 2.2 Habits
- Active and Archived segments.
- Search, category filters, reorder, list/compact presentation.
- Habit row overflow: Open, Edit, Archive/Restore, Delete.
- Archive is reversible and retains all logs. Permanent delete is separate, confirmation-protected and removes the associated data.
- Bulk selection can be considered after single-habit actions are reliable.

### 2.3 Habit detail
- Identity header with per-habit emoji/icon, colour, type and schedule.
- Today's log action adapted to tracking type.
- Current value / target, daily completion state and goal journey.
- Current and best schedule-aware streak, days completed, consistency and total accumulated amount/time.
- Date range selector and per-habit activity grid with explicit legend.
- Tap a date to see entries; edit/backfill a log and attach a note.
- Edit, archive, restore and delete actions reachable from the detail page.

### 2.4 Calendar
- Monthly calendar, month navigation and selectable date.
- Each day cell reflects actual saved completion, partial progress, skip/rest or no record; colour is never the only signal.
- Selected-day panel lists each active habit and its recorded amount/outcome.
- Past logs can be edited with a visible historical-date label.
- Calendar never fabricates activity for days before a habit was created or on unscheduled days.

### 2.5 Insights
- Global ranges: 7, 30, 90 and 365 days.
- Total completed days, consistency, current/best streak, accumulated count/amount/time.
- Per-habit trends, weekday patterns, most consistent habit and monthly recap.
- Include skipped/rest days transparently in chart legends and metric definitions.
- Every chart is queried from the same event history as habit details.

### 2.6 Settings
- Appearance: System / Light / Dark; theme seed colour; font choice; card density; corner style; icon style; spacing preset.
- Week start, date format, units and optional haptics.
- Reminder behaviour and quiet hours.
- Data export/import, backup/restore, privacy and app information.

## 3. Habit engine — types and their micro-features

### 3.1 Check-in habit
- One successful log per scheduled day.
- Tap toggles outcome; repeated taps must not create duplicate completions.
- Optional note, skip or rest outcome.
- Examples: meditate, take a walk, read.

### 3.2 Count habit
- Target is a positive integer and unit is editable (times, pages, reps, glasses).
- Quick-add chips/buttons (for example +1, +2, +5).
- Custom numeric entry, decrement/undo, daily total and progress ring/bar.
- Allow over-target values and display the exact total; cap visual progress at 100%.
- Examples: 8 glasses, 20 pages, 30 push-ups.

### 3.3 Amount habit
- Target and entries use the same canonical unit; display conversion is presentation only (e.g. 2,000 ml may display as 2 L).
- User configures step sizes; provide suggested presets and custom amount entry.
- Amount precision is configurable (integer ml, decimal hours, km, kg, currency etc.).
- Support decimal values for units that need them.
- Never mix goal units and increment units silently.
- Examples: 2 L water, 5 km run, 30 min reading.

### 3.4 Duration habit
- Start, pause, resume, cancel and finish.
- Measure elapsed duration with a monotonic clock; don't rely on a wall-clock timer for elapsed time.
- Save a session record with started/ended/duration and optional note.
- A process death or reboot must not fabricate elapsed time. Recover a running session safely.
- Examples: read 30 minutes, study 90 minutes.

### 3.5 Quit / avoid habit
- Configured behaviour is a deliberate daily check-in or a positive "days free" counter.
- A clean day increments cumulative days; a slip is logged separately and never erases old successful days.
- Show last slip date, current run, total successful days and user-defined goal.
- Optional private urge/slip note; avoid guilt language.
- Reminders are check-ins, not repeated alarm spam.
- Examples: no smoking, avoid late-night scrolling.

### 3.6 Schedule and outcomes
- Every day, selected weekdays, X times per week, custom interval.
- Store the schedule rule and the user's week-start preference.
- Outcomes: Done, Partial, Skipped, Rest and Missed/Open.
- Non-scheduled days do not break streaks; user-selected skips are excluded according to the metric definition; past scheduled days with no log count as missed.
- Schedule edits apply prospectively by default; an explicit historical recalculation option must preview affected dates.

## 4. Goals and motivation

### 4.1 Count-up journeys (Habitual-inspired)
- A journey goal is a target number of successful days or target quantity.
- Store successful units already earned; a missed day never removes earned progress.
- Display head start, current progress, remaining amount and earliest projected finish date.
- The projected finish date must move when future scheduled days are missed; completed history never gets subtracted.
- Journey goal is separate from a daily target. A habit may have an 8-glass daily target and a 30-successful-day journey.
- Allow pause, edit target and archive without destroying progress.

### 4.2 Milestones
- Milestones at configurable progress thresholds.
- Small celebration/haptic feedback; respect Android Reduce Motion and haptics settings.
- Do not use guilt, streak-loss panic or manipulative notifications.

### 4.3 Letter to future self (Habitual-inspired)
- Optional private letter linked to a journey goal.
- Compose/edit while sealed; open only after the selected goal is reached.
- Store encrypted using an Android Keystore-backed key; do not expose plaintext in backups or logs.
- Allow deletion at any time. Explain clearly that uninstalling or losing device keys can make local-only sealed content unrecoverable unless an encrypted export is deliberately supported.
- Voice input is an optional input method, never required.

## 5. Detail interactions

### 5.1 Logging
- Single tap for check-in; repeated tap for count increment.
- Amount sheet with quick-add chips, stepper and custom numeric input.
- Long-press may open a detail/log sheet, but every feature must remain discoverable to TalkBack and keyboard users.
- Undo bar after a log; provide edit-log access for older entries.
- Haptic feedback is subtle and optional.

### 5.2 Notes and journal
- Note can attach to any habit/date and to a general daily journal.
- Support edit, delete and autosave/error feedback.
- Optional voice-to-text through Android speech input; disclose that speech service availability is device-dependent and never claim offline transcription unless verified.

### 5.3 Today's Tasks
- Lightweight one-time checklist separate from recurring habits.
- Overdue tasks are carried forward only if the user enables it.
- Completed tasks are dated; task deletion and undo are supported.
- Tasks never inflate habit streaks or habit analytics.

### 5.4 Gestures and undo
- Swipe actions may complete or skip; gestures must have equivalent visible menu/button actions.
- Archive/delete actions have snackbar undo where feasible.
- Permanent deletion should be undoable for a short period only when the deleted record and child rows are safely retained in a transaction-backed pending-delete snapshot.

## 6. Style direction

### 6.1 Product identity
- Daymark's own expressive identity: cobalt and periwinkle as core accents, supported by rose, warm amber and calm neutral surfaces, with distinct per-habit colour accents.
- Avoid copying Habitual's exact palette, typography or screen composition.
- Use 12 or more accessible theme seeds as a user-selectable feature later.
- Support dynamic colour on Android 12+ as an optional mode, but preserve readable semantic colours and stable per-habit colours.

### 6.2 Material 3 Expressive implementation
- Base screen layout on M3 Scaffold, NavigationBar, TopAppBar, Card, ListItem, SegmentedButton, FilterChip, ModalBottomSheet, DatePicker, TimePicker and Snackbar as appropriate.
- Use M3 semantic container and content colour pairs, not hard-coded local foreground/background guesses.
- Centralise spacing, type scale, shape tokens, elevations and motion specs.
- Use a few intentional card elevations/surface tones; avoid nesting surfaces unnecessarily.
- Make primary actions visually obvious; secondary actions stay quieter.
- Habit colour is an accent, not a full-card background by default.
- Use subtle animated progress fills/rings and state transitions, never animation for every element.
- Respect font scaling, screen width, touch target size, contrast and reduced motion.

### 6.3 Presentation modes
- Today: Day, Week and Grid/compact modes.
- Habits library: comfortable and compact list.
- Stats: chart / calendar switch.
- Theme: System, Light and Dark, plus accent selection.

## 7. Reminders, widgets and data

### 7.1 Reminders
- Per-habit reminder time, optional multiple times and selected days.
- Do not remind on unscheduled days or after a goal is reached.
- Quiet hours and global reminder switch.
- Schedule with AlarmManager for user-visible exact timing when justified; use WorkManager for housekeeping/backups, not precision reminders.
- Handle notification permission denial and reboot rescheduling.

### 7.2 Widgets
- Today overview with progress.
- Single habit with direct + / complete action.
- Multi-habit checklist.
- Week streak / heatmap and compact stats.
- Glance widgets must read the persisted data layer; widget actions write back through a supported receiver/worker and refresh the app.
- Resizable, previewable and configurable.

### 7.3 Data and backup
- Room source of truth with explicit database migrations.
- Dated event/log rows; no boolean-only completion state.
- Export/import as a versioned JSON archive; CSV export for analysis.
- Validate archive and preview restore before committing.
- Restore transactionally, with pre-restore backup and rollback on failure.
- Optional Google Drive appDataFolder backup after local reliability. Backup is not cross-device sync.
- Never require an account to track habits.

## 8. Lifecycle and management acceptance

A habit is not complete as a product feature until it supports:
- Create.
- Open detail.
- Edit every user-configurable property.
- Reorder.
- Archive.
- View archived.
- Restore.
- Permanently delete with explicit confirmation.
- Preserve historical records when edited; deleting requires clear warning.
- Test process-death persistence and database migration.

## 9. Delivery plan and implementation gates

### Phase A — Product baseline and management
1. Publish this blueprint.
2. Update README, roadmap and app version/status.
3. Add active/archived state with migration.
4. Add update, archive, restore and permanent delete in repository.
5. Replace create-only dialog with a shared create/edit form.
6. Add Active / Archived library filters and per-row overflow actions.
7. Add confirmation and undo-safe patterns.
8. Run unit tests and debug/release CI; verify a physical device.

**Exit criteria:** a user can create, edit, archive, restore and delete a habit; data survives process death; no existing log is silently discarded by editing or archiving.

### Phase B — Habit detail and genuine history
1. Individual habit detail page.
2. Calendar grid and selected-day editor.
3. Notes per habit/date.
4. Current and best schedule-aware streak.
5. Defined consistency and count-up journey goal calculations.
6. Add tests for month/year boundaries, leap days, schedule changes and time zones.

**Exit criteria:** every date cell and statistic can be traced back to persisted entries.

### Phase C — Habit type expansion
1. Canonical units and decimal amount values.
2. Count/amount step presets, custom increments and custom decrement.
3. Duration timer with pause/recovery.
4. Avoid/quit habit and positive-days counter.
5. Flexible weekly / interval schedules and outcome states.

**Exit criteria:** each habit type has dedicated UI and domain tests, not just a renamed checkbox.

### Phase D — Habitual-inspired personal motivation
1. Count-up journey goals with head start and finish-date estimate.
2. Milestones.
3. Private sealed future-self letter, encrypted locally.
4. Daily tasks and journal.
5. Day / Week / Grid modes.

**Exit criteria:** goal maths is tested, encrypted letters remain sealed until unlock, and tasks remain separate from habit stats.

### Phase E — Expression, reminders and widgets
1. Full theme controls for colour, type, shapes, density and icons.
2. M3 Expressive motion and responsive layouts.
3. Local reminders, quiet hours and notification actions.
4. Glance widgets with direct logging actions.
5. TalkBack, font scale, reduced motion and haptics QA.

**Exit criteria:** accessible, consistent and verified on narrow and large screens in light/dark modes.

### Phase F — Backup and release quality
1. Versioned JSON export/import and CSV export.
2. Transactional restore and pre-restore snapshot.
3. Optional Drive backup.
4. Database and UI tests, migration tests, signed release CI.
5. APK size, startup, battery and privacy review.

**Exit criteria:** a clean release build, reproducible backup/restore and no core-flow regressions.

## 10. Reference research and licence notes

The following are feature and visual research references, not a requirement to copy their code:

- [Habitual](https://usehabitual.com/) — tap-to-log, count/timed/quit habits, count-up goals, head start, earliest finish date, sealed future-self letters, per-day notes, day/week/grid views, styles, tasks, reminders, widgets and file portability.
- [Loop Habit Tracker](https://github.com/iSoron/uhabits) — GPL-3.0; flexible schedules, habit strength, reminders, widgets and data export.
- [Asusual](https://github.com/nisabmohd/asusual) — GPL-3.0; Compose log sheet, done/partial/skip, swipe and undo, notes, reminders/alarms, widgets and heatmap.
- [Streak](https://github.com/InlitX/streak) — GPL-3.0; count, avoid and amount habits, custom schedules, notes, backfill and richer activity grids.
- [Kadam](https://github.com/xitas/kadam) — MIT; measurable habits, +/− interactions, undo, backfill, themes, backup and 7/30/90-day analytics.
- [Tsuzuku](https://github.com/agupta07505/Tsuzuku) — MIT; Kotlin/Compose, Room, focus and offline-first patterns.
- [Habitized](https://github.com/codewithdipesh/Habitized) — GPL-3.0; Kotlin/Compose, Room, amount/count/duration, goals, alarms and backup.
- [Habit Tracker M3E](https://github.com/smartworldarafath/Habit-Tracker-M3E) — GPL-3.0; expressive visual language and widget ideas.
- [habiTro](https://github.com/Arifcy7/HabiTro) — no public SPDX licence metadata found during this review; feature-architecture research only, do not copy code/assets unless a clear licence is added.

Any future code reuse requires a fresh review of the exact file's copyright, licence and dependency notices. No third-party source code or artwork is copied as part of this blueprint.


## 0.4 visual and tile-interaction refinement addendum

### Compact actions and expanded dashboard tiles
- Start sleep / nap and Wake up & save use compact tonal action capsules with identical dimensions and icon/label alignment. They are intentionally smaller than the Sleep & Rest card and are not full-width pill buttons.
- Add past sleep remains a secondary text action.
- Configurable dashboard tiles use one consistent expanded-view pattern. Tapping the tile body opens its expanded detail view; tapping the settings icon in the tile's upper-right corner opens that same expanded view focused on settings. Do not create a separate, competing settings dialog for the same tile.
- Preserve direct interactions inside the tile: quick-add, check-in, start/stop session and other primary controls must continue to execute their own actions without triggering tile expansion.
- The expanded Sleep & Rest view contains all sleep features and settings. Edit/Delete actions for saved sleep sessions live with the relevant session details in this expanded view, rather than in a three-dot popup overlaying the compact Today card.
- The expanded habit-tile view similarly exposes that habit's complete feature set, progress/history and configuration. Keep the compact dashboard tile uncluttered.
- Expansion should use an appropriate adaptive M3 detail surface or destination for the content; it does not require every expanded tile to be a pill, dialog, or bottom sheet.

## 0.4 development blueprint — flexible personal tracking

**Status:** Development branch `feature/daymark-0.4-foundation`, based on the 0.3.0 visual foundation. This is a development scope description, not a claim that every planned interaction is complete.

### Product behaviour
- Keep Today uncluttered. Long-press a widget for quick editing; full configuration lives in expandable sections in the habit editor.
- Tracking modes are check-in, counter, amount, timed session and measurement. Sleep, Reading, Walking, Workout, Studying and Meditation can share timed-session tracking.
- Goals are optional. Weekday schedules and participation in daily-goal completion are user-controlled. Daily completion and long-term consistency/streaks remain distinct.
- Widget layout (Expressive, Compact, Minimal) and progress style (dotted ring, bar, number, battery) are independent choices.
- Amount units can be custom. Only recognised compatible units are converted; custom labels stay unchanged.
- A searchable, categorised symbol catalogue offers roughly 90 curated choices.

### Health modules
- Sleep records actual start/end timestamps. Night-sleep progress counts overlap with the local 20:00–08:00 window and attributes completed overnight sessions to their wake date. The default duration goal is 8 hours and can be disabled; nap, bedtime and wake-time targets are independently optional.
- Water supports configurable quick-add values. Steps and Workout have starter templates; custom timed activities share the session engine.
- Calories are manually logged as dated kcal entries with an optional daily target. Insights shows a 7-day daily intake visualisation and a date-annotated recent-entry table. No food-recognition or nutrition-database service is implied.
- Body weight supports kg/lb, one saved measurement per calendar date, and an Insights display range of 7, 30 or 90 days. The range changes only the visible trend/table, never the recording cadence. Show the measurement date, value and change from the previous reading; do not imply that a gain or loss is inherently good or bad. No forced target weight.

### Freestyle timed tracking
- Session habits may enable Freestyle time tracking in the habit editor. Freestyle records actual elapsed time and dated start/stop sessions without a daily duration target.
- Freestyle sessions do not contribute a fabricated percentage or to the daily-goal denominator. The Today tile shows elapsed time and the accumulated time total; habit detail shows a dated session history.
- Existing goal-based timed sessions remain available. Switching a session habit to freestyle must not erase saved session history.

### History, Insights and interaction
- History shows date-level completion percentages and per-habit records. The daily-goal denominator contains only scheduled, goal-enabled habits explicitly opted into daily completion.
- Insights compares 7- and 30-day periods and shows schedule-aware streaks, active days, habit trends and optional health summaries. Missing data remains missing.
- Appreciation messages/effects are selected on genuine completion transitions and shown briefly without blocking further interaction. Motion follows system animation preferences.
- Material 3 Expressive transitions are used for destination changes, navigation selection, cards, progress and completion feedback. Avoid layout jumps and excessive simultaneous motion.
- Back handling dismisses overlays first, then navigates through in-app destinations. Root follows normal Android back behaviour.

### Data and validation
- Preserve existing habit and log records through SQLite migrations.
- Derive History and Insights from saved records rather than maintaining separate totals.
- Reject duplicate active timed sessions and completed sessions shorter than one minute.
- Validate migrations, goal math, night-window overlap, unit conversion, schedule-aware streaks, back navigation and build variants in CI. Physical-device visual/gesture testing remains a separate release gate.


## 0.4.1 approved interaction and presentation refinement

The approved implementation details, source baseline, navigation contract, layout mappings, acceptance tests, regression requirements and evidence-based status ledger are maintained in [Implementation Blueprint 0.4.1](IMPLEMENTATION_BLUEPRINT_0.4.1.md).

This addendum resolves the previous swipe wording:
- Horizontal swiping applies to the four primary destinations only: Today, Habits, History and Insights, in that finite order. It does not wrap at either end.
- The Today habit collection remains a vertically scrolling responsive two-column grid. It is not a full-width horizontally swipeable habit deck.
- The dock and pager share one selected-destination state. Nested horizontal controls retain their own gesture handling.
- Habit card geometry, Expressive/Compact/Minimal presentation and progress display remain independent choices.
- Sleep Compact/Comfortable is a persisted, meaningful density preference with a live preview. Existing preference values remain compatible.
- The 0.4.1 work is approved planning scope; no item is considered implemented or verified until the required tests, builds and device checks pass.


## 0.4.2 daily-use reliability and personal colour refinement

The complete source audit, current database inventory, legacy migration procedure, durable-write contract, backup/restore format, failure handling, Settings interaction correction, RGB/HSV/HEX/Alpha colour-picker specification, acceptance tests and implementation gates are defined in [Implementation Blueprint 0.4.2](IMPLEMENTATION_BLUEPRINT_0.4.2.md).

This addendum makes the following product requirements explicit:
- Room is the canonical source of truth for all structured user records. Existing SQLite files are legacy data sources that must be imported safely, not discarded.
- Habit logs, sleep sessions, activity sessions and wellness entries must be committed through observable repository results. Multi-table actions must be atomic and retry-safe.
- A complete versioned user export and verified restore are required before database migration or destructive changes.
- Backups include user records, appearance/preferences and named custom palettes. A backup is reported successful only after it is fully written and verified.
- Settings section-header feedback must be bounded by the intended rounded shape.
- Custom palette editing supports synchronized RGB, HSV, HEX and alpha inputs with a real-time preview.
- Historical approval gate: 0.4.2 implementation was not authorised until its dedicated blueprint was approved. The current 0.4.3 execution gate is governed by `IMPLEMENTATION_BLUEPRINT_0.4.3.md`.
