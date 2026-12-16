---
id: TASK-57.11
title: Time format follows the device setting everywhere
status: Done
assignee:
  - '@claude'
created_date: '2026-11-01T11:34:00Z'
updated_date: '2026-12-16T08:23:05Z'
labels:
  - design-review
  - store-listing
dependencies: []
references:
  - specs/reviews/2026-11-01-figma-design-review.md
parent_task_id: TASK-57
priority: medium
type: bug
ordinal: 81000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Times appear as 12-hour AM/PM even in the Hebrew UI, while the onboarding illustration uses 24-hour. Times should follow the device 12/24-hour setting (and locale) in the app, widgets, tile, notifications and illustrations; check bidi rendering of times in Hebrew text.

Findings (from specs/reviews/2026-11-01-figma-design-review.md):
- **Z9** (Medium) — Zmanim screen. Times in **12-hour AM/PM** across all frames (including Hebrew UI); the onboarding illustrations use 24-hour. *Why:* Israeli users read 24-hour; the inconsistency is visible in the file itself. *Reviewer suggestion:* Follow the device 24-hour setting; make the onboarding illustration match.
- **R1** (High) — All Hebrew frames. Times rendered "5:27 PM" with Latin AM/PM in Hebrew UI. *Why:* Israeli convention is 24-hour; "PM" in a Hebrew sentence is jarring. *Reviewer suggestion:* 24-hour when locale/device says so ("17:27").
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 All times follow the device 12/24-hour setting
- [x] #2 Hebrew UI renders times correctly inside RTL text
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Audit (grep for DateTimeFormatter/ofPattern/ofLocalizedTime/SimpleDateFormat/is24HourFormat/%02d/minutes%60 across app/src/main): the pure formatter `formatClockTime` (ui/ClockTime.kt, TASK-57.26) already exists; callers each read `is24HourFormat` and the Hebrew flag themselves. Non-compliant sites found: notifications (English always 12h), Settings candle-lighting morning time (hand-built "%d:%02d AM" / 24h-only Hebrew), walkthrough illustrations (fixed 24h `sampleTimeFormat`, raw "16:23"/"08:00"/"10:00"/"19:00" strings, agenda illustration forced `use24Hour = true`).

1. ClockTime.kt: add one context-based entry point `clockTimeFormat(context)` returning `(LocalTime) -> String` from the device 12/24h setting, the context's language (Hebrew → FSI isolate) and the context locale for the AM/PM marker; plus a `@Composable rememberClockTimeFormat()`. Keep `formatClockTime` as the pure core.
2. Route every site through it: DayDetailScreen, ZmanimScreen, AgendaScreen (drop the `use24Hour` override that only the walkthrough used), EventReminderSection, WidgetCommon (Today + Zmanim widgets), MoladText (drop the `use24Hour` parameter), NotificationTexts, Settings morning time (strings take a formatted %1$s; removes morningTimeFormatArgs), walkthrough illustrations.
3. Notifications: follow the device setting in English too; notification-only no-break space inside each time so "5:18 PM" can't wrap (screens/widgets unchanged, Fold cover cards unaffected).
4. Walkthrough: follow the device setting (no strong reason for a fixed 24h sample); check large-font fit in screenshots.
5. Tests: ClockTimeTest (12/24 × en/he via context, isolation), NotificationTextsTest (24h English, 12h Hebrew, NBSP), MoladTextTest, SettingsTimeFormatTest; re-record affected walkthrough Roborazzi baselines only.
6. Verify on emulator: toggle time_12_24 in English/Hebrew across day sheet, Zmanim, Agenda, reminder time, widgets, tile, candle-lighting notification, walkthrough.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
## Outcome (TASK-57.11)

