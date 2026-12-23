---
id: DRAFT-44
title: >-
  Notification wording: Tisha B'Av start, erev later lines, "hours before
  sunset", "Yom Tov ends"
status: Draft
assignee: []
created_date: '2026-12-18T08:38:30Z'
updated_date: '2026-12-23T17:52:22Z'
labels:
  - notifications
  - ux
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Merged by the coordinator on the owner's instruction (2026-12-23) from DRAFT-44, DRAFT-45, DRAFT-71, DRAFT-73. Each part is kept in full below.

## Part from DRAFT-44: Fast notification doesn't say that Tisha B'Av begins this evening

Found during TASK-119. DailyNotificationWorker.handleFasts posts every fast notification the day before the fast, with "Begins HH:MM" (notification_fast_begins) and "Ends HH:MM". For a minor fast, Begins is the next morning's alot. For Tisha B'Av it is the sea-level sunset of the day the notification is posted, so the fast starts that same evening. The text shows only a time with no day, so "Begins 19:42" reads the same as a minor fast's next-morning start. That is easy to misread as tomorrow evening. Proposal: for Tisha B'Av, say "Begins this evening at HH:MM" (or "today"), in both languages. Owner wording call. Not changed in TASK-119, which keeps to the sunset definition.

## Part from DRAFT-45: Review the wording of the erev reminder's later candle-lighting lines

TASK-111 added a line per later candle lighting of a Shabbat/Yom Tov run to the erev reminder. Chosen wording (strings `notification_candle_lighting_later_night` / `notification_candle_lighting_later`):
- English: "Candle lighting Saturday night 7:50 PM" when lit at nightfall; "Candle lighting Friday 7:46 PM" when lit before sunset (Yom Tov into Shabbat). Full weekday, matching the existing "Yom Tov ends Sunday 7:49 PM" in the same notice; the owner's example used "Sat night".
- Hebrew: "הדלקת נרות יום שבת בלילה בשעה 19:50" / "הדלקת נרות יום שישי בשעה 19:46", built from Java's Hebrew weekday names. A native phrasing such as "במוצאי שבת" or "ליל ..." would need per-weekday strings.
Evidence: /Users/daniel/.paseo/evidence/task-111/03-notification-expanded.png; tests in NotificationTextsTest (candleLightingLaterLines*). Proposal: the owner confirms or changes the wording; only the two strings in each language need to change (and those tests).

## Part from DRAFT-71: Candle-lighting reminder: "hours before sunset" counts from candle lighting — change the wording

Origin: TASK-121 halachic review, Astra finding 11 (Medium) — /tmp/task-121-reviews/astra/REPORT.md, /tmp/task-121-reviews/astra/data/hours.txt. Owner (2026-12-23): a draft to change the wording.

The candle-lighting reminder's "N hours before sunset" option actually fires N hours before candle lighting (notifications/ReminderAlarmPlan.kt, as the spec intends). New York 2026-09-11, 2 hours: fires 16:53 (2 h before 18:53 candles), while the label promises 2 h before 19:11 sunset (17:11). The strings say sunset in both languages: ui/settings/NotificationsSection.kt, SettingsStepperLabels.kt, res/values/localized_ui_strings.xml (settings hours-before plurals, "%1$d hours before sunset"), values-iw/localized_ui_strings.xml.

Proposal: keep the behaviour, change the wording to "before candle lighting" / Hebrew equivalent per specs/TERMINOLOGY.md, in the settings summary and stepper.

## Part from DRAFT-73: Yom Tov into Shabbat runs: the reminder says "Yom Tov ends" when Shabbat ends

Origin: TASK-121 halachic review, Astra finding 10 ("night lighting" bullet) — /tmp/task-121-reviews/astra/REPORT.md. Owner (2026-12-23): create a draft.

When Yom Tov runs straight into Shabbat (or Shabbat into Yom Tov), the candle-lighting reminder's second part says "Yom Tov ends <time>" for the end of the whole run, even when the day that ends is Shabbat. Example: 2026-04-01 (New York) the reminder says "Yom Tov ends Saturday 20:05", but Saturday's end is Shabbat ending after Friday Yom Tov. String: res/values/localized_ui_strings.xml notification_candle_lighting_body_with_yom_tov_end "Candle lighting at %1$s · Yom Tov ends %2$s" (and Hebrew); built in notifications/NotificationTexts.kt.

Proposal: name the day that actually ends ("Shabbat ends" when the run's last day is Shabbat, "Yom Tov ends" otherwise), or "Shabbat / Yom Tov ends" for mixed runs. Coordinate with TASK-128 (Yom Kippur: "fast ends") and DRAFT-45 (the erev reminder's later lines).
<!-- SECTION:DESCRIPTION:END -->
