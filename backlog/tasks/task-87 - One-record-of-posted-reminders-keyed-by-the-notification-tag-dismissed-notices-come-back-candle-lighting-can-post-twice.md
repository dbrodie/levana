---
id: TASK-87
title: >-
  One record of posted reminders, keyed by the notification tag (dismissed
  notices come back; candle lighting can post twice)
status: Done
assignee:
  - '@claude'
created_date: '2026-12-16T13:25:57Z'
updated_date: '2026-12-16T20:17:16Z'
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

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Every posting path goes through one deliverOnce keyed by the notification tag; the three old encodings and their code are gone
- [x] #2 Tests: alarm + late worker post → once; two worker runs on one date → once; reboot after a dismissed notice → not re-posted; candle-lighting westward move → not re-posted; repeated Fasts refresh on the day before a fast → posted once
- [x] #3 Gate passes; device check: dismiss a holiday or fast notice, reboot the emulator, it does not come back
- [x] #4 The daily worker's catch-up never posts today's candle-lighting notice after candle lighting (DRAFT-20); test covers it
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Reproduce first (tests failing on current code): two worker runs on one date post a holiday/fast/birthday twice; boot run after a dismissed notice re-posts it; repeated Fasts refresh on the day before a fast posts twice; alarm + late worker post; westward move re-posts candle lighting (VerifyTimeZoneCrossingTest style); worker catch-up after candle lighting posts (DRAFT-20).
2. NotificationDeliveryLog: replace the Omer set, the personal-event set and last_candle_lighting_epoch_day with one set of NotificationKey.tag (retention by the tag's date) and one deliverOnce(key, post) under one mutex. Old keys are read as tags and removed on the next write (no re-post after upgrade).
3. NotificationPoster.post goes through deliverOnce, so every posting path (alarm receiver, worker categories, late personal-event and candle-lighting posts) uses it; remove OmerDelivery/PersonalEventDelivery, recordCandleLighting/lastCandleLightingDate and the per-path checks.
4. planReminderAlarms: today's morning-mode notice is due only while candle lighting is ahead (DRAFT-20).
5. Policy (at most once per tag, every kind) into specs/ARCHITECTURE_SPEC.md; update tests; gate; device check (dismiss a holiday/fast notice, reboot, not back).
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner, 2026-12-16 (state-machine review follow-up): focus on simplicity and bug fixing. Do not add new state machines, types or layers beyond what this scope names; prefer deleting and merging code. Reproduce a hypothesised bug before fixing it; if it does not reproduce, say so and stop that part. Scope below supersedes the Proposal above.
Scope: replace the four encodings in NotificationDeliveryLog (Omer set, personal-event set, last candle-lighting day, nothing for holidays/fasts/birthdays) with ONE set keyed by NotificationKey.tag with a retention, and one deliverOnce(key) used by every posting path (alarm receiver, daily worker categories, late posts). Policy (coordinator default, simplest): every kind is posted at most once per tag; no silent updates; candle lighting is never re-posted for the same date after travel (as the Omer). Migrate the old keys or let them expire; a one-off re-post after upgrade is acceptable only if unavoidable, say so. This also covers DRAFT-42's re-alerting fast notice (archived into this task and TASK-89). Net code in notifications/ should shrink.

Coordinator, 2026-12-16 (owner): DRAFT-20 folded in and archived. Also make sure a late post (daily worker catch-up) of today's candle-lighting notice is dropped once candle lighting has passed, the same expiry the alarm carries. DRAFT-20:
Found during TASK-34 (reminder expiry). TASK-34 drops an *alarm* that fires after candle lighting, but the daily worker has its own path: in morning mode, `planReminderAlarms` returns today's candle-lighting reminder as `dueCandleLighting` whenever its morning time has passed, and `applyReminderAlarmPlan` (DailyNotificationWorker.kt) posts it if the delivery log has no delivery for today. Nothing checks `candleLightingAt`, so a worker run after candle lighting (e.g. the device boots or the daily run is deferred until Friday 21:00, or Settings switch candle lighting on Friday night) posts "Candle lighting at 7:07 PM" after the fact.

Repro (reasoning from code, not run on a device): morning mode, Friday, alarm never delivered (reboot cleared it, or the app was updated), daily worker runs after candle lighting -> notice posted.

Proposal: only treat today's morning-mode notice as due while `candleLightingAt` is still ahead (the same expiry the TASK-34 alarm carries), otherwise drop it. The TASK-34 brief said not to change the daily worker, so it was left alone.

Task agent, 2026-12-16. Tested commit dc2d966e (code); this notes commit follows it.

Reproduced first (failing on the old code, all pass now): CandleLightingDeliveryTest — westward move Jerusalem→New York re-posted candle lighting; the alarm after the worker's late post posted again; the worker's catch-up at 21:00 Friday posted after candle lighting (DRAFT-20). DailyNotificationWorkerTest — second run on one date re-posted holiday, fast and birthday; run after a restart (reopened store) brought a dismissed notice back; repeated Fasts refresh (new fix) re-posted the fast (DRAFT-42); a Personal events refresh re-posted today's contact birthday. "Worker after the alarm" did not reproduce (the worker already checked); kept as a regression test.

Change: NotificationDeliveryLog is one set "delivered" of notification tags (60-day retention by the tag's date) and one deliverOnce under one mutex. NotificationPoster.post goes through it, so every reminder post (alarm receiver, worker categories, late personal-event and candle-lighting posts) is held to once per tag; OmerDelivery, PersonalEventDelivery, deliverOmerOnce, deliverPersonalEventOnce, recordCandleLighting/lastCandleLightingDate are gone. planReminderAlarms returns dueCandleLighting only while candle lighting is ahead. Policy in specs/ARCHITECTURE_SPEC.md. notifications/ main code: +155 / -233.

Migration: last_candle_lighting_epoch_day and delivered_personal_events are read as tags and removed on the next write (no re-post after upgrade). delivered_omer is only removed: this ships outside the Omer, so its entries are all past.

DECISION FOR THE COORDINATOR/OWNER: strict once-per-tag would drop the holiday countdown. Holiday tags are holiday/<holiday date>/<name>, so "Pesach is tomorrow" would suppress "Today is Pesach" the next day (default days-before 1 loses the day-of notice). I kept the countdown: a holiday notice is recorded as tag + days-until, so each day's text posts once (same-day repeats, reboots, refreshes still post nothing). Strict policy = remove the deliveredAs argument in NotificationPoster.postHoliday and its test "a holiday counts down once a day".
Other behaviour changes from the policy: a fast notice is not re-posted with new times after a real move; a personal event whose days-before is changed after its reminder was delivered for that occurrence is not reminded again; a language change no longer re-posts.

Verification: gate `./gradlew --no-daemon :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug` BUILD SUCCESSFUL. Device (own emulator Levana_Agent_Template_API_36_1, debug APK of dc2d966e): date override 19 Dec 2026, Fasts on → "Fast day / 10 of Tevet · Begins 5:16 AM · Ends 5:18 PM" posted (tag fast/2026-12-20/10 of Tevet); swiped away; adb reboot; BootReceiver ran DailyNotificationWorker (SUCCESS) and no Levana notification returned; delivery record still holds the tag. Evidence: /Users/daniel/.paseo/evidence/task-87/ (01-09). Limitations: birthday path tested in Robolectric only (no contacts on the emulator); no device check of the westward move (tests only).

Coordinator: accepted the holiday countdown exception (each day's text once). CI run 49893141238 passed on master (c3817d3e9cfa2d0479abf681426ed833cb588184).
<!-- SECTION:NOTES:END -->
