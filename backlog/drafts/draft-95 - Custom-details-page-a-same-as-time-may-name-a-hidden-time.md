---
id: DRAFT-95
title: 'Custom details page: a "same as" time may name a hidden time'
status: Draft
assignee: []
created_date: '2026-12-28T19:29:42Z'
labels:
  - zmanim
  - ui
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
On Custom's details page (TASK-134.2) a time whose formula is "Same as X" names X even when X is switched off (hidden) and so not listed, e.g. "Havdalah (Rabbeinu Tam): Same as Tzeit hakochavim (Rabbeinu Tam)" with the Rabbeinu Tam line off. The time is correct (hidden times still feed the times that refer to them). Proposal: for a hidden target, write the target's own formula instead ("72 min after sunset"), or note "(not shown)". Render: app/src/test/screenshots/custom_method_details_en_light.png. Originating task: TASK-134.2.

Originating task: TASK-134.2.
<!-- SECTION:DESCRIPTION:END -->
