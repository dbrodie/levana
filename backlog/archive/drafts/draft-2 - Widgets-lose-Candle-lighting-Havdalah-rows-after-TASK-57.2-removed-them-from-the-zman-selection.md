---
id: DRAFT-2
title: >-
  Widgets lose Candle lighting / Havdalah rows after TASK-57.2 removed them from
  the zman selection
status: Draft
assignee: []
created_date: '2026-12-15T21:41:56Z'
labels: []
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found during TASK-57.2. Candle lighting and Havdalah are no longer selectable zmanim (owner decision, TASK-57.2 point 4); parseSelectedZmanim now drops them from saved selections. The Zmanim and Today widgets list the user's selection (WidgetZmanim.selectedZmanimOn), so users who had selected them lose those rows in the widgets, and nextSelectedZman no longer counts them. Decide whether widgets should show the day's candle lighting / havdalah on their own (as the day card does) or whether the change is acceptable. Reference: TASK-57.2.
<!-- SECTION:DESCRIPTION:END -->
