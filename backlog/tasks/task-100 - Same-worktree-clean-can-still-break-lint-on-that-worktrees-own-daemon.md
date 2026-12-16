---
id: TASK-100
title: Same-worktree clean can still break lint on that worktree's own daemon
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T19:57:25Z'
updated_date: '2026-12-16T21:51:00Z'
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
