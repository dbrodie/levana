---
id: TASK-57.30
title: Say when Levana's notifications are off while reminders are on
status: In Progress
assignee:
  - '@claude'
created_date: '2026-11-02T14:27:00Z'
updated_date: '2026-12-16T09:22:51Z'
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
- [ ] #1 When notifications are not allowed, the Notifications section says so and offers a way to turn them on
- [ ] #2 Design recorded (Figma or task notes) before implementation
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
<!-- SECTION:NOTES:END -->
