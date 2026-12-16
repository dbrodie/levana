---
id: TASK-23
title: Reproduce possible launcher shortcut loss on icon changes
status: In Progress
assignee:
  - '@claude'
created_date: '2026-10-21T11:19:39Z'
updated_date: '2026-12-16T05:34:56Z'
labels:
  - curated-import
  - source-specs
dependencies: []
references:
  - levana-4n2
priority: low
type: spike
ordinal: 23000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Source: specs/rfes/fix-launcher-icon-exit.md — Known limitation (not addressed)

The RFE records Pixel Launcher removing disabled alias components and suspects that a home-screen Levana shortcut disappears when the Hebrew day changes. It explicitly says this was not yet verified on a home screen. Investigate before proposing an implementation or claiming this is a confirmed bug.

Review basis: document-only curation from specs/TASKS.md and specs/rfes/. No code verification is claimed.

Related specifications:
- specs/rfes/dynamic-launcher-icon.md
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Place a real home-screen shortcut and change the dynamic icon/day. Record whether the shortcut survives and which launcher/version was tested. If reproduced, document constraints and a scoped fix proposal; otherwise record the result and close the investigation.
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Read RFEs + icon code (DynamicIconManager, DateChangeReceiver, DateRollover, manifest aliases).
2. Own emulator, stock Pixel Launcher: install debug build, launch once so a day alias is enabled, pin the icon to the home screen (drag from drawer).
3. Trigger real Hebrew day changes: advance the device clock past midnight (cmd alarm set-time / date) so ACTION_DATE_CHANGED / DateRollover alarm fires DateChangeReceiver -> DynamicIconManager.update; also via TIME_SET path. Repeat for >=2 consecutive day changes, and once with the app process killed / across a reboot.
4. After each change: screenshot home screen, check icon present / updated letter / tap launches; capture logcat (PackageManager, ModelWriter/launcher removals) and dumpsys package component states.
5. Record launcher package+version, Android version. Try a second launcher if obtainable legitimately; else limitation.
6. Write results; if lost, document constraints + fix proposal and file a draft.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
## Result: shortcut SURVIVES (not reproduced)

Tested commit: 1bef99f (master base of this branch), debug build.
Device: emulator Levana_Agent_Template_API_36_1, Android 16 (google/sdk_gphone64_arm64:16/BE4B.251210.005/14574095).
Launchers: Pixel Launcher com.google.android.apps.nexuslauncher versionName=16 (versionCode 907); Lawnchair app.lawnchair 15 Beta 3 (GitHub release v15.0.0-beta3.0).

Trigger used: the real path. Device clock set to 23:59:xx with `cmd alarm set-time` (auto_time off), app in background, then natural midnight. The DateRollover RTC alarm fired DateChangeReceiver -> DynamicIconManager.update; BootReceiver handled the reboot case.

Runs (icon pinned to the home screen by dragging from the app drawer):
1. Pixel Launcher, process alive: Day06 (ו) -> Day07 (ז). Icon stayed, redrawn as ז; tap -> START cmp=.MainActivityDay07 from nexuslauncher -> MainActivity.
2. Pixel Launcher, process killed (`am kill`): alarm started the process; Day07 -> Day08 (ח). Icon stayed and updated; tap launches .MainActivityDay08.
3. Pixel Launcher after `adb reboot` (before midnight): BootReceiver rescheduled the rollover; Day08 -> Day09 (ט) at midnight. Icon stayed and updated; tap OK.
4. Pixel Launcher, reboot ACROSS midnight (clock 23:59:55, reboot): BootReceiver applied Day09 -> Day10 (י) after the launcher loaded. Icon stayed and updated; tap launches .MainActivityDay10.
5. Lawnchair (default home), process killed: Day10 -> Day11 (יא). Icon stayed and updated; tap launches .MainActivityDay11 from app.lawnchair.

Why the RFE suspected loss: each change logs `ModelWriter: removing items from db … removedComponents=[…MainActivityDayNN]` (also seen here, in both launchers). The home-screen item is not deleted, though: the launcher retargets it to the newly enabled alias (later taps start the new DayNN component). The log line does not mean a lost shortcut.

Residual risk (not observed): update() disables the old alias before it enables the new one for forward day changes, so for a moment there is no enabled launcher component. It survived most likely because PackageManager batches the PACKAGE_CHANGED broadcast. Hardening filed as DRAFT-6 (enable target first). A direct gap probe was not possible: shell cannot toggle another app's components on a user build.

Limitations: emulator only (no physical Pixel / OEM launchers such as One UI, MIUI); Lawnchair is Launcher3-based like Pixel Launcher; the 30->1 month wrap and LauncherActivity->alias (pin before the first switch) were not exercised; the emulator showed unrelated System UI ANR dialogs after boot.

Evidence: /Users/daniel/.paseo/evidence/task-23/ - screenshots 01-11 (before/after each change), logcat-rollover1/2/3-postboot, logcat-reboot-across-midnight, logcat-lawnchair-rollover, logcat-boot.

No code change. Coordinator can close the spike.
<!-- SECTION:NOTES:END -->

## Beads history

```json
{
  "_type": "issue",
  "id": "levana-4n2",
  "spec_id": "specs/rfes/fix-launcher-icon-exit.md",
  "owner": "dbrodie@gmail.com",
  "created_by": "Daniel Brodie",
  "external_ref": "specs-import:rfe-launcher-shortcut-investigation",
  "metadata": {
    "import_key": "rfe-launcher-shortcut-investigation",
    "review_basis": "documents-only",
    "import_source": "specs/rfes/fix-launcher-icon-exit.md — Known limitation (not addressed)"
  },
  "dependency_count": 0,
  "dependent_count": 0,
  "comment_count": 0,
  "original_status": "open",
  "original_priority": 3
}
```
