---
id: TASK-57.4.2
title: 'About: Check for updates and Privacy rows (S6)'
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-17T15:17:49Z'
updated_date: '2026-12-17T15:23:47Z'
labels:
  - design-review
dependencies: []
parent_task_id: TASK-57.4
ordinal: 116000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
From TASK-57.4 S6 (owner 2026-12-17: 'Sure, just without send feedback').
About shows version, install source, licences and city data. Add:
- 'Check for updates': runs the existing UpdateChecker (GitHub releases) on demand and reports up to date / new version (with the existing update path). Only where the update check applies (sideloaded installs, same rule as the background check); hide it for Play/F-Droid installs.
- 'Privacy': a short statement (offline calculations; network only for the GitHub update check on sideloaded installs and for naming the current location; crash reports only if the user sends them — verify against the code and specs/PROJECT_SPEC.md) shown in-app or as a dialog. No new network calls.
- Consider whether 'Install source: None' should read better (e.g. 'Sideloaded'); small, optional.
No 'Send feedback' row.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Check for updates row works on sideloaded builds and is hidden where updates come from a store
- [ ] #2 Privacy row shows an accurate short statement (EN+HE)
- [ ] #3 No Send feedback row
- [ ] #4 Screenshots re-recorded; Figma updated to match
<!-- AC:END -->
