---
id: TASK-109
title: Agent emulators start with audio off
status: Done
assignee:
  - '@claude'
created_date: '2026-12-17T15:27:47Z'
updated_date: '2026-12-17T15:35:19Z'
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
- [x] #1 Emulators started by the android-debug helper run with -no-audio
- [x] #2 SKILL.md mentions it
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Added -no-audio to the emulator command in emulator_session.py and noted it in SKILL.md. Verified: started a headless session with the helper; the emulator process (pid 17795) ran with -no-audio; stopped it with the helper.

CI run 50088927783 passed on master (4430da36de6d7b6851fcc9881ce208e44d470759).
<!-- SECTION:NOTES:END -->
