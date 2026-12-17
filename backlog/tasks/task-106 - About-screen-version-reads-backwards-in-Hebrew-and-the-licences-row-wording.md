---
id: TASK-106
title: 'About screen: version reads backwards in Hebrew, and the licences row wording'
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T19:27:14Z'
updated_date: '2026-12-17T12:04:52Z'
labels:
  - ui
  - hebrew
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Two small text fixes on the About screen (merged from DRAFT-36 and DRAFT-37, owner 2026-12-16).

1. In Hebrew, About shows the version as "dev-debug-0.0.0" instead of "0.0.0-dev-debug" (`31-about-he.png`): the version string is laid out right-to-left. This predates TASK-57.17.

Proposal: wrap the version text in an LTR direction (BidiFormatter or `⁦…⁩`), as other Latin values are shown in RTL.

2. The About row "Open-source licenses" says "View the third-party library licenses", but the notices now also cover GeoNames city data (TASK-57.17 added a "City data" row too). Minor copy mismatch.

Proposal: "View the third-party licenses" (Hebrew: "הצגת הרישיונות של צד שלישי").
<!-- SECTION:DESCRIPTION:END -->
