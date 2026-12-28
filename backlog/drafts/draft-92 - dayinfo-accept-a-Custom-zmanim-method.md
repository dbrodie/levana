---
id: DRAFT-92
title: 'dayinfo: accept a Custom zmanim method'
status: Draft
assignee: []
created_date: '2026-12-28T19:29:41Z'
labels:
  - tooling
  - zmanim
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
`scripts/dayinfo --set field=value` (DayInfoReport's reflection parser) cannot set `customZmanimMethod`/`zmanimCustomSelected`, so the Custom method (TASK-134.2) can't be checked from the command line. Proposal: accept `--set customZmanimMethod=<MethodDefinitionJson | PRESET_NAME>` (a preset name meaning an unchanged copy for the city's place kind) plus `--set zmanimCustomSelected=true`, and document it in docs/DEVELOPMENT.md "Day info". Originating task: TASK-134.2.

Originating task: TASK-134.2.
<!-- SECTION:DESCRIPTION:END -->
