---
id: TASK-90
title: >-
  Boot, time-change and midnight receivers share one refresh function; drop the
  dead DATE_CHANGED filter
status: In Progress
assignee:
  - '@task-90-agent'
created_date: '2026-12-16T13:25:57Z'
updated_date: '2026-12-16T20:06:58Z'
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
- [ ] #1 BootReceiver, TimeChangeReceiver and DateChangeReceiver call one shared function; each receiver's hand-written list is gone
- [ ] #2 The dead DATE_CHANGED manifest filter is removed or its comment corrected
- [ ] #3 Unit test of the reason → surfaces table with fakes; gate passes; emulator check of a time-zone change and of midnight (icon and widget update)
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
Owner, 2026-12-16 (state-machine review follow-up): focus on simplicity and bug fixing. Do not add new state machines, types or layers beyond what this scope names; prefer deleting and merging code. Reproduce a hypothesised bug before fixing it; if it does not reproduce, say so and stop that part. Scope below supersedes the Proposal above.
Scope: one function the three receivers call with the reason (boot, time set, zone changed, midnight) and one small table of what each refreshes (alarms, icon, roll-over, widgets, tile); delete the manifest DATE_CHANGED filter that is never delivered on API 26+ (or fix its comment if it must stay). Keep current behaviour unless the table shows an obvious gap (e.g. boot not refreshing widgets): fix that only if reproduced.
<!-- SECTION:NOTES:END -->
