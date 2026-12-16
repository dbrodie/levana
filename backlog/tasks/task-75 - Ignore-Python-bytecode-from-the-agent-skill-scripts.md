---
id: TASK-75
title: Ignore Python bytecode from the agent skill scripts
status: Done
assignee:
  - '@claude'
created_date: '2026-12-16T08:31:29Z'
updated_date: '2026-12-16T10:20:06Z'
labels:
  - chore
dependencies: []
priority: low
type: chore
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Running `.claude/skills/android-debug/scripts/emulator_session.py` (TASK-57.16 verification) leaves an untracked `.agents/skills/android-debug/scripts/__pycache__/emulator_session.cpython-315.pyc` in the worktree; `git add -A` picks it up (it was caught and removed from the TASK-57.16 commit). Proposal: add `__pycache__/` (or `*.pyc`) to `.gitignore`, or run the helper with `PYTHONDONTWRITEBYTECODE=1` in the skill docs.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Python bytecode (__pycache__/, *.pyc) from the agent skill scripts never shows up as untracked in a worktree
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Add a Python bytecode section (__pycache__/, *.pyc) to .gitignore after the .agents negation rules (later rules win over !/.agents/skills/**); verify by running emulator_session.py --help and checking git status --short.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Verified on the branch: ran emulator_session.py --help (no emulator), then imported emulator_session and foldable_avds to force .agents/skills/android-debug/scripts/__pycache__/*.cpython-315.pyc. git status --short showed only .gitignore and this task file; git check-ignore -v matches .gitignore:27 __pycache__/. Rules sit after the !/.agents/skills/** negation so they take precedence. No Gradle build (gitignore-only).

2026-12-16 coordinator: merged; .gitignore-only change (verified by the agent with git check-ignore), so the Gradle gate does not apply; pushed.
<!-- SECTION:NOTES:END -->
