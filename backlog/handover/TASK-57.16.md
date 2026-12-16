## Draft: Ignore Python bytecode from the agent skill scripts
labels: chore

Running `.claude/skills/android-debug/scripts/emulator_session.py` (TASK-57.16 verification) leaves an untracked `.agents/skills/android-debug/scripts/__pycache__/emulator_session.cpython-315.pyc` in the worktree; `git add -A` picks it up (it was caught and removed from the TASK-57.16 commit). Proposal: add `__pycache__/` (or `*.pyc`) to `.gitignore`, or run the helper with `PYTHONDONTWRITEBYTECODE=1` in the skill docs.

## Draft: Figma — move the TASK-57.16 list card and My events frames to production once accepted
labels: figma, design-review

The TASK-57.16 page (node 161:11939) has a building block "My events / List card — with Show in calendar (TASK-57.16)" (161:11940) and six My events frames (light/dark/Hebrew × Events/Birthdays). Per specs/FIGMA.md, once the owner accepts the design the building block should replace "My events / List card" (20:190) in Components and the frames should replace the My events frames in Screens — Light / Dark / Hebrew (the Hebrew page has no Birthdays-list frame today). The app already implements the design.
