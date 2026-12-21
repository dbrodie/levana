---
id: TASK-130
title: Migrate to the newest KosherJava release
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-21T21:32:41Z'
updated_date: '2026-12-21T21:32:41Z'
labels:
  - dependencies
  - zmanim
  - halacha
dependencies: []
priority: high
ordinal: 147000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner request (2026-12-21): move Levana from KosherJava 2.5.0 to the newest KosherJava release.

Scope:
- Find the newest release (Maven Central / GitHub releases of KosherJava/zmanim) and read its changelog and the API changes between 2.5.0 and it (renamed or removed classes and methods, e.g. changes around ComplexZmanimCalendar/ZmanimCalendar, elevation handling, new methods, deprecations, behaviour changes in existing methods).
- Update the dependency and every call site (ZmanimRepository, CalendarRepository, HolidayMapper, candle-lighting code, Omer, notifications, widgets, dayinfo tools, tests).
- **Behaviour must not change silently.** Where the new version computes a different time or holiday result for the same call, or a method's meaning changed, do not pick an answer: list it as an owner question with the evidence (dates, cities, old vs new value, the KosherJava commit or changelog entry). Prove 'no change' with a before/after comparison of dayinfo output (e.g. a year of --all-zmanim --all-reminders for Jerusalem, New York, London and one southern-hemisphere city) and the existing tests.
- Note new capabilities relevant to open work: the zmanim presets (finding 8 of TASK-121), negative elevation (DRAFT-47), Ta'anit Bechorot, chametz times, Shemini Atzeret/Simchat Torah in Israel, rounding.
- Check the licence (LGPL) and THIRD_PARTY_NOTICES, APK size and minSdk/desugaring compatibility.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 The app builds against the newest KosherJava release; the gate and Roborazzi verification pass
- [ ] #2 A before/after dayinfo comparison over a year for several cities shows no unexplained difference; every difference is listed as an owner question with evidence
- [ ] #3 API renames, removals and deprecations are handled; no deprecated KosherJava call remains without a recorded reason
- [ ] #4 THIRD_PARTY_NOTICES and the specs name the new version; new capabilities relevant to open work are listed in the notes
<!-- AC:END -->
