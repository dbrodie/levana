---
id: TASK-85
title: THIRD_PARTY_NOTICES.md is out of date with the release dependencies
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T15:39:42Z'
updated_date: '2026-12-16T19:14:48Z'
labels:
  - docs
  - licences
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found during TASK-82. Running `python3 -I scripts/generate_third_party_notices.py` on the
TASK-82 branch (based on master 463eb19) changes more than TASK-82's own text: the Apache-2.0
count goes from 165 to 171 and six rows are added (androidx.compose.material3.adaptive:adaptive
and adaptive-android 1.0.0, androidx.window:window, window-core, window-core-android 1.3.0,
androidx.window.extensions.core:core 1.0.0). Some earlier change added these dependencies
without regenerating the notices. TASK-82 committed only its own paragraph (GeoNames merge,
Wikidata CC0), written identically in the generator and the file, and left the dependency rows
alone. Proposal: regenerate the notices on master, and perhaps have CI check that the
generator's output matches the committed file.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 THIRD_PARTY_NOTICES.md matches the generator's output on master, including the six missing dependency rows
- [ ] #2 CI fails when the committed notices differ from the generator's output, with a message saying how to regenerate them
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner, 2026-12-16: promoted from DRAFT-57. (The id TASK-85 was briefly used for DRAFT-47 by mistake; that promotion was undone.) TASK-83 and TASK-84 also noted the stale rows.
<!-- SECTION:NOTES:END -->
