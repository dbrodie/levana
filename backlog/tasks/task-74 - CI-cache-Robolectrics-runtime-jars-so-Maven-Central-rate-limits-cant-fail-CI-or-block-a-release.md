---
id: TASK-74
title: >-
  CI: cache Robolectric's runtime jars so Maven Central rate limits can't fail
  CI or block a release
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T09:45:14Z'
updated_date: '2026-12-16T09:52:52Z'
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
- [ ] #1 ci.yml caches Robolectric's runtime jars (~/.m2/repository/org/robolectric), keyed on the Robolectric version and the test SDK configuration, restored before the tests
- [ ] #2 A CI run shows a cache hit and no repo1.maven.org downloads during the tests; actionlint passes; the release gate (which calls ci.yml) benefits without changes to release.yml signing or publishing
<!-- AC:END -->
