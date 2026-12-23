---
id: DRAFT-82
title: Settings' App language has no English choice on a Hebrew device
status: Draft
assignee: []
created_date: '2026-12-23T19:05:36Z'
labels:
  - settings
  - language
  - walkthrough
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found during TASK-57.20. Settings → App language offers only "System default" and "Hebrew" (`ui/settings/AppLanguage.kt`, `SettingsViewModel`). On a device whose own language is Hebrew, both mean Hebrew, so a user there cannot pick English in Settings. The walkthrough's new language choice (page 1) offers עברית and English, and for English on a Hebrew device it sets the per-app locale to `en` (`AndroidWalkthroughDevice.setAppLanguage`). Settings then reads that as "System default", which is wrong on that device: the system default is Hebrew, and choosing it switches the app back to Hebrew. Repro: system language Hebrew → walkthrough page 1 → English → Settings → App language shows "System default". Proposal: give `AppLanguage` an English option (stored as `en`) shown when the system language is Hebrew, or always; label the rows each in its own language as the walkthrough does.
<!-- SECTION:DESCRIPTION:END -->
