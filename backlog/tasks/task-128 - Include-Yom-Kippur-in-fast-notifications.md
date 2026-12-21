---
id: TASK-128
title: Include Yom Kippur in fast notifications
status: To Do
assignee: []
created_date: '2026-12-21T21:08:20Z'
labels:
  - notifications
  - halacha
  - fasts
dependencies: []
priority: medium
ordinal: 145000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner decision (2026-12-21, from TASK-121 review): the fast notice the day before also covers Yom Kippur.

Today `ZmanimRepository.getFastTimes` only knows the minor fasts and Tisha B'Av (17 Tammuz, Tisha B'Av, Tzom Gedalya, 10 Tevet, Ta'anit Esther), so `fastReminders` in `DailyNotificationWorker.kt` never announces Yom Kippur.

Design:
- Yom Kippur starts at the previous day's sunset, like Tisha B'Av (shown as Shkia, with the eve's candle lighting before it), and ends at the same time as the end of Shabbat and Yom Tov (havdalah), not at the minor-fast end.
- The notice follows the TASK-123 wording rules (tonight / tomorrow from the posting moment) and the device position, like the other fast notices.
- Check the Yom Kippur Yom Tov card and the holiday notice so the user doesn't get two notices that say different things for the same evening; combine or keep them consistent.
- When the presets work (finding 8) changes the end of Shabbat, the Yom Kippur end must follow it.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Yom Kippur gets a fast notice the day before, with start at the eve's sunset and end at the end-of-Yom-Tov time
- [ ] #2 Its times match the Yom Kippur card and havdalah shown in the app
- [ ] #3 No two conflicting notices for the same evening; tests cover posting in the morning and after sunset on the eve
<!-- AC:END -->
