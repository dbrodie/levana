---
id: DRAFT-71
title: >-
  Candle-lighting reminder: "hours before sunset" counts from candle lighting —
  change the wording
status: Draft
assignee: []
created_date: '2026-12-23T12:56:05Z'
labels:
  - notifications
  - wording
  - candle-lighting
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Origin: TASK-121 halachic review, Astra finding 11 (Medium) — /tmp/task-121-reviews/astra/REPORT.md, /tmp/task-121-reviews/astra/data/hours.txt. Owner (2026-12-23): a draft to change the wording.

The candle-lighting reminder's "N hours before sunset" option actually fires N hours before candle lighting (notifications/ReminderAlarmPlan.kt, as the spec intends). New York 2026-09-11, 2 hours: fires 16:53 (2 h before 18:53 candles), while the label promises 2 h before 19:11 sunset (17:11). The strings say sunset in both languages: ui/settings/NotificationsSection.kt, SettingsStepperLabels.kt, res/values/localized_ui_strings.xml (settings hours-before plurals, "%1$d hours before sunset"), values-iw/localized_ui_strings.xml.

Proposal: keep the behaviour, change the wording to "before candle lighting" / Hebrew equivalent per specs/TERMINOLOGY.md, in the settings summary and stepper.
<!-- SECTION:DESCRIPTION:END -->
