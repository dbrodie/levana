---
id: TASK-117
title: Remove unused duplicate string settings_israel_diaspora
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-17T19:21:41Z'
updated_date: '2026-12-18T08:13:23Z'
labels:
  - cleanup
  - strings
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
`app/src/main/res/values/strings.xml` and `values-iw/strings.xml` define `settings_israel_diaspora` ("Israel / Diaspora"), which no code uses. Settings uses `settings_israel_diaspora_label` from `ancillary_design_strings.xml` instead. TASK-57.4.1 removed the matching unused subtitle `settings_israel_desc`, which had stale text, but left this label alone to stay in scope. Proposal: delete it, and check `strings.xml` for other unused strings that duplicate the `ancillary_design_strings.xml` ones (lint did not flag these). Found during TASK-57.4.1.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 settings_israel_diaspora removed (EN+HE); other unused strings that duplicate ancillary_design_strings.xml found and removed, listed in the notes
- [ ] #2 Full gate passes
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner, 2026-12-18: do it.
<!-- SECTION:NOTES:END -->
