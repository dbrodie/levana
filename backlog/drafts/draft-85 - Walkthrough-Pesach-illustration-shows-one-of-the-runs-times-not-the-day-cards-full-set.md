---
id: DRAFT-85
title: >-
  Walkthrough Pesach illustration shows one of the run's times, not the day
  card's full set
status: Draft
assignee: []
created_date: '2026-12-23T21:26:16Z'
labels:
  - walkthrough
  - daysheet
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found in TASK-145. The day sheet's Yom Tov card now shows the whole run's times (each evening's candle lighting and the final havdalah, labelled by weekday; `runKeyTimes` in ui/daydetail/DayCards.kt). The walkthrough's Holidays page (`HolidaysIllustration` in ui/walkthrough/WalkthroughIllustrations.kt) still hand-builds the Pesach card with a single key time: havdalah in Israel, or the second night's candle lighting in the Diaspora. The illustration exists to show the Israel/Diaspora difference, so it was left alone in TASK-145, to keep the walkthrough page's height. Proposal: the owner decides whether the illustration shows the app's full card (`runKeyTimes(SAMPLE_PESACH)`; Israel 2 rows + Rabbeinu Tam, Diaspora 3–4 rows + Rabbeinu Tam), or keeps the one row that differs.
<!-- SECTION:DESCRIPTION:END -->
