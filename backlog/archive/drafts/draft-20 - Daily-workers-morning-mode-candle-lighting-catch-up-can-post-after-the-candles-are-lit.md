---
id: DRAFT-20
title: >-
  Daily worker's morning-mode candle-lighting catch-up can post after the
  candles are lit
status: Draft
assignee: []
created_date: '2026-12-16T10:01:12Z'
labels:
  - bug
  - notifications
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found during TASK-34 (reminder expiry). TASK-34 drops an *alarm* that fires after candle lighting, but the daily worker has its own path: in morning mode, `planReminderAlarms` returns today's candle-lighting reminder as `dueCandleLighting` whenever its morning time has passed, and `applyReminderAlarmPlan` (DailyNotificationWorker.kt) posts it if the delivery log has no delivery for today. Nothing checks `candleLightingAt`, so a worker run after candle lighting (e.g. the device boots or the daily run is deferred until Friday 21:00, or Settings switch candle lighting on Friday night) posts "Candle lighting at 7:07 PM" after the fact.

Repro (reasoning from code, not run on a device): morning mode, Friday, alarm never delivered (reboot cleared it, or the app was updated), daily worker runs after candle lighting -> notice posted.

Proposal: only treat today's morning-mode notice as due while `candleLightingAt` is still ahead (the same expiry the TASK-34 alarm carries), otherwise drop it. The TASK-34 brief said not to change the daily worker, so it was left alone.
<!-- SECTION:DESCRIPTION:END -->
