---
id: DRAFT-60
title: Show the chametz deadlines on Erev Pesach
status: Draft
assignee: []
created_date: '2026-12-22T12:01:14Z'
updated_date: '2026-12-23T17:52:57Z'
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

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner decision (2026-12-23): chametz times are their own piece of work, done after the zmanim presets are set; not part of the presets task.

Research input (/tmp/zmanim-presets-v3/REPORT.md section 2.1.4, and each preset's table):
- Per preset: 4 and 5 hours of the preset's own MGA day, usually with a GRA line beside it. Chabad uses the Baal HaTanya day (getSofZmanAchilasChametzBaalHatanya / getSofZmanBiurChametzBaalHatanya); Ashkenaz 72 minutes uses the 72-fixed-minute day; Eretz Yisrael the 19.75° day; Sephardi the 72-seasonal-minute day.
- Ashkenaz degrees is split: MyZmanim's default and Manchester use the 16.1° day (the same day as the preset's Shema row); the OU guide and 12 other US publishers print the 72-fixed-minute day (5 min later for eating and 2½ for burning in Brooklyn, 14 and 7 in London). The research recommends two labelled lines, 'MGA (16.1°)' and 'GRA'; confidence medium (which line MyZmanim's printed shul calendars use is unknown).
- Erev Pesach on Shabbat: every source burns on Friday at Friday's own five-hour time; eating and nullification stay on Shabbat (Hebcal, Lakewood blog, R' Hoenig, Ezras Torah 5781, Manchester letter).

Coordinator (2026-12-23): the zmanim methods are decided (TASK-133). When this is picked up, the chametz deadlines follow the selected method's day: its MGA line(s) (16.1°, 72 min, 19.75°, 72 seasonal min, as each method defines the MGA day) and the GRA line, the same way the Shema/tefillah rows do; Chabad uses the Baal HaTanya day. The rule text belongs in ZmanimMethodCalendar beside the calculation, as TASK-133.3 does.
<!-- SECTION:NOTES:END -->
