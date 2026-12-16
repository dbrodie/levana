---
id: DRAFT-63
title: >-
  Cold process start can exceed Android's broadcast start timeout right after
  boot
status: Draft
assignee: []
created_date: '2026-12-16T20:59:45Z'
labels:
  - performance
  - widgets
  - startup
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found while verifying TASK-90 on the API 36 emulator (`Levana_Agent_Template_API_36_1`, debug build, commit 3f325e74).

After `adb reboot`, Android started the app four times for the Today widget's `APPWIDGET_UPDATE` (07:08–07:11). Each start ended in "ANR in ninja.doskey.app.levana — Process … failed to complete startup" and "Killing … bg anr", and the update was dropped. The widget stayed on Glance's loading spinner. The `BootReceiver` start at 07:12 completed. The emulator load average was about 45–50 during boot. Outside boot, a cold start for a broadcast still took about 13 s from Zygote to ACRA init (00:13:23 → 00:13:36 in `05-zone-change-logcat.txt`).

TASK-90 works around the visible symptom: boot now redraws the widgets. The slow process start is still there and can also delay other cold-start broadcasts.

Proposal: measure the cold start on a release build and on a real device (Application.onCreate: ACRA, Koin, channels, WorkManager enqueues). Only act if a release build is also near the timeout.

Evidence: `/Users/daniel/.paseo/evidence/task-90/07-reboot-logcat.txt` (ANR lines), `07-after-reboot-home.png` and `08-after-reboot-plus-2min.png` (spinner), `09-after-manual-widget-refresh.png` (redrawn after one REFRESH broadcast).
<!-- SECTION:DESCRIPTION:END -->
