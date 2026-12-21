---
id: DRAFT-46
title: >-
  Tisha B'Av nidcheh: fast notice posted on Shabbat, and Shabbat shows a plain
  Havdalah
status: Draft
assignee: []
created_date: '2026-12-20T21:42:40Z'
updated_date: '2026-12-21T19:15:02Z'
labels:
  - notifications
  - halacha
  - needs-owner
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found with scripts/dayinfo during TASK-120 (evidence: /Users/daniel/.paseo/evidence/task-120/tisha-bav-2029-jerusalem.txt).

When Tisha B'Av is nidcheh (9 Av on Shabbat, fast on Sunday; e.g. 2029-07-21/22, Jerusalem):
- The daily run posts the fast notice "the day before", so on Shabbat 9 Av ("Tisha B'Av · Begins 19:42 · Ends 20:22"). TASK-111 stopped candle-lighting notices on Shabbat and Yom Tov. The owner may want the fast notice on Friday instead, or on both days.
- The Saturday day card shows "Havdalah 20:23" as on any Shabbat. The fast begins at Shabbat's sunset (19:42), before that havdalah. On motzaei Shabbat Tisha B'Av havdalah over wine is put off to Sunday night, and only the blessing over fire is said on Saturday night. The owner should decide whether the card should say so, and whether Sunday night should show a havdalah.

The same "notice on Shabbat/Yom Tov" question applies to holiday notices, e.g. "Rosh Hashanah begins tomorrow" on a Friday is fine, but holiday notices are posted on Shabbat and Yom Tov days too (e.g. "Today is Rosh Hashanah" on Sat 2026-09-12).
<!-- SECTION:DESCRIPTION:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
From TASK-122: when the eve of Tisha B'Av is Shabbat (for example 2029-07-21), the day sheet keeps the Shabbat card (with havdalah) first. The new 'Erev Tisha B'Av' card with 'Fast begins' comes second, so the collapsed sheet doesn't show it. On a weekday eve it is first. Evidence: /tmp/TASK-122/render/b05_daysheet-peek_2029-07-21_jerusalem_en.png. Options: put 'Fast begins' on that Shabbat card beside havdalah, and/or mention the fast on Friday's card; or accept it.
<!-- SECTION:NOTES:END -->
