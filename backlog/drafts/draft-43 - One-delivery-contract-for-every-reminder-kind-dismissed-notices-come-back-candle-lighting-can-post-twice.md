---
id: DRAFT-43
title: >-
  One delivery contract for every reminder kind (dismissed notices come back;
  candle lighting can post twice)
status: Draft
assignee: []
created_date: '2026-12-16T13:25:57Z'
labels:
  - state-machine
  - notifications
  - bug
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Machine: reminder delivery, "has this notice already been posted?" (review §4 M2, M3, §5.2).

Problem: four encodings of "delivered".
- Omer: a set keyed evening/morning + Hebrew year + day (`notifications/NotificationDeliveryLog.kt:65-79`).
- Personal events: a set with 60-day retention (`:86-102`).
- Candle lighting: one `last_candle_lighting_epoch_day` (`:53-58`). Only the daily worker's late post checks it (`DailyNotificationWorker.kt:208-215`); the alarm receiver posts and records without checking (`NotificationAlarmReceiver.kt:75-78`).
- Holidays, fasts and contact birthdays: no record (`DailyNotificationWorker.kt:75-88,90-109,130-139`).

Consequences:
1. After a reboot, the Immediate run (`BootReceiver.kt:23`) and the overdue Daily run can both post the same day, and a notice the user dismissed comes back. A Personal events settings refresh re-posts today's contact birthdays.
2. Westward move after delivery (hypothesis): candle lighting delivered at 08:00 in Jerusalem; the device moves to New York the same morning; `TimeChangeReceiver` re-plans Friday 08:00 New York (`ReminderAlarmPlan.kt:159-167`), and it posts again. TASK-17 guarded exactly this for the Omer (`OmerTravelDeliveryTest` "westward travel replans the delivered morning but does not repost it"), but not for candle lighting.

The `NotificationKey` tag (`notifications/NotificationKey.kt:28-72`) is already a stable identity for every kind.

Proposal: one `ReminderDelivery.deliverOnce(key: NotificationKey, policy, post)`, keyed by `key.tag`, with retention per kind and its mutex. Every posting path uses it: the alarm receiver, the worker's daily categories, the late personal-event post and the late candle-lighting post. Migrate the three existing keys into it. Write the policy per kind into `specs/ARCHITECTURE_SPEC.md` § Dates and Notifications:
- once per tag for Omer, personal events, candle lighting and birthdays;
- for holidays and fasts, once per tag, plus a silent update (`setOnlyAlertOnce`) when the text changed.

Owner decision: should candle lighting be re-posted after a real move that changes its time, or never twice per date like the Omer? `deliverOnce` is also the natural place to apply expiry to the late posts (see draft-20).

Tests to add:
- a table-driven test over `NotificationKeys` showing each kind goes through `deliverOnce`;
- per kind: alarm + late worker post → posted once;
- two worker runs on one date → posted once;
- boot after a dismissed notice → not re-posted;
- candle-lighting westward move, in `VerifyTimeZoneCrossingTest` style;
- migration of the existing DataStore keys.

Review: specs/reviews/2026-12-16-state-machines.md §4 M2, M3, §5.2.
<!-- SECTION:DESCRIPTION:END -->
