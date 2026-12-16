---
id: DRAFT-36
title: Version number reads backwards in the Hebrew About screen
status: Draft
assignee: []
created_date: '2026-12-16T12:14:58Z'
labels:
  - i18n
  - bug
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
In Hebrew, About shows the version as "dev-debug-0.0.0" instead of "0.0.0-dev-debug" (`31-about-he.png`): the version string is laid out right-to-left. This predates TASK-57.17.

Proposal: wrap the version text in an LTR direction (BidiFormatter or `⁦…⁩`), as other Latin values are shown in RTL.
<!-- SECTION:DESCRIPTION:END -->
