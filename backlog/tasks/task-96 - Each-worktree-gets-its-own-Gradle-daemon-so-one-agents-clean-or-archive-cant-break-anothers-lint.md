---
id: TASK-96
title: >-
  Each worktree gets its own Gradle daemon, so one agent's clean or archive
  can't break another's lint
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T12:03:21Z'
updated_date: '2026-12-16T19:33:56Z'
labels:
  - ci
  - tooling
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found while investigating TASK-77. It has a different root cause from the KSP race that task fixes.

What happened: on 2026-12-16 the TASK-57.11 merge gate in the main checkout failed in both `:app:lintAnalyzeDebug` and `:app:lintAnalyzeDebugUnitTest` with `NoClassDefFoundError: androidx/compose/lint/PsiUtilsKt`, thrown from androidx.navigation's `ComposableDestinationInComposeScopeDetector`. It passed after `./gradlew --stop`.

Evidence:
- `~/.gradle/daemon/8.13/daemon-31558.out.log`: one Gradle daemon served the task-57-11 worktree (09:45-10:13 local) and then the main checkout. The failing build started at 10:14:02.
- `~/.paseo/projects/workspaces.json`: the task-57-11 workspace has `archivedAt` 2026-12-16T08:14:01Z (10:14:01 local), one second before that build. The worktree directory no longer exists.
- No other daemon was building either directory at the time.

Mechanism (AGP 8.13.2 / lint 31.13.2 sources):
- AGP keeps lint's classloader in a JVM-wide variable (`AndroidLintWorkAction.cachedClassloader`), so lint's static state survives across builds. It is shared by every project the daemon builds, including all worktrees, because they use the same Gradle version and JVM args.
- Lint caches third-party issue registries in a static map (`JarFileIssueRegistry.cache`). The key is the original lint jar in Gradle's shared transforms cache, whose timestamp never changes, so a cached registry never looks stale.
- The navigation-compose lint jar needs API migration. Lint loads the migrated copy from `<project>/app/build/intermediates/lint-cache/<task>/migrated-jars/`. Under Gradle it uses IntelliJ's `UrlClassLoader`, which deliberately does not keep jars open.
- Once the project that first loaded the registry is deleted (Paseo archive) or cleaned, the next class the detector loads lazily cannot be read. This fails in any project that daemon builds afterwards. `--stop` discards the classloader.

A plain `./gradlew clean` triggers it too. TASK-77 reproduced it in its own worktree on 2026-12-16: on a warm daemon, `clean :app:lintDebug` passed 3 times and then failed twice in `:app:lintAnalyzeDebug` with `NoClassDefFoundError: androidx/compose/lint/Names$Ui$Layout`. Logs are in `/tmp/task77/warm-daemon-noclassdef/clean-lint-{4,5}.log`.
- `clean` deletes `app/build/intermediates/lint-cache/*/migrated-jars`. Lint never regenerates them while its cached registry is hit, because the original jar is unchanged.
- Once in that state, every lint run on that daemon fails, in any worktree, until the files reappear or the daemon dies. Re-creating the jars with one `--no-daemon` lint run in the same worktree (same deterministic file names) restored it without stopping anyone's daemon.
- Daemons are shared between agents' worktrees (daemon-13213 served task-57-19, task-77 and others), so one agent's `clean` can break lint for every other agent on that daemon.

CI is unaffected: fresh VM and `--no-daemon`. Locally it hits any gate after a `clean` or after a workspace is archived while the shared daemon keeps running. Examples: archiving a workspace and then gating on master, or parallel agents whose daemon first ran lint in a worktree that was later cleaned or archived.

Proposal (owner to choose):
- (a) Run gates, and any build that includes `clean`, with `--no-daemon`, like CI, so they never reuse or poison lint state shared with other worktrees. This costs a daemon start (~10 s) and a cold build. AGENTS.md's gate command would change accordingly.
- (b) Or give each worktree its own daemon. Daemons are only reused when their JVM args match, so this could be a per-worktree marker in the daemon JVM args, e.g. `-Dorg.gradle.jvmargs="<gradle.properties value> -Dlevana.worktree=$PWD"` in the gate command. This costs more daemons and memory.
- (c) Or document "after archiving a workspace, the next gate may hit a lint NoClassDefFoundError; re-run it with `--no-daemon`". Do not use `./gradlew --stop`: it stops every agent's daemon, including running builds.

Upstream: the registry cache key and the non-locking classloader are lint behaviour. No upstream fix was identified for this; worth re-checking on the AGP 9 upgrade.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Builds in different worktrees never share a Gradle daemon (e.g. a per-worktree marker in the daemon JVM args set from .env or the gate command), documented in AGENTS.md; the gate command stays one copy-paste line
- [ ] #2 Reproduce the TASK-77 case (clean in one worktree, lint in another on a warm daemon) before and after: fails before, passes after; --no-daemon is no longer needed in the gate
- [ ] #3 Memory: number of daemons and their heap recorded; idle daemons expire (document the timeout)
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
2026-12-16 owner decision: option (b), a separate Gradle daemon per worktree (e.g. a per-worktree GRADLE_USER_HOME or daemon setting via .env / .worktreeinclude), so one agent's clean or archive can't break another's build. Never use ./gradlew --stop.

Owner, 2026-12-16: promoted; option (b) as recorded above. Keep it simple. Queued (developer tooling).
<!-- SECTION:NOTES:END -->
