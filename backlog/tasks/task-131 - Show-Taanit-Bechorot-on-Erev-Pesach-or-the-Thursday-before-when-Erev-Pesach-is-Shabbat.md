---
id: TASK-131
title: >-
  Show Ta'anit Bechorot on Erev Pesach (or the Thursday before when Erev Pesach
  is Shabbat)
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-22T11:56:28Z'
updated_date: '2026-12-22T12:09:49Z'
labels:
  - holidays
  - halacha
dependencies: []
priority: medium
ordinal: 148000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner request (2026-12-22), from the TASK-121 review (Astra #12, Fable #11): the app never shows Ta'anit Bechorot, the fast of the firstborn.

KosherJava already provides the date: `JewishCalendar.isTaanisBechoros()` (in 2.5.0 and 3.1.0). Checked on 3.1.0: true on 14 Nisan, and on Thursday 12 Nisan when 14 Nisan is Shabbat (2025-04-10 true; 2025-04-11 and 2025-04-12 false; 2027-04-21 true).

Scope:
- Show 'Ta'anit Bechorot' / 'תענית בכורות' as an observance on that date: day sheet, month chip / day cell marker, agenda and dayinfo, like the other minor observances. In 2025 it appears on Thursday 12 Nisan, not on Erev Pesach.
- It is a quiet marker. It applies only to firstborns and is customarily released by a siyum. Do **not** add it to the fast notifications, and do not show fast begin/end times for it, unless the owner decides otherwise.
- Add the names to specs/TERMINOLOGY.md, in English and Hebrew.
- Chametz times on Erev Pesach are **not** part of this task: they depend on the zmanim presets decision.

Start after TASK-130 (KosherJava 3.1.0) is merged, since that task rewrites the KosherJava calls in CalendarRepository and HolidayMapper.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Ta'anit Bechorot shows on 14 Nisan, and on Thursday 12 Nisan when 14 Nisan is Shabbat, using KosherJava's isTaanisBechoros()
- [ ] #2 Shown on the day sheet, month view, agenda and dayinfo in English and Hebrew; TERMINOLOGY.md lists the names
- [ ] #3 No fast notification and no fast times for it
- [ ] #4 Tests cover 2025 (moved to Thursday) and 2027 (on Erev Pesach), Israel and Diaspora; affected baselines re-recorded and reviewed
<!-- AC:END -->
