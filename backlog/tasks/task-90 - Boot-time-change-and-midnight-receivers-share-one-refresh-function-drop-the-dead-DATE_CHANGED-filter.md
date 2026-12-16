---
id: TASK-90
title: >-
  Boot, time-change and midnight receivers share one refresh function; drop the
  dead DATE_CHANGED filter
status: Done
assignee:
  - '@task-90-agent'
created_date: '2026-12-16T13:25:57Z'
updated_date: '2026-12-16T21:09:32Z'
labels:
  - state-machine
  - notifications
  - widgets
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Machine: device date and the midnight roll-over (review §4 M9, M4, M11).

Problem: three receivers each keep their own hand-written list of what to refresh.
- `BootReceiver` (`notifications/BootReceiver.kt:21-38`): worker (alarms), update check, roll-over, icon. No widgets or tile; it relies on the platform's boot-time widget update, to be confirmed.
- `TimeChangeReceiver` (`notifications/TimeChangeReceiver.kt:28-52`): widgets, alarms, roll-over, icon, tile.
- `DateChangeReceiver` (`icon/DateChangeReceiver.kt:27-45`): roll-over, icon, widgets, tile, and alarms only under the developer override.

The manifest's `DATE_CHANGED` filter (`app/src/main/AndroidManifest.xml:65-72`) is never delivered to a manifest receiver on API 26+, as `icon/DateRollover.kt:9-13` says; the manifest comment suggests otherwise. 12/24-hour changes arrive as `TIME_SET` but open screens don't redraw (draft-16).

Proposal: one `DeviceClockChanged.handle(context, reason: Boot | TimeSet | ZoneChanged | Midnight)` with an explicit table of surfaces per reason (alarms, icon, roll-over, widgets, tile). The three receivers call it. Fix the manifest comment (or drop the dead filter).

Tests to add: a unit test of the table with fake surfaces; `DateChangeReceiver` with and without the override (rebuild only with it); `BootReceiver` (also listed in draft-11).

