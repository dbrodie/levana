---
id: TASK-109
title: Agent emulators start with audio off
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-17T15:27:47Z'
updated_date: '2026-12-17T15:27:48Z'
labels:
  - tooling
dependencies: []
ordinal: 126000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner request 2026-12-17: emulators started for running and testing the app should have audio off. The android-debug helper (.agents/skills/android-debug/scripts/emulator_session.py) launches the agent AVD; add the emulator's -no-audio flag and mention it in the skill.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Emulators started by the android-debug helper run with -no-audio
- [ ] #2 SKILL.md mentions it
<!-- AC:END -->
