---
id: TASK-105
title: Third-party notices check fails CI when a POM download fails once
status: Done
assignee:
  - '@claude'
created_date: '2026-12-17T05:32:52Z'
updated_date: '2026-12-17T12:21:07Z'
labels:
  - ci
  - tooling
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
CI run 49950073620 (master, docs-only commit 'mark TASK-102 done') failed in the 'Check third-party notices are up to date' step (TASK-85) with 'POM not found in Gradle cache: ch.acra:acra-core:5.13.1'. Rerunning the failed job passed, so it was transient.

Cause: scripts/generate_third_party_notices.py find_pom() falls back to downloading POMs that Gradle did not cache (modules with Gradle module metadata) from Google Maven, then Maven Central, with one attempt each and every OSError swallowed. A single 429/timeout fails the step, and since CI gates release tags, it can block a release run. The error message also says 'in Gradle cache' although the download is what failed.

Proposal: retry each download a few times with a short backoff, report the last HTTP/network error in the message, and optionally cache build/pom-cache in CI (actions/cache keyed on gradle/libs.versions.toml).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Cause of the recurring acra-core failure identified and recorded
- [x] #2 Transient POM download errors (429/5xx/network) are retried with short backoff; 404 is not retried
- [x] #3 Failure message names the HTTP/network error per repository
- [ ] #4 CI caches build/pom-cache so normal runs download no POMs
- [x] #5 Script run with an empty pom-cache leaves THIRD_PARTY_NOTICES.md unchanged
- [x] #6 AGENTS.md build/test/lint gate passes
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Cause: read failed CI logs and check where acra-core's POM is hosted and what the script downloads.
2. Script: send a User-Agent, retry only transient errors (429, 5xx, network) 3 times with short backoff honouring Retry-After (capped), do not retry 404; on failure name the HTTP error per repository instead of 'not found in Gradle cache'.
3. CI: restore/save build/pom-cache (master writes only, like the Robolectric cache) so steady-state runs make no Maven Central requests.
4. Verify: empty pom-cache run, simulated 429 / network failure, THIRD_PARTY_NOTICES.md unchanged, AGENTS.md gate.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner 2026-12-17: do it only if recurring. It is: the same 'POM not found: ch.acra:acra-core:5.13.1' failure hit CI runs 49883622446, 49914692731 and 49950073620 within ~6 hours.

2026-12-17 task agent, tested commit f55bdbbe:
Cause: the script downloads every release POM. Gradle cached none of the 182 modules' POMs (they publish Gradle module metadata, so Gradle fetches .module, not .pom). Sorted, the androidx.* modules come first and are served by Google Maven; ch.acra:acra-core is the first module only on Maven Central (Google Maven 404, Central 200). All three failed runs (49883622446, 49914692731, 49950073620; attempt-1 logs) died ~14-17 s into the step, so the first Maven Central request failed fast, not on a timeout. The script swallowed the status. The most likely status is Maven Central's HTTP 429 to GitHub runner IPs, the same one TASK-74 logged for Robolectric (run 49766446553). That is inferred: the old script never printed it, and the new error message will show it if it happens again. Locally Central returns 200 to both the Python-urllib and a custom User-Agent, so the User-Agent alone is not the cause.
Fix: (1) download() sends a named User-Agent and retries 429/5xx/network errors up to 4 attempts with backoff 2/4/8 s or Retry-After (capped at 30 s). 4xx such as Google Maven's expected 404 is not retried. (2) On failure, SystemExit names each repository's HTTP/network error instead of 'not found in Gradle cache'. (3) ci.yml restores build/pom-cache before the step (key hash of gradle/libs.versions.toml, restore-keys pom-cache-; POMs are immutable per version) and saves it only on master after the step succeeds, like the Robolectric cache.
Results: empty build/pom-cache run downloaded 186 POMs in 54 s, THIRD_PARTY_NOTICES.md unchanged. Warm-cache rerun took 2.5 s, unchanged. A local stub server (harness /tmp/t105/sim/harness.py) showed: 429+Retry-After:7 twice then 200 -> succeeds after 2 sleeps of 7 s; persistent 429 -> 4 attempts then a clear error listing 'google: HTTP 404 Not Found' and 'central: HTTP 429 Too Many Requests'; connection refused -> retried, then reported; the 404 repository was hit once. actionlint on ci.yml passes. AGENTS.md gate (assembleDebug, testDebugUnitTest, lintDebug) passed.
Limitations: AC 'CI caches build/pom-cache' is unticked; it can only be verified on master (the first master run after merge misses and downloads as today, with retries). A persistent 429 longer than ~14 s per repository still fails the step, but only on a cache miss. The cache key follows libs.versions.toml only, so a transitive version change without a toml change is fetched on every run until the toml next changes (the script still works).

CI run 50050467138 passed on master (21cfe66dd748a105653ade5a125a3f0c0702d92d).
<!-- SECTION:NOTES:END -->
