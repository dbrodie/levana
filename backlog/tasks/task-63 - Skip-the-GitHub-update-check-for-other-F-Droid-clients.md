---
id: TASK-63
title: Run the GitHub update check only for recognised manual installs
status: In Progress
assignee:
  - '@claude'
created_date: '2026-11-03T13:27:00Z'
updated_date: '2026-11-15T14:06:00Z'
labels:
  - fdroid
dependencies: []
priority: low
ordinal: 105000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found in TASK-53.5. UpdateSource.fromInstaller treated every installer other than Play (com.android.vending) and F-Droid (org.fdroid.fdroid) as a GitHub install, so installs by other F-Droid-repo clients (F-Droid Basic, Droid-ify, Neo Store), Obtainium, Aurora and any other store ran the daily GitHub Releases API check and posted a duplicate update prompt, although their client updates the app.

Approved design (owner, 2026-11-15): keep runtime installer detection and invert it. Only installs recorded by a recognised manual installer (adb / the system package installer used when an APK is tapped in a browser or file manager) run the GitHub check. Play, F-Droid, and every other managed or unrecognised installer skip it. No release-artifact, flavor or application ID changes; the same APK still goes to every channel (docs/fdroid/COMPLIANCE.md). This replaces the original plan of listing F-Droid client package names.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 UpdateSource.fromInstaller returns GitHubRelease only for recognised manual installers (adb and the system package installer); Play, org.fdroid.fdroid, other F-Droid clients, Obtainium and any unrecognised installer skip the GitHub check; unit tests cover each case
- [x] #2 Installer values for adb install and a file-manager tap install are verified on an API 36 emulator, and the handling of a missing installer value is chosen from that evidence
- [x] #3 Existing dev-build skip (versionName containing -dev) is preserved; any added guard is documented
- [x] #4 docs/fdroid/COMPLIANCE.md and specs/ARCHITECTURE_SPEC.md (if it describes detection) describe the new rule
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Emulator (own read-only session, Levana_Agent_Template_API_36_1): install a debug APK with adb install and by tapping it in Files; record installingPackageName / initiatingPackageName from dumpsys package (re-checks specs/rfes/fix-install-source.md, 2026-10-18).
2. UpdateSource.kt: replace the Play/F-Droid denylist with an allowlist of manual installers -> GitHubRelease; com.android.vending -> PlayStore; everything else -> a client-managed source (rename FDroid to Managed or add one) that skips. Decide null handling from step 1.
3. UpdateCheckWorker: skip for every non-GitHub source; keep isDevBuild().
4. UpdateSourceTest: cases for null, shell, both system package installers, Play, F-Droid, F-Droid Basic, Droid-ify, Neo Store, Obtainium, Chrome/file managers, arbitrary string.
5. Docs: COMPLIANCE.md update-check paragraph; architecture spec if it covers detection.
6. Run assembleDebug, testDebugUnitTest, lintDebug; record results; commit on branch.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Runtime evidence (2026-11-15, own read-only emulator Levana_Agent_Template_API_36_1, API 36 Google APIs, current debug APK; evidence in /Users/daniel/.paseo/evidence/task-63/):
- adb install: installerPackageName=null, initiatingPackageName=com.android.shell, packageSource=1 (adb-install.txt).
- Tap in Files (DocumentsUI) > unknown-apps warning > Install > Play Protect 'Install without scanning' (did not upload to Google): installerPackageName=initiatingPackageName=com.google.android.packageinstaller, packageSource=3 (files-tap-install.txt). Matches specs/rfes/fix-install-source.md (2026-10-18).

Decision: GitHubRelease only for null (no installer of record: adb, or an installer since uninstalled, so no client is managing updates) and the system package installers com.google.android.packageinstaller / com.android.packageinstaller (AOSP name of the same component, not observed here). com.android.vending -> PlayStore, org.fdroid.fdroid -> FDroid, everything else (incl. com.android.shell as installer, empty string, OEM installers) -> new UpdateSource.OtherInstaller; the worker skips all three. Unrecognised fails towards no network request.

Behaviour changes vs before: Obtainium, browsers/file managers that install through their own session (e.g. MiXplorer), Aurora and OEM package installers (e.g. com.miui.packageinstaller) no longer get the GitHub check. Accepted per the approved design; OEM installers can be added to MANUAL_INSTALLERS if reports come in.

Dev-build guard unchanged (isDevBuild: versionName contains -dev). No additional guard added. Observation, not changed: on a tagged checkout a local debug build is named e.g. 0.4.4-debug, so an adb-installed debug build still runs the check, as before.

No release-artifact, flavor or application ID changes. specs/ARCHITECTURE_SPEC.md does not describe installer detection; specs/rfes/* left as historical. docs/fdroid/COMPLIANCE.md updated and its TASK-63 follow-up item removed.

Verification: set -a && . ./.env && set +a && ./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug -> BUILD SUCCESSFUL; 1323 unit tests, 0 failures/errors; UpdateSourceTest 8/8; lint report has no entries for the touched files. ktlint (not part of the prescribed command) has ~12.6k pre-existing violations repo-wide; the new test code is clean, the pre-existing import-order/line-length findings in UpdateCheckWorker.kt were left alone.
Not verified: OEM devices/installers, F-Droid clients and Obtainium on a device (covered by unit tests only), a real WorkManager run of the worker. No store-listing impact.
<!-- SECTION:NOTES:END -->
