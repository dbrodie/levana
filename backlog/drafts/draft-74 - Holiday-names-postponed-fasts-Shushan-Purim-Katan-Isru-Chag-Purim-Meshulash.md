---
id: DRAFT-74
title: >-
  Holiday names: postponed fasts, Shushan Purim Katan, Isru Chag, Purim
  Meshulash
status: Draft
assignee: []
created_date: '2026-12-23T12:56:05Z'
labels:
  - holidays
  - halacha
  - wording
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Origin: TASK-121 halachic review — Astra finding 12 and Fable finding 11 (/tmp/task-121-reviews/astra/REPORT.md, /tmp/task-121-reviews/fable/REPORT.md, /tmp/task-121-reviews/astra/data/sunday.txt, /tmp/task-121-reviews/astra/data/modern.txt). Owner (2026-12-23): a draft, with what KosherJava provides. Simchat Torah in Israel is out of scope (owner).

Missing or unmarked names:
- Postponed fasts are not marked: 17 Tammuz on Sunday 2029-07-01, Tisha B'Av 2029-07-22, Gedaliah 2024-10-06 show the plain name. Proposal: "(postponed)" / "נדחה"; also Taanit Esther brought forward to Thursday ("נקדם"/"advanced").
- Shushan Purim Katan (15 Adar I) is missing after Purim Katan (e.g. 2027-02-22).
- Isru Chag is not shown.
- Purim Meshulash in Jerusalem (e.g. 2025-03-14..16: Purim Friday for most of the world, Shushan Purim in Jerusalem spread over Friday-Sunday) isn't explained; the app shows Purim, Shushan Purim, then nothing on the Sunday. Don't map all of Israel to the walled-city practice.
- (Fable) Yom Kippur Katan and BeHaB are unmapped; fine for a simple app, listed for completeness.

What KosherJava 3.1.0 provides (checked with javap on the bundled jar):
- yomTovIndex constants SHUSHAN_PURIM_KATAN (34), ISRU_CHAG (35), YOM_KIPPUR_KATAN (36), PURIM_KATAN (27), SHUSHAN_PURIM (26); methods isIsruChag(), isYomKippurKatan(), isTaanis(), isTaanisBechoros() (already used, TASK-131).
- Postponed fasts: the yomTovIndex is returned on the day the fast is actually observed (e.g. 17 Tammuz index on 18 Tammuz when 17 is Shabbat), but there is no "nidche" flag; postponement can be detected by comparing the Hebrew day of month with the fast's nominal date (17 Tammuz, 9 Av, 3 Tishrei, 13 Adar).
- Purim: setIsMukafChoma(boolean) / isPurim() decide which day is Purim for a walled city; there is no Purim Meshulash flag — it has to be derived (15 Adar on Shabbat, Jerusalem only).
- Levana maps names in data/HolidayMapper.kt and builds days in data/CalendarRepository.kt; the review's line references are as of 2026-12-21 (before the KosherJava 3.1.0 migration, TASK-130).
<!-- SECTION:DESCRIPTION:END -->
