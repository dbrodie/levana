---
id: TASK-2
title: Require CI checks before publishing releases
status: Done
assignee:
  - '@claude'
created_date: '2026-10-21T11:19:28Z'
updated_date: '2026-12-16T06:00:08Z'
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
- [x] #1 Every push to master runs build, unit tests and lint in CI; screenshot verification is not part of CI
- [ ] #2 A release tag publishes nothing (no signing, GitHub release or Play upload) unless those checks pass on the tagged commit; existing tag-driven signing, publishing and reproducibility verification keep working
- [x] #3 Workflows pass actionlint, Actions deprecation warnings are addressed, and AGENTS.md plus specs/rfes/release-process.md describe the gate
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

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Tested commit: c00ba57 (workflows); the throwaway branches below were this commit plus one test-only commit each.

Implementation
- .github/workflows/ci.yml (new): push to master, workflow_dispatch, workflow_call. Job 'Build, unit tests & lint' (from Release: 'Checks / Build, unit tests & lint') on ubuntu-26.04, JDK Temurin 17.0.21+9 like release, wrapper-validation + setup-gradle (cache written only on master), runs ./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug --continue --no-daemon -Proborazzi.test.record=false -Proborazzi.test.compare=false -Proborazzi.test.verify=false. No secrets, contents: read. Uploads ci-reports-<run>-<attempt> (test + lint reports) on failure. No test code changed: per the Roborazzi 1.59.0 plugin source (RoborazziPlugin.kt), with these properties false and no Roborazzi task in the graph the tests get record/compare/verify=false (none mode); CI logs show finalizeTestRoborazziDebug SKIPPED.
- release.yml: new job 'checks' (uses ./.github/workflows/ci.yml, permissions contents: read, no secrets passed); build-release needs: checks. Tag trigger, release environment, secrets, changelog/cert/Play steps unchanged.
- verify-release.yml: unchanged logic; comment updated (Release run concludes success only when checks and the APK job pass).
- Deprecations: SHA pins moved to Node 24 releases: checkout v5.1.0, setup-java v5.7.0, gradle/actions v5.0.2, action-gh-release v3.0.6 (same inputs), upload-artifact v6.0.0; upload-google-play pin was already node24. gradle/actions kept on v5 because v6 moves caching into a proprietary component under Gradle's terms of use (owner decision if wanted). Runners pinned to ubuntu-26.04 in all workflows: the v0.4.6 Release and its verify run already ran on ubuntu-26.04 (ubuntu-latest had moved), so this keeps the image and stops future silent moves. actionlint 1.7.12 does not know the ubuntu-26.04 label, so .github/actionlint.yaml declares it.
- Docs: AGENTS.md (CI paragraph under Build & Test, local gate command unchanged; coordinator checks the master CI run after pushing); specs/rfes/release-process.md new 'CI Gate' section (what runs, gate behaviour, transient re-run vs re-tag, screenshots local-only, runner/pin policy).

Verification
- actionlint (1.7.12) on all three workflows: clean.
- Local gate (AGENTS.md command) on this branch: first run failed once in TimeZoneChangeReminderTest.timeZoneBroadcastMovesDeviceZoneAlarmsAndKeepsNightfall (pre-existing race; the class passes 3/3 alone) -> filed DRAFT-6; second full run BUILD SUCCESSFUL.
- gh workflow run ci.yml --ref task-2-ci-release-gate is NOT possible yet: GitHub returns 404 'workflow ci.yml not found on the default branch' until ci.yml is on master. Instead the real ci.yml ran via push on throwaway branch tmp/task-2-ci-pass (only change: that branch added to the push filter):
  - https://github.com/dbrodie/levana/actions/runs/49727904483 (final, ubuntu-26.04): success, job 7m56s (Gradle 7m42s), 0 annotations (no Node 20 / setup-java warnings).
  - https://github.com/dbrodie/levana/actions/runs/49725651344 (ubuntu-24.04, earlier commit): success, job 7m20s.
- Gate blocks the release: throwaway branch tmp/task-2-gate-fail with release.yml renamed and triggered on that branch (no tag) plus one deliberately failing unit test. The 'release' environment only admits v*.*.* tags (checked via API), a second safety net.
  - https://github.com/dbrodie/levana/actions/runs/49727959769 (final): Checks failed (1375 tests, 1 failed = ForcedFailureTest only, so nothing fails on screenshots on Linux), ci-reports artifact uploaded, 'Build & publish release APK' skipped. verify-release triggered and skipped.
  - https://github.com/dbrodie/levana/actions/runs/49725651879: attempt 1 failed on a transient KSP plugin download error (configuration), attempt 2 (gh run rerun --failed) failed on the deliberate test only; release job skipped both times.
  - After both: latest release still v0.4.6, newest release deployment still v0.4.6 (2026-12-15), newest tag v0.4.6. No tag was pushed. Throwaway branches deleted afterwards.

Limitations / for the coordinator
- AC1: the master push trigger is only exercised after merge; check the first master CI run (gh run list --workflow ci.yml -L 1), and then gh workflow run ci.yml works too.
- AC2: gate shown; the bumped actions on the signing/publishing path (checkout, setup-java, setup-gradle, action-gh-release v3) and verify-release are only exercised by the next real tag. Watch the next release run and its verify run.
- A transient dependency-download failure now fails the release run; re-run failed jobs (documented).
- Note for the owner: the AGENTS.md local gate does not run verifyRoborazziDebug either, so screenshot verification is a separate manual step (specs/ARCHITECTURE_SPEC.md); the gate was left unchanged as instructed.

2026-12-16 coordinator: merged in a7c1167; first CI run on master passed (run 49729558720, 10m33s), proving criterion 1. Criterion 2's publishing path (new action versions for signing, GitHub release, Play upload, verify-release) runs for real on the next v*.*.* tag; watch that release.
<!-- SECTION:NOTES:END -->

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
