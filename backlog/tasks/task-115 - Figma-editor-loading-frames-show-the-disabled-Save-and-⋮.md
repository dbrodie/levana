---
id: TASK-115
title: 'Figma: editor loading frames show the disabled Save and ⋮'
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-17T23:05:05Z'
updated_date: '2026-12-18T06:29:55Z'
labels:
  - design-review
  - figma
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
The editors register their top-bar actions before the loading return. While an existing event or birthday loads, the top bar already shows a disabled Save and the ⋮ menu (Delete is disabled). The production Figma frame "Events / Edit event" loading state (Light/Dark pages, section "05 My events") still has the old top bar with no actions. Decide which is wanted. Option 1: hide the actions until loading finishes (in code). Option 2: show the disabled actions in the loading frame (in Figma). Originating task: TASK-57.4.7.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Figma loading-state frames for Edit event and Edit birthday (Light, Dark, Hebrew where they exist) show the disabled Save and ⋮, matching the app
- [ ] #2 No app code change
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner decision (2026-12-18): option 2. Keep the app as is (disabled Save and ⋮ while loading, so the bar doesn't jump). Update the Figma loading frames to match. No code change.
<!-- SECTION:NOTES:END -->
