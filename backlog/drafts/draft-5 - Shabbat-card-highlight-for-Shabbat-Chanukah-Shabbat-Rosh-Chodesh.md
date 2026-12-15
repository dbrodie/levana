---
id: DRAFT-5
title: Shabbat card highlight for Shabbat Chanukah / Shabbat Rosh Chodesh
status: Draft
assignee: []
created_date: '2026-12-15T22:54:41Z'
labels: []
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found in TASK-68. The Figma Chanukah & Rosh Chodesh Friday frame (117:7996) shows the Shabbat card highlight 'Shabbat Chanukah · Rosh Chodesh'. The app's highlight comes from DayInfo.specialShabbat (KosherJava special Shabbatot: Shekalim, Zachor, Parah, Hachodesh, Shuva, Hagadol, …), which does not name Shabbat Chanukah or Shabbat Rosh Chodesh, so the app shows no highlight on 2026-12-11. Proposal: derive these in buildDayCards from the coming Shabbat's holidays (Chanukah, Rosh Chodesh, and Machar Chodesh if wanted), EN/HE strings, DayCardsTest cases. Evidence: /Users/daniel/.paseo/evidence/task-68/figma/117-7996_chanukah_rc_friday_light.png vs app/day_panel_chanukah_rosh_chodesh_friday_en_light.png.
<!-- SECTION:DESCRIPTION:END -->
