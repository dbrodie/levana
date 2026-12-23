---
id: DRAFT-81
title: >-
  Route the walkthrough illustrations' Hebrew dates through HebrewCalendar after
  TASK-57.20
status: Draft
assignee: []
created_date: '2026-12-23T18:51:08Z'
labels:
  - architecture
  - walkthrough
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Origin: TASK-138. `ui/walkthrough/WalkthroughIllustrations.kt` builds `JewishCalendar(date)` directly in two places, `jewishDate()` and `parasha()`. It is the one listed exception in `CalendarContextSourceTest` ("a JewishCalendar is constructed only by the calendar context").

It is correct today: the samples are fixed Shabbatot in Oct–Nov 2026 (Vayera, Chayei Sarah), when the Israel and Diaspora parasha cycles agree, and the date text needs no mode. TASK-138 left the file alone because TASK-57.20 was reorganising the walkthrough in parallel.

Proposal, once TASK-57.20 has merged:
- Use `JewishDate` for the date-only reads.
- Use `HebrewCalendar.of(…, inIsrael = <the page's mode or false>, …)` for the parasha.
- Remove the exception from `CalendarContextSourceTest`. Its stale-entry check fails until the exception is removed, so the guard forces that step.
<!-- SECTION:DESCRIPTION:END -->
