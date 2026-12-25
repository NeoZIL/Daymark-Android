# Architecture

## Direction
Daymark is an Android-first, offline-first application. The local database is the source of truth for habits and completion records. UI state is derived from repository data; remote services must never be required for basic tracking.

## Initial package boundaries
- `ui/`: application shell, navigation, screens and reusable presentation components.
- `ui/theme/`: design tokens, color schemes, shapes and typography.
- `data/`: Room entities, DAOs, repository implementations and backup serialization (planned).
- `domain/`: habit scheduling, completion and streak rules (planned).
- `widgets/`: Glance widgets and widget data adapters (planned).
- `notifications/`: reminder scheduling and notification actions (planned).

The first commit deliberately keeps the UI prototype small. These boundaries will be introduced as their responsibilities become real rather than creating empty abstractions.

## Data rules
- A habit definition is separate from its dated completion records.
- Completion records use stable IDs and a local date key.
- Schedule rules are evaluated against the habit's intended local calendar, not a naive consecutive-day counter.
- Skipped, rest-day, missed and completed are distinct states.
- Historical edits must recalculate derived analytics.
- Streaks and habit strength are derived values, not the only persisted source of truth.

## Cloud boundaries
Google sign-in and Google Drive access are separate user decisions. Drive backup is snapshot-based. Multi-device synchronization is a later capability with explicit change tracking, deletion markers and conflict resolution.

## Reliability
Database migrations, backup checksums, restore validation, time-zone tests and schedule-edge-case tests are required before a stable release.
