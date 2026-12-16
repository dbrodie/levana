## Draft: Same-worktree clean can still break lint on that worktree's own daemon
labels: ci, tooling

TASK-96 gives each checkout its own Gradle daemon (`-Dorg.gradle.daemon.registry.base="$PWD/.gradle/daemon"`), so a `clean` or an archived workspace no longer breaks lint in other worktrees. It does not cover `clean` followed by lint in the same worktree on a warm daemon. TASK-77 saw that fail 2 of 5 times (`/tmp/task77/warm-daemon-noclassdef/clean-lint-{4,5}.log`). TASK-96 did not re-test it. The lint registry cache still points at the deleted `app/build/intermediates/lint-cache/*/migrated-jars`.
Proposal: verify, then add one line to AGENTS.md: "after `clean`, run `./gradlew -Dorg.gradle.daemon.registry.base="$PWD/.gradle/daemon" --stop` before the gate". With the flag this stops only that checkout's daemon. Alternatively, stop recommending `clean` at all.

## Draft: Consider a shorter Gradle daemon idle timeout now that each worktree has its own daemon
labels: tooling

Since TASK-96 each checkout runs its own Gradle daemon (-Xmx2048m). Measured RSS was about 0.8–2.6 GB after a lint or gate run, about 0.1 GB once idle and paged out. The idle timeout is Gradle's default of 3 h (`idleTimeout=10800000` in the daemon log). A daemon exits within about 15 s of its worktree directory being deleted, because its registry is gone, so archived workspaces do not leak daemons. Live but idle worktrees (blocked or awaiting merge) keep theirs for 3 h. If memory pressure shows up, add `org.gradle.daemon.idletimeout=1800000` (30 min) to gradle.properties. The cost is a daemon start (~10 s) after a pause. The Kotlin compile daemon is still shared between all Gradle daemons. That is unrelated to the lint issue.
