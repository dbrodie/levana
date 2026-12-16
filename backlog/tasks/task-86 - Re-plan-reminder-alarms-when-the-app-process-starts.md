---
id: TASK-86
title: Re-plan reminder alarms when the app process starts
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T13:25:57Z'
updated_date: '2026-12-16T19:22:39Z'
labels:
  - state-machine
  - notifications
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Machine: who re-plans the alarms and when (review §4 M4, M1).

Problem: all three observers in `NotificationRescheduling` skip the value present at start: `drop(1)` in `notifications/NotificationAlarmRebuilder.kt:74,106` and the null-previous check at `:127`. Unconditional rebuilds happen only in the daily worker (`DailyNotificationWorker.kt:51-57`, also on boot) and `TimeChangeReceiver`. Android clears all of a package's alarms on force-stop, and some OEM battery managers do the same. After that, opening the app re-sets the midnight roll-over and the icon (`ui/navigation/AppStartupEffects.kt:85-93`) but not candle-lighting, Omer or event alarms. They return only at the next periodic worker run, which may be most of a day later; how WorkManager reschedules periodic work after a force-stop should be checked on a device.

Proposal: rebuild once when the process starts, in `NotificationRescheduling.start()`. Either call `alarmRebuilder.rebuild()` and `reconcileEvents()` once, or let the first `AlarmSettings` value through. It is idempotent (registry + `FLAG_UPDATE_CURRENT`), serialised by the mutex, and never posts. Document the trigger table from review §4 M4 in `specs/ARCHITECTURE_SPEC.md`.

Tests to add: process start with an empty AlarmManager (shadow) and a registry listing alarms → the planned alarms are set again; process start with alarms present → no duplicates, nothing posted. This overlaps draft-11's "boot rebuild" gap; a shared fixture can cover both.

Review: specs/reviews/2026-12-16-state-machines.md §4 M1, M4, §5.5.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 When the process starts, reminder alarms are re-planned once (idempotent, nothing posted); a test with an empty AlarmManager and a registry listing alarms shows them set again, and a second start adds no duplicates
- [ ] #2 Gate passes; device check after a force-stop: opening the app restores the alarms (adb shell dumpsys alarm)
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner, 2026-12-16 (state-machine review follow-up): focus on simplicity and bug fixing. Do not add new state machines, types or layers beyond what this scope names; prefer deleting and merging code. Reproduce a hypothesised bug before fixing it; if it does not reproduce, say so and stop that part. Scope below supersedes the Proposal above.
Scope: one unconditional rebuild + reconcileEvents at NotificationRescheduling.start() (or let the first value through instead of drop(1)). Nothing else.
<!-- SECTION:NOTES:END -->
