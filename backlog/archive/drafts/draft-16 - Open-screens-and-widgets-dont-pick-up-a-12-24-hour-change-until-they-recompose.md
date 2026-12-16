---
id: DRAFT-16
title: >-
  Open screens and widgets don't pick up a 12/24-hour change until they
  recompose
status: Draft
assignee: []
created_date: '2026-12-16T08:14:01Z'
labels:
  - i18n
  - widgets
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found in TASK-57.11 on the API 36 emulator. Changing the system 12/24-hour setting is not a configuration change, so an open screen (e.g. the event editor's reminder time) keeps the old format until it is reopened, and widgets keep it until their next refresh (verified after `settings put system time_12_24`, which doesn't broadcast; the Settings app itself sends ACTION_TIME_CHANGED with EXTRA_TIME_PREF_24_HOUR_FORMAT, which was not tested here). Same behaviour as before TASK-57.11. Proposal: check whether TimeChangeReceiver refreshes widgets on ACTION_TIME_CHANGED when the user flips the setting in Settings, and recompose the activity's clock format on that broadcast if needed.
<!-- SECTION:DESCRIPTION:END -->
