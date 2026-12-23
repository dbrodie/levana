---
id: DRAFT-46
title: >-
  Notices around Shabbat and Yom Tov: Tisha B'Av nidcheh, Yom Tov after Shabbat,
  notice timing
status: Draft
assignee: []
created_date: '2026-12-20T21:42:40Z'
updated_date: '2026-12-23T17:52:23Z'
labels:
  - notifications
  - halacha
  - needs-owner
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Merged by the coordinator on the owner's instruction (2026-12-23) from DRAFT-46, DRAFT-50, DRAFT-51. Each part is kept in full below.

## Part from DRAFT-46: Tisha B'Av nidcheh: fast notice posted on Shabbat, and Shabbat shows a plain Havdalah

Found with scripts/dayinfo during TASK-120 (evidence: /Users/daniel/.paseo/evidence/task-120/tisha-bav-2029-jerusalem.txt).

When Tisha B'Av is nidcheh (9 Av on Shabbat, fast on Sunday; e.g. 2029-07-21/22, Jerusalem):
- The daily run posts the fast notice "the day before", so on Shabbat 9 Av ("Tisha B'Av · Begins 19:42 · Ends 20:22"). TASK-111 stopped candle-lighting notices on Shabbat and Yom Tov. The owner may want the fast notice on Friday instead, or on both days.
- The Saturday day card shows "Havdalah 20:23" as on any Shabbat. The fast begins at Shabbat's sunset (19:42), before that havdalah. On motzaei Shabbat Tisha B'Av havdalah over wine is put off to Sunday night, and only the blessing over fire is said on Saturday night. The owner should decide whether the card should say so, and whether Sunday night should show a havdalah.

The same "notice on Shabbat/Yom Tov" question applies to holiday notices, e.g. "Rosh Hashanah begins tomorrow" on a Friday is fine, but holiday notices are posted on Shabbat and Yom Tov days too (e.g. "Today is Rosh Hashanah" on Sat 2026-09-12).

## Part from DRAFT-50: Yom Tov right after Shabbat begins at nightfall, not sunset

Found in TASK-123. The shared start rule (`ZmanimRepository.getObservanceStart`, sunset of the previous day) is what the task asked for. But when the eve is Shabbat (Erev Pesach 2025, Shavuot or Rosh Hashanah on Sunday), Yom Tov's candles and melacha change only after Shabbat ends (tzait/havdalah time). From sunset on Shabbat the notice says "Pesach has begun", and before it "begins tonight". Both are correct about the Hebrew date. Nothing tells the user the evening starts with Shabbat's end.

Evidence: `/tmp/TASK-123/dayinfo_2025_erev_pesach_shabbat.txt`.

Proposal: a halachic reviewer decides whether the notice should add "after Shabbat" / "במוצאי שבת" when the eve is Shabbat. Also whether "has begun" should wait for nightfall there. If so, it fits next to the candle-lighting texts (DRAFT-44..46).

## Part from DRAFT-51: Holiday notices can post after sunset because the daily run has no fixed time

Found in TASK-123 (the task asked to mention it here). The worker is a 1-day `PeriodicWorkRequest` with no time of day, so on the eve the notice can come after sunset. TASK-123 makes that text correct ("Pesach has begun" / "הערב: פסח"), and the delivery log keys the eve as one step, so a later run that evening doesn't post again. But a notice whose only purpose is preparation ("begins tonight") is less useful when posted at 21:00. The "0 days before" setting means "on the eve before sunset", and the worker can't guarantee that.

Proposal: schedule the holiday notice as an alarm at a fixed morning time (like the candle-lighting morning reminder) or a few hours before sunset. Then "has begun" becomes the rare late case.
<!-- SECTION:DESCRIPTION:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
From TASK-122: when the eve of Tisha B'Av is Shabbat (for example 2029-07-21), the day sheet keeps the Shabbat card (with havdalah) first. The new 'Erev Tisha B'Av' card with 'Fast begins' comes second, so the collapsed sheet doesn't show it. On a weekday eve it is first. Evidence: /tmp/TASK-122/render/b05_daysheet-peek_2029-07-21_jerusalem_en.png. Options: put 'Fast begins' on that Shabbat card beside havdalah, and/or mention the fast on Friday's card; or accept it.
<!-- SECTION:NOTES:END -->
