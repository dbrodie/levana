---
id: TASK-70
title: Switch the launcher icon alias in one atomic PackageManager call
status: Done
assignee:
  - '@claude'
created_date: '2026-12-16T05:34:42Z'
updated_date: '2026-12-16T07:22:10Z'
labels:
  - icon
  - hardening
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found during TASK-23 (launcher shortcut-loss spike). Not an observed bug: the home-screen shortcut survived every day change on Pixel Launcher 16 and Lawnchair 15 Beta 3. Suggested priority: low.

Today: DynamicIconManager.update() calls setComponentEnabledSetting 31 times every day (LauncherActivity plus Day01..Day30), one IPC each, disabling yesterday's alias before enabling today's. For a moment the package has no launcher entry, and every call can trigger a separate package-changed broadcast.

Proposal (coordinator, 2026-12-16): use PackageManager.setComponentEnabledSettings(List<ComponentEnabledSetting>) (API 33; minSdk is 34, so no fallback needed). Read the current states with getComponentEnabledSetting, build only the changes actually needed (normally two: enable today's alias, disable the one that was enabled; on first run also disable LauncherActivity), each with DONT_KILL_APP, and apply them in a single call. Android applies the batch atomically and sends one package-changed broadcast, so there is no window without a launcher entry and the write count drops from 31 to 2. restoreMainActivity() can use the same batch path.

Context: there is no public API for a dynamic launcher icon. Pixel Launcher draws live date/clock icons only for Google's own Calendar and Clock (Launcher3's IconProvider special-cases those packages), so third-party apps rely on activity-alias switching, as Levana does. The alternative of not changing the icon at all and relying on the Today widget is a product decision, not part of this draft.

Tests: a Robolectric test that today's alias is enabled and all others disabled after update(), that a second update() on the same day makes no changes, and that a day change produces exactly the two expected settings in one call. Evidence from TASK-23: /Users/daniel/.paseo/evidence/task-23/ (logcat-rollover*.txt).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 update() switches the alias with a single setComponentEnabledSettings call containing only changed components, each with DONT_KILL_APP
- [x] #2 No PackageManager write when the icon is already correct
- [x] #3 restoreMainActivity() uses the same batch path
- [x] #4 Robolectric tests cover: today alias on/others off; same-day no-op; day change = exact two settings in one call; first run from LauncherActivity default; restoreMainActivity()
- [x] #5 Emulator (Pixel Launcher): pinned shortcut survives >=2 midnight rollovers and one across a reboot, redraws, opens the app; one package-changed broadcast per day change
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Read RFEs (dynamic-launcher-icon, fix-launcher-icon-exit) and TASK-23 notes. Done.
2. Seam: internal interface LauncherComponentStore { state(ComponentName): Int; apply(List<ComponentEnabledSetting>) } with a PackageManager-backed default. Robolectric 4.14.1 ShadowApplicationPackageManager implements setComponentEnabledSettings (applies states) but records no calls, so tests wrap the real store in a recorder to assert one call.
3. DynamicIconManager.update(): read current state of LauncherActivity + Day01..Day30; desired = target alias ENABLED, everything else off. "Off" for aliases = DEFAULT (manifest enabled=false) or DISABLED; for LauncherActivity (manifest enabled) = DISABLED. Build ComponentEnabledSetting(…, DONT_KILL_APP) only for components that differ; skip the call when the list is empty; otherwise one setComponentEnabledSettings call (enable entries first in the list).
4. restoreMainActivity(): same store/batch path, one-element batch only when MainActivity is not DEFAULT.
5. Robolectric tests: today alias on + all others off after update(); same-day second update() makes no call; day change = exactly {enable new, disable old} in one call; first run from default state = enable alias + disable LauncherActivity in one call; restoreMainActivity() batch + no-op; manifest default-enabled assumptions guarded; DONT_KILL_APP on every setting.
6. Build/test/lint; emulator check with Pixel Launcher: pinned shortcut, two midnight rollovers via cmd alarm set-time plus one across reboot; logcat PACKAGE_CHANGED count per change. Evidence in /Users/daniel/.paseo/evidence/task-70/.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
## Result
DynamicIconManager.update() now reads the 31 launcher component states and writes only the changes in one PackageManager.setComponentEnabledSettings call (each DONT_KILL_APP); no call when nothing changes. restoreMainActivity() uses the same path. PackageManager access is behind an internal ComponentStore seam (PackageManagerComponentStore in production). Robolectric 4.14.1 ShadowApplicationPackageManager implements setComponentEnabledSettings (applies states) but records no calls, so tests wrap the real store in a recorder.

