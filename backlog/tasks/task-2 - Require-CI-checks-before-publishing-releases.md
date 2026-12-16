---
id: TASK-2
title: Require CI checks before publishing releases
status: In Progress
assignee:
  - '@claude'
created_date: '2026-10-21T11:19:28Z'
updated_date: '2026-12-16T05:19:15Z'
labels:
  - curated-import
  - source-specs
dependencies: []
references:
  - levana-amk
priority: high
type: chore
ordinal: 2000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Releases must not publish unless the commit passes the automated checks. Owner decisions (2026-12-16):

- No pull-request flow. Agents work on task branches and the coordinator merges locally and pushes to master; that stays. CI runs on every push to master, and the release is the hard gate.
- The release gate is build + unit tests + lint: assembleDebug, testDebugUnitTest, lintDebug. Roborazzi screenshot verification (verifyRoborazziDebug) is NOT part of CI or the release gate: baselines are recorded on macOS and pixel comparison on Linux runners must not become the hard part of releasing. Screenshot verification stays in the local gate in AGENTS.md. Make sure testDebugUnitTest on CI does not fail on screenshot comparisons (Roborazzi tests either skipped on CI or run in a mode that records/compares nothing).
- Reuse, do not recreate: tag-driven signing, APK/AAB publishing, the certificate check, Play internal upload and verify-release.yml stay as they are.

Design:
1. New .github/workflows/ci.yml: on push to master, workflow_dispatch and workflow_call. Runs the gate above with setup-java/setup-gradle (Gradle caching as release.yml does) and uploads test and lint reports as artifacts on failure. Its job name is stable so it can be referenced later.
2. release.yml calls ci.yml (workflow_call) on the tagged commit; the existing build-and-publish job gets needs: on it, so a failing check stops signing, the GitHub release and the Play upload. verify-release.yml keeps working off the Release run's conclusion.
3. Fold in the current Actions warnings: Node 20 deprecation (bump pinned actions by SHA to Node 24 versions), setup-java v4 -> v5, and pin the runner image instead of relying on ubuntu-latest's move to Ubuntu 26 if that is safer.
4. Docs: AGENTS.md Build & Test / coordinator notes and specs/rfes/release-process.md describe the CI gate and that screenshots are local-only.

Verification: actionlint on all workflows; a CI run on the task branch via workflow_dispatch that passes; a deliberately failing check (on a throwaway branch or a dispatch input) shown to block the release job without publishing anything — never push a real v*.*.* tag for testing. Related: specs/rfes/release-process.md, specs/rfes/play-publishing-workflow.md.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Every push to master runs build, unit tests and lint in CI; screenshot verification is not part of CI
- [ ] #2 A release tag publishes nothing (no signing, GitHub release or Play upload) unless those checks pass on the tagged commit; existing tag-driven signing, publishing and reproducibility verification keep working
- [ ] #3 Workflows pass actionlint, Actions deprecation warnings are addressed, and AGENTS.md plus specs/rfes/release-process.md describe the gate
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Add .github/workflows/ci.yml (push to master, workflow_dispatch, workflow_call): one job 'Build, unit tests & lint' on ubuntu-24.04, same pinned JDK as release, wrapper-validation + setup-gradle, runs :app:assembleDebug :app:testDebugUnitTest :app:lintDebug --continue with -Proborazzi.test.record/compare/verify=false so Roborazzi neither records nor compares; uploads test/lint reports on failure. No secrets, contents: read.
2. release.yml: new 'checks' job uses ./.github/workflows/ci.yml (contents: read, no secrets passed); build-release needs: checks. Environment, tag trigger and secrets unchanged.
3. Deprecations: bump SHA pins to Node 24 lines: checkout v5.1.0, setup-java v5.7.0, gradle/actions v5.0.2 (not v6: its caching component has proprietary license terms, owner decision), action-gh-release v3.0.6, upload-artifact v6.0.0; pin runners to ubuntu-24.04 in all workflows (release + verify-release must stay on the same image for reproducibility).
4. verify-release.yml: only comment/runner/pin updates; the success+push condition still works because a failed checks job makes the Release run fail.
5. Docs: AGENTS.md (Build & Test, coordinator) and specs/rfes/release-process.md.
6. Verify: actionlint; local gate; push branch, gh workflow run ci.yml; throwaway branch with a renamed copy of release.yml triggered on that branch plus a deliberately failing unit test, showing build-release skipped. Never push a v*.*.* tag.
<!-- SECTION:PLAN:END -->

## Beads history

```json
{
  "_type": "issue",
  "id": "levana-amk",
  "spec_id": "specs/TASKS.md",
  "owner": "dbrodie@gmail.com",
  "created_by": "Daniel Brodie",
  "external_ref": "specs-import:original-6",
  "metadata": {
    "import_key": "original-6",
    "review_basis": "documents-only",
    "import_source": "specs/TASKS.md — original backlog #6 (Open)"
  },
  "dependency_count": 0,
  "dependent_count": 0,
  "comment_count": 0,
  "original_status": "open",
  "original_priority": 1
}
```
