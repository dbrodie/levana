---
id: TASK-7
title: Add configurable zmanim calculation methods
status: To Do
assignee: []
created_date: '2026-10-21T11:19:30Z'
updated_date: '2026-12-23T14:31:01Z'
field_updated_at:
  content: '2026-12-23T14:31:01.734Z'
labels:
  - curated-import
  - source-specs
dependencies: []
references:
  - levana-cx4
priority: medium
type: feature
ordinal: 7000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Source: specs/TASKS.md — original backlog #14 (Open)

Add calculation profiles, Rabbeinu Tam options, and explanations of the method behind each displayed time. This is calculation configuration, distinct from selecting up to five existing zmanim for the day panel. Respect the sea-level sunrise/sunset decision unless a reviewed profile explicitly changes it.

Review basis: document-only curation from specs/TASKS.md and specs/rfes/. No code verification is claimed.

Related specifications:
- specs/rfes/halachic-times-integration.md
- specs/rfes/sea-level-zmanim.md
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Supported profiles and Rabbeinu Tam options are specified and selectable. Calculations honor the chosen methods. Users can identify the method for each displayed time. Profile behavior is verified with representative dates and locations.
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Folded into TASK-133 (zmanim methods: profiles in 133.1, Rabbeinu Tam rows and lines in 133.1, per-row explanations in the 133.3 details page, tests pinned to luach data) and TASK-134 (Custom), owner 2026-12-23. Archived.
<!-- SECTION:NOTES:END -->

## Beads history

```json
{
  "_type": "issue",
  "id": "levana-cx4",
  "spec_id": "specs/TASKS.md",
  "owner": "dbrodie@gmail.com",
  "created_by": "Daniel Brodie",
  "external_ref": "specs-import:original-14",
  "metadata": {
    "import_key": "original-14",
    "review_basis": "documents-only",
    "import_source": "specs/TASKS.md — original backlog #14 (Open)"
  },
  "dependency_count": 0,
  "dependent_count": 0,
  "comment_count": 0,
  "original_status": "open",
  "original_priority": 2
}
```
