---
id: TASK-85
title: THIRD_PARTY_NOTICES.md is out of date with the release dependencies
status: Done
assignee:
  - '@claude'
created_date: '2026-12-16T15:39:42Z'
updated_date: '2026-12-16T19:27:22Z'
labels:
  - docs
  - licences
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found during TASK-82. Running `python3 -I scripts/generate_third_party_notices.py` on the
TASK-82 branch (based on master 463eb19) changes more than TASK-82's own text: the Apache-2.0
count goes from 165 to 171 and six rows are added (androidx.compose.material3.adaptive:adaptive
and adaptive-android 1.0.0, androidx.window:window, window-core, window-core-android 1.3.0,
androidx.window.extensions.core:core 1.0.0). Some earlier change added these dependencies
without regenerating the notices. TASK-82 committed only its own paragraph (GeoNames merge,
Wikidata CC0), written identically in the generator and the file, and left the dependency rows
alone. Proposal: regenerate the notices on master, and perhaps have CI check that the
generator's output matches the committed file.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 THIRD_PARTY_NOTICES.md matches the generator's output on master, including the six missing dependency rows
- [x] #2 CI fails when the committed notices differ from the generator's output, with a message saying how to regenerate them
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Run python3 -I scripts/generate_third_party_notices.py; confirm the diff is only the six missing rows (adaptive, adaptive-android, window, window-core, window-core-android, window.extensions.core:core) and the Apache-2.0 count 165 -> 171; commit.
2. Add a step to ci.yml after the Gradle build (no extra build: the generator only runs :app:dependencies, a resolution of releaseRuntimeClasspath, plus POM reads from the Gradle cache or Maven) that regenerates the file and fails via git diff --exit-code with '::error' saying to run the generator and commit the result. Runs even if the build step failed (!cancelled()).
3. Prove locally: the step's script passes on the regenerated file and fails on a deliberately edited copy (edit not committed). release.yml calls ci.yml via workflow_call, needs only contents: read; check unchanged.
4. Gate: assembleDebug testDebugUnitTest lintDebug verifyRoborazziDebug.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner, 2026-12-16: promoted from DRAFT-57. (The id TASK-85 was briefly used for DRAFT-47 by mistake; that promotion was undone.) TASK-83 and TASK-84 also noted the stale rows.

Agent, 2026-12-16. Tested commit cf2b77af (branch task-85-third-party-notices).
- Regenerated (416d930b): diff is exactly the six rows (material3.adaptive:adaptive, adaptive-android 1.0.0; window:window, window-core, window-core-android 1.3.0; window.extensions.core:core 1.0.0) and Apache-2.0 165 -> 171; nothing else changed. 174 libraries, 0 proprietary.
- CI (cf2b77af): new step 'Check third-party notices are up to date' in ci.yml, after the build and Robolectric save, if: !cancelled(). It runs the generator (only :app:dependencies, no extra build; POMs from the Gradle cache or Maven) and git diff --exit-code, failing with ::error 'run python3 -I scripts/generate_third_party_notices.py and commit the result'. Job name unchanged, so the 'CI / Build, unit tests & lint' and release 'Checks / ...' names hold.
- Local proof, the step's script run with bash -e: on the regenerated file exit 0; with the Apache count edited to 170 and staged (a fresh checkout's index equals the commit) it printed the diff and the ::error line, exit 1. Edit reverted, not committed. Note: an unstaged edit would pass, since the generator rewrites the working copy; the check compares with the index, which is what CI's checkout has.
- release.yml calls ci.yml via workflow_call with contents: read; the step needs nothing more. actionlint clean on ci.yml and release.yml.
- Gate: ./gradlew --no-daemon :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug: BUILD SUCCESSFUL (log /tmp/task85-gate.log).
- AC #2 left unticked: it can only be confirmed by the CI run on GitHub after merge (step green on master).

CI run 49883366222 passed on master, including the new notices check (AC #2 confirmed).
<!-- SECTION:NOTES:END -->
