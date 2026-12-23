---
id: DRAFT-51
title: Holiday notices can post after sunset because the daily run has no fixed time
status: Draft
assignee: []
created_date: '2026-12-21T19:09:13Z'
labels:
  - notifications
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found in TASK-123 (the task asked to mention it here). The worker is a 1-day `PeriodicWorkRequest` with no time of day, so on the eve the notice can come after sunset. TASK-123 makes that text correct ("Pesach has begun" / "הערב: פסח"), and the delivery log keys the eve as one step, so a later run that evening doesn't post again. But a notice whose only purpose is preparation ("begins tonight") is less useful when posted at 21:00. The "0 days before" setting means "on the eve before sunset", and the worker can't guarantee that.

Proposal: schedule the holiday notice as an alarm at a fixed morning time (like the candle-lighting morning reminder) or a few hours before sunset. Then "has begun" becomes the rare late case.
<!-- SECTION:DESCRIPTION:END -->
