---
id: TASK-102
title: Recents shows an empty extra card next to the app (launcher trampoline task)
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T21:55:45Z'
updated_date: '2026-12-16T21:55:50Z'
labels:
  - bug
  - launcher
dependencies: []
ordinal: 114000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner report 2026-12-16: in Android Recents the app appears twice, an empty card and the real app screen.

Cause (from code, not yet verified on a device): commit 647244e8 (merged 15ce6aaa, 'keep the app open when the launcher icon changes') added LauncherActivity, a trampoline that the dated-icon manager toggles instead of MainActivity. It has android:taskAffinity="" and noHistory, so it runs in its own task, starts MainActivity in the app's task and finishes. The empty trampoline task still appears in Recents.

Proposed fix: android:excludeFromRecents="true" on LauncherActivity (the separate affinity means only the empty task is hidden, not the app). Verify that the activity-aliases (MainActivityDayNN) inherit it.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Recents shows a single Levana card after launching from the icon (default and dated alias), on cold and warm start
- [ ] #2 Tapping the icon with the app in the background returns to the screen the user was on
- [ ] #3 The dated icon still changes without closing the app (TASK that added the trampoline still holds)
- [ ] #4 Notification and widget launches still open the app normally and show one Recents card
<!-- AC:END -->
