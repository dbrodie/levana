---
id: DRAFT-35
title: Name known installers in About's Install source row
status: Draft
assignee: []
created_date: '2026-12-17T19:32:00Z'
labels:
  - design-review
  - about
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
About's "Install source" shows the raw installer package name for store installs (e.g. `com.android.vending`, `org.fdroid.fdroid`). TASK-57.4.2 made the no-installer case read "None (installed manually)", but a Play install still reads as a package id (evidence: /Users/daniel/.paseo/evidence/task-57.4.2/emu_about_play_install.png). Proposal: map the installers UpdateSource already knows (Play, F-Droid, the system package installer) to "Google Play", "F-Droid", "Installed manually" (EN+HE), and keep the raw package name for any other installer. Originating task: TASK-57.4.2.
<!-- SECTION:DESCRIPTION:END -->
