---
id: DRAFT-50
title: Yom Tov right after Shabbat begins at nightfall, not sunset
status: Draft
assignee: []
created_date: '2026-12-21T19:09:13Z'
labels:
  - notifications
  - holidays
  - halacha
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found in TASK-123. The shared start rule (`ZmanimRepository.getObservanceStart`, sunset of the previous day) is what the task asked for. But when the eve is Shabbat (Erev Pesach 2025, Shavuot or Rosh Hashanah on Sunday), Yom Tov's candles and melacha change only after Shabbat ends (tzait/havdalah time). From sunset on Shabbat the notice says "Pesach has begun", and before it "begins tonight". Both are correct about the Hebrew date. Nothing tells the user the evening starts with Shabbat's end.

Evidence: `/tmp/TASK-123/dayinfo_2025_erev_pesach_shabbat.txt`.

Proposal: a halachic reviewer decides whether the notice should add "after Shabbat" / "במוצאי שבת" when the eve is Shabbat. Also whether "has begun" should wait for nightfall there. If so, it fits next to the candle-lighting texts (DRAFT-44..46).
<!-- SECTION:DESCRIPTION:END -->
