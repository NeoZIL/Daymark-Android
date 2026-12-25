# Daymark Design System

## Design intent
Daymark should feel like a considered native Android product: botanical, calm, optimistic and expressive. Material 3 is the system foundation; the palette and component composition establish the Daymark identity.

## Foundations
- Primary: forest green `#214A3A`.
- Deep primary: `#17382D`.
- Primary container: mint `#DDEDE0`.
- Background: warm paper `#F6F7F1`.
- Surface: soft white `#FFFEFA`.
- Supporting accents: sky `#DDE9EE`, peach `#F5E2D2`, butter `#F2EBCB`.
- Dark canvas: `#111914`.

## Shape language
Use a deliberate scale: 9dp extra-small, 14dp small, 20dp medium, 28dp large and 36dp extra-large. Large hero surfaces and primary interaction cards may use 28–32dp corners. Avoid rounding every nested element identically.

## Typography
Use the platform sans-serif family initially, with a tuned Material 3 type scale. Keep display styles short and confident; use readable body text and compact metadata. A bundled variable font may be evaluated after the visual baseline is approved.

## Motion
Motion must communicate state: completion, expansion, selection, navigation and progress. Prefer brief, spring-like transitions; avoid decorative animation that competes with habit entry.

## Component rules
- Keep touch targets comfortable.
- Use tonal elevation before heavy shadows.
- Provide visible checked, unchecked, disabled and pressed states.
- Keep progress indicators legible in light and dark themes.
- Support dynamic color as an optional mode without losing the signature palette.
- Widgets use shared tokens but widget-specific Glance layouts.
