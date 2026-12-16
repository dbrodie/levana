---
id: TASK-74
title: >-
  CI: cache Robolectric's runtime jars so Maven Central rate limits can't fail
  CI or block a release
status: Done
assignee:
  - '@claude'
created_date: '2026-12-16T09:45:14Z'
updated_date: '2026-12-16T10:24:05Z'
labels:
  - ci
  - test
dependencies: []
priority: high
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Seen on 2026-12-16, CI run 49766446553 (master, TASK-57.18 merge): 630 unit tests failed with java.io.IOException: Server returned HTTP response code: 429 for URL: https://repo1.maven.org/maven2/org/robolectric/android-all-instrumented/14-rob… (org.robolectric.internal.dependency.MavenArtifactFetcher). Robolectric downloads its android-all-instrumented jars at test runtime, outside Gradle, so gradle/actions/setup-gradle does not cache them and every CI run fetches them from Maven Central. A rate limit then fails the whole run. Since TASK-2, release.yml runs the same checks, so this can also block a release. Re-running the failed job worked.

Proposal (simplest first): add an actions/cache step in .github/workflows/ci.yml for Robolectric's download directory (MavenArtifactFetcher's local repository, by default ~/.m2/repository/org/robolectric), keyed on the Robolectric version from gradle/libs.versions.toml. Alternative if caching is not enough: resolve the android-all-instrumented jars through a Gradle configuration and run Robolectric offline (robolectric.offline=true, robolectric.dependency.dir). Verify with actionlint and a CI run that shows a cache hit and no repo1.maven.org downloads during tests.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 ci.yml caches Robolectric's runtime jars (~/.m2/repository/org/robolectric), keyed on the Robolectric version and the test SDK configuration, restored before the tests
- [x] #2 A CI run shows a cache hit and no repo1.maven.org downloads during the tests; actionlint passes; the release gate (which calls ci.yml) benefits without changes to release.yml signing or publishing
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Confirm the download dir: Robolectric 4.14.1 MavenDependencyResolver.getLocalRepositoryDir() (javap) uses -Dmaven.repo.local, else <localRepository> from ~/.m2/settings.xml, else ~/.m2/repository. Check on the runner that setup-java's settings.xml sets no localRepository.
2. ci.yml: before the Gradle step, compute a key from the robolectric version in libs.versions.toml + hash of robolectric.properties and any @Config sdk/minSdk/maxSdk values; restore ~/.m2/repository/org/robolectric with actions/cache/restore (SHA-pinned v6.1.0) with prefix restore-key; after the tests, save with actions/cache/save only on master and only when the key wasn't an exact hit (same rule as setup-gradle; branch/tag caches would be ref-scoped duplicates). Save even if tests fail (if: !cancelled()) so a run with a test failure still keeps the jars.
3. Verify: actionlint; temporary push trigger + save allowed on the task branch + diagnostics (settings.xml, find -newer marker after tests); run twice (save, then exact hit with no new files written); remove temp commit content before final commit.
4. Update CI Gate in specs/rfes/release-process.md; notes with run URLs.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Download dir confirmed: Robolectric 4.14.1 MavenDependencyResolver.getLocalRepositoryDir() (javap of plugins-maven-dependency-resolver-4.14.1.jar) uses -Dmaven.repo.local, else <localRepository> in ~/.m2/settings.xml, else ~/.m2/repository. On the runner setup-java's settings.xml has only a <servers> entry (no localRepository), and ~/.m2/repository/org/robolectric is absent before the tests (run 1 diagnostics).

Two jars are needed, not one: android-all-instrumented 14-robolectric-10818077-i7 (sdk=34 from robolectric.properties) AND 15-robolectric-12650502-i7. Local experiment (private maven.repo.local holding only the 14 jar, repo URL unreachable): all 636 Robolectric tests failed fetching 15, from DefaultSdkProvider.getJarPath <- AndroidTestEnvironment.loadAppPackage, i.e. Robolectric loads the app package with its newest known SDK (35 in 4.14.1). That jar is a function of the Robolectric version, already in the key. Total ~312 MB compressed per entry (repo cache usage was ~3.1 GB of 10 GB).

