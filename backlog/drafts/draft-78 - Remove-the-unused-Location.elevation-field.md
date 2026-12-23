---
id: DRAFT-78
title: Remove the unused Location.elevation field
status: Draft
assignee: []
created_date: '2026-12-23T16:05:39Z'
labels:
  - cleanup
  - location
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found in TASK-135. Since TASK-132/133.1 no time reads `Location.elevation`: every calendar is built by `ZmanimMethodCalendar.calendar(date, location, height)` from the city data's height, and TASK-135 made a new GPS fix store 0. The field survives only in stored JSON (legacy fixes with their GPS altitude, pre-v0.4.7 cities with the list's height, e.g. Tiberias -200), dayinfo's `--location LAT,LON,ELEV,...` header, and tests. Proposal: drop the field (check the Json config ignores unknown keys first), change dayinfo's `--location` to ignore or reject the elevation part, and update the tests that set it (`ZmanimRepositoryTest` "a GPS fix's altitude is never used", `SavedCitiesUpgradeTest`). Low priority: nothing is wrong today.
<!-- SECTION:DESCRIPTION:END -->
