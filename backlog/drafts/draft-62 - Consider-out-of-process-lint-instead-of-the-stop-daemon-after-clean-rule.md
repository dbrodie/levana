---
id: DRAFT-62
title: Consider out-of-process lint instead of the stop-daemon-after-clean rule
status: Draft
assignee: []
created_date: '2026-12-16T22:32:51Z'
labels:
  - ci
  - tooling
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
TASK-100 found that `clean` then `:app:lintDebug` on the same warm per-checkout daemon fails every time (6/6, `NoClassDefFoundError` in a lint detector). The cause: lint runs inside the daemon and keeps its check jars' classloader, and those jars are copied to `app/build/intermediates/lint-cache/*/migrated-jars`, which `clean` deletes. TASK-100 fixed it with an AGENTS.md rule: stop this checkout's daemon after `clean`.
AGP 8.13 also has a build-side switch, `android.experimental.runLintInProcess=false`. It runs lint in a separate worker process. On a warm daemon, `clean` then `-Pandroid.experimental.runLintInProcess=false :app:lintDebug` passed 3/3 (evidence: `/Users/daniel/.paseo/evidence/task-100/fixB-lint-{1,2,3}.log`, `summary.txt`). TASK-100 did not adopt it. The flag is experimental, it applies to every build including CI, and its effect on memory and lint time was not measured.
Proposal: measure lint time and peak memory with the flag in `gradle.properties` (local and CI). If the cost is acceptable, adopt it and drop the AGENTS.md rule. This would also cover the cross-worktree case that TASK-96 handled with per-checkout daemons.
<!-- SECTION:DESCRIPTION:END -->
