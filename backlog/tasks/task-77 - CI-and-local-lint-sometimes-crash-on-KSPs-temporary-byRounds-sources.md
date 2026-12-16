---
id: TASK-77
title: CI and local lint sometimes crash on KSP's temporary byRounds sources
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T10:24:50Z'
updated_date: '2026-12-16T11:21:09Z'
labels:
  - ci
  - test
dependencies: []
priority: medium
type: bug
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Seen on 2026-12-16: CI run 49773551125 (master, commit 6d0fc90) failed in :app:lintAnalyzeDebugUnitTest with 'Unexpected failure during lint analysis of AppDataStores.kt (this is a bug in lint …)': FileNotFoundException for app/build/generated/ksp/debugUnitTest/java/byRounds/1/ninja/doskey/app/levana/data/db/FutureLevanaDatabase_Impl.java. KSP writes multi-round output to a temporary byRounds folder and moves it, while lint's Kotlin analysis still has it on its source path, so lint can race KSP in the same build. The same commit passed on later runs. A related local failure the same day: :app:lintAnalyzeDebug crashed with NoClassDefFoundError in androidx.navigation's ComposableDestinationInComposeScopeDetector (TASK-57.11 merge gate; passed on re-run). Since TASK-2, CI gates releases, so a flaky lint crash can block a release.

Proposal: find out why the debugUnitTest KSP run produces byRounds output (Room's FutureLevanaDatabase test database is the generated file) and stop lint from seeing it, e.g. by making lint run strictly after KSP for unit-test sources, excluding generated KSP test sources from lint analysis, or disabling KSP's incremental byRounds mode for the test source set. Verify by running :app:lintDebug repeatedly from a clean build locally and in CI.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Root cause of the lint crashes on KSP byRounds sources (and the related NoClassDefFoundError seen locally) is identified and recorded
- [ ] #2 A fix keeps lint from reading KSP's temporary sources; :app:lintDebug passes repeatedly from a clean build locally and in CI (several consecutive runs recorded)
- [ ] #3 No lint checks are disabled to hide the problem unless the task records why that is the right fix
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
## Investigation (2026-12-16, before any change; base commit 7b43c1b)

### 1. Why lint read KSP's byRounds file (CI run 49773551125, attempt 1)
- **KSP1 always writes Java through byRounds.** In KSP 2.1.0-1.0.29 (KSP1, compiler plugin), every Java file a processor writes goes to `<javaOutputDir>/byRounds/<round>/`. After the last round `updateFromShadow()` copies the files into `<javaOutputDir>` and deletes `byRounds` (`KotlinSymbolProcessingExtension.kt` L481-500 at tag 2.1.0-1.0.29). Room 2.6.1 generates Java, so this is not specific to the test-only `FutureLevanaDatabase`. Every Room KSP run does it; `kspDebugUnitTestKotlin` is just the one that runs alongside test lint. KSP also keeps copies in `build/kspCaches/<variant>/backups/java/byRounds/1/`.
- **Lint's unit-test model does not include KSP's test output.** `lintAnalyzeDebugUnitTest`'s lint model (`build/intermediates/incremental/lintAnalyzeDebugUnitTest/debug.xml`) lists only `src/test*` folders, with empty main `sourceProviders`. Its Gradle inputs have nothing under `build/generated`. It has no task dependency on `kspDebugUnitTestKotlin` (`--dry-run :app:lintDebug` doesn't even schedule it).
- **Root cause, in lint 31.13.2 (AGP 8.13.2).** `UastEnvironment.Module.sourceRoots` falls back to the whole project directory when a project has no Java source folders: `javaSourceFolders.takeIf { it.isNotEmpty() } ?: listOfNotNull(project.dir...)`. AGP analyses each test component in its own task (`analysisPerComponent`), with no main source folders. So `lintAnalyzeDebugUnitTest` and `lintAnalyzeDebugAndroidTest` walk all of `app/`, **including `app/build/**`**, collecting every .kt/.java file as a K2 source file (`collectFilePaths`), and read them lazily later (`SingleJavaFileRootsIndex`).
  - JFR proof: a full CI-like build recorded the test-lint threads reading `src/main/java` (205 files), `src/test/java`, `build/generated/ksp/debug/java/*_Impl.java` and `build/kspCaches/debug/backups/java/byRounds/1/*_Impl.java`. The main `lintAnalyzeDebug` read only its declared folders. Artifacts: `/tmp/task77/run1.jfr`, `/tmp/task77/run1-reads.txt`.
  - The CI stack confirms it: `FileNotFoundException ← KotlinLocalVirtualFile.contentsToByteArray ← SingleJavaFileRootsIndex.getClassIdsForRootAt ← … ← UElementVisitor.visitFile`. Lint listed `byRounds/1/FutureLevanaDatabase_Impl.java` while KSP was mid-run in the same build, and KSP had deleted it by the time lint read it.
