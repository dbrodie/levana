---
id: TASK-100
title: Same-worktree clean can still break lint on that worktree's own daemon
status: Done
assignee:
  - '@claude'
created_date: '2026-12-16T19:57:25Z'
updated_date: '2026-12-16T23:09:47Z'
labels:
  - ci
  - tooling
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
TASK-96 gives each checkout its own Gradle daemon (`-Dorg.gradle.daemon.registry.base="$PWD/.gradle/daemon"`), so a `clean` or an archived workspace no longer breaks lint in other worktrees. It does not cover `clean` followed by lint in the same worktree on a warm daemon. TASK-77 saw that fail 2 of 5 times (`/tmp/task77/warm-daemon-noclassdef/clean-lint-{4,5}.log`). TASK-96 did not re-test it. The lint registry cache still points at the deleted `app/build/intermediates/lint-cache/*/migrated-jars`.
Proposal: verify, then add one line to AGENTS.md: "after `clean`, run `./gradlew -Dorg.gradle.daemon.registry.base="$PWD/.gradle/daemon" --stop` before the gate". With the flag this stops only that checkout's daemon. Alternatively, stop recommending `clean` at all.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Same-worktree clean then lintDebug on a warm daemon re-tested ~5 times and the result recorded
- [x] #2 If it reproduces, AGENTS.md (or the build) prevents it, and the fix is verified
- [x] #3 AGENTS.md gate passes
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Warm this worktree's daemon (registry flag) with :app:lintDebug.
2. Run clean then :app:lintDebug (separate invocations, same warm daemon) ~5 times; logs to /Users/daniel/.paseo/evidence/task-100/.
3. If NoClassDefFoundError reproduces: add one-line AGENTS.md rule (stop this checkout's daemon with the registry flag after clean), unless a small, clearly correct build-side fix exists; confirm fix with repeat runs.
4. If it does not reproduce: record that; add an AGENTS.md note only if warranted.
5. Run the AGENTS.md gate; record tested commit, results, evidence; commit on branch.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Tested on base commit e966af9c (master tip) in worktree task-100-clean-lint, AGP 8.13.2 / Gradle 8.13, per-checkout daemon (registry flag on every call). Evidence: /Users/daniel/.paseo/evidence/task-100/ (summary.txt, warmup.log, clean-N.log, clean-lint-N.log, fixA-*, fixB-*, gate.log).

Reproduction: warm :app:lintDebug passed. Then 6 x (clean; :app:lintDebug) on the same warm daemon: 6/6 BUILD FAILED, NoClassDefFoundError in a lint detector (e.g. NonNullableMutableLiveDataDetector), because the daemon keeps lint's classloader over jars in app/build/intermediates/lint-cache/*/migrated-jars, and clean deletes them. Once a run fails, the daemon stays broken, so runs 2-6 are not independent. This is worse than TASK-77's 2/5.
Fix A (adopted): clean; ./gradlew -Dorg.gradle.daemon.registry.base="$PWD/.gradle/daemon" --stop; :app:lintDebug -> 3/3 BUILD SUCCESSFUL.
Fix B (not adopted): clean; -Pandroid.experimental.runLintInProcess=false :app:lintDebug on a warm daemon -> 3/3 BUILD SUCCESSFUL. It is experimental, it affects every build and CI, and its cost was not measured. Proposed as a draft in backlog/handover/TASK-100.md.
Change: one sentence in AGENTS.md Build & Test: after clean, stop this checkout's daemon (with the flag) before the next build.
Gate (after stopping own daemon, as the new rule says): assembleDebug testDebugUnitTest lintDebug BUILD SUCCESSFUL (gate.log). Only this checkout's daemon was stopped; every --stop call carried the registry flag.

CI run 49924821745 passed on master (e56aca375df41ad908f3f9722cdac0c8aeca58b3).
<!-- SECTION:NOTES:END -->
