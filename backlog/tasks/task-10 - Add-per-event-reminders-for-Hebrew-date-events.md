---
id: TASK-10
title: Add per-event reminders for Hebrew-date events
status: Done
assignee:
  - '@claude'
created_date: '2026-10-21T11:19:32Z'
updated_date: '2026-12-16T06:51:12Z'
labels:
  - curated-import
  - source-specs
  - store-listing
dependencies: []
references:
  - levana-hlf
priority: low
type: feature
ordinal: 10000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner decision (2026-12-16): configurable reminders apply only to Levana's own Hebrew-date events (My events: yahrzeits and other Hebrew-date events, the Room PersonalEvent entity). Contact birthdays (stored in the phone's contacts via ContactBirthdayRepository) are out of scope and keep today's category-level behaviour unchanged.

Today: one global 'Personal events' switch in Settings > Notifications; DailyNotificationWorker.handlePersonalEvents posts a reminder on the day for every event (and every contact birthday) at the daily run, with no per-event control.

Wanted:
- Each Hebrew-date event can set: reminders on/off, advance notice (on the day, or N days before), and the time of day. New events default to today's behaviour (on, on the day, the current default time), so existing users see no change until they edit an event.
- The global 'Personal events' switch stays the master switch: off means no event reminders at all, regardless of per-event settings. Notification permission handling follows TASK-57.29.
- Settings persist in Room with a safe migration (existing rows get the defaults; follow the data-safety rules from TASK-3 and add a migration test with an exported schema).
- Delivery uses the existing notification stack (WorkManager + AlarmManager); editing, disabling or deleting an event reconciles its pending reminders without touching other events, contact birthdays, holidays or Omer reminders. Travel and clock changes keep working (see TASK-17, TASK-18, TASK-33/34 for the existing reconciliation rules).
- Advance-notice wording: 'Moshe ben Avraham's yahrzeit is tomorrow / in 3 days' vs 'today', in English and Hebrew, with correct Hebrew plurals; the event's Hebrew date and, for yahrzeits, the yahrzeit rules decide the target day.
- UI: the event editor gets a Reminder section (switch, days-before stepper reusing the existing notification stepper, time picker following the device 12/24-hour setting). Design in Figma first per specs/FIGMA.md on a task page, then implement. Check whether the event editor appears in store screenshots and label store-listing if so.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Each Hebrew-date event (yahrzeit or other) can turn its reminder on/off and set advance notice and time of day; contact birthdays are unchanged
- [x] #2 Choices persist through a tested Room migration; existing events keep today's behaviour by default; the global Personal events switch remains the master switch
- [x] #3 Editing, disabling or deleting an event reconciles only its own pending reminders; delivery verified on an emulator in English and Hebrew, including an advance-notice reminder
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Decision — delivery: per-event AlarmManager alarms, not the daily worker. Time of day is now per event, and the daily worker is periodic work whose run time is arbitrary (and Doze-deferred), so it cannot fire at a chosen time. The existing reminder-alarm stack (planReminderAlarms window, ScheduledAlarmRegistry, NotificationAlarmScheduler.scheduleAll reconciliation, TimeChangeReceiver/boot/daily rebuilds, onSystemClock for the developer date override) already handles travel and clock changes (TASK-17/18/33/34), so event reminders join it as a new alarm type and inherit those rules. Contact birthdays stay in the daily worker untouched.

Defaults: reminder on, on the day (0 days before), 08:00 (480 min, same as the candle-lighting morning default). There is no stored "current default time" today (the daily worker fires whenever its periodic work runs), so 08:00 is a stated choice; recorded for owner review.

