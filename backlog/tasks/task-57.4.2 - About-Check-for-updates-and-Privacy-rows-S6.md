---
id: TASK-57.4.2
title: 'About: Check for updates and Privacy rows (S6)'
status: Done
assignee:
  - '@claude'
created_date: '2026-12-17T15:17:49Z'
updated_date: '2026-12-17T19:41:23Z'
labels:
  - design-review
dependencies: []
parent_task_id: TASK-57.4
ordinal: 116000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
From TASK-57.4 S6 (owner 2026-12-17: 'Sure, just without send feedback').
About shows version, install source, licences and city data. Add:
- 'Check for updates': runs the existing UpdateChecker (GitHub releases) on demand and reports up to date / new version (with the existing update path). Only where the update check applies (sideloaded installs, same rule as the background check); hide it for Play/F-Droid installs.
- 'Privacy': a short statement (offline calculations; network only for the GitHub update check on sideloaded installs and for naming the current location; crash reports only if the user sends them — verify against the code and specs/PROJECT_SPEC.md) shown in-app or as a dialog. No new network calls.
- Consider whether 'Install source: None' should read better (e.g. 'Sideloaded'); small, optional.
No 'Send feedback' row.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Check for updates row works on sideloaded builds and is hidden where updates come from a store
- [x] #2 Privacy row shows an accurate short statement (EN+HE)
- [x] #3 No Send feedback row
- [x] #4 Screenshots re-recorded; Figma updated to match
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. UpdateChecker: share the background rule (not a dev build, GitHubRelease source) as appliesToThisInstall(); worker uses it. Add a small UpdateLookup interface (applies + check() -> UpToDate/Available(version)/Failed) implemented by UpdateChecker, so a fake drives tests.
2. AboutViewModel (MVI: AboutState/AboutIntent): row shown only when the rule applies; tap -> Checking -> UpToDate / Available(v) / Failed. Available row taps open the GitHub releases page (same target as the update notification). Failed/UpToDate tap re-checks. Privacy dialog shown via state.
3. AboutScreen: 'Check for updates' row (SystemUpdate icon) after Install source, status in the supporting line; 'Privacy' row (PrivacyTip icon) opens an AlertDialog with the statement. 'Install source: None' -> 'None (installed manually)'. EN+HE strings.
4. Privacy text verified against code: no analytics deps, ACRA mail+dialog only, network = UpdateChecker (GitHub API) + Android Geocoder for the current-location name; allowBackup=true so mention Android backup.
5. Unit tests: AboutViewModel with fake lookup (hidden, idle, checking, up to date, available, failed, retry). Re-record settings_about baselines + privacy dialog capture. Emulator check (EN/HE). Figma production About frames updated. Store text check -> handover.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Tested commit b0924374 (gate ran on the identical working tree before commit).
- Gate: assembleDebug, testDebugUnitTest, lintDebug, verifyRoborazziDebug: all passed (exit 0). New tests: AboutViewModelTest (7: hidden/never checks, idle, checking->up to date, available with version, failed->retry, no double request, privacy open/close; fake UpdateLookup), UpdateCheckerRuleTest (3: manual installs check, Play/F-Droid/other don't, dev builds don't).
- Baselines re-recorded: settings_about_{en_light,he_dark}; new settings_about_privacy_{en_light,he_dark}.
- Emulator (Levana_Agent_Template_API_36_1, adb install, no installer): 0.4.7-debug -> 'Levana is up to date' against real GitHub (latest v0.4.7); wifi+data off -> 'Couldn't check. Tap to try again'; rebuilt as 0.4.6 -> 'Version 0.4.7 is available. Tap to download', tap opened Chrome at github.com/dbrodie/levana/releases; installed with -i com.android.vending -> row hidden. Privacy dialog EN and HE, Hebrew rows and RTL checked. No AndroidRuntime errors. Evidence: /Users/daniel/.paseo/evidence/task-57.4.2/.
- Privacy claims verified: no analytics/ads deps; ACRA mail+dialog only, user-confirmed; network = UpdateChecker (GitHub API, sideloaded release builds only) + platform Geocoder for the current-location name; allowBackup=true so the dialog mentions Android backup. Store text ('No ads, no data collection') agrees; fastlane untouched.
- Figma: Screens — Light › About (47:3314) updated (adds City data, missing before); icons 191:19354, 191:19357 added to Components. No Dark/Hebrew About frames exist.
- Limitation: host load was very high (system ANR dialogs at emulator boot); unrelated to the app.
- Handover: backlog/handover/TASK-57.4.2.md (2 proposed drafts + store/Figma notes).

CI run 50139655757 passed on master (bbb0a046c7b296293fe2c05de2e32acbd5909002).
<!-- SECTION:NOTES:END -->
