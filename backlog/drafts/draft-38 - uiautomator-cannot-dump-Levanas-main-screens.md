---
id: DRAFT-38
title: uiautomator cannot dump Levana's main screens
status: Draft
assignee: []
created_date: '2026-12-16T12:14:58Z'
labels:
  - tooling
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
`adb shell uiautomator dump` fails with "null root node" on the calendar screen, the drawer, Settings and system permission dialogs while Levana is in front, so agents navigate by coordinates and screenshots only. It worked intermittently on simple screens. Probably the window never goes idle (an animation or a continuously recomposing element). Found in TASK-57.17.

Proposal: find what keeps the window busy (for example an infinite animation on the month screen) and stop it when nothing changes, or document a workaround in the android-debug skill.
<!-- SECTION:DESCRIPTION:END -->
