---
id: DRAFT-40
title: >-
  Calendar header subtitle truncates on a 360dp phone (Hebrew grid mode,
  English)
status: Draft
assignee: []
created_date: '2026-12-17T19:49:40Z'
labels:
  - design-review
  - ui
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found during TASK-57.4.8. On a 360x640dp window at font scale 1.0, in English with the Hebrew grid mode, the header subtitle (Gregorian range) is cut mid-date: "Jan 9, 2027 – Feb 7," with the year missing. The subtitle shares its row with the Hebrew/Gregorian mode toggle. Evidence: /Users/daniel/.paseo/evidence/task-57.4.8/robolectric/six_row_hebrew_small_x1.0_en_light.png. Hebrew UI ("9 בינו׳ 2027 – 7 בפבר׳ 2027") fits. Proposal: shorten the range when it doesn't fit (drop the first year when both dates share it: "Jan 9 – Feb 7, 2027"), or let the subtitle wrap or ellipsize properly.
<!-- SECTION:DESCRIPTION:END -->
