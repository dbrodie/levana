---
id: DRAFT-60
title: Show the chametz deadlines on Erev Pesach
status: Draft
assignee: []
created_date: '2026-12-22T12:01:14Z'
labels:
  - halacha
  - holidays
  - zmanim
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found by TASK-130 while listing KosherJava capabilities.
- 3.1.0 returns the chametz zmanim only on Erev Pesach (null on other days) and adds the generic `getSofZmanAchilasChametz(start, end, synchronous)` / `getSofZmanBiurChametz(...)` plus `...MGA72MinutesZmanis` variants. Levana shows neither the deadline to eat chametz nor the deadline to burn it.
- When Erev Pesach is Shabbat, KosherJava gives no Friday burn time. Jerusalem, 3.1.0 with the fixed solar radius: Friday 2025-04-11 returns null for the eat and burn times (GRA and MGA 72), while Shabbat 2025-04-12 returns them (eat GRA 10:31, burn GRA 11:35, burn MGA 72 11:23 local). The chametz is burned on Friday that year, so the app must compute Friday's burn time itself. Harness: /tmp/TASK-130/harness/chametz/Chametz.java, output out.txt.

Proposal: an Erev Pesach card line with the two chametz deadlines, and on the Friday before an Erev Pesach that falls on Shabbat, the burn time computed for that Friday.

Ta'anit Bechorot is its own task (TASK-131). Which opinion the chametz times use (GRA / MGA 72 / MGA 16.1°) depends on the zmanim presets decision (TASK-121 finding 8).
<!-- SECTION:DESCRIPTION:END -->
