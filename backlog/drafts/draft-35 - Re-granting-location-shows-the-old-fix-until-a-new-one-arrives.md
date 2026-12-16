---
id: DRAFT-35
title: Re-granting location shows the old fix until a new one arrives
status: Draft
assignee: []
created_date: '2026-12-16T12:14:58Z'
labels:
  - location
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
After location permission is revoked, the stored fix is ignored (TASK-57.34 rule, in PreferencesRepository). When permission is granted again, the stored fix is used immediately, even if it is old and a new fix fails (for example indoors), and nothing marks it as old. This predates TASK-57.17; the permission rule only hides the fix while permission is missing. Found in TASK-57.17 (`26-regranted-en.png` shows Lakewood again right after the grant).

Proposal: on a grant, treat the stored fix as unconfirmed until a new fix arrives (show the "Looking for your location" state), or drop it when the permission is revoked.
<!-- SECTION:DESCRIPTION:END -->
