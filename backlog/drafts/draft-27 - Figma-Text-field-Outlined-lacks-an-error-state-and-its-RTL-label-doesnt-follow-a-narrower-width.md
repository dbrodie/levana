---
id: DRAFT-27
title: >-
  Figma: Text field / Outlined lacks an error state, and its RTL label doesn't
  follow a narrower width
status: Draft
assignee: []
created_date: '2026-12-16T11:44:16Z'
labels:
  - figma
  - design-system
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found during TASK-57.13 (design of typed date input). The `Text field / Outlined` component set (19:71) has only Empty/Filled/Focused states, with no Error state or supporting text, although the app shows M3 error states (e.g. the event editor's validation). Its RTL variants' "Floating label" frame is positioned for the 380dp width and doesn't follow resizing (constraint is left/fixed), so a narrower RTL instance shows its label outside the field. TASK-57.13's page works around this with detached local copies (C3/C4 on page 175:10848). Proposal: add State=Error (2dp error outline, error label, supporting-text slot) and set the RTL floating label's horizontal constraint to Right; do it when TASK-57.13's design is accepted and its building blocks move into Components.
<!-- SECTION:DESCRIPTION:END -->
