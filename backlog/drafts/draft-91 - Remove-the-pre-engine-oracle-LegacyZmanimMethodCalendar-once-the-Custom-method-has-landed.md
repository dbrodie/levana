---
id: DRAFT-91
title: >-
  Remove the pre-engine oracle LegacyZmanimMethodCalendar once the Custom method
  has landed
status: Draft
assignee: []
created_date: '2026-12-28T15:03:24Z'
labels:
  - zmanim
  - tests
  - cleanup
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
TASK-134.1 kept the pre-engine ZmanimMethodCalendar verbatim in the test sources (`app/src/test/java/ninja/doskey/app/levana/data/LegacyZmanimMethodCalendar.kt`) as the oracle ZmanimMethodEngineTest compares the engine to, to the nanosecond. It is useful while TASK-134.2 reworks the engine, but it duplicates the old method code and must be edited for any intended change to a preset. Once TASK-134.2 is merged, delete it and ZmanimMethodEngineTest's two oracle tests; ZmanimMethodGoldenTest's committed snapshot (times as shown, texts) remains the regression lock for the presets.

Originating task: TASK-134.1.
<!-- SECTION:DESCRIPTION:END -->
