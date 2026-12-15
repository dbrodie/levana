---
id: DRAFT-4
title: 'Omer day card: Hebrew count nusach line as designed in Figma'
status: Draft
assignee: []
created_date: '2026-12-15T22:54:41Z'
labels: []
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found in TASK-68. The Figma Omer card (Chol Hamoed Pesach + Omer frame, now on Screens Light 117:8397) shows subtitle 'Day 3' and a detail line with the Hebrew count 'היום שלושה ימים לעומר'. The app shows only the English count ('Day 16, which is 2 weeks and 2 days of the Omer') because no Hebrew nusach formatter exists (OmerCountText.kt has only the KosherJava day label). Needs a decision on nusach (לעומר / בעומר, weeks phrasing) and a formatter with tests; then subtitle 'Day n' (+ weeks) and detail = nusach. Evidence: /Users/daniel/.paseo/evidence/task-68/figma/117-8397_cholhamoed_omer_light.png vs app/day_panel_rosh_chodesh_omer_en_light.png.
<!-- SECTION:DESCRIPTION:END -->
