---
id: TASK-97
title: uiautomator dump fails on Levana's main screens
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T12:14:58Z'
updated_date: '2026-12-16T21:29:29Z'
labels:
  - tooling
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
`adb shell uiautomator dump` fails with "null root node" on the calendar screen, the drawer, Settings and system permission dialogs while Levana is in front, so agents navigate by coordinates and screenshots only. It worked intermittently on simple screens. Probably the window never goes idle (an animation or a continuously recomposing element). Found in TASK-57.17.

Proposal: find what keeps the window busy (for example an infinite animation on the month screen) and stop it when nothing changes, or document a workaround in the android-debug skill.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Cause found and recorded
- [ ] #2 adb shell uiautomator dump works on the calendar screen, the drawer and Settings, or a documented workaround is in the android-debug skill
- [ ] #3 If app code changed: gate passes and screenshots unchanged
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner, 2026-12-16: promoted (developer tooling), queued. Find what keeps the window from going idle; if it's an animation running while nothing changes, stop it (that also saves battery). Otherwise document a workaround in the android-debug skill.
<!-- SECTION:NOTES:END -->
