---
id: TASK-34
title: Drop reminders that fire after they're no longer relevant
status: In Progress
assignee:
  - '@claude'
created_date: '2026-10-23T07:25:39Z'
updated_date: '2026-12-16T09:38:07Z'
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
- [ ] #1 Every reminder alarm carries an expiry set at scheduling time, and the receiver drops a reminder that fires after it; the expiry per kind is recorded in the task
- [ ] #2 The eastward-move case (old TASK-34) and the forward clock-jump case (old TASK-33) no longer post stale reminders; a Doze-delayed same-period delivery and an alarm without an expiry still post
- [ ] #3 No changes to ScheduledAlarmRegistry or the reconciliation rules; unit tests per reminder kind
<!-- AC:END -->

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