- **Why only the full gate, and only sometimes.** The test lint tasks use the Worker API, so Gradle starts other tasks in `:app` while they run. In the CI command (`assembleDebug testDebugUnitTest lintDebug`), `kspDebugUnitTestKotlin` (needed by the tests) runs alongside them. `:app:lintDebug` on its own never schedules `kspDebugUnitTestKotlin`, so `clean :app:lintDebug` cannot hit this. The window is lint's early file walk while KSP's byRounds exists: 15/15 warm local runs of `lintAnalyzeDebugUnitTest --rerun` + `kspDebugUnitTestKotlin --rerun` passed (`/tmp/task77/race-baseline-*.log`).
- **Deterministic reproduction** (`/tmp/task77/simulate-in-ksp.init.gradle`). A Java file exists under `build/generated/ksp/debugUnitTest/java/byRounds/1/` when tasks start, and `kspDebugUnitTestKotlin` deletes it once a lint thread is analysing files, as KSP's `updateFromShadow` would. `./gradlew :app:lintAnalyzeDebugUnitTest --rerun :app:kspDebugUnitTestKotlin --rerun -I …` failed 3/3 with the CI signature: "Unexpected failure during lint analysis of AppDataStores.kt … byRounds/1/…/SimulatedShadow_Impl.java (No such file or directory)". Logs: `/tmp/task77/simksp-before7-*.log`.
- **Upstream.** Fixed in lint **32.5.0-alpha02 (AGP 9.5.0-alpha02)**: `UastEnvironment.kt` no longer falls back to `project.dir` when `partialResultsDir != null && gradleBuildScripts.isEmpty()`. I diffed the published sources jars: 31.13.2, 32.0.0, 32.4.x and 32.5.0-alpha01 have the fallback; 32.5.0-alpha02 and later, including 32.5.3, don't. googlesource history needs a login, so I have no bug id. AGP 8.13.2 is the last 8.x (lint 31.13.2). No KSP issue matches (searched google/ksp for byRounds/lint/lintAnalyze). KSP 2.3.x (KSP2 only) has dropped the KSP1 compiler plugin and with it byRounds.

### 2. Local NoClassDefFoundError androidx/compose/lint/PsiUtilsKt (TASK-57.11 merge gate): separate root cause
- Daemon log `~/.gradle/daemon/8.13/daemon-31558.out.log` shows one Gradle daemon serving the task-57-11 worktree (09:45-10:13) and the main checkout (10:00, 10:14). Paseo's `workspaces.json` shows the task-57-11 worktree **archived (deleted) at 08:14:01Z = 10:14:01 local**. The merge-gate build in `/Users/daniel/projects/levana` started on the same daemon at 10:14:02, and both `lintAnalyzeDebug` and `lintAnalyzeDebugUnitTest` failed with `NoClassDefFoundError: androidx/compose/lint/PsiUtilsKt`. No other daemon was building either directory.
- Mechanism (lint 31.13.2 / AGP 8.13.2 sources):
  - AGP caches lint's classloader in a `JvmWideVariable` (`AndroidLintWorkAction.cachedClassloader`), so lint's statics outlive builds and are shared by every project the daemon builds.
  - Lint caches third-party issue registries in a static `JarFileIssueRegistry.cache`. The key is the original jar in Gradle's shared transforms cache, which never changes, so the cached registry stays "up to date".
  - The navigation-compose lint jar needs API migration. Lint loads the migrated copy from `<worktree>/app/build/intermediates/lint-cache/<task>/migrated-jars/…jar`, and under Gradle uses IntelliJ's `UrlClassLoader`, which does not keep jars open (`LintCliClient.createUrlClassLoader`).
  - So once that worktree is deleted (or cleaned), the next class the detector loads lazily (`PsiUtilsKt`, bundled in the same jar) can no longer be read, in any project on that daemon. `./gradlew --stop` dropped the stale classloader, which is why the re-run passed.
- Not the KSP race and not a concurrent build. CI is unaffected: fresh VM, `--no-daemon`. It is a workflow hazard of sharing Gradle daemons across Paseo worktrees, so it goes to the handover file as a proposed draft rather than into this fix.

## Fix options considered
1. **Version bump.** AGP 9.5 (lint 32.5) has the upstream fix, but it is a major AGP upgrade (AGP 9 build model, Kotlin plugin changes, KSP2), not low-risk. Overriding only lint (`android.experimental.lint.version=32.5.x` on AGP 8.13) is an experimental, mismatched combination and would bring a new lint rule set into the release gate. KSP2 (KSP 2.3.x) removes byRounds but is a major KSP/Room change that touches release code generation. Test lint would also still walk `app/build` (stale and in-flight KSP files). Not chosen; recorded for the eventual AGP 9 upgrade.
2. **Task ordering (chosen).** Make the test-component lint tasks (`lintAnalyze*UnitTest`, `lintAnalyze*AndroidTest`, the ones that walk `app/`) `mustRunAfter` every `ksp*` task. The only .java/.kt writers under `app/build` are `generated/ksp/*` and `kspCaches/*`, both from KSP tasks. `mustRunAfter` adds no work: it orders the tasks only when both are already in the build (CI/gate), and `lintDebug` alone is unchanged. Lint then only sees KSP's final output. No lint checks are disabled and no sources are excluded.
3. `android.experimental.lint.analysisPerComponent=false` would also avoid the fallback, but AGP 8.13 marks it SoftlyEnforced (removed in 9.0). `ignoreTestSources` would stop linting tests. Neither chosen.

## Plan
1. app/build.gradle.kts: lazily (`tasks.named { … }.configureEach`) add `mustRunAfter(tasks.named { it.startsWith("ksp") })` to the test-component lint tasks, with a comment citing the lint fallback and TASK-77.
2. Verify:
   - The deterministic simulation passes after the fix (KSP finishes before lint starts).
   - Timing: test lint starts after `kspDebugUnitTestKotlin` finishes in the full gate.
   - The full local gate (`assembleDebug testDebugUnitTest lintDebug verifyRoborazziDebug`) passes.
   - `clean :app:lintDebug` passes repeatedly, and the full CI command with `--continue` passes from clean several times.
   - CI runs on the task branch several times through a temporary push trigger, removed before the final commit.
   - No version changes, so release-build reproducibility is unaffected (`assembleRelease` task graph only gains an ordering).
3. Handover draft for the daemon/worktree NoClassDefFoundError hazard.
<!-- SECTION:PLAN:END -->
