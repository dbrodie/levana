---
id: TASK-70
title: Switch the launcher icon alias in one atomic PackageManager call
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T05:34:42Z'
updated_date: '2026-12-16T07:02:27Z'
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
- [ ] #1 update() switches the alias with a single setComponentEnabledSettings call containing only changed components, each with DONT_KILL_APP
- [ ] #2 No PackageManager write when the icon is already correct
- [ ] #3 restoreMainActivity() uses the same batch path
- [ ] #4 Robolectric tests cover: today alias on/others off; same-day no-op; day change = exact two settings in one call; first run from LauncherActivity default; restoreMainActivity()
- [ ] #5 Emulator (Pixel Launcher): pinned shortcut survives >=2 midnight rollovers and one across a reboot, redraws, opens the app; one package-changed broadcast per day change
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
