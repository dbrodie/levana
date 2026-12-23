---
id: DRAFT-79
title: dayinfo --batch exits 0 when a line fails
status: Draft
assignee: []
created_date: '2026-12-23T16:05:39Z'
labels:
  - tooling
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found in TASK-135, which made a single `scripts/dayinfo` run exit 2 on an argument or calculation error. In `--batch`, a failing line still only prints "dayinfo: <error>" under its header and the run exits 0 (documented in the README). If batch runs are used in scripts, make `dayInfoBatch` report whether any line failed and have `DayInfoTool` write the same `failed` marker, so the script exits 2 after running every line.
<!-- SECTION:DESCRIPTION:END -->