Change (.github/workflows/ci.yml, release.yml untouched; it calls ci.yml so the Checks job gets the same steps):
- 'Compute Robolectric cache key': robolectric-<version from libs.versions.toml>-<sha256/16 of robolectric.properties + sorted sdk/minSdk/maxSdk = values in app/src/test *.kt/*.java>. Current key: robolectric-4.14.1-fda2c8e01718d1a0. Fails the step if the version can't be parsed.
- actions/cache/restore@55cc834 (v6.1.0) before the Gradle step, restore-keys 'robolectric-'.
- actions/cache/save@55cc834 after it, only if success() && ref is master && not an exact hit.
Save rule: same as setup-gradle (master writes, others read). Branch/tag caches are visible only to their own ref, and the key changes only with Robolectric/test SDKs, so non-master saves would be ~312 MB duplicates evicting useful entries. success() keeps a run whose download failed from storing an incomplete set under the final key (an exact hit is never re-saved). Trade-off: a branch that changes the key (Robolectric bump) downloads on each of its runs until merged; a key change on master restores the previous entry via the prefix, downloads only what's missing, and saves the new key on its next green run (the new entry also carries the old jars until the old version's entry is evicted; harmless).

Verification (tested commit: f773d12 plus a temporary commit e919ebd on throwaway branch tmp-task-74-ci-verify, which added a push trigger for that branch, allowed save on that ref, and logged ~/.m2/settings.xml, the robolectric dir, and 'find -newer marker' for files written during the Gradle step):
- actionlint on all workflows: pass (before and after the comment edits).
- Run 1 https://github.com/dbrodie/levana/actions/runs/49769045838 (push): success. 'Cache not found for input keys: robolectric-4.14.1-fda2c8e01718d1a0, robolectric-'; dir absent before tests; jars 14 and 15 downloaded during tests; 'Cache saved with key: robolectric-4.14.1-fda2c8e01718d1a0' (327055903 B).
- Run 2 https://github.com/dbrodie/levana/actions/runs/49770566746 (workflow_dispatch on the same branch): success. 'Cache hit for: robolectric-4.14.1-fda2c8e01718d1a0', restored ~312 MB in ~3 s; files written under ~/.m2/repository/org/robolectric during the tests: none (both jars keep the 09:57 mtime from run 1), so no android-all download from repo1.maven.org. Save step skipped (exact hit).
- Local gate (assembleDebug testDebugUnitTest lintDebug) on the final tree: BUILD SUCCESSFUL.
- Cleanup: throwaway branch deleted on origin and locally; its cache entry deleted (gh cache list --key robolectric- is empty).

Limitations / after merge: caches written on a branch are readable only from that branch, so nothing from this verification carries over (and it was deleted anyway). The first master run after merge misses, downloads both jars from Maven Central as today (a 429 there fails it as before; re-run the failed job) and, if green, saves the entry; from then on master, branches, and release tag runs (release.yml -> ci.yml) restore it. Check that first master run's 'Save Robolectric runtime jars' step shows 'Cache saved'. The final committed workflow differs from the tested one only by the temporary steps/trigger and comments; the master-only save condition itself was exercised only in its branch-widened form. Entries unused for 7 days are evicted by GitHub; a quiet period > 7 days means one more download on the next master run.

2026-12-16 coordinator: merged in b1c3daf; first master run missed the cache and hit a Maven 429 as predicted, re-run passed (run 49772623439). The cache robolectric-4.14.1-fda2c8e01718d1a0 (311.9 MiB) exists on master (saved by a concurrent master run; this run's save found the key reserved).
<!-- SECTION:NOTES:END -->
