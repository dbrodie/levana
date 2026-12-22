---
id: TASK-131
title: >-
  Show Ta'anit Bechorot on Erev Pesach (or the Thursday before when Erev Pesach
  is Shabbat)
status: Done
assignee:
  - '@claude'
created_date: '2026-12-22T11:56:28Z'
updated_date: '2026-12-22T12:24:44Z'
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
- [x] #1 Ta'anit Bechorot shows on 14 Nisan, and on Thursday 12 Nisan when 14 Nisan is Shabbat, using KosherJava's isTaanisBechoros()
- [x] #2 Shown on the day sheet, month view, agenda and dayinfo in English and Hebrew; TERMINOLOGY.md lists the names
- [x] #3 No fast notification and no fast times for it
- [x] #4 Tests cover 2025 (moved to Thursday) and 2027 (on Erev Pesach), Israel and Diaspora; affected baselines re-recorded and reviewed
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. HolidayMapper: add a TAANIT_BECHOROT holiday, category MINOR (MINOR is never notified, never gets fast times, the fast card/eve card/fast reminders all filter on FAST).
2. CalendarRepository.getDayInfo: add it to holidays when jc.isTaanisBechoros (after Erev Pesach on 14 Nisan). toHebrewDay: on 12 Nisan (no yomTov) the month cell chip shows it; on 14 Nisan Erev Pesach keeps the chip.
3. Icon: ObservanceKind maps it to FAST by name (icon only; category stays MINOR).
4. Docs: TERMINOLOGY.md row and SPELLINGS.md list.
5. Tests: CalendarRepository unit test for 2025-04-10/11/12 and 2027-04-21, Israel and Diaspora; fast reminders/day cards don't pick it up. dayinfo renders to /tmp/TASK-131. Gate + verifyRoborazziDebug; re-record only failing baselines.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Implemented: HolidayMapper.TAANIT_BECHOROT (MINOR), added in CalendarRepository.getDayInfo and the month cell chip (toHebrewDay, after Yom Tov/Rosh Chodesh, so on 14 Nisan Erev Pesach keeps the chip and the day sheet/agenda show both). MINOR keeps it out of fast reminders (FAST filter), holiday notices (TORAH/RABBINIC only), fast key times and the Erev-fast card; ZmanimRepository.getFastTimes is null for it (yomTovIndex-based). ObservanceKind maps it to the FAST icon by name (icon only). TERMINOLOGY.md row and SPELLINGS.md list updated.

Verification: TaanitBechorotTest (2025-04-10 Thursday, 13/14 Nisan absent/Erev Pesach only; 2027-04-21 with Erev Pesach; Israel and Diaspora; no fast reminders, no fast times, no key times). Gate + :app:verifyRoborazziDebug BUILD SUCCESSFUL (/tmp/TASK-131/gate1.log); no baseline changed. dayinfo reports /tmp/TASK-131/dayinfo.txt (both dates, New York Diaspora and Jerusalem Israel, en and he): 'Ta'anit Bechorot [MINOR]' / 'תענית בכורות [MINOR]'. With notifyFasts=true, 9-10 Apr 2025: Reminders none (/tmp/TASK-131/reminders.txt). Renders (daysheet, month, agenda) in /tmp/TASK-131/renders, reviewed: quiet card with fast icon, no times; month chip on 10 Apr 2025; on 21 Apr 2027 day sheet shows Erev Pesach card then Ta'anit Bechorot.

CI run 51055435560 passed on master (72a3c70d3352ae3ebf8dbaedcaa00bd4d0b7f8a7).
<!-- SECTION:NOTES:END -->
