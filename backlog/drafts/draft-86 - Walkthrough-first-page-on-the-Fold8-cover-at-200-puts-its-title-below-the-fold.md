---
id: DRAFT-86
title: >-
  Walkthrough first page on the Fold8 cover at 200% puts its title below the
  fold
status: Draft
assignee: []
created_date: '2026-12-23T21:26:17Z'
labels:
  - walkthrough
  - accessibility
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found in TASK-145. At 200% font on the Fold8 cover (475x751dp), the first walkthrough page's illustration fills the screen. The body text was already below the fold before TASK-145 (/tmp/task-145/renders/audit-fold8cover-200-before/walkthrough_welcome_hebrew_calendar_he_dark.png). With the Shabbat card's two extra time rows, the page title starts there too, under the page dots (/tmp/task-145/renders/audit-fold8cover-200/walkthrough_welcome_hebrew_calendar_he_dark.png). The page scrolls, so nothing is lost. Repro: `:app:recordRoborazziDebug --tests '*.screenshots.WalkthroughScreenshotTest' -Plevana.audit.size=FOLD8_COVER -Plevana.audit.fontScale=2 -Plevana.audit.dir=<dir>`. Proposal: cap the illustration's height at large font scales, or drop the times card from the illustration there, so the title stays above the fold.
<!-- SECTION:DESCRIPTION:END -->
