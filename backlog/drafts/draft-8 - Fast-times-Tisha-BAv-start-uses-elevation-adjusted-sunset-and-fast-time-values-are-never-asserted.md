---
id: DRAFT-8
title: >-
  Fast times: Tisha B'Av start uses elevation-adjusted sunset, and fast-time
  values are never asserted
status: Draft
assignee: []
created_date: '2026-12-16T05:50:06Z'
updated_date: '2026-12-16T05:50:14Z'
labels:
  - bug
  - test
  - halachic
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found during TASK-69 (test-suite review).

ZmanimRepository.getFastTimes (app/src/main/java/ninja/doskey/app/levana/data/ZmanimRepository.kt, Tisha B'Av branch ~line 247) starts Tisha B'Av at `prevCzc.sunset`, the elevation-adjusted sunset, while every other sunset in the repository uses `seaLevelSunset` since db0a503 (ZmanimRepositoryTest's sea-level test). For an elevated location (Jerusalem, 754 m) the fast would start a little later than the sunset the app shows elsewhere.

No test asserts fast-time values: data/ tests only check null at the pole (ZmanimHighLatitudeTest) and non-null in Jerusalem. Nothing checks Tisha B'Av starting at the previous day's sunset, or minor fasts running alot to tzeit.

To do: decide the intended sunset (owner/halachic call), fix if needed, and add value tests for one minor fast and Tisha B'Av (incl. Tisha B'Av nidcheh) for an elevated and a sea-level city.
<!-- SECTION:DESCRIPTION:END -->
