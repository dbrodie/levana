---
id: DRAFT-76
title: >-
  One place for every calculation: review the whole code after the zmanim
  methods (starting with the two candles-tonight definitions)
status: Draft
assignee: []
created_date: '2026-12-23T12:56:05Z'
updated_date: '2026-12-23T17:53:11Z'
labels:
  - architecture
  - cleanup
  - zmanim
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Origin: TASK-121 halachic review — Fable KosherJava section and Astra section 5 (/tmp/task-121-reviews/fable/REPORT.md, /tmp/task-121-reviews/astra/REPORT.md). Owner (2026-12-23): a cleanup; once the zmanim methods (TASK-133) are done, expand it into a review of the whole code to make sure everything uses one place for every calculation.

Found by the review: "is there candle lighting tonight" has two definitions. CalendarRepository computes hasCandles as Friday || isErevYomTov || isErevYomTovSheni (KosherJava's hasCandleLighting() / isTomorrowShabbosOrYomTov() written out); ZmanimRepository uses tomorrow's isAssurBemelacha. They agree on every tested date (month chip vs reminder) but are two definitions of one fact. Both reviews suggest one shared transition function for chips, cards and alerts (keeping the Friday exception, delayed lighting and the walk to the final exit, which a boolean can't supply).

Scope when expanded (after TASK-133): go over every derived time and day fact — candle lighting, havdalah, fasts, Omer, Tonight/next-zman, holiday names, chips, cards, Agenda, widgets, notifications, dayinfo — and make each come from one calculation in one place, with the resolved context (Israel mode, location, method) passed in rather than rebuilt (see the HolidayTheme draft from the same review).
<!-- SECTION:DESCRIPTION:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
The HolidayTheme bug and the single resolved-context source from DRAFT-75 are TASK-138 (owner, 2026-12-23); this draft stays the whole-code review.
<!-- SECTION:NOTES:END -->
