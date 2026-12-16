---
id: TASK-57.30
title: Say when Levana's notifications are off while reminders are on
status: Done
assignee:
  - '@claude'
created_date: '2026-11-02T14:27:00Z'
updated_date: '2026-12-16T09:49:21Z'
labels:
  - design-review
dependencies: []
parent_task_id: TASK-57
priority: low
type: feature
ordinal: 100000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found in TASK-57.23. With reminders on and notifications then turned off for Levana (permission revoked, or the app's notifications blocked in system settings), Settings > Notifications still shows the reminder switches as on with no warning, and reminders silently post nothing (NotificationPoster checks and drops them; no crash). Evidence: /Users/daniel/.paseo/evidence/task-57.23/49-settings-notif-revoked.png, 60-settings-notif-permdenied-toggle.png.

Simple fallback (coordinator review, 2026-12-16; owner asked for the simplest fix): one notice at the top of the Notifications section, and nothing else.
- Shown when at least one reminder switch is on and Levana can't post notifications: POST_NOTIFICATIONS not granted, or NotificationManagerCompat.areNotificationsEnabled() is false. Rechecked on resume, like the TASK-57.29 recheck already in NotificationsSection.
- Content reuses what TASK-57.29 added, so no new strings: title notifications_blocked_title ('Notifications are off'), text notifications_blocked_text ('To get reminders, allow Levana's notifications in system settings.'), and a button common_open_settings ('Open settings') that calls Context.openAppSettings(notifications = true) (ui/PermissionSettings.kt). Style it like the existing permission notes (PermissionBlockedNote / error-container card), not a new component.
- Out of scope, deliberately: changing or greying out the switches, cancelling or rescheduling alarms, per-channel blocking, a notice anywhere else (the event editor already has its own note from TASK-10), and any new Figma page. Design is recorded in the task notes with a screenshot, which satisfies criterion 2.
- Coming back from system settings with notifications allowed hides the notice; reminders already scheduled keep working (alarms are never cancelled by this).

Related: TASK-57.29 (permanently denied dead switch, done) built the dialog, strings and settings intent this reuses.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 When notifications are not allowed, the Notifications section says so and offers a way to turn them on
- [x] #2 Design recorded (Figma or task notes) before implementation
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. NotificationSwitch.kt: pure showNotificationsOffNotice(state, permissionGranted, notificationsEnabled) — true when any top-level reminder switch (candle lighting, holidays, fasts, personal events, Omer) is on and either the permission is missing or the app's notifications are blocked. Unit-test the four cases (+ Omer sub-switches alone don't count).
2. NotificationsSection.kt: hold canPost (POST_NOTIFICATIONS granted, NotificationManagerCompat.areNotificationsEnabled()) in state, recheck it in the existing ON_RESUME LifecycleEventEffect and after a permission result; when the notice applies, show it first in the section: small errorContainer card with notifications_blocked_title, notifications_blocked_text and a TextButton common_open_settings -> context.openAppSettings(notifications = true). No new strings, switches/alarms/channels untouched.
3. Screenshot tests: grant POST_NOTIFICATIONS where existing Settings baselines have switches on (so they stay unchanged); new baselines settings_notifications_off_notice (EN light, HE dark) with permission denied; a test for app notifications blocked (ShadowNotificationManager) + Open settings opens ACTION_APP_NOTIFICATION_SETTINGS + grant and resume hides it.
4. Build/test/lint/verifyRoborazzi; emulator checks EN+HE (pm revoke, blocking in system settings, Open settings, allow, return, reminder posts).
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Design (criterion 2, recorded before implementation): one notice at the top of Settings > Notifications, inside the group card above the Candle lighting switch. A rounded card in the theme's errorContainer colour, 16dp side margins: title 'Notifications are off' (titleSmall, onErrorContainer), text 'To get reminders, allow Levana's notifications in system settings.' (bodyMedium), and an end-aligned 'Open settings' text button opening the app's notification settings page. Shown only when a reminder switch is on and Levana can't post notifications; rechecked on resume. Screenshot: app/src/test/screenshots/settings_notifications_off_notice_en_light.png and _he_dark.png (added with the implementation).

Implementation (commit b0201ce): showNotificationsOffNotice() in NotificationSwitch.kt decides (top-level switches: candle lighting, holidays, fasts, personal events, Omer; Omer sub-switches alone don't count). NotificationsSection holds permission/areNotificationsEnabled state, rechecked in the existing ON_RESUME effect and after a permission result; private NotificationsOffNotice composable (errorContainer card, reused strings, TextButton -> openAppSettings(notifications = true)). No new strings; switches, alarms and channels untouched.
Tests: NotificationsOffNoticeTest (switch on + permission missing; switch on + app notifications blocked; each switch counts; all off; allowed). NotificationsOffNoticeScreenshotTest: baselines settings_notifications_off_notice_en_light/_he_dark; Open settings starts ACTION_APP_NOTIFICATION_SETTINGS; grant + pause/resume hides the notice; ShadowNotificationManager blocked -> notice, re-enabled + resume -> gone; allowed -> no notice. ScreenshotHarness gained returnToApp() (pause/resume). SettingsScreenshotTest, SettingsHoursBeforeScreenshotTest and SettingsStepperRowTest now grant POST_NOTIFICATIONS so their existing baselines/assertions are unchanged (they ran with it denied before).
Verification on commit b0201ce: ./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug passed (1016 tests, 0 failures, 8 skipped; no existing baseline changed).
Emulator (own Levana_Agent_Template_API_36_1, emulator-5556), evidence /Users/daniel/.paseo/evidence/task-57.30/: EN light — Holidays on + allowed: no notice (01); pm revoke -> notice (02); Open settings opened Levana's notification page (03); allowed, back -> notice gone (04, 05); blocked via the system toggle with the app in background, back -> notice (06, 07). HE dark — notice RTL (08); Open settings -> allow -> back -> gone (09); candle-lighting reminder posted at 08:00 Fri after clock moved (10); with the 25 Dec alarm scheduled, pm revoke kept the alarm, notice shown (11), allowed via the notice, alarm still there, clock moved -> reminder posted (12). No crashes in the crash buffer.
Limitations: on API 33+ the system 'All notifications' toggle revokes POST_NOTIFICATIONS itself, so 'permission granted but app notifications blocked' isn't reachable from the UI on API 36; that branch is covered by the Robolectric tests only. Reminder times on the emulator looked odd (IST time zone vs emulator GPS location; the app's existing time-zone-mismatch dialog showed), unrelated to this task.

2026-12-16 coordinator: handover had no drafts; its note (agent emulator template boots with time zone IST while its location is elsewhere, so Levana shows the time-zone mismatch dialog on launch) is recorded here.

2026-12-16 coordinator: merged in f01d2d4; local gate passed; CI on master passed (run 49766833249).
<!-- SECTION:NOTES:END -->
