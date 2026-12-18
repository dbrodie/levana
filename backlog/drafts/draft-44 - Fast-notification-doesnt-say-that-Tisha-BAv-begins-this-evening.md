---
id: DRAFT-44
title: Fast notification doesn't say that Tisha B'Av begins this evening
status: Draft
assignee: []
created_date: '2026-12-18T08:38:30Z'
labels:
  - notifications
  - ux
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found during TASK-119. DailyNotificationWorker.handleFasts posts every fast notification the day before the fast, with "Begins HH:MM" (notification_fast_begins) and "Ends HH:MM". For a minor fast, Begins is the next morning's alot. For Tisha B'Av it is the sea-level sunset of the day the notification is posted, so the fast starts that same evening. The text shows only a time with no day, so "Begins 19:42" reads the same as a minor fast's next-morning start. That is easy to misread as tomorrow evening. Proposal: for Tisha B'Av, say "Begins this evening at HH:MM" (or "today"), in both languages. Owner wording call. Not changed in TASK-119, which keeps to the sunset definition.
<!-- SECTION:DESCRIPTION:END -->
