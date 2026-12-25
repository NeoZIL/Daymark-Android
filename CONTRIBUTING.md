# Contributing to Daymark

Thank you for helping improve Daymark.

## Before changing code
- Read `ROADMAP.md` and the relevant document under `docs/`.
- Keep Material 3 Expressive design consistency across screens.
- Keep core tracking offline-first.
- Do not introduce a cloud dependency into everyday habit completion.
- Keep sample or preview data clearly identified as such.

## Development workflow
1. Create a focused branch from `main`.
2. Make one coherent change per pull request.
3. Run `:app:testDebugUnitTest` and `:app:assembleDebug`.
4. Include screenshots for visual changes.
5. Update documentation when architecture or user-visible behaviour changes.

## Pull request expectations
- Explain the user problem and solution.
- List tests run and any limitations.
- Include before/after screenshots for UI changes.
- Do not mark a feature complete until it is implemented and verified on an Android device.
