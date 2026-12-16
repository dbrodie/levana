---
id: TASK-70
title: Switch the launcher icon alias in one atomic PackageManager call
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T05:34:42Z'
updated_date: '2026-12-16T07:01:43Z'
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