One shared formatter: `ui/ClockTime.kt` `clockTimeFormat(context)` (device 12/24-hour setting via `DateFormat.is24HourFormat`, first-strong isolate U+2068…U+2069 in the Hebrew UI, AM/PM marker in the context's language) and `currentClockTimeFormat()` for Compose (read on every composition, not remembered, since the setting changes without a configuration change). `formatClockTime(...)` remains the pure core.

### Audit: every displayed time (grep for ofPattern/ofLocalizedTime/SimpleDateFormat/is24HourFormat/%02d/minutes÷60 across app/src/main)
| Site | Before | Outcome |
|---|---|---|
| Day sheet (DayDetailScreen: Shabbat/holiday key times, halachic times, Tonight, device events, molad) | own `clockTimeFormat`, device setting; walkthrough could override via `formatTime` | routed through `currentClockTimeFormat()`; `formatTime` override parameters removed |
| Zmanim screen | own is24HourFormat + formatClockTime | `currentClockTimeFormat()` |
| Agenda (candles, havdalah, events, TalkBack text, mevarchim/molad) | own; `use24Hour` override used only by the walkthrough | `currentClockTimeFormat()`; override removed |
| Event editor reminder time | own is24HourFormat + formatClockTime | `currentClockTimeFormat()`. The Material TimeInput dialog keeps `is24Hour = is24HourFormat` (a picker, not a formatted string) |
| Widgets: Today, Zmanim (WidgetCommon.widgetTimeFormat) | own | `clockTimeFormat(context)`; Month widget shows no times |
| Quick Settings tile | — | shows no times (Hebrew date + weekday/holiday): no change |
| Molad text (MoladText, day sheet + Agenda) | caller passed `use24Hour`; marker in the default locale | takes no flag; uses `clockTimeFormat(context)`, the same formatter as everything else |
| Notifications (NotificationTexts.notificationTime: candle lighting, fasts) | English always 12h; Hebrew followed the device | follows the device setting in both languages |
| Settings candle-lighting and Omer morning time ("At 8:00 AM" / "בשעה 8:00") | hand-built `%d:%02d AM` (noon read "12:00 AM", TASK-32); Hebrew 24h-only, not isolated | `morningTimeLabel()` via `clockTimeFormat`; strings take `%1$s`; noon reads "12:00 PM" |
| Walkthrough illustrations | fixed 24h `sampleTimeFormat`, raw "16:23", "08:00", "10:00", "19:00", "14:12" etc., Agenda forced 24h | every sample time via `currentClockTimeFormat()` |
| Calendar header, date pickers, Month widget, Agenda dates | dates only | not times: unchanged |

### Walkthrough decision
The illustrations now follow the device setting like the screens they depict. No strong reason to keep a fixed 24-hour sample: the design review flagged the disagreement, and the day-sheet/Agenda illustrations are the real composables. Cost: two sample texts truncate on 12-hour (handover draft).

### Hebrew 12-hour notification wrap (from TASK-57.26)
A notification-only no-break space did NOT fix it on the API 36 emulator: for Levana's posts the shade still broke "5:21 | PM", and so did U+202F and U+2060 word joiners (tested in one temporary build, five paragraphs, all broke at the same place), while the identical NBSP text posted via `cmd notification post` stayed whole. So System UI lays out a third-party app's text differently; no joiner is reliable. Fix: the expanded (BigTextStyle) body puts each part on its own line (`NotificationText.expanded`; candle lighting and fasts), so no time sits at a line edge; the collapsed one-line body keeps " · ". Screens and widgets untouched (Fold cover cards unaffected).

### Tests
ClockTimeTest (now Robolectric): pure core 12/24 × en/he, marker locale, and the context entry point with `Settings.System.TIME_12_24` = 12/24 × en/iw incl. isolation. MoladTextTest via the device setting. NotificationTextsTest: device setting in English and Hebrew, expanded one-part-per-line for candle lighting and fasts. SettingsTimeFormatTest: 12h/24h English (noon PM), Hebrew isolated. Roborazzi re-recorded only the deliberately changed baselines: 14 English walkthrough images (12-hour samples under Robolectric's en-US default) and `settings_main_4_bottom_he_dark` ("בשעה 08:00" isolated). Hebrew walkthrough baselines unchanged (Robolectric Hebrew defaults to 24h).

### Verification
- Tested commit: ad50dd9 (screens verified on e986987, whose UI code is identical; the notification fix verified on a build of the ad50dd9 app code).
- `./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug`: BUILD SUCCESSFUL.
- Emulator (Levana_Agent_Template_API_36_1), toggling `settings put system time_12_24 12|24`:
  - English 12h: walkthrough day-sheet illustration "4:23 PM", "6:12 AM" (01).
  - English 24h: walkthrough cities "14:12" (02), day sheet "06:32/16:37" (03), Agenda + molad "16:20", "23:55" (04), Settings "At 08:00", candle-lighting notification "Candle lighting at 16:20 · Shabbat ends 17:18" (06).
  - Hebrew 12h: day sheet "4:20 PM" (07/08/11), Settings "בשעה ⁨8:00 AM⁩" (09), Zmanim (12), Agenda (15), event reminder "8:00 AM" (16), Today widget (19), walkthrough (20), candle-lighting notification before the fix (10, still wrapping with NBSP) and after (10-…-fixed: two lines, each time whole).
  - Hebrew 24h: Zmanim "05:23" (13), Agenda (14), event reminder "08:00" (17), Today widget "16:57" (18).
- Evidence: /Users/daniel/.paseo/evidence/task-57.11/ (numbered screenshots; tmp-j*.png and tmp-exp.png are the joiner experiments; roborazzi-compare/ holds the before/after diffs).
- Limitations: Zmanim widget not placed on device (same `widgetTimeFormat` as the verified Today widget). The QS tile has no times. A 12/24 change shows on reopen/refresh, not live (pre-existing; handover draft). English notification wrapping not seen at this width.

Store listing: walkthrough illustrations change visibly in English (12-hour sample times, all screens with times); store screenshots render under en-US Robolectric, already 12-hour, so shots 1–8 are not expected to change.
Handover: backlog/handover/TASK-57.11.md (2 drafts). TASK-32's "noon shows 12:00 AM" half is fixed by this task; its plurals half remains.

2026-12-16 coordinator: handover drafts filed as DRAFT-15 DRAFT-16 .

2026-12-16 coordinator: merged in 10ef9a2; first local gate hit a transient lint NoClassDefFoundError (navigation lint detector, unrelated files), re-run passed; CI on master passed (run 49751620516).
<!-- SECTION:NOTES:END -->
