# Daymark Design System

## Design intent

Daymark is an Android-native habit and personal-progress product. It should feel warm, clear, quietly optimistic and useful after the novelty wears off. Its identity is botanical and earthy, but its component behaviour follows Material 3 and Material 3 Expressive principles.

Habitual, Loop, Asusual, Kadam and other independent projects inform selected interaction patterns. Their exact colour palettes, typefaces, screen compositions and assets are not copied.

## Foundations

- Primary: forest green `#214A3A`.
- Deep primary: `#17382D`.
- Primary container: mint `#DDEDE0`.
- Background: warm paper `#F6F7F1`.
- Surface: soft white `#FFFEFA`.
- Supporting accents: sky `#DDE9EE`, peach `#F5E2D2`, butter `#F2EBCB`.
- Dark canvas: `#111914`.
- Per-habit accent colours are stored on the habit and used with accessible foreground/container pairings.

## Shape language

The current baseline uses named Material shape tokens: 4dp extra-small, 8dp small, 12dp medium, 16dp large and 24dp extra-large. Avoid using the largest corner on every control. A later Style panel will let users select a coherent rounded, soft or crisp preset without changing touch target sizes or accessibility.

## Typography

Use the platform sans-serif family initially, with a tuned Material type scale. Keep display styles short and confident; use readable body text and compact metadata. Font selection (rounded, clean and serif) is a later personalisation feature. Any bundled fonts require licence and size review.

## Surface and habit-row treatment

- The Today surface uses a compact progress summary followed by habit rows.
- A habit's own colour should identify it without turning the entire screen into a patchwork.
- Partial progress can fill a tonal strip or ring proportionally; the remainder stays readable.
- Log controls are contextual: check-in, count increment, amount stepper/custom entry, duration timer or quit check-in.
- Secondary management actions (edit/archive/delete) remain in a visible overflow menu.
- Avoid nested cards and repeated oversized rounded rectangles. Use semantic M3 surface containers and spacing tokens.

## Motion and feedback

Motion communicates completion, partial progress, expansion, selection, undo and navigation. Prefer purposeful springs or short fades; avoid decorative movement. Haptics are optional and must respect system settings. Undo is provided for log actions and reversible management operations.

## Component rules

- Prefer Material 3 components: Scaffold, TopAppBar, NavigationBar, Card, ListItem, SegmentedButton, FilterChip, ModalBottomSheet, DatePicker, TimePicker and Snackbar.
- Use semantic colour roles, not ad hoc foreground/background choices.
- Keep touch targets comfortable and support font scaling.
- Provide visible selected, completed, partial, skipped, archived, disabled and pressed states.
- Calendar and heatmap states must not rely on colour alone.
- Support system/light/dark themes; dynamic colour is optional and must not erase the per-habit identity.
- Respect TalkBack and reduced-motion preferences.
- Glance widgets use shared colour/spacing intent but their own platform-compatible layout implementation.

## Style customisation roadmap

The Style panel is planned as a live preview plus selectable controls:

1. Theme colour: Daymark botanical, additional preset seeds, and optional system dynamic colour.
2. Font: rounded, clean and serif system/bundled choices (only after licence and size review).
3. Corners: rounded, soft and crisp shape presets.
4. Cards: filled, tonal/faded and outlined treatment.
5. Density: compact, comfortable and roomy spacing.
6. Icons: tiled, regular and fine density.

Settings preview and screen application must be driven by a single persisted style model. A setting is not considered implemented if it only changes the preview.
