---
id: DRAFT-42
title: >-
  Editor loading state shows Save/⋮ before the event loads; Figma loading frame
  shows none
status: Draft
assignee: []
created_date: '2026-12-17T23:05:05Z'
labels:
  - design-review
  - figma
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
The editors register their top-bar actions before the loading return. While an existing event or birthday loads, the top bar already shows a disabled Save and the ⋮ menu (Delete is disabled). The production Figma frame "Events / Edit event" loading state (Light/Dark pages, section "05 My events") still has the old top bar with no actions. Decide which is wanted. Option 1: hide the actions until loading finishes (in code). Option 2: show the disabled actions in the loading frame (in Figma). Originating task: TASK-57.4.7.
<!-- SECTION:DESCRIPTION:END -->
