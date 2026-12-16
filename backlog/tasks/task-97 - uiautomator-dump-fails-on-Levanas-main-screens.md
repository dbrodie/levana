---
id: TASK-97
title: uiautomator dump fails on Levana's main screens
status: Done
assignee:
  - '@claude'
created_date: '2026-12-16T12:14:58Z'
updated_date: '2026-12-16T21:41:49Z'
labels:
  - tooling
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
`adb shell uiautomator dump` fails with "null root node" on the calendar screen, the drawer, Settings and system permission dialogs while Levana is in front, so agents navigate by coordinates and screenshots only. It worked intermittently on simple screens. Probably the window never goes idle (an animation or a continuously recomposing element). Found in TASK-57.17.

Proposal: find what keeps the window busy (for example an infinite animation on the month screen) and stop it when nothing changes, or document a workaround in the android-debug skill.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Cause found and recorded
- [x] #2 adb shell uiautomator dump works on the calendar screen, the drawer and Settings, or a documented workaround is in the android-debug skill
- [ ] #3 If app code changed: gate passes and screenshots unchanged
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Start own emulator, install current debug build.
2. Reproduce uiautomator dump on calendar, drawer, Settings; compare with system Settings app on same emulator (rule out host load).
3. Find what keeps the window busy (gfxinfo frame counts while idle, source search for infinite animations / ticking recomposition).
4. If an animation runs while nothing changes, stop it with the smallest change; gate + verifyRoborazziDebug.
5. Otherwise, document a reliable workaround in the android-debug skill.
6. Record cause, results, evidence (/Users/daniel/.paseo/evidence/task-97/) in notes; commit.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner, 2026-12-16: promoted (developer tooling), queued. Find what keeps the window from going idle; if it's an animation running while nothing changes, stop it (that also saves battery). Otherwise document a workaround in the android-debug skill.

Agent, 2026-12-16. Tested commit b96117e2 (debug build) on a dedicated read-only Levana_Agent_Template_API_36_1 (1 vCPU, 2 GB), host load average 11 to 20.

Result: not reproduced, and Levana ruled out.
- Levana keeps nothing running while idle. dumpsys gfxinfo over 10 s idle: 0 frames on the calendar and 0 on Manage cities. With the search keyboard up there are 20 frames, which is the cursor blinking. The source has no rememberInfiniteTransition or infiniteRepeatable, and no frame loops.
- uiautomator dump succeeded every time: the calendar, drawer, Settings, Manage cities, Add-city search with the keyboard up, and the system location-permission dialog. Back-to-back dumps went 15 of 15 on Levana and 15 of 15 on system Settings. Dumps started right after am start went 6 of 6 for each app. With 16 busy loops in the guest (guest load 58), dumps still succeeded but took 5 to 15 s.
- The message itself points away from an idle problem. In uiautomator's DumpCommand, a window that never goes idle prints 'could not get idle state'. 'null root node' means getRootInActiveWindow() returned null: either there was no active window during a change, or the accessibility call timed out on a starved system. The TASK-57.17 failures also hit system permission dialogs, which run in another process. Both point to the environment (host load on a 1-vCPU, 2 GB AVD that swaps about 1 GB, and System UI hangs reported at the time) and not to Levana. Probable cause, not reproduced.
- Seen in passing: a Google Play services sign-in activity (MinuteMaidActivity) opened over the app on its own. A dump then shows only com.google.android.gms nodes.

Change: no app code. The android-debug skill's UI section now covers both error messages: retry up to 5 times, check mCurrentFocus, close the GMS sign-in screen with Back, compare with system Settings, check guest uptime and host load, and use screenshots meanwhile. The retry snippet was run on the emulator and worked on its first attempt. The gate was not needed (only the skill doc changed).

AC #1: cause recorded as probable (environment), not reproduced, so left for the coordinator or owner to judge. AC #3: not applicable.

Evidence: /Users/daniel/.paseo/evidence/task-97/ (README.md, XML dumps, screenshots, rate and stress logs).

CI run 49910440835 passed on master (0c7193949c76e99b8c14d65a462ab731a9bae9b9).
<!-- SECTION:NOTES:END -->
