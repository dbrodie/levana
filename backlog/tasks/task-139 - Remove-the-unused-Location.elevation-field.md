---
id: TASK-139
title: Remove the unused Location.elevation field
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-23T16:05:39Z'
updated_date: '2026-12-23T17:53:15Z'
field_updated_at:
  content: '2026-12-23T17:53:10.695Z'
  status: '2026-12-23T17:53:15.591Z'
  assignee: '2026-12-23T17:53:15.591Z'
labels:
  - cleanup
  - location
dependencies: []
workflow_history:
  - at: '2026-12-23T17:52:58Z'
    status: To Do
  - at: '2026-12-23T17:53:15Z'
    from: To Do
    status: In Progress
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found in TASK-135. Since TASK-132/133.1 no time reads `Location.elevation`: every calendar is built by `ZmanimMethodCalendar.calendar(date, location, height)` from the city data's height, and TASK-135 made a new GPS fix store 0. The field survives only in stored JSON (legacy fixes with their GPS altitude, pre-v0.4.7 cities with the list's height, e.g. Tiberias -200), dayinfo's `--location LAT,LON,ELEV,...` header, and tests. Proposal: drop the field (check the Json config ignores unknown keys first), change dayinfo's `--location` to ignore or reject the elevation part, and update the tests that set it (`ZmanimRepositoryTest` "a GPS fix's altitude is never used", `SavedCitiesUpgradeTest`). Low priority: nothing is wrong today.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Location.elevation is removed; stored settings with the old field (legacy GPS fixes, pre-v0.4.7 cities such as Tiberias -200) still load
- [ ] #2 dayinfo --location accepts the old LAT,LON,ELEV,ZONE form (ignoring ELEV, documented) or rejects it with a clear error; the README matches
<!-- AC:END -->
