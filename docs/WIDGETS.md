# Android Widget Principles

Widgets are a first-class product surface, implemented with Jetpack Glance. They share Daymark's design tokens but use Glance-specific composables and RemoteViews-compatible layouts; ordinary Compose screens are not embedded inside widgets.

## Planned widget set
1. Daily progress ring.
2. Interactive multi-habit checklist.
3. Single-habit quick action.
4. Weekly streak summary.
5. Compact habit heatmap.

## Requirements
- Resizable layouts with useful small and large states.
- Direct completion actions where supported.
- Clear empty and permission states.
- Refresh after app or widget changes.
- Theme-aware colors and readable contrast.
- Widget updates must not perform heavy work on the UI thread.
- Room remains the source of truth; widget interactions write through the same repository/use-case path as the app.

The widget implementation begins only after the habit repository and completion logic are stable.
