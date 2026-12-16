---
id: DRAFT-15
title: Walkthrough sample texts truncate on a 12-hour clock
status: Draft
assignee: []
created_date: '2026-12-16T08:14:01Z'
labels:
  - walkthrough
  - design-review
  - store-listing
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found in TASK-57.11. The walkthrough illustrations now follow the device's 12/24-hour setting, and the 12-hour form is wider. Two cards that fitted with 24-hour samples now truncate (English, Robolectric baselines):
- Agenda illustration: the sample event "Dinner at the Levis" reads "Dinner at the Le…" beside "7:00 PM" (`app/src/test/screenshots/walkthrough_agenda_en_light.png`).
- Reminders illustration at 200% font on a 640dp-high phone: the first card's title reads "Candle lighting at 4:23 …" (`walkthrough_next_scroll_large_font_top.png`). At 100% it fits.
The real Agenda truncates long titles the same way, so this is cosmetic. Proposal: shorten the sample event name (both languages), or let the illustration's notification titles take two lines. Evidence: /Users/daniel/.paseo/evidence/task-57.11/roborazzi-compare/.
<!-- SECTION:DESCRIPTION:END -->
