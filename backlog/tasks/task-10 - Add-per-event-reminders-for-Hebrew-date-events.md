---
id: TASK-10
title: Add per-event reminders for Hebrew-date events
status: In Progress
assignee:
  - '@claude'
created_date: '2026-10-21T11:19:32Z'
updated_date: '2026-12-16T05:24:36Z'
labels:
  - curated-import
  - source-specs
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
- [ ] #1 Each Hebrew-date event (yahrzeit or other) can turn its reminder on/off and set advance notice and time of day; contact birthdays are unchanged
- [ ] #2 Choices persist through a tested Room migration; existing events keep today's behaviour by default; the global Personal events switch remains the master switch
- [ ] #3 Editing, disabling or deleting an event reconciles only its own pending reminders; delivery verified on an emulator in English and Hebrew, including an advance-notice reminder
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
