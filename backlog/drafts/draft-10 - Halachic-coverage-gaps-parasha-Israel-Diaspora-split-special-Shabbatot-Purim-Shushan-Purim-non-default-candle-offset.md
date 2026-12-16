---
id: DRAFT-10
title: >-
  Halachic coverage gaps: parasha Israel/Diaspora split, special Shabbatot,
  Purim/Shushan Purim, non-default candle offset
status: Draft
assignee: []
created_date: '2026-12-16T05:50:07Z'
updated_date: '2026-12-16T05:50:14Z'
labels:
  - test
  - halachic
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found during TASK-69 (test-suite review); no bug is known, these paths simply have no unit test:
- Parasha when Israel and the Diaspora read different portions (e.g. a Shabbat that is the Diaspora's 8th day of Pesach or 2nd day of Shavuot): no test that the inIsrael flag reaches the parasha (data/CalendarRepository). Existing parasha asserts are Vayera / Chayei Sara and the English name table.
- Special Shabbatot (Shekalim, Zachor, Parah, HaChodesh, HaGadol, Shuva, Chazon, Nachamu): CalendarRepository.getSpecialShabbat has no test.
- Purim vs Shushan Purim (and HolidayMapper in general): no mapping test in data/.
- Candle-lighting offset other than 18 min: every oracle (VerifyHolyDayTransitionsTest) uses 18; notification tests with 40 compare against getShabbatInfo itself.
- Calendar facts asserted only inside a widget test (MonthWidgetSnapshotsTest): HolidayCategory.TORAH for the 8th day of Pesach / 23 Tishrei by Israel vs Diaspora, and the Purim Katan label; these belong in a CalendarRepository test.
To do: add JVM tests in data/ against hard-coded published values (e.g. Hebcal) for a few years each.
<!-- SECTION:DESCRIPTION:END -->
