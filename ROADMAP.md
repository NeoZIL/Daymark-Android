# Daymark — Product Roadmap

**Current milestone:** M2 — Habit management and complete lifecycle  
**Current version:** 0.2.0 — early functional foundation

The detailed product requirements, individual micro-features, interaction definitions and acceptance criteria live in [docs/PRODUCT_BLUEPRINT.md](docs/PRODUCT_BLUEPRINT.md).

## M0 — Project and product foundation
- [x] Public GitHub repository and GNU GPL-3.0-only licence.
- [x] Kotlin / Jetpack Compose / Material 3 project.
- [x] CI builds debug and release APKs.
- [x] Reduce unused icon payload and measure APK size.
- [x] Research multiple independent habit tracker references.
- [x] Define Daymark's own feature and interaction blueprint.

## M1 — Functional tracking foundation
- [x] Check-in, count and measurable-amount domain models.
- [x] Local SQLite habit and dated log persistence.
- [x] Quick-add and custom amount logging.
- [x] Undo latest log entry.
- [x] Monthly calendar driven by persisted activity.
- [x] Starter insights derived from saved history.
- [x] Unit tests for measurable goals, completion and streak calculations.
- [ ] Add standard Gradle Wrapper.
- [ ] Add database migration/instrumentation tests and app UI tests.
- [ ] Verify the UI on a physical Android device.

## M2 — Habit management (current)
- [ ] Shared Create / Edit habit form.
- [ ] Open individual habit detail page.
- [ ] Active / Archived habit library.
- [ ] Edit title, category, tracking type, unit, target, quick-add steps, icon and colour.
- [ ] Archive without removing history.
- [ ] Restore archived habits.
- [ ] Permanently delete with explicit confirmation and cascade handling.
- [ ] Reorder and filter active habits.
- [ ] Add undo-safe management feedback.

## M3 — History and schedule engine
- [ ] Selected-day log editor and past-day backfill.
- [ ] Per-day notes and journal.
- [ ] Daily, selected weekdays, N-per-week and interval schedules.
- [ ] Done, partial, skipped, rest and missed outcomes.
- [ ] Schedule-aware streak and habit-strength score.
- [ ] Count-up journey goals, head-start and finish-date estimates.
- [ ] 7 / 30 / 90 / 365-day statistics and month recaps.

## M4 — Additional tracking experiences
- [ ] Duration habit timer with pause / resume and recovery.
- [ ] Avoid / quit habit and days-free counter.
- [ ] Flexible decimal/custom units and increment presets.
- [ ] Habit milestones.
- [ ] Sealed future-self letters with Android Keystore encryption.
- [ ] Optional Today Tasks, separate from habit analytics.

## M5 — Design and personalisation
- [ ] Full Material 3 Expressive component and motion system.
- [ ] Day / Week / Grid views.
- [ ] System / Light / Dark theme.
- [ ] Theme seed colours, per-habit colours, type and card density controls.
- [ ] Responsive list / compact layouts.
- [ ] Accessibility, TalkBack, font scale and reduced-motion QA.

## M6 — Reminders and widgets
- [ ] Per-habit reminder scheduling and multiple reminder times.
- [ ] Quiet hours and notification actions.
- [ ] Reboot rescheduling and permission-denied handling.
- [ ] Glance Today / single-habit / checklist / weekly widgets.
- [ ] Widget resizing, configuration and direct logging.

## M7 — Portability and release
- [ ] Versioned JSON export/import.
- [ ] CSV export.
- [ ] Restore preview, transactional restore and pre-restore snapshot.
- [ ] Optional Google Drive appDataFolder backup.
- [ ] Database, UI, widget, notification and backup tests.
- [ ] Release signing via protected CI secrets.
- [ ] Physical-device performance, battery, accessibility and privacy review.

## Later
- [ ] Multi-device sync with conflict resolution, after backup is stable.
- [ ] Health Connect and Wear OS integrations.

## Definition of done

A feature is not complete when only its screen exists. It must persist correctly, handle empty/loading/error states, support editing and recovery where appropriate, expose accessible controls, have tests for its domain behaviour and pass the debug and release CI build.
