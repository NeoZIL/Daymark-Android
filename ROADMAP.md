# Daymark — Product Roadmap

**Current milestone:** M3 — Expressive Today dashboard and tracking experiences  
**Current version:** 0.4.0 — development build; 0.4.1 interaction refinement approved for planning, not yet implemented or released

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

## M2 — Habit management (foundation delivered; remaining work listed below)
- [x] Shared Create / Edit habit form.
- [x] Open individual habit detail page.
- [x] Active / Archived habit library.
- [x] Edit title, category, tracking type, unit, target, quick-add steps, icon and colour.
- [x] Archive without removing history.
- [x] Restore archived habits.
- [x] Permanently delete with explicit confirmation and cascade handling.
- [ ] Reorder and filter active habits.
- [ ] Add undo-safe management feedback.

## M3 — Expressive Today foundation (current)
- [x] Material 3 Expressive theme, official expressive motion scheme and new cobalt/periwinkle palette.
- [x] Dotted daily completion indicator and explicit daily-goal-reached state.
- [x] Daily progress summary and compact two-column habit tiles.
- [x] Timestamped Sleep & Rest check-in, wake-up, night/nap classification and saved history.
- [ ] Steps, Water and Workout starter modules with dedicated presets.
- [ ] Day / Week / Grid views and customisable widget styles.

## M4 — History and schedule engine
- [ ] Selected-day log editor and past-day backfill.
- [ ] Per-day notes and journal.
- [ ] Daily, selected weekdays, N-per-week and interval schedules.
- [ ] Done, partial, skipped, rest and missed outcomes.
- [ ] Schedule-aware streak and habit-strength score.
- [ ] Count-up journey goals, head-start and finish-date estimates.
- [ ] 7 / 30 / 90 / 365-day statistics and month recaps.

## M5 — Additional tracking experiences
- [ ] Duration habit timer with pause / resume and recovery.
- [ ] Avoid / quit habit and days-free counter.
- [ ] Flexible decimal/custom units and increment presets.
- [ ] Habit milestones.
- [ ] Sealed future-self letters with Android Keystore encryption.
- [ ] Optional Today Tasks, separate from habit analytics.

## M6 — Design and personalisation
- [x] Material 3 Expressive component and motion foundation.
- [ ] Day / Week / Grid views.
- [x] System / Light / Dark theme.
- [ ] Theme seed colours, per-habit colours, type and card density controls.
- [ ] Responsive list / compact layouts.
- [ ] Accessibility, TalkBack, font scale and reduced-motion QA.

## M7 — Reminders and widgets
- [ ] Per-habit reminder scheduling and multiple reminder times.
- [ ] Quiet hours and notification actions.
- [ ] Reboot rescheduling and permission-denied handling.
- [ ] Glance Today / single-habit / checklist / weekly widgets.
- [ ] Widget resizing, configuration and direct logging.

## M8 — Portability and release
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


## 0.4.1 — Approved interaction and expressive UI refinement

**Execution specification:** [docs/IMPLEMENTATION_BLUEPRINT_0.4.1.md](docs/IMPLEMENTATION_BLUEPRINT_0.4.1.md)  
**Baseline:** `fix/daymark-0.4-layout-sleep-insights` at `ed405e6`  
**Planning branch:** `plan/daymark-0.4.1-expressive-interaction-refinement`

The following items are approved but remain **Not started** until source implementation begins.

### Phase 0 — Baseline and regression guard
- [x] Inspect the 0.4 source, current blueprint, design system and roadmap.
- [x] Record the exact source baseline and preserve `main`.
- [x] Finalise the interaction/navigation acceptance specification.
- [ ] Reconfirm branch head and run baseline tests/build before source edits.

### Phase 1 — Touch interactions
- [ ] Make the full Today habit-card body tappable and long-press editable.
- [ ] Make the full Habits row body tappable and long-press editable.
- [ ] Keep embedded actions and overflow menus independent.
- [ ] Fix shape-bounded dock/card press feedback without removing ripple.
- [ ] Add and pass touch/semantics regression tests.

### Phase 2 — Four-destination pager
- [ ] Add finite Today → Habits → History → Insights horizontal paging.
- [ ] No wrap-around at Today or Insights.
- [ ] Synchronise dock taps, swipe page and moving selected indicator.
- [ ] Keep Settings and Habit Detail as secondary routes.
- [ ] Preserve page scroll state and nested horizontal controls.
- [ ] Add and pass navigation/gesture UI tests.

### Phase 3 — Habit card presentation
- [ ] Replace raw grid-coordinate chips with visual layout previews.
- [ ] Retain Standard/Wide/Tall/Large mappings and eligible Quick check-in strip.
- [ ] Make Expressive, Compact and Minimal meaningfully different.
- [ ] Keep size, style and progress display independent and persisted.
- [ ] Add and pass layout/persistence UI tests.

### Phase 4 — Sleep density and motion
- [ ] Give Compact and Comfortable materially different information hierarchy.
- [ ] Add live visual previews and correct save/discard behaviour.
- [ ] Preserve the existing `sleep_card_compact` preference mapping.
- [ ] Preserve sleep calculations, history and the working action capsule.
- [ ] Verify reduced motion, font scaling and accessibility.

### Phase 5 — Verification
- [ ] Run all JVM unit tests.
- [ ] Add/run Compose UI or instrumentation tests for navigation, interactions and preference persistence.
- [ ] Build debug and release variants.
- [ ] Verify the reported artefacts and gestures on a physical Android device.
- [ ] Update the changelog and status ledger only with evidence-backed results.

**Status rule:** Not started → In progress → Implemented → Verified. Code inspection alone is not verification. `Verified` requires source inspection, successful build and the relevant automated and runtime/regression tests. Report unavailable tests as unavailable.
