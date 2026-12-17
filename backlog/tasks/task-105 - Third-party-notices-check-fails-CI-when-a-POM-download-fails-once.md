---
id: TASK-105
title: Third-party notices check fails CI when a POM download fails once
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-17T05:32:52Z'
updated_date: '2026-12-17T12:06:27Z'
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
- [ ] #1 Cause of the recurring acra-core failure identified and recorded
- [ ] #2 Transient POM download errors (429/5xx/network) are retried with short backoff; 404 is not retried
- [ ] #3 Failure message names the HTTP/network error per repository
- [ ] #4 CI caches build/pom-cache so normal runs download no POMs
- [ ] #5 Script run with an empty pom-cache leaves THIRD_PARTY_NOTICES.md unchanged
- [ ] #6 AGENTS.md build/test/lint gate passes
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
<!-- SECTION:NOTES:END -->