Tested commit: 82817cf (code + tests; this notes commit follows it).

## Automated
`./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug`: BUILD SUCCESSFUL. DynamicIconManagerTest has 11 tests, all passing: manifest defaults guard (LauncherActivity enabled, aliases disabled); first run = {enable today, disable LauncherActivity} in one call; public update leaves only today on; same-day second update = no call; day change = exactly [enable new, disable old] in one call, all DONT_KILL_APP; 30 Tishrei -> 1 Cheshvan wrap; stray enabled aliases repaired in one call; restoreMainActivity one-element batch / no-op / public path; aliases target LauncherActivity.

## Emulator (own headless Levana_Agent_Template_API_36_1, Android 16, Pixel Launcher versionName 16 / versionCode 907)
Levana icon pinned to the home screen from the drawer *before* the first switch (still LauncherActivity, showing א). Clock moved with `cmd alarm set-time` (auto_time off). Broadcasts counted from `dumpsys activity broadcasts history` (PACKAGE_CHANGED for package ninja.doskey.app.levana, with changed_component_name_list).
0. First run (LauncherActivity -> Day06): one broadcast [MainActivityDay06, LauncherActivity]; app stayed in the foreground; shortcut kept, redrawn ו.
1. Midnight, process alive: one broadcast [Day07, Day06]; shortcut redrawn ז; tap starts .MainActivityDay07 from nexuslauncher -> MainActivity; reopening the same day wrote nothing.
2. Midnight, process killed (`am kill`): the TIME_SET restart at 23:59:40 ran update() on the same day and wrote nothing; the DateRollover alarm fired at 00:01:42 (existing non-wakeup alarm with a 10 min window) -> one broadcast [Day08, Day07]; shortcut redrawn ח; tap starts .MainActivityDay08.
3. Reboot across midnight (23:59:50, `adb reboot`): BootReceiver -> one broadcast [Day09, Day08] at 00:01:04; shortcut redrawn ט; tap starts .MainActivityDay09.
No FATAL EXCEPTION from Levana (a com.google.android.tts tombstone after boot is unrelated). Pixel Launcher still logs `ModelWriter: removing items` for the old component but retargets the shortcut, as in TASK-23.

## Limitations
Emulator and Pixel Launcher only (no Lawnchair/OEM launcher rerun, no physical device). The 30->1 wrap is covered by a unit test only, not on device. The emulator cannot show an "absent launcher entry" window directly; the evidence is the single PACKAGE_CHANGED broadcast per change carrying both components. The `tap.sh` helper's ShortcutService counter is not package-specific; the per-package broadcast history is the authoritative count.

## Evidence: /Users/daniel/.paseo/evidence/task-70/
01-pinned-launcheractivity.png, 02-after-firstrun-day06.png, rollover{1-alive,2-killed,3-reboot}-home.png and -app.png; logcat-firstrun*.txt, logcat-rollover*.txt (+ -tap); broadcasts-*.txt (dumpsys broadcast history); scripts/ (rollover.sh, tap.sh, pkgchanged.sh).

2026-12-16 coordinator: merged in a0308ec; local gate passed; CI on master passed (run 49742284352).
<!-- SECTION:NOTES:END -->
