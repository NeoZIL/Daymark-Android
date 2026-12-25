# Daymark — Product Roadmap

**Current milestone:** M1 — Application foundation  
**Current version:** 0.1.0 foundation prototype

## M0 — Project foundation
- [x] Public GitHub repository created.
- [x] Product scope and technical direction documented.
- [x] Initial Android project and documentation committed.
- [x] GitHub Actions test/build workflow added.
- [ ] Add issue and pull-request templates.
- [ ] Verify CI on the default branch.

## M1 — Application foundation
- [x] Kotlin and Compose project scaffold.
- [x] Material 3 theme tokens and light/dark schemes.
- [x] Today dashboard prototype.
- [x] Navigation scaffolding.
- [x] In-memory habit interactions.
- [x] Shared progress calculations and unit tests.
- [ ] Add Gradle Wrapper.
- [ ] Add Room and DataStore.
- [ ] Add UI tests and preview coverage.
- [ ] Validate on a physical Android device.

## M2 — Habit engine
- [ ] Yes/no, count, duration, measurable and reduce/avoid habits.
- [ ] Flexible daily, selected-day and weekly schedules.
- [ ] Completion, partial, skipped, rest-day and missed states.
- [ ] Historical editing and daily notes.
- [ ] Schedule-aware streak calculations.
- [ ] Local persistence and migrations.

## M3 — Application experience
- [ ] Full Today dashboard.
- [ ] Habit library and details.
- [ ] Calendar and contribution heatmap.
- [ ] Habit strength and consistency analytics.
- [ ] Routines and focus timers.

## M4 — Widgets and notifications
- [ ] Jetpack Glance widget foundation.
- [ ] Daily progress and checklist widgets.
- [ ] Single-habit and weekly widgets.
- [ ] Widget resizing, configuration and direct actions.
- [ ] Reminder scheduling, quiet hours and notification actions.

## M5 — Google account and Drive backup
- [ ] Optional Google authentication using Credential Manager.
- [ ] Separate, least-privilege Drive authorization.
- [ ] Private appDataFolder backup.
- [ ] User-visible export and restore.
- [ ] Scheduled backup and integrity verification.

## M6 — Multi-device synchronization
- [ ] Stable record IDs and change tracking.
- [ ] Deletion markers and conflict handling.
- [ ] Safe merge and interrupted-sync recovery.
- [ ] Multi-device verification.

## M7 — Stable release
- [ ] Unit, database, UI, widget and backup tests.
- [ ] Accessibility and performance review.
- [ ] Physical-device verification.
- [ ] Release build and signed APK workflow.

## M8 — Future integrations
- [ ] Health Connect.
- [ ] Wear OS.
- [ ] Additional templates and personalisation.

## Release principles
1. Core tracking works offline and without an account.
2. Local Room data remains the source of truth.
3. Backup and synchronization are separate features.
4. No silent overwrites of user history.
5. Material 3 Expressive visual quality is a release requirement.
6. A feature is complete only after implementation, testing and device verification.