Review: specs/reviews/2026-12-16-state-machines.md §4 M9, M4, M11, §5.5.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 BootReceiver, TimeChangeReceiver and DateChangeReceiver call one shared function; each receiver's hand-written list is gone
- [x] #2 The dead DATE_CHANGED manifest filter is removed or its comment corrected
- [x] #3 Unit test of the reason → surfaces table with fakes; gate passes; emulator check of a time-zone change and of midnight (icon and widget update)
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Add notifications/DeviceClockChanged.kt: enum Reason {Boot, TimeSet, ZoneChanged, Midnight}, enum Surface {Alarms, RollOver, Icon, Widgets, Tile}, a pure table surfaces(reason, devOverride) keeping today's behaviour (Boot: alarms via the immediate worker, roll-over, icon; TimeSet/ZoneChanged: all five; Midnight: roll-over, icon, widgets, tile, alarms only under the developer override), handle(receiver, context, reason) doing goAsync + running each surface in its own try/catch.
2. The three receivers become thin: check the action, call handle with their reason. Drop BootReceiver's duplicate UpdateCheckWorker.enqueueDaily (LevanaApplication.onCreate already enqueues it with KEEP before any receiver runs).
3. Manifest: reproduce on the emulator whether DATE_CHANGED reaches the stopped app's manifest receiver; drop the filter (and the receiver's DATE_CHANGED action) if it never arrives, otherwise fix the comment.
4. Tests: table test with a recording fake for each reason and the override; DateChangeReceiver with/without override (rebuild only with it); BootReceiver (enqueues immediate work, schedules roll-over).
5. Emulator: zone change and midnight roll-over (icon + widget); check boot widget refresh to decide the boot-widgets gap (fix only if reproduced).
6. Gate + verifyRoborazziDebug; notes, evidence, commit.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Implemented (commits 3f325e74, 94b0f717):
- device/DeviceClockChanged.kt: Reason {Boot, TimeSet, ZoneChanged, Midnight}, Surface {Icon, Widgets, Tile, RollOver, Alarms} (refreshed in that order), the table surfaces(reason, devOverride), and handle(receiver, context, reason): goAsync, read DeviceContext.now() once, then apply each surface in its own try/catch. Koin is read per call (get), not cached, so tests can swap modules. Alarms = DailyNotificationWorker.enqueueImmediate on Boot (re-posts today's notices as before), NotificationAlarmRebuilder.rebuild() otherwise.
- BootReceiver, TimeChangeReceiver and DateChangeReceiver now only map their action to a Reason. BootReceiver no longer re-enqueues UpdateCheckWorker.enqueueDaily: LevanaApplication.onCreate already enqueues it (KEEP) before any receiver runs.
- Table: Boot, TimeSet and ZoneChanged refresh every surface. Midnight refreshes all but Alarms, which only run under the developer override. This is unchanged from before, except that Boot now also redraws widgets and tile (see the gap below).
- Manifest: removed the DATE_CHANGED filter; DateChangeReceiver is exported=false and only accepts DateRollover.ACTION (an explicit PendingIntent from the app).

Reproduced before changing:
- DATE_CHANGED is dead for the manifest receiver: on the emulator the 00:00 DATE_CHANGED broadcast history shows 'SKIPPED … skipped by policy at enqueue: Background execution not allowed … to ninja.doskey.app.levana/.icon.DateChangeReceiver' even with the app process running. The runtime receiver (systemTimeChanges) got it, and the DateRollover alarm did the midnight work (evidence 02, 03, 04).
- Boot widgets gap: after adb reboot under heavy load (load avg ~45), Android started the app four times for TodayWidgetReceiver APPWIDGET_UPDATE; each timed out ('failed to complete startup', bg ANR) and was dropped. The widget stayed on Glance's loading spinner more than 4 min after boot while BootReceiver ran fine (evidence 07, 08). One REFRESH broadcast (what the Widgets surface sends) redrew it (09). Fixed by adding Widgets and Tile to Boot (94b0f717).

Tests: device/DeviceClockChangedTest (7): the table for every reason with a recording fake (override on and off), failure isolation, DateChangeReceiver end to end with and without the override (rebuild only with it, roll-over scheduled, widget refresh sent), BootReceiver end to end (immediate work enqueued, roll-over scheduled, widgets redrawn, no direct rebuild). VerifyTimeZoneCrossingTest's Koin module now also provides a DeviceContext.

Verification (tested commit 94b0f717; the emulator checks of the zone change and midnight ran on 3f325e74, which has the same zone and midnight paths):
- Gate: assembleDebug, testDebugUnitTest (1145 tests, 0 failures), lintDebug (no new issues) and verifyRoborazziDebug all pass.
- Emulator Levana_Agent_Template_API_36_1 (API 36), Today widget on the home screen, auto time off:
  - Zone change Jerusalem → New York at 00:14 IST (app process started cold for the broadcast on an earlier change): 'ZoneChanged on 2026-12-16: refreshing [Icon, Widgets, Tile, RollOver, Alarms]'. Widget showed 6 Tevet · New York and the icon alias went Day07 → Day06 (05).
  - Midnight: process killed with run-as kill at 23:59:32 EST; the roll-over alarm fired at 00:03:54 (10-min window): 'Midnight on 2026-12-17: refreshing [Icon, Widgets, Tile, RollOver]'. Widget showed 7 Tevet · New York, icon Day07, next roll-over set for 2026-12-18 00:00 (06).
  - Reboot on 94b0f717: 'Boot on 2026-12-17: refreshing [Icon, Widgets, Tile, RollOver, Alarms]'; widget 7 Tevet · Jerusalem, icon Day07 (10). That boot had no ANR, so the fix was not re-tested under the failing load; the redraw it relies on is shown in 09.
- Evidence: /Users/daniel/.paseo/evidence/task-90/ (00–10 png/txt).

Limitations: tested on the emulator only. The 12/24-hour redraw (draft-16) is not in scope. A handover draft covers the slow cold start behind the boot ANRs (backlog/handover/TASK-90.md).

Coordinator: resolved a merge conflict with TASK-87/88 in VerifyTimeZoneCrossingTest (kept the DeviceContext setup, dropped the removed delivery-log call). CI run 49903972107 passed on master (d183834974a79fdecc6f102e3717ecf286865e40).
<!-- SECTION:NOTES:END -->
