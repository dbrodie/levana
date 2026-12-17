---
id: TASK-57.4.5
title: Settings screen layout that looks good (S5)
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-17T15:17:51Z'
updated_date: '2026-12-17T19:52:14Z'
labels:
  - design-review
dependencies: []
parent_task_id: TASK-57.4
ordinal: 119000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
From TASK-57.4 S5 (owner 2026-12-17): the problem is real (elevated group cards with shadows, single-row groups like Halachic times / Developer / About), but don't apply the reviewer's 'flat list' suggestion blindly. Explore a few options in Figma (task page), pick one that looks good and reads well in EN and HE, get owner acceptance, then implement. Also settles the TASK-57.12 card-shadow item.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Two or three options on a Figma task page; owner accepts one
- [ ] #2 Settings implemented to the accepted design, EN+HE
- [ ] #3 Screenshots re-recorded; Figma production frames updated
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Phase 1 (design): Figma page 'TASK-57.4.5 — Settings layout' (page 198:24950) with the current design for reference and three options, each in EN/HE x light/dark. All three merge the single-row groups: Halachic times joins the Calendar group (Cities, System calendars, Halachic times), and Developer settings + About become one final group with no header. All three drop the 1dp shadow.
- A (198:25754) Grouped tiles, as in Android 16 / Pixel Settings (M3 Expressive): section header (titleSmall, primary) above the group; each row is its own surfaceContainer tile, 2dp gaps, 20dp outer corners, 4dp inner corners, no dividers.
- B (198:26419) Flat M3 list: full-width rows on the background, titleSmall primary headers, a full-width outlineVariant divider between sections, no dividers inside them.
- C (198:27106) Flat filled cards: the current cards without the shadow, with rows transparent so the card fill is even (today ListItem paints surface over the surfaceContainerLow card), and the same inset dividers.
Screenshots: /Users/daniel/.paseo/evidence/task-57.4.5/design/. Recommendation: A. Then stop for owner acceptance.
Phase 2 (after acceptance): change SettingsGroup/SettingsScreen (and NotificationsSection rows) to the accepted design, re-record the Settings Roborazzi baselines, check on the emulator, move the frames into Screens (Light/Dark/Hebrew) and update the Settings components in Figma.
<!-- SECTION:PLAN:END -->
