---
id: TASK-102
title: Recents shows an empty extra card next to the app (launcher trampoline task)
status: Done
assignee:
  - '@claude'
created_date: '2026-12-16T21:55:45Z'
updated_date: '2026-12-17T01:22:43Z'
labels:
  - bug
  - launcher
dependencies: []
ordinal: 114000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner report 2026-12-16: in Android Recents the app appears twice, an empty card and the real app screen.

Cause (from code, not yet verified on a device): commit 647244e8 (merged 15ce6aaa, 'keep the app open when the launcher icon changes') added LauncherActivity, a trampoline that the dated-icon manager toggles instead of MainActivity. It has android:taskAffinity="" and noHistory, so it runs in its own task, starts MainActivity in the app's task and finishes. The empty trampoline task still appears in Recents.

Proposed fix: android:excludeFromRecents="true" on LauncherActivity (the separate affinity means only the empty task is hidden, not the app). Verify that the activity-aliases (MainActivityDayNN) inherit it.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Recents shows a single Levana card after launching from the icon (default and dated alias), on cold and warm start
- [x] #2 Tapping the icon with the app in the background returns to the screen the user was on
- [x] #3 The dated icon still changes without closing the app (TASK that added the trampoline still holds)
- [x] #4 Notification and widget launches still open the app normally and show one Recents card
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Reproduce on own emulator from current master build: launch via default icon (LauncherActivity) and a dated alias, capture Recents screenshot + `dumpsys activity recents`.
2. Fix: add android:excludeFromRecents="true" to LauncherActivity only (aliases inherit target attributes). Keep taskAffinity="" — without it the trampoline would be the root of the app task, and excludeFromRecents on a task root hides the whole app.
3. Verify on emulator: single card from default icon and dated alias (cold/warm), icon tap from background resumes same screen, forced day-change icon switch keeps app open, notification and widget launches show one card.
4. Gate: AGENTS.md command + :app:verifyRoborazziDebug. Evidence under /Users/daniel/.paseo/evidence/task-102/.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Fix (commit 138dfb80): android:excludeFromRecents="true" on LauncherActivity, plus LauncherActivity now clears FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS from the intent it forwards. The manifest attribute alone was NOT enough. Android adds that flag to the trampoline's intent, and LauncherActivity forwards a copy (Intent(intent)), so MainActivity's task also got flg 0x00800000 and the whole app vanished from Recents (evidence: manifest-only-*). taskAffinity="" is kept: it keeps the trampoline in its own task, so the exclusion applies only to that empty task. Aliases inherit excludeFromRecents from the target (the MainActivityDayNN trampoline task shows flg 0x10a00000). New Robolectric test LauncherActivityTest.doesNotForwardExcludeFromRecents.

Reproduced on master 5550196a (own emulator Levana_Agent_Template_API_36_1, Pixel Launcher): Recents had an empty icon-only Levana card beside the app (before-default-cold-recents-2.png), and dumpsys listed a separate LauncherActivity / MainActivityDay07 task (before-*-dumpsys.txt).

Tested build: 138dfb80 app code (the APK was built before the unit test was added; app sources identical). Results, all on the emulator:
- AC1: one Levana card for the default icon (cold and warm) and for alias MainActivityDay07 (cold and warm). The app task's intent has no exclude flag, and the trampoline task is flagged excluded and not shown (after-default-*, after-alias-*).
- AC2: with Settings open, Home, then the alias icon returned to Settings (after-ac2-*).
- AC3: with MainActivity focused, the clock was moved +1 day via cmd alarm set-time (TIME_SET). The launcher alias switched Day08 -> Day09, with the same PID and the same ActivityRecord, and focus stayed on MainActivity (after-ac3-day-change.png).
- AC4: a real 'Fast day' notification (Fasts toggle on, 10 Tevet the next day) was tapped with the app in the background and with the process killed. It opened Dec 20 with one card each time. The Today widget was tapped with the app in the background and from a dead process: the app opened with one card each time (after-ac4-*).
Gate: assembleDebug testDebugUnitTest lintDebug verifyRoborazziDebug, BUILD SUCCESSFUL (gate.log).
Evidence: /Users/daniel/.paseo/evidence/task-102 (before.apk, after.apk, screenshots, dumpsys, gate.log, scripts/).
Limitations: emulator only (API 36.1, Pixel Launcher); other launchers/OEM Recents were not tested. The host was heavily loaded (system ANR dialogs during reproduction, unrelated to Levana). Handover: one draft (Recents card icon is always the default א).

CI run 49949019774 passed on master (a0848c54a639fae2c01729aaf3e98f8f5c81f4ce).
<!-- SECTION:NOTES:END -->
