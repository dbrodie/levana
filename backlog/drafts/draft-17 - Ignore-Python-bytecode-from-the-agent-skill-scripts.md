---
id: DRAFT-17
title: Ignore Python bytecode from the agent skill scripts
status: Draft
assignee: []
created_date: '2026-12-16T08:31:29Z'
labels:
  - chore
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Running `.claude/skills/android-debug/scripts/emulator_session.py` (TASK-57.16 verification) leaves an untracked `.agents/skills/android-debug/scripts/__pycache__/emulator_session.cpython-315.pyc` in the worktree; `git add -A` picks it up (it was caught and removed from the TASK-57.16 commit). Proposal: add `__pycache__/` (or `*.pyc`) to `.gitignore`, or run the helper with `PYTHONDONTWRITEBYTECODE=1` in the skill docs.
<!-- SECTION:DESCRIPTION:END -->