1. Room v2: PersonalEvent gains reminderEnabled (default 1), reminderDaysBefore (default 0), reminderTime (minutes, default 480), with matching @ColumnInfo defaultValue. Migration(1,2) = three ALTER TABLE ADD COLUMN ... NOT NULL DEFAULT ...; export schema 2.json; MigrationTestHelper test that v1 rows get the defaults and validate against 2.json; FutureLevanaDatabase bumped to VERSION+1 so the no-migration test still means "one version ahead". Import/export formats unchanged (imported events get the defaults); file a draft for carrying reminder settings in JSON/CSV.
2. Planning (pure, notifications/PersonalEventReminders.kt): planPersonalEventAlarms(device, prefs, events) -> alarms/overdue of ReminderAlarm.PersonalEvent(date = occurrence date, triggerAt = reminder day (occurrence - N) at the event's wall time in the device zone, eventId, daysBefore). Occurrences come from HebrewDateMatcher.occurrencesBetween with prefs.yahrzeitRules, so yahrzeit Adar / 30 Cheshvan-Kislev / Adar-in-leap-year rules decide the target day; nothing planned when the master switch (notifyPersonalEvents) is off or the event's reminder is off. Reminder days covered = the same window as other alarms (today..+7, only today under the date override).
3. Alarm identity: AlarmId gains an optional eventId; URI levana-alarm://alarm/personal_event_alarm/<occurrence date>/<eventId>; registry format stays backward compatible (action|epochDay[|eventId]). scheduleAll(plan, scope) reconciles only ids inside scope (default: everything) — the full rebuild merges the event alarms into the plan; an event change reconciles scope = {that event's ids}.
4. Reconciliation triggers: full rebuild (daily/boot/time-zone/clock change/alarm-settings change, which now include notifyPersonalEvents and yahrzeitRules); and NotificationRescheduling watches the personal_events table flow, diffs ids (added/edited/deleted) and calls rebuilder.reconcileEvents(changedIds) — other events, birthdays, holidays, candle lighting and Omer alarms are not touched.
5. Delivery: NotificationAlarmReceiver handles the new action: master switch checked at fire time, the event re-read from Room (deleted / reminder off / changed days-before -> nothing posted), occurrence label recomputed, posted once per (event, occurrence date, days before) via NotificationDeliveryLog (a westward zone change cannot repeat it). The daily worker's PERSONAL_EVENTS step keeps birthdays and also posts today's event reminders whose time has passed and were not delivered (reboot, switch turned on later) — so existing users keep getting an on-the-day reminder.
6. Text: day 0 keeps "Today is %s"; 1 -> "%s is tomorrow"; N -> plurals "%s is in %d days"; Hebrew "מחר: %s" / "בעוד יום אחד / יומיים / %d ימים: %s" (holiday pattern). Same title/channel/tag scheme (personal_event/<occurrence date>/<id>).
7. Editor: Reminder card after Notes (surfaceContainerLow card like the yahrzeit-rules card): switch row "Reminder"; when on, SettingsStepperRow "Days before" (0..14, "On the day" / plurals) and a "Reminder time" row opening a Material 3 TimePicker dialog that follows DateFormat.is24HourFormat; a note when Settings' Personal events switch is off. Turning the switch on asks for POST_NOTIFICATIONS like Settings (TASK-57.29 requester, blocked -> open settings dialog). State/intents/draft extended; saved with the event.
8. Figma first: page "TASK-10 — Per-event reminders" with the editor Reminder section (light, dark, Hebrew) from existing components.
9. Tests: migration; planning (on the day, N days before, yahrzeit with rules, 30 Cheshvan in a year without it, Adar in a leap year, master switch, reminder off, time zone); scoped reconciliation (edit/disable/delete touches only that event's alarms, others kept); delivery (master switch at fire time, deleted event, once-only); EN/HE text with plurals; editor VM; Roborazzi for the changed editor states only.
10. Gate + emulator verification (EN/HE, clock advance, dumpsys alarm on edit/delete), evidence under /Users/daniel/.paseo/evidence/task-10/.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Tested commit: 13d5d2d (feat: per-event reminders); the commit after it adds only this task file and drafts DRAFT-6/7.

Gate: `set -a && . ./.env && set +a && ./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug` → BUILD SUCCESSFUL; 1408 tests, 0 failures, 8 skipped; lint clean apart from warnings (UnusedQuantity "many" for iw plurals, same pattern as the existing holiday plurals). Log: /Users/daniel/.paseo/evidence/task-10/gate.log.

What changed
- Room v2: PersonalEvent.reminderEnabled (default 1), reminderDaysBefore (0, range 0..14), reminderTime (minutes, 480 = 08:00). MIGRATION_1_2 = three ALTER TABLE ADD COLUMN … NOT NULL DEFAULT; schema 2.json exported. Existing rows get on / on the day / 08:00.
- Delivery: per-event AlarmManager alarms in the existing reminder-alarm stack (decision in the plan). New action PERSONAL_EVENT_ALARM; AlarmId carries an optional eventId (registry format action|epochDay[|eventId], old entries still parse). scheduleAll takes an AlarmScope (All / Reminders / Events(ids)), so an event change reconciles only that event's alarms; the legacy sweep runs only for non-event scopes.
- Triggers: full rebuild (daily, boot, time/zone change, alarm-settings change) now includes event alarms; NotificationRescheduling also watches the personal_events table (diff by id → reconcileEvents(changedIds)) and the Personal events switch / yahrzeit rules (→ reconcile all event alarms). Deviation from plan step 4: notifyPersonalEvents/yahrzeitRules were not added to AlarmSettings (that broke the existing settings-flow tests' contract); they got their own events-only watcher instead.
- Receiver: checks the master switch at fire time, re-reads the event (deleted / reminder off / days-before changed → nothing), recomputes the occurrence label, posts once per (event, occurrence, days before) via NotificationDeliveryLog.
- Daily worker: birthdays unchanged; it no longer posts every event at its run, but posts today's event reminders whose time has passed and weren't delivered (reboot, switch turned on later, first day after upgrade).
- Text: day 0 keeps "Today is %s"; 1 → "%s is tomorrow" / "מחר: %s"; N → plurals "%s is in %d days" / "בעוד יום אחד / יומיים / %d ימים: %s". The event's title is used as-is (as today's text does), so a yahrzeit titled "Moshe ben Avraham" reads "Moshe ben Avraham is tomorrow", not "…'s yahrzeit is tomorrow".
- Editor: Reminder card after Notes (switch; days-before SettingsStepperRow 0..14 "On the day" / "N days before"; Reminder time row → AlertDialog with M3 TimeInput following DateFormat.is24HourFormat; error-coloured note when Settings' Personal events switch is off). Turning the switch on requests POST_NOTIFICATIONS with the TASK-57.29 requester. SettingsStepperRow gained an optional colors parameter.

Figma: file E1IFrxKcldXbXnvXy5Nzhd, page "TASK-10 — Per-event reminders" (157:19035): Reminder on light/dark/Hebrew, Reminder off, Settings switch off, Reminder time dialog, plus a spec note — built from Settings / List item (Stepper, Chevron), Switch and Button instances and the file's variables.

Tests
- New: data/db/ReminderSettingsMigrationTest (v1 rows → defaults, validated against 2.json); notifications/PersonalEventReminderPlanTest (default 08:00, N days before + custom time, window edges, overdue/due-today, master switch and event switch, time zone, developer date override, yahrzeit Adar 5783 → Adar II in leap 5784, 30 Cheshvan in a short year, Rosh Chodesh, BOTH-rule labels); notifications/PersonalEventReminderAlarmsTest (Robolectric: edit/disable/delete reconcile only that event — other events' alarms are the same objects; master switch; full rebuild; delivery once-only, master switch at fire time, changed/deleted event; EN/HE texts incl. Hebrew one/two/many); ui/events/EventReminderEditorTest (VM load/save, days-before range, process-death restore, settings-off note); screenshots/EventReminderScreenshotTest (reminder on, time dialog, settings switch off; light/dark/EN/HE).
- Directly affected: FutureLevanaDatabase (VERSION + 1), LevanaDatabaseUpgradeTest (message), DailyNotificationWorkerTest (clock 09:00; stale run no longer reposts events). Re-recorded Roborazzi baselines whose editor/picker screens now include the Reminder card (app_add_event_*, app_edit_event_*, picker_*, foldable_add_event_*).

Emulator verification (own headless emulator, API 36, Asia/Jerusalem, clock moved with `cmd alarm set-time`), evidence in /Users/daniel/.paseo/evidence/task-10/:
- Created yahrzeit "Moshe ben Avraham" (8 Tevet = 18 Dec, yahrzeit rules) set to 2 days before at 9:00 AM, and "Anniversary" (7 Tevet = 17 Dec) with defaults: 03-en-yahrzeit-editor.png, 04-dumpsys-after-create.txt (PERSONAL_EVENT alarms 16 Dec 09:00 and 17 Dec 08:00).
- EN advance notice: "Moshe ben Avraham is in 2 days" posted 16 Dec 09:00 (05-en-yahrzeit-2-days-before-0900.png, 05-notification-dump.txt); EN on the day: "Today is Anniversary" 17 Dec 08:00 (06-…png). Replaying 07:59:30 → 08:00 after Clear all posted nothing again (once-only).
- Hebrew: editor shows "יומיים לפני" / 09:00 (07-he-yahrzeit-editor.png); new event Rivka (9 Tevet) 2 days before → "בעוד יומיים: Rivka" at 08:00 (09-, 10-dumpsys, 11-…png); yahrzeit edited to 1 day before → "מחר: Moshe ben Avraham" at 17 Dec 09:00 (08-dumpsys, 14-he-yahrzeit-tomorrow-0900.png, 14-notification-dump.txt).
- Reconciliation: editing the yahrzeit moved only its alarm (08-dumpsys). Editing Rivka 2 → 1 day before moved its alarm to 18 Dec 08:00 while the yahrzeit's Alarm{c254872} stayed (12-dumpsys-after-rivka-edit.txt); deleting Rivka cancelled its alarm, the yahrzeit's alarm unchanged (13-dumpsys-after-rivka-delete.txt, 13-he-after-rivka-delete.png).

Limitations / for owner review
- Default reminder time 08:00 is my choice: there was no "current default time" (the daily worker ran whenever WorkManager ran it).
- With Settings → Personal events off (the default on a fresh install), the editor shows the error-coloured note and no event reminder is scheduled; the master-switch rule as specified.
- After upgrading, event alarms are scheduled at the next rebuild (app start, daily run, boot, time change) or event edit; a reminder whose time passed meanwhile is posted late by the daily worker the same day.
- Alarms use setAndAllowWhileIdle (inexact, like candle lighting/Omer): dumpsys shows windows up to +1h. Filed DRAFT-7.
- Event JSON/CSV export/import does not carry reminder settings (imports get the defaults). Filed DRAFT-6.
- Draft IDs DRAFT-6/7 were created on this branch; renumber if a parallel branch created drafts with the same IDs.
- In a Hebrew notification shown by an English system UI, the RTL body is left-aligned (system layout), text order is correct.

Store listing: shot 7 (event editor behind the date picker now shows the Reminder card's "Reminder time 8:00 AM" row at the bottom; regenerated preview at /Users/daniel/.paseo/evidence/task-10/15-store-shot7-regenerated.png vs 15-store-shot7-current.png; fastlane/ restored, not committed). The store text's "Reminders for … your events" claim is still true; the `reminders` walkthrough feature could mention per-event timing.

2026-12-16 coordinator: merged in 0eba74b (baselines removed by TASK-69 stay removed); clean local gate passed with 222 baselines; CI on master passed (run 49732139770). Branch drafts DRAFT-6/7 re-filed as DRAFT-12/13. Open owner questions, not blocking: 08:00 default reminder time, notification wording uses the title as entered, store screenshot 7 now shows the Reminder time row (regenerate at the next release with approval).

2026-12-16 owner: keep the 08:00 default reminder time and the title-only wording; store screenshot 7 regenerated with the Reminder time row and approved.
<!-- SECTION:NOTES:END -->

## Beads history

```json
{
  "_type": "issue",
  "id": "levana-hlf",
  "spec_id": "specs/TASKS.md",
  "owner": "dbrodie@gmail.com",
  "created_by": "Daniel Brodie",
  "external_ref": "specs-import:original-18",
  "metadata": {
    "import_key": "original-18",
    "review_basis": "documents-only",
    "import_source": "specs/TASKS.md — original backlog #18 (Open)"
  },
  "dependency_count": 0,
  "dependent_count": 0,
  "comment_count": 0,
  "original_status": "open",
  "original_priority": 2
}
```
