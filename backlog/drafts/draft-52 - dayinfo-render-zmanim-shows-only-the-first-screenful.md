---
id: DRAFT-52
title: dayinfo --render zmanim shows only the first screenful
status: Draft
assignee: []
created_date: '2026-12-21T19:22:02Z'
labels:
  - tooling
  - dayinfo
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
`scripts/dayinfo DATE --render zmanim` renders the Zmanim screen at the device's window height, so on a phone the Evening and Night groups are below the fold. During TASK-125.4 the before/after `zmanim_*.png` files were byte-identical although the Evening group had changed; only `--size 400x1500` showed it (evidence: /tmp/TASK-125.4/before, /tmp/TASK-125.4/after, /tmp/TASK-125.4/after-tall). Proposal: render the zmanim screen as a full-height (scrolled content) capture, or add a second `zmanim-full` render, so a change to a lower group is visible in the default render. Originating task: TASK-125.4.
<!-- SECTION:DESCRIPTION:END -->
