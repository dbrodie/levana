---
id: DRAFT-48
title: One fan-out for boot, time-change and date-change broadcasts
status: Draft
assignee: []
created_date: '2026-12-16T13:25:57Z'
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
