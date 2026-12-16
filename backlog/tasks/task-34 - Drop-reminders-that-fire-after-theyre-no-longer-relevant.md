---
id: TASK-34
title: Drop reminders that fire after they're no longer relevant
status: Done
assignee:
  - '@claude'
created_date: '2026-10-23T07:25:39Z'
updated_date: '2026-12-16T10:24:05Z'
labels: []
dependencies: []
references:
  - levana-kq3
priority: low
type: bug
ordinal: 34000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner decision (2026-12-16): replace the registry-based fix with one simple receiver-side rule, balancing rare worst cases against code complexity. Merges TASK-33 (archived).

The two cases:
- TASK-34 (original): after an eastward move, reconciliation keeps a pending alarm for an identity the plan considers overdue; if it was set for the old zone, it can still fire later, e.g. a 'Tonight is day N of the Omer' notice the next afternoon. (BUGFIX_REVIEW.md, 'Moving east after the new local morning time preserves an already-overdue pending reminder'.)
- TASK-33: a large forward clock jump makes an old pending alarm already past; AlarmManager delivers it immediately, before the TIME_SET rebuild can cancel it, and it posts months late (seen on an emulator: 'candle_lighting/2026-07-24' posted after jumping to 2027-05-24).

The rule: every reminder alarm carries an 'expires at' instant, set when it is scheduled and stored in the alarm's intent extras. NotificationAlarmReceiver drops the reminder without posting if it fires after that instant. Nothing else changes: no ScheduledAlarmRegistry trigger tracking, no change to the overdue-preservation rule in reconciliation, no change to the daily worker.

