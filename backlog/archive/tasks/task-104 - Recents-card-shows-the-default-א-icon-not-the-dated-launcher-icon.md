---
id: TASK-104
title: Recents card shows the default א icon, not the dated launcher icon
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-17T00:58:03Z'
updated_date: '2026-12-17T14:47:34Z'
labels:
  - launcher
  - polish
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Seen while verifying TASK-102 on the emulator (API 36.1, Pixel Launcher). The Levana card in Recents shows the application icon (`@mipmap/ic_launcher`, the א fallback) even when a dated alias such as MainActivityDay09 is the enabled launcher entry. The card belongs to MainActivity's task, which takes its icon from the application, not from the alias that launched it.

Evidence: /Users/daniel/.paseo/evidence/task-102/after-alias-warm-recents-2.png (launcher alias MainActivityDay07, card header icon א).

Proposal: decide whether this matters. If it does, the app could call `Activity.setTaskDescription` with the current day's icon on resume. Purely cosmetic and present before TASK-102.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 The Recents card icon matches the launcher's dated icon on a cold start
- [ ] #2 The Recents card icon matches the launcher's dated icon on a warm start (app brought back from the background)
- [ ] #3 The Recents card icon follows a Hebrew-day change that happens while the app is open
- [ ] #4 The day's icon comes from DynamicIconManager (no second copy of the date logic); the task label and colour stay unchanged
- [ ] #5 Gate passes: assembleDebug, testDebugUnitTest, lintDebug, verifyRoborazziDebug
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. DynamicIconManager: pull the Hebrew-day calculation into one helper used by update() and a new iconRes(today) that returns R.mipmap.ic_launcher_day_NN from a 30-entry array (no getIdentifier).
2. AppStartupEffects: in the existing todayUpdates collector (runs on every start and on each day change), after DynamicIconManager.update, call activity.setTaskDescription(TaskDescription.Builder().setIcon(iconRes).build()). minSdk 34, so the API 33 Builder needs no fallback. No label or colour is set, so the defaults stay.
3. Unit test for iconRes (day 1, day 30, one mid-month day).
4. Gate + emulator check: Recents cold, warm, after a date change while open; screenshots under /Users/daniel/.paseo/evidence/task-104/.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Outcome: won't fix (owner decision, 2026-12-17). No app code is committed; the acceptance criteria are left unchecked because none can be met in a way the owner accepts.

Findings (emulator Levana_Agent_Template_API_36_1, API 36.1, Pixel Launcher; base commit f1283786 plus uncommitted experiments, all reverted):
1. Resource icon: setTaskDescription(TaskDescription.Builder().setIcon(R.mipmap.ic_launcher_day_07)) reaches the system (dumpsys RecentTaskInfo: iconRes=ninja.doskey.app.levana/2131492877), but the Pixel launcher's Recents ignores it and still draws the application icon, a full-size א. Launcher3 reads only a bitmap task icon (in memory or saved file). Evidence: resource-icon-recents-alef.png, resource-icon-recents-alef-crop.png.
2. Option A, the whole dated icon as a bitmap (deprecated TaskDescription(label, Bitmap) constructor; the Builder has no public bitmap setter): correct letter ז, but the launcher wraps it as a legacy icon at about half size inside a light-grey disc in the task's primary colour. Evidence: optionA-full-bitmap-recents.png, optionA-full-bitmap-crop.png.
3. Option B, only the visible foreground as a bitmap with primaryColor set to the icon navy #1E3354: a full-size navy disc with the crescent and calendar at about 60% size. It changes the task colour and would show with no background on a launcher that draws task bitmaps as-is. Evidence: optionB-fg-navy-recents.png, optionB-fg-navy-crop.png.
4. While the app starts, the trampoline's own task briefly shows in Recents with the dated alias icon at full size, because its base intent is the alias. Only a task whose base component is the alias gets the dated icon natively. Evidence: trampoline-task-native-alias-icon.png. Rooting MainActivity's task at the alias would change TASK-102's trampoline design; not pursued.
Owner: both bitmap options look worse than the full-size default א, so the default stays.

Evidence: /Users/daniel/.paseo/evidence/task-104/ (before-task-102-recents.png is the original report). The emulator was under heavy host load (load average 40-60, System UI ANRs), so screenshots were taken after waits of 25-50 s; that does not affect the findings.
Gate not run: no app code changes.
<!-- SECTION:NOTES:END -->
