# Daymark 0.4.1 — Final Interaction, Navigation & Expressive UI Implementation Blueprint

**Revision:** 1.0  
**Date:** 26 December 2026  
**Repository:** [NeoZIL/Daymark-Android](https://github.com/NeoZIL/Daymark-Android)  
**Planning branch:** `plan/daymark-0.4.1-expressive-interaction-refinement`  
**Baseline:** `fix/daymark-0.4-layout-sleep-insights` at `ed405e6fe3657f0b3c5a55301709d5167de2afd1`  
**Status:** User-approved implementation plan; source implementation has not started.

This document is the execution specification for the approved 0.4.1 refinement. It supplements Product Blueprint revision 1.2 and the Daymark Design System. It is deliberately narrower than the full product roadmap: it fixes the currently reported navigation, touch interaction, layout-presentation and sleep-density problems without expanding the product into unrelated features.

## 1. Approval and non-negotiable decisions

The following decisions are settled and must not be reopened during implementation unless a real technical blocker is found:

1. The four primary destinations are ordered **Today → Habits → History → Insights**.
2. Users can move between these four destinations with a horizontal pager or by tapping the matching bottom-navigation item.
3. Left swipe moves forward; right swipe moves backward. **There is no circular/wrapping navigation.** Today is the first page and Insights is the last.
4. The bottom-navigation selection indicator follows pager movement and remains synchronized with tab taps.
5. Settings and Habit Detail are secondary routes, not additional pager pages. They retain normal in-app and Android Back behaviour.
6. The Today habit dashboard remains a responsive two-column grid. The new pager is for the four top-level destinations, **not** a horizontal carousel of habit cards.
7. Card layout size, card presentation style and progress-display style are separate preferences. Each must have a distinct, real effect.
8. Sleep Compact and Comfortable must visibly change the Sleep & Rest presentation, not merely its corner radius and a few dp values.
9. Habit tap and long-press actions must work across the intended card/row surface. Nested quick actions and overflow controls must remain independent.
10. Touch feedback remains enabled, but its visible bounds must match the rounded component. The square-looking flash must be fixed at its source, not hidden by removing all feedback.
11. Preserve the existing cobalt/periwinkle identity, semantic colour roles, working sleep action capsule, persisted data and already-fixed 0.4 features.
12. Keep `main` untouched. Work on the planning branch created from the exact baseline above. No source, build, commit-to-main or release work is included in this planning-only change.

## 2. Audited baseline and confirmed findings

The audit was performed against the 0.4 development branch, not the older `main` snapshot.

| Area | Existing implementation | Finding to address |
|---|---|---|
| Main destinations | `DaymarkApp.kt` switches the four visible destinations with `AnimatedContent`; the dock uses a custom moving pill | There is no top-level horizontal pager. |
| Bottom dock | Individual destination columns use ordinary `clickable` inside a rounded floating surface | The interaction/indication bounds are a strong candidate for the square-looking press flash. Verify this on-device; do not assume clipping alone is the only cause. |
| Today layout | `TodayScreen.kt` uses a responsive `FlowRow` with two columns and per-habit row/column dimensions | Keep this grid. It is not the requested navigation pager. |
| Today habit card | `HabitProgressCard` attaches `combinedClickable` to its header row | The remainder of the card body is not a consistent tap/long-press target. |
| Habits library row | `HabitLibraryRow` attaches `combinedClickable` to the text column | The icon and other parts of the row do not share the same interaction target. |
| Card styles | `EXPRESSIVE`, `COMPACT`, `MINIMAL` primarily change corner radius, with only limited density differences | These currently behave more like shape choices than distinct presentation modes. |
| Habit size selector | The editor exposes numeric labels such as `1×1`, `1×2`, `2×1`, `2×2`, and a special `½×2` check-in option | Raw grid coordinates are not a user-friendly visual choice. |
| Sleep density | `sleep_card_compact` is persisted; current presentation changes mainly card radius, card padding and action height | Compact and Comfortable do not yet provide a sufficiently meaningful hierarchy/density difference. |
| Theme and motion | `Theme.kt` already uses `MaterialExpressiveTheme` and `MotionScheme.expressive()` | Preserve and apply the existing expressive foundation; do not replace it or add decorative motion indiscriminately. |
| Interaction tests | Unit tests exist, but there are no Compose UI/instrumentation tests for the reported navigation and touch flows | Add executable UI regression tests before declaring the fixes verified. |

The existing sleep start/wake action capsule is a retained improvement. Do not revert it to a full-width pill button or redesign it unnecessarily.

## 3. Primary navigation — synchronized, finite four-page pager

### 3.1 Page model

Use one ordered source of truth for the four primary destinations:

| Index | Destination | Existing destination |
|---:|---|---|
| 0 | Today | `Destination.TODAY` |
| 1 | Habits | `Destination.HABITS` |
| 2 | History | `Destination.CALENDAR` |
| 3 | Insights | `Destination.INSIGHTS` |

The visible label remains **History**, even though the implementation's internal enum currently calls the destination Calendar.

### 3.2 Gesture behaviour

- Leftward horizontal swipe advances exactly one page.
- Rightward horizontal swipe returns exactly one page.
- There is no wrap-around: a further left swipe on Insights or right swipe on Today leaves the user on the boundary page.
- A completed swipe selects the destination and updates the bottom dock.
- A tap on a dock item animates the pager to that exact page.
- Re-tapping the current destination does not unexpectedly reset its scroll position.
- Use Compose `HorizontalPager`/`PagerState` or an equivalent supported pager implementation. Do not build a competing app-wide drag detector with raw pointer input.
- Use the pager's normal nested-scroll/gesture arbitration. A horizontal selector, chart, carousel or other nested horizontal control must keep its own interaction when the touch begins on that control. Vertical scrolling must remain vertical.
- Do not add a second swipeable habit deck to Today. The existing two-column responsive habit grid stays vertically scrollable.

### 3.3 State and navigation architecture

- Pager state and the selected primary destination must have one authoritative synchronization path; do not maintain two independent states that can drift.
- A user-driven page change updates the selected destination and dock item.
- A dock tap requests a page change through the pager state.
- The selected pill follows the pager's current page and offset during a drag, then settles cleanly when the page snaps. Avoid a second delayed animation that visibly trails behind the pager.
- Preserve each page's scroll position when the user leaves and returns. Use page-keyed saveable scroll state where required; verify it for both vertical scroll screens and lazy lists.
- Settings and Habit Detail remain secondary destinations. They are not inserted into the four-page swipe order. While a secondary route is open, the pager must not unexpectedly page-swipe the underlying route. Back returns to the originating primary destination; tapping a primary dock destination returns to that selected page.
- Preserve the existing rule that the dock highlights the originating primary destination while Habit Detail or Settings is open.
- Preserve overlay-first Back handling: dismiss dialogs/sheets/popups first, then secondary routes, then return to Today from a primary destination according to normal app behaviour.

### 3.4 Motion and dock

- Retain Daymark's floating rounded dock and moving selected capsule unless a measured usability issue makes a standard M3 navigation component materially better.
- Keep the selected capsule's dimensions aligned exactly with the navigation item bounds.
- During a drag, the indicator should track the pager position without jumping. On a dock tap, settle with a restrained expressive spring.
- Animate icon/label colour and selected emphasis coherently; avoid an overshooting pill that crosses adjacent items after the page has already settled.
- Keep labels readable and selected state clear without colour being the only signal.
- Ensure bottom system-navigation insets are respected and the floating dock does not cover scrollable content or the final actionable row.
- Respect system animation disable/reduced-motion settings. In reduced motion, use a short fade or immediate state change rather than a large spatial spring.

### 3.5 Navigation acceptance tests

- [ ] Today → Habits → History → Insights via consecutive left swipes.
- [ ] Insights → History → Habits → Today via consecutive right swipes.
- [ ] Boundary swipes do not wrap.
- [ ] Tapping each dock item navigates to the same page as swiping.
- [ ] Selected pill and selected semantics stay synchronized during drag, settle and direct tab tap.
- [ ] Repeatedly switching pages does not duplicate screens or reset unrelated state.
- [ ] Each page restores its previous scroll position.
- [ ] A horizontal child control consumes its own drag; a swipe beginning elsewhere on the page changes destination.
- [ ] Vertical scroll gestures do not trigger page navigation.
- [ ] Settings and Habit Detail do not become pager pages and Back returns to the correct origin.
- [ ] Small screens, gesture navigation and three-button navigation do not clip the dock or hide content.

## 4. Touch interaction and square-feedback correction

### 4.1 Habit cards on Today

- The complete habit-card body is the tap target for opening that habit's detail/expanded experience.
- Long-pressing the card body opens the existing edit flow.
- The top-level body interaction must not overlap or steal a tap from quick-add, check-in, custom amount, timer start/stop, undo or other embedded controls.
- Embedded controls remain independently accessible and provide their own correct pressed/disabled states.
- The special short check-in strip must support its visible check-in action; its body may open detail only on the remaining non-action area.
- Preserve the existing habit data, totals, tracking modes, goal calculations and progress display behaviour.

### 4.2 Habit library rows

- Tapping anywhere on the non-overflow portion of an active or archived row opens the habit detail.
- Long-pressing an active row opens Edit. An archived row does not accidentally open the active edit gesture; Restore and Delete remain in the overflow menu.
- The three-dot overflow button remains independent and reliably opens its menu.
- Keep clear TalkBack labels for the row and overflow action. Do not make the same semantic control announce contradictory tap and long-press instructions.

### 4.3 Sleep & Rest tile

- Tapping the tile body opens the canonical expanded Sleep & Rest experience.
- Tapping the top-right settings icon opens that same expanded experience with the settings section brought into focus.
- Start sleep / nap, Wake up & save, Add past sleep and history actions remain independent controls.
- Keep the working compact tonal Start/Wake action capsule and its state-dependent label/icon.
- Edit/Delete session actions stay with the relevant session inside the expanded Sleep & Rest experience, with deletion confirmation and safe recovery behaviour.

### 4.4 Shape-aware press feedback

- Inspect the actual indication/ripple bounds for the dock, habit rows, habit cards and sleep card.
- Use the component's real shape for clipping and bounded indication. A rounded dock item must not draw a rectangular flash outside its rounded bounds.
- Keep the visible press state within the card/item surface. Do not blanket-disable ripples or remove press feedback to conceal a clipping defect.
- Prefer Material 3 clickable components or Compose `clickable`/`combinedClickable` with an explicit, correctly bounded indication where a custom component is necessary.
- Keep focus, hover, keyboard and accessibility semantics when adjusting custom touch code.
- Do not add an arbitrary rectangular overlay, square selection background or second ripple on top of the built-in indication.

### 4.5 Touch acceptance tests

- [ ] Tap the left, middle, right and lower body regions of a Today habit card; each opens the same detail.
- [ ] Long-press those body regions; each opens Edit.
- [ ] Quick-add/check-in/timer/undo/custom controls execute only their own action and do not open the parent card.
- [ ] Tap and long-press across the Habits row icon, title, subtitle and remaining body.
- [ ] Overflow menu remains independent from row navigation.
- [ ] Sleep body and settings icon open the same expanded experience with the correct initial section.
- [ ] Sleep start/wake and Add past sleep do not open the expanded view unintentionally.
- [ ] No square-looking press flash appears outside the rounded shape on dock or cards.
- [ ] Pressed, selected, focused and disabled states remain visible and accessible.

## 5. Habit card size — replace grid notation with useful visual choices

### 5.1 Separate the three independent settings

The editor must make it clear that these are different decisions:

1. **Card style:** Expressive, Compact or Minimal. This changes visual hierarchy and information density.
2. **Card layout:** Standard, Wide, Tall, Large, or the eligible short check-in strip. This changes the card's actual footprint in the Today grid.
3. **Progress display:** Dotted ring, bar, number, battery or any currently supported progress style. This changes only the progress visualisation.

Changing one must not silently reset the other two.

### 5.2 Human-readable layout selector

Replace the row of raw numeric FilterChips with visual preview choices. Each preview must show a small miniature of the actual footprint in the two-column Today grid, a clear selected outline/indicator and a short explanation.

Keep the current persisted model compatible. The current data uses `widgetRows` and `widgetColumns`; retain the exact values and map them to these choices:

| User-facing choice | Existing stored geometry | Meaning |
|---|---|---|
| Standard | 1 row × 1 column | Regular half-width card |
| Wide | 1 row × 2 columns | Full-width, standard-height card |
| Tall | 2 rows × 1 column | Half-width, double-height card |
| Large | 2 rows × 2 columns | Full-width, double-height card |
| Quick check-in strip | 0.5 row × 2 columns | Slim full-width check-in strip; show only for eligible check-in habits |

Do not show `½×2` as a user-facing label. Explain the special option as a slim check-in strip. Do not expose raw coordinates as the primary UI.

The preview must match the actual Today layout: current half-width/full-width rules, spacing, height calculation and card rendering. Do not implement a preview that looks different from the saved result. Animate the actual card size change with a restrained size/position transition and avoid overlapping cards or sudden grid reflow.

### 5.3 Card-style semantics

The three existing modes must remain independent of card geometry and must have visibly different, tested layouts:

- **Expressive:** Stronger visual hierarchy; clear icon/identity; readable current value; useful supporting information; visible progress; and a prominent contextual primary action. Use accent colour intentionally rather than flooding the whole card.
- **Compact:** Condensed but still legible identity, value/progress and primary action. Remove secondary decoration and reduce redundant labels/spacing, not essential tracking information.
- **Minimal:** Quiet, low-chrome and information-first. Use a clean row-like hierarchy with a small progress cue and immediately accessible action. Do not reduce it to merely a smaller corner radius or hide the habit's essential value/action.

All modes must support Check-in, Count, Amount and Timed Session tracking where applicable. They must preserve goal-enabled and freestyle/no-goal states, active-session state, over-target values, completion and undo behaviour.

### 5.4 Layout/style acceptance tests

- [ ] Each style visibly differs in hierarchy and information density, not only corner radius.
- [ ] Each geometry produces the exact footprint represented by its preview.
- [ ] The special strip appears only for eligible check-in habits.
- [ ] Layout, style and progress-display selections can be changed independently.
- [ ] All choices persist after app restart and are still correct after editing the habit.
- [ ] Existing stored `widgetRows`, `widgetColumns`, `widgetLayout` and `progressStyle` values load without data loss or database migration unless a separate, justified migration is demonstrated.
- [ ] All tracking modes and embedded actions continue working in every supported style/size combination.
- [ ] Narrow-device and large-font layouts do not clip titles, values or primary actions.

## 6. Sleep & Rest density — real Compact and Comfortable modes

### 6.1 One persisted preference, two genuinely distinct presentations

Keep the existing `sleep_card_compact` preference for backward compatibility. Interpret its existing values as:

- `true` → Compact
- `false` → Comfortable

Do not reset a user's saved preference. No new database migration is justified for this two-state presentation preference.

### 6.2 Compact

Compact is an at-a-glance card for frequent use. It should:

- Keep the Sleep & Rest identity and active/inactive session status obvious.
- Present last-night duration and the two timestamp metrics with clear labels.
- Show the nightly goal and its progress without redundant explanatory copy.
- Keep the primary Start sleep / nap or Wake up & save action available.
- Show today's nap total and one concise recent-history cue.
- Reduce secondary spacing and use tighter metric arrangements while preserving readable typography and touch targets.
- Never hide the active session control, user's saved data, or an essential recovery action.

### 6.3 Comfortable

Comfortable is a more spacious, explanatory presentation. It should:

- Give metric labels, values and date/context more room.
- Use clearer separation between last-night summary, sleep/wake timestamps, goal progress and nap summary.
- Give the active-session state and primary action more breathing room.
- Show more recent-history context where available.
- Use a roomier layout and appropriate container shape without turning every item into a nested oversized rounded card.
- Preserve the exact same data, actions and goal calculations as Compact.

### 6.4 Settings behaviour

- The selector must use two clear visual options with miniature previews and short explanations of what changes.
- The currently saved option is visibly selected.
- Selecting an option updates the preview immediately inside settings.
- Saving persists the chosen option and applies it to the Today Sleep & Rest card and expanded Sleep & Rest experience.
- Reopening settings or restarting the app restores the actual saved mode.
- Unsaved changes must not silently become permanent when the user dismisses the settings view.
- Keep goal-hour, nap-goal, bedtime, wake-time, include-in-daily-goal and existing sleep-session behaviour intact.
- Keep the existing Save settings action and validation for time fields.

### 6.5 Sleep acceptance tests

- [ ] Compact and Comfortable produce clearly distinguishable layouts on the same data.
- [ ] Both show all essential metrics and the correct primary action.
- [ ] Both modes work with no sleep history, completed night sleep, naps only, and an active sleep/nap session.
- [ ] Goal progress, sleep attribution, history, edit/delete and active-session actions are identical in meaning across modes.
- [ ] Preview changes immediately when a selector is tapped.
- [ ] Save persists the selection across process death/restart.
- [ ] Dismiss without saving does not overwrite the previously saved selection.
- [ ] Existing `sleep_card_compact` values are retained and interpreted compatibly.

## 7. Material 3 Expressive implementation rules

Daymark already has an expressive Material theme and expressive MotionScheme. Build on that foundation; do not treat M3 Expressive as a collection of decorative pills or arbitrary springs.

### 7.1 Visual foundations

- Preserve Daymark's cobalt/periwinkle primary identity with coordinated rose and warm amber accents.
- Use Material semantic colour pairs for foreground/container contrast; avoid hard-coded text/background guesses in individual components.
- Keep the theme preview and actual components on the same persisted theme model.
- Use shape according to purpose. Cards, metrics, controls and selectors do not all need maximum-radius capsules.
- Use tonal surface hierarchy and spacing before adding another nested Card.
- Preserve legibility, font scaling, contrast and 48dp minimum interactive target intent.

### 7.2 Purposeful motion

Apply expressive motion where it communicates a state change:

- Destination swipe and selected-dock movement.
- Selected state/shape morph for the dock and visual selectors.
- Habit card resize after a layout change.
- Sleep density preview and expansion.
- Progress ring/bar/battery fill after real saved progress changes.
- Check-in completion and temporary appreciation feedback.
- Expanded detail transitions and dialogs/sheets.
- Subtle press feedback.

Do not animate static decoration continuously, delay common actions, stack several competing transitions on one event or make a transition block another input. Avoid simultaneous parent and child size/slide animations that create the square/jump artefact.

### 7.3 Reduced motion and accessibility

- Respect Android system animation settings/reduced-motion preferences.
- Maintain accessible labels, selected state, keyboard/focus behaviour and TalkBack alternatives for swipe-only interactions.
- Swiping is an enhancement; the dock remains a complete visible navigation alternative.
- Keep press and focus feedback distinct.
- Test dark/light appearance, contrast, large font scale and small screen widths.

## 8. Implementation phases and authorization gates

Implementation is staged. The planning branch is not permission to skip tests or modify the stable branch.

### Phase 0 — Baseline and regression guard

1. Reconfirm the branch head and working-tree baseline before source changes.
2. Inspect the exact pager, destination, touch, card, sleep preference and persistence paths again before editing.
3. Record current behaviour and run available baseline unit/build checks.
4. Preserve the existing sleep action capsule, data model, sleep history, wellness tracking, Insights and current 0.4 fixes.
5. Write focused failing/acceptance tests before or alongside the implementation.

**Exit gate:** the exact source baseline is recorded, baseline test/build state is known, and no unrelated data or feature regression is introduced.

### Phase 1 — Touch interactions and shape-aware feedback

1. Make the full Today habit-card body and Habits library row reliable tap/long-press surfaces.
2. Keep nested action controls independent.
3. Correct dock/card press indication bounds and clipping.
4. Test parent/child interaction dispatch and accessibility semantics.

**Exit gate:** all touch acceptance tests in Section 4 pass.

### Phase 2 — Four-destination pager

1. Introduce one ordered page list and a single synchronized pager/navigation state.
2. Connect bottom-dock taps to pager page requests.
3. Connect user swipes to selected destination and dock state.
4. Ensure finite, non-wrapping order and protect secondary routes.
5. Preserve per-page scroll state and resolve nested gesture conflicts.
6. Remove or consolidate only the old destination transition that would duplicate/conflict with the pager. Keep appropriate transitions for secondary routes.

**Exit gate:** all navigation acceptance tests in Section 3 pass.

### Phase 3 — Habit layout and style controls

1. Replace raw geometry chips with visual footprint previews and meaningful names.
2. Keep the saved geometry values backward-compatible.
3. Give Expressive, Compact and Minimal genuinely different layouts.
4. Ensure size, style and progress visualisation remain independent.
5. Add layout-change animation without reflow overlap.

**Exit gate:** all layout/style acceptance tests in Section 5 pass.

### Phase 4 — Sleep density and expressive consistency

1. Rework Compact/Comfortable hierarchy and layout.
2. Add live selector previews and truthful save/discard behaviour.
3. Preserve existing preference values and all sleep calculations/actions.
4. Apply the established expressive motion rules to the affected components.
5. Check reduced motion and accessibility.

**Exit gate:** all Sleep acceptance tests in Section 6 pass.

### Phase 5 — Regression, device QA and documentation

1. Run all unit tests.
2. Run Compose UI/instrumentation tests for navigation, touch, persistence and style/density selection.
3. Build debug and release variants.
4. Inspect test reports, not only process exit codes.
5. Install and test on a physical Android device; verify the square flash, swipe conflict, dock insets, font scaling and light/dark appearance.
6. Update changelog, README/roadmap status and implementation ledger only with evidence-backed results.

**Exit gate:** successful build, relevant automated UI/regression tests and physical-device verification. Any test unavailable in the environment is explicitly reported as unavailable; it is not marked passed.

## 9. Required automated test coverage

The existing project has JVM unit tests and Android test dependencies, but the audited branch did not contain Compose UI/instrumentation tests for these flows. Add focused tests for:

- Pager page order, no-wrap boundaries and tab/pager synchronization.
- Dock selection during drag, after settle and after direct tab tap.
- Page scroll-state restoration.
- Nested horizontal control vs. page swipe and vertical scroll vs. page swipe.
- Secondary route/back behaviour.
- Full-card/row tap and long-press hit regions.
- Parent action not firing when a nested button is tapped.
- Ripple clipping/shape bounds on the dock and rounded cards.
- Card layout preview-to-stored-geometry mapping.
- Independent persistence of card style, size and progress display.
- Compact/Comfortable preview, save, discard and restart persistence.
- Existing sleep tracking, goals, history and activity-session regression suites.

Prefer deterministic Compose UI tests for interaction/state assertions. Physical visual confirmation is still required for gesture arbitration, ripple rendering and actual device insets.

## 10. Definition of done

The refinement is complete only when all of the following are true:

- [ ] Four primary pages swipe in the agreed order with no wrapping.
- [ ] Dock taps and pager swipes stay synchronized.
- [ ] Scroll state and secondary route/back behaviour are preserved.
- [ ] Embedded horizontal controls and vertical scrolling are not stolen by the pager.
- [ ] Full habit-card and library-row tap/long-press actions work.
- [ ] Nested quick actions do not trigger parent navigation.
- [ ] The square-looking interaction artefact is fixed without removing proper Material feedback.
- [ ] Size choices use understandable visual previews and produce the represented layout.
- [ ] Expressive, Compact and Minimal each have meaningful visual/functional differences.
- [ ] Sleep Compact and Comfortable visibly change the information density/layout.
- [ ] Layout/style/density choices persist and load correctly after restart.
- [ ] Existing data, history, sleep sessions, health entries and 0.4 behaviour remain intact.
- [ ] Unit tests and focused UI tests pass.
- [ ] Debug and release builds succeed.
- [ ] Physical-device gesture, visual, accessibility and regression checks pass.
- [ ] Documentation and status ledger reflect only verified work.

## 11. Status ledger

Status vocabulary: **Not audited · Not started · In progress · Implemented · Verified · Blocked**.  
`Implemented` means code has been inspected; it does not mean the feature has passed tests. Reserve `Verified` for code inspection, a successful build and the relevant runtime/regression tests.

| Work item | Status | Evidence / note |
|---|---|---|
| 0.4 repository and branch audit | Verified | Audited the source and docs at baseline `ed405e6`; no Kotlin changes made. |
| Final 0.4.1 interaction blueprint | Verified | Approved scope and decisions recorded in this document. |
| Shape-aware touch and long-press fixes | Not started | Source implementation pending. |
| Four-page finite swipe pager | Not started | No pager implementation yet. |
| Card size visual selector | Not started | Raw geometry labels remain in source. |
| Expressive / Compact / Minimal real layouts | Not started | Current differences are insufficient. |
| Sleep Compact / Comfortable redesign | Not started | Existing persisted boolean retained for compatibility. |
| Compose UI/instrumentation coverage | Not started | No relevant UI tests in audited baseline. |
| Debug/release regression builds | Not started | Must be rerun after implementation. |
| Physical-device verification | Not started | Required before declaring the refinement verified. |

## 12. Explicitly out of scope for this refinement

- Replacing Room/SQLite or changing the existing persistence architecture.
- Rewriting sleep accounting, night-window attribution or saved-session semantics.
- Removing the current two-column Today habit grid in favour of a habit carousel.
- Adding new habit categories or new tracking engines.
- Replacing Daymark's palette or rebuilding the entire theme studio.
- Reworking unrelated Insights, wellness, History or data-entry features.
- Changing app identity, package name, release signing or publishing a release.
- Marking work complete based solely on code generation or a successful compile.

## 13. Technical references

Use the official Android documentation as the API/behaviour reference. Verify the versions already pinned in the project before adding or changing dependencies.

- [Pager in Compose](https://developer.android.com/develop/ui/compose/layouts/pager) — `HorizontalPager`, pager state, page snapping and scroll-to-page.
- [Pointer input in Compose](https://developer.android.com/develop/ui/compose/touch-input/pointer-input) — gesture detection and high-level gesture APIs.
- [Tap and press](https://developer.android.com/develop/ui/compose/touch-input/pointer-input/tap-and-press) — `clickable`, `combinedClickable`, ripple and accessible interaction semantics.
- [Material 3 in Compose](https://developer.android.com/develop/ui/compose/designsystems/material3) — Material 3 / Expressive theme and components.
- [Material 3 MotionScheme API](https://developer.android.com/reference/kotlin/androidx/compose/material3/MotionScheme) — standard and expressive motion specifications.

**Baseline reminder:** this is a documentation/implementation plan only. Source implementation begins only in the approved implementation phase on the separate working branch; `main` remains unchanged.