Expiry per reminder kind (conservative: the end of the period the reminder is about, never the reminder's own time, so normal Doze or battery-saver delays still post):
- Candle lighting: the candle-lighting time (or sunset) it announces.
- Fast start / end, holiday and other day reminders: the end of the day they refer to.
- Omer evening reminder: the next morning (the count is for that night); Omer morning reminder: the end of that day.
- Personal event reminders (TASK-10): the end of the event's day.
Decide each kind from the existing reminder types in ReminderAlarmPlan / NotificationAlarmScheduler and record the table in the task. Alarms scheduled by an older version have no expiry extra: treat them as never expiring (today's behaviour), they are rebuilt within a day.

Worst case accepted: in unusual travel or clock-change situations a reminder whose moment has passed is silently not posted, instead of posting wrong or useless information.

Tests: one per reminder kind for 'fires before expiry: posts' and 'fires after expiry: dropped'; the two original scenarios (eastward move with a stale old-zone alarm; a forward clock jump of months); a Doze-delayed same-evening delivery still posts; an alarm without the extra still posts.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Every reminder alarm carries an expiry set at scheduling time, and the receiver drops a reminder that fires after it; the expiry per kind is recorded in the task
- [x] #2 The eastward-move case (old TASK-34) and the forward clock-jump case (old TASK-33) no longer post stale reminders; a Doze-delayed same-period delivery and an alarm without an expiry still post
- [x] #3 No changes to ScheduledAlarmRegistry or the reconciliation rules; unit tests per reminder kind
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Reminder kinds that are AlarmManager alarms (ReminderAlarm / NotificationAlarmScheduler): candle lighting (morning and hours-before modes), Omer evening, Omer morning, personal events (TASK-10). Holiday, fast and contact-birthday notices are not alarms: the daily worker posts them for its own day, so they get no expiry (unchanged).

Expiry table (P = device position, Z = device zone, both at planning time; D = the alarm's civil date):

| Kind | Expires at (device wall clock) | Computed from |
|---|---|---|
| Candle lighting for D (either mode) | the candle-lighting time it announces | candleLightingAt (sunset - offset, or nightfall for a second-day Yom Tov, possibly after midnight) in Z |
| Omer evening for D (count of the night starting at nightfall D) | sunrise of D+1 | sea-level sunrise of D+1 at P in Z; if there is none (polar), D+1 12:00 |
| Omer morning for D (count of the Hebrew day D) | nightfall of D, when the next count begins | the same nightfall the evening alarm of D uses, in Z; if there is none, the end of civil D (D+1 00:00) |
| Personal event, occurrence on E (reminder fires daysBefore earlier) | end of the event's day | E+1 00:00 in Z |
| Holidays, fasts, contact birthdays | none (not alarms) | - |

All expiries are at or after the end of the period the notice is about and well after its trigger (hours-before is at least 1 h, Omer morning time is a user setting before nightfall in practice), so normal Doze / battery-saver delays still post.

Design:
1. ReminderAlarm gains `expiresAt: LocalDateTime`, the expiry on the device wall clock in the planning zone. planReminderAlarms / planPersonalEventAlarms compute it per the table (ZmanimRepository gets getSunriseInstant). onSystemClock shifts it by devDayShift like the triggers.
2. NotificationAlarmScheduler.schedule(ReminderAlarm) puts it in the intent as EXTRA_EXPIRES_AT (ISO local date-time). Legacy scheduleX helpers and alarms of older versions carry none.
3. deliverAlarm (receiver) checks it first: resolved in the zone in effect when the alarm fires (DeviceContext.realZone), compared with the real clock; if the alarm fires after it, nothing is posted or recorded and a log line `Dropped expired reminder <uri>` is written. No extra means never expires.
Why a wall-clock time and not a plain instant: the eastward case is an alarm firing exactly at its old-zone trigger, which is inside its old-zone period; an instant computed in the old zone can never drop it. Resolving the period end in the zone where the device is when it fires is what marks it stale (LA -> Tokyo: an Omer evening alarm at LA nightfall fires 12:30 the next day in Tokyo, after Tokyo sunrise). With no zone change this is the same as an instant, so the clock-jump case and Doze delays behave as an instant would. Westward moves only make the local expiry later (more permissive).
4. No change to ScheduledAlarmRegistry, reconciliation / overdue preservation, or the daily worker.

Tests (new ReminderExpiryTest + adjust existing ones that deliver planned intents with fixed past dates to pass their test clock): per kind fires-before-expiry posts / after-expiry dropped; plan computes the table values (incl. post-midnight candle lighting); eastward LA -> Tokyo Omer evening and candle lighting dropped; forward jump 2026-07-24 candle lighting -> 2027-05-24 dropped; Doze-delayed (e.g. +15 min) same-period delivery posts; intent without the extra posts; onSystemClock shifts expiry.
Runtime: emulator, schedule candle lighting + Omer evening, `cmd alarm set-time` months ahead, logcat shows the drop, then a normal reminder posts on time.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Implementation (commit 3f23d02, plus this notes commit):
- ReminderAlarm gains `expiresAt: LocalDateTime` (device wall clock), set by planReminderAlarms / planPersonalEventAlarms per the table in the plan; `onSystemClock` shifts it by devDayShift like the triggers. ZmanimRepository gains `getSunriseInstant`.
- NotificationAlarmScheduler puts it in the intent as `expires_at` (ISO local date-time). The legacy scheduleX helpers and alarms of older versions have none.
- `deliverAlarm` checks it before anything else: resolved in the zone in effect at delivery (DeviceContext.realZone) against the real clock; after it -> nothing posted or recorded, log `I NotificationAlarmReceiver: Dropped expired reminder <uri>: expired at ...`. A missing or malformed extra never expires.
- Unchanged: ScheduledAlarmRegistry, scheduleAll reconciliation / overdue preservation, the daily worker.
- Deviation from "an expires-at instant": it is stored as a wall-clock time, not an instant. An instant computed in the old zone can never drop the eastward case (the alarm fires exactly at its old-zone trigger, inside its old-zone period). Reading the period end in the zone the device is in when the alarm fires is what makes it stale; with no zone change it behaves exactly like an instant.

Final expiry table:
| Kind | Expires at |
|---|---|
| Candle lighting for D (morning and hours-before) | the candle-lighting time it announces (candleLightingAt; nightfall for a second-day Yom Tov, possibly after midnight) |
| Omer evening for D | sunrise of D+1 at the device position (noon of D+1 if none) |
| Omer morning for D | nightfall of D, when the next count starts (end of civil D if none) |
| Personal event, occurrence E | end of E (E+1 00:00) |
| Holidays, fasts, contact birthdays | none: posted by the daily worker, not alarms |

Tests: new ReminderExpiryTest (15 tests, Robolectric, real repositories and scheduler): the planned expiry per kind; post-midnight candle lighting (Tartu, Shavuot 2028); dev-override shift; per kind posts before expiry / dropped after (candle lighting hours-before and morning mode, Omer evening, Omer morning, personal event); eastward LA -> Tokyo with Tokyo reconciliation keeping the LA alarm (candle lighting firing Shabbat morning, Omer evening firing the next afternoon) dropped, and posts had it stayed in LA; forward jump: levana-alarm candle_lighting 2026-07-24 delivered at 2027-05-24 dropped; Doze delay +15 min posts for every kind (+1 h for 2h-before candle lighting); alarm without the extra, from the old helpers, or with a malformed extra posts months late. Existing tests that deliver planned intents with fixed past dates now pass their test clock/zone (SettingsRebuildOverdueCandleTest, PersonalEventReminderAlarmsTest, OmerTravelDeliveryTest); direct ReminderAlarm constructions gained an expiry.

Verification on tested commit 3f23d02:
- `./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug`: BUILD SUCCESSFUL, 1020 unit tests, 0 failures; lint has no issue in changed files.
- Emulator (own headless Levana_Agent_Template_API_36_1, debug build of 3f23d02, America/New_York, auto time off): candle lighting (morning mode 08:00) and Omer (nightfall) on. Clock 2027-05-24 19:00: pending Omer evening alarms 24-31 May and candle lighting 28 May 08:00 (01-dumpsys-alarm-before.txt).
  - On time: clock to 21:02:10, the Omer evening alarm (21:02:49) posted "Tonight is day 33 of the Omer" (02-*).
  - Jump: `cmd alarm set-time` to 2027-09-01 10:00 (+99 days). All 8 stale alarms (Omer 25-31 May, candle_lighting 2027-05-28) were delivered at once and logged "Dropped expired reminder"; no new notification (04-logcat-after-jump.txt, 05-*). The rebuild scheduled Fri 3 Sep 08:00 candle lighting (06-*).
  - After the jump: clock to 3 Sep 07:59:30; the candle-lighting reminder posted at 08:00:22 ("Candle lighting at 7:07 PM · Shabbat ends 8:05 PM"; 22 s is AlarmManager's inexact batching) (07-*).
- Evidence: /Users/daniel/.paseo/evidence/task-34/ (dumpsys alarm/notification dumps, logcat, screenshots).

Limitations: the eastward move was verified by unit tests only, not on the emulator (it needs a zone change while old alarms are pending; the unit test runs the real planner, scheduler reconciliation and receiver). Personal-event and Omer-morning reminders were not exercised on the emulator (unit tests only). A morning-mode catch-up posted by the daily worker is not an alarm and has no expiry (handover draft).

2026-12-16 coordinator: handover draft filed as DRAFT-20 .

2026-12-16 coordinator: merged in ccc7f6c; local gate passed; CI on master passed (run 49772580017, after a Maven 429 re-run).
<!-- SECTION:NOTES:END -->

## Beads history

```json
{
  "_type": "issue",
  "id": "levana-kq3",
  "owner": "dbrodie@gmail.com",
  "created_by": "Daniel Brodie",
  "dependency_count": 0,
  "dependent_count": 0,
  "comment_count": 0,
  "original_status": "open",
  "original_priority": 3
}
```
