---
id: DRAFT-6
title: >-
  Enable the new launcher alias before disabling the old one in
  DynamicIconManager
status: Draft
assignee: []
created_date: '2026-12-16T05:34:42Z'
labels:
  - icon
  - hardening
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found during TASK-23 (launcher shortcut-loss spike). Not an observed bug: in TASK-23 the home-screen shortcut survived every day change on Pixel Launcher 16 and Lawnchair 15 Beta 3. Suggested priority: low.

Observation: DynamicIconManager.update() walks LauncherActivity, Day01..Day30 in order and sets each one. For a normal forward day change (day N to N+1), it disables DayNN before it enables Day(N+1). For a moment the package has no enabled MAIN/LAUNCHER component. Launcher3-based launchers appear to keep a workspace item whose component vanished by retargeting it to the package's remaining launcher activity (logcat shows `ModelWriter: removing items … removedComponents=[…DayNN]`, but the item stays and its intent moves to the new alias). The shortcut most likely survived because PackageManager batches the PACKAGE_CHANGED broadcast for DONT_KILL_APP changes, so the launcher saw the final state. A launcher that reacts to the intermediate state, or a different OS batching delay, could find no target and drop the item.

Proposal (small): in update(), first enable the target alias, then disable the other components, and skip components already in the desired state (getComponentEnabledSetting) to avoid redundant writes. Add a Robolectric test asserting that the target is enabled before any disable call (e.g. a recording PackageManager wrapper or ShadowPackageManager ordering).

Could not probe the gap directly on an emulator: `pm disable` on another app's component is refused for shell on the user build (SecurityException). Evidence: /Users/daniel/.paseo/evidence/task-23/ (logcat-rollover*.txt).
<!-- SECTION:DESCRIPTION:END -->
