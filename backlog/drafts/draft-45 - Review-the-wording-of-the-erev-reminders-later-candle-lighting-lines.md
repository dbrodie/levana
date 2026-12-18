---
id: DRAFT-45
title: Review the wording of the erev reminder's later candle-lighting lines
status: Draft
assignee: []
created_date: '2026-12-18T08:57:34Z'
labels:
  - notifications
  - i18n
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
TASK-111 added a line per later candle lighting of a Shabbat/Yom Tov run to the erev reminder. Chosen wording (strings `notification_candle_lighting_later_night` / `notification_candle_lighting_later`):
- English: "Candle lighting Saturday night 7:50 PM" when lit at nightfall; "Candle lighting Friday 7:46 PM" when lit before sunset (Yom Tov into Shabbat). Full weekday, matching the existing "Yom Tov ends Sunday 7:49 PM" in the same notice; the owner's example used "Sat night".
- Hebrew: "הדלקת נרות יום שבת בלילה בשעה 19:50" / "הדלקת נרות יום שישי בשעה 19:46", built from Java's Hebrew weekday names. A native phrasing such as "במוצאי שבת" or "ליל ..." would need per-weekday strings.
Evidence: /Users/daniel/.paseo/evidence/task-111/03-notification-expanded.png; tests in NotificationTextsTest (candleLightingLaterLines*). Proposal: the owner confirms or changes the wording; only the two strings in each language need to change (and those tests).
<!-- SECTION:DESCRIPTION:END -->
