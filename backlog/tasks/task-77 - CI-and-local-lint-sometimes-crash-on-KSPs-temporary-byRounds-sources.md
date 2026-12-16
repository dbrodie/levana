---
id: TASK-77
title: CI and local lint sometimes crash on KSP's temporary byRounds sources
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T10:24:50Z'
updated_date: '2026-12-16T10:48:05Z'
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
