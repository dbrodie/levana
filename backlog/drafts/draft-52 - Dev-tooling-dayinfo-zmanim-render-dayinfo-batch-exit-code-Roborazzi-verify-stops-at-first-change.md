---
id: DRAFT-52
title: >-
  Dev tooling: dayinfo zmanim render, dayinfo --batch exit code, Roborazzi
  verify stops at first change
status: Draft
assignee: []
created_date: '2026-12-21T19:22:02Z'
updated_date: '2026-12-23T17:52:27Z'
labels:
  - tooling
  - dayinfo
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Merged by the coordinator on the owner's instruction (2026-12-23) from DRAFT-52, DRAFT-79, DRAFT-55. Each part is kept in full below.

## Part from DRAFT-52: dayinfo --render zmanim shows only the first screenful

`scripts/dayinfo DATE --render zmanim` renders the Zmanim screen at the device's window height, so on a phone the Evening and Night groups are below the fold. During TASK-125.4 the before/after `zmanim_*.png` files were byte-identical although the Evening group had changed; only `--size 400x1500` showed it (evidence: /tmp/TASK-125.4/before, /tmp/TASK-125.4/after, /tmp/TASK-125.4/after-tall). Proposal: render the zmanim screen as a full-height (scrolled content) capture, or add a second `zmanim-full` render, so a change to a lower group is visible in the default render. Originating task: TASK-125.4.

## Part from DRAFT-79: dayinfo --batch exits 0 when a line fails

Found in TASK-135, which made a single `scripts/dayinfo` run exit 2 on an argument or calculation error. In `--batch`, a failing line still only prints "dayinfo: <error>" under its header and the run exits 0 (documented in the README). If batch runs are used in scripts, make `dayInfoBatch` report whether any line failed and have `DayInfoTool` write the same `failed` marker, so the script exits 2 after running every line.

## Part from DRAFT-55: verifyRoborazziDebug reports only the first changed screenshot of each test method

In TASK-125.2 verify failed 34 baselines, but recording changed 57: the other 23 (e.g. `app_agenda_gregorian_*`, `listdetail_*_collapsed_*`, `*_list_50_*`, `*_list_65_*`) are later captures in the same test methods, which stop at the first mismatch, so verify never compared them. A verify run therefore understates what changed, and a regression in a later capture is hidden behind an expected change in an earlier one. Proposal: compare all captures of a method before failing (Roborazzi's `RoborazziOptions.compareOptions` / collect-then-assert), or split the parameterised captures into separate test cases.
<!-- SECTION:DESCRIPTION:END -->
