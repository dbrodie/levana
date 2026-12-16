# Levana — State-machine review

Reviewed 2026-12-16 on branch `state-machine-review` (based on `master` at `b0de0b4`), read-only: code and tests only, nothing was run on a device. "Hypothesis" marks a finding reasoned from code that should be confirmed by the test proposed with it before it is fixed.

Paths are relative to `app/src/main/java/ninja/doskey/app/levana/`; test files are relative to `app/src/test/java/ninja/doskey/app/levana/`. Line numbers are as of `b0de0b4`.

Proposed follow-ups are in `backlog/handover/STATE-MACHINES.md` (one draft per item, ordered by value); each section below names its items as **SM-n**.

---

## 1. Summary

**What was found:** 27 state machines. 7 are explicit already (§3): the date-picker reducer, the walkthrough, `ChangeRefresher`/`EventDataChanges`, the pane split, the reminder planner types, the settings-diff observers and the shell's location-refresh throttle. 20 are implicit (§4): their state is spread over booleans, nullable fields, DataStore keys, PendingIntents and lifecycle callbacks.

**Overall:** the hard parts are in good shape. Reminder alarms (planning, reconciliation, expiry, time-zone moves, the developer override) are well designed and well tested. The registry, `AlarmScope` and the pure planner already behave like an explicit machine. Device and selected city are cleanly separated. Most problems are at the edges: what counts as a *change*, what counts as *already delivered*, and which entry points re-run a machine after the process or activity is recreated.

**Top findings**

1. **The fast notice re-alerts on every app open the day before a fast** (hypothesis, high). The Fasts refresh key holds the raw location fix (`notifications/DailyNotificationRefresh.kt:28`). The shell takes a new fix on each return to the app at least 60 s after the last one (`ui/navigation/AppStartupEffects.kt:70-74`, `ui/navigation/ShellViewModel.kt:42-49`). Each new fix differs by GPS jitter, so it enqueues a Fasts refresh that posts tomorrow's fast again (`notifications/DailyNotificationWorker.kt:90-109`). The same raw-fix key also rebuilds every alarm and redraws every widget on each open. → **SM-1**
2. **Each reminder kind has a different idea of "already delivered".** Omer and personal events have a once-only log. Candle lighting has a single "last date", which only the daily worker checks, not the alarm. Holiday, fast and contact-birthday notices have none, so a reboot or a settings refresh posts them again, including ones the user dismissed. The `NotificationKey` tag is already a stable identity for every kind; one delivery log keyed by it would give one contract. → **SM-2**
3. **A notification, widget or tile deep link replays after rotation, fold or process recreation** (hypothesis). `MainActivity` re-reads the launch intent in every `onCreate` (`MainActivity.kt:41-45`). `LevanaStartupEffects` then navigates with `popUpTo(0)` on every new composition (`ui/navigation/AppStartupEffects.kt:96-105`), so a user who moved on is thrown back to the calendar. The app's foldable focus makes this visible. → **SM-3**
4. **Nothing re-plans the reminder alarms when the process starts.** All three observers skip their first value (`notifications/NotificationAlarmRebuilder.kt:74,106,127`). After a force-stop or an OEM task killer clears the alarms, opening the app restores the midnight roll-over but not the candle-lighting or Omer alarms, until the next daily worker run (up to a day later). → **SM-4**
5. **The event editor's save has no failure or done state in the view model.** It has no error path (an exception ends the app), no view-model guard against a second Save, and an `errorMessage` field nothing sets (`ui/events/AddEditEventViewModel.kt:276-308`, `ui/events/AddEditEventState.kt:34`). The contact-birthday editor keeps no draft across process death, unlike the event editor. → **SM-5**, **SM-10**

**Recommendations, in short**

- Compare what a refresh *produces* (tomorrow's fast times to the minute, the planned alarms), not the raw inputs (a `Location` with 15 decimal places) (SM-1).
- One `ReminderDelivery` contract: every post goes through `deliverOnce(key, policy)`. The policy for each kind is written down and tested (SM-2).
- One-shot inputs (deep links, picker results, "saved" events) are consumed explicitly and recorded in saved state (SM-3).
- Re-plan on process start; it is idempotent and already serialised by the mutex (SM-4).
- Where a screen has several mutually exclusive phases encoded as booleans, use one sealed `phase` (editors, import/export, date-picker mode). Leave genuinely trivial UI flags alone (the day sheet's `stepped`, dialogs' `show…`).
- Give the device position an explicit type with the fix's age, and a single owner for refreshing it (SM-6, extends draft-35).

**Not worth changing:** the icon alias switcher, the zone-mismatch notice, the update check, the pane split, the city picker, the agenda's window loading and the day panel's tick. Each is small, already behaves as a clear machine and (except the tick and the update check) is tested. See their sections.

---

## 2. Map of the machines

| # | Machine | Kind | Owner (file) | Verdict | Item |
|---|---|---|---|---|---|
| X1 | Date picker | explicit reducer | `ui/datepicker/DatePickerReducer.kt` | good; one mode field | SM-11 |
| X2 | Feature walkthrough | explicit MVI | `ui/walkthrough/WalkthroughViewModel.kt` | good | — |
| X3 | Change refresh (provider/Room observers) | explicit class | `ui/ChangeRefresher.kt`, `data/EventDataChanges.kt` | good | — |
| X4 | Pane split | explicit MVI | `ui/panes/PaneSplitViewModel.kt` | good | — |
| X5 | Reminder plan → reconciliation | explicit types, pure planner | `notifications/ReminderAlarmPlan.kt`, `ScheduledAlarmRegistry.kt` | good | (SM-2, SM-4) |
| X6 | Settings-diff observers | explicit pure functions | `notifications/DailyNotificationRefresh.kt`, `NotificationAlarmRebuilder.kt:63-131` | good shape, wrong key | SM-1 |
| X7 | Shell location-refresh throttle | explicit, small | `ui/navigation/ShellViewModel.kt` | good | (SM-6) |
| M1 | Reminder alarm lifecycle (scheduled → fired → posted/dropped) | implicit | `notifications/*` | good, a few gaps | SM-2, SM-4, SM-12 |
| M2 | Reminder delivery ("already posted") | implicit, 4 encodings | `notifications/NotificationDeliveryLog.kt` + worker | inconsistent | SM-2 |
| M3 | Daily worker runs and daily notices | implicit | `notifications/DailyNotificationWorker.kt` | re-posts | SM-1, SM-2 |
| M4 | Who re-plans when (triggers) | implicit, 6 entry points | receivers, worker, `NotificationRescheduling` | gap at process start | SM-4, SM-7 |
| M5 | Notification permission and switch flow | implicit, Compose-local | `ui/settings/NotificationsSection.kt` | works; duplicated pattern | SM-9 |
| M6 | Other permission asks (location, contacts, calendar) | implicit, per screen | `ui/PermissionSettings.kt` + screens | works; duplicated pattern | SM-9 |
| M7 | Device position (location fix / fallback city) | implicit, DataStore + permission | `data/PreferencesRepository.kt:150-158` | stale fix, 3 writers | SM-6 |
| M8 | Selected city | implicit, nullable id | `data/PreferencesRepository.kt:245-278` | dangling id; decode failure | SM-13 |
| M9 | Device date and midnight roll-over | implicit, 4 mechanisms | `device/DeviceContext.kt`, `icon/DateRollover.kt`, receivers | works; uneven fan-out | SM-7 |
| M10 | Launcher icon alias | implicit, PackageManager | `icon/DynamicIconManager.kt` | good | — |
| M11 | Widgets and quick tile refresh | implicit, alarms + counter | `widget/WidgetUpdater.kt`, `quicktile/` | works; raw-fix key | SM-1, SM-7 |
| M12 | Zone-mismatch notice | implicit, DataStore key | `ui/navigation/ZoneMismatchNotice.kt` | good | — |
| M13 | Update check | implicit, DataStore key | `update/UpdateCheckWorker.kt` | fine; untested | SM-14 |
| M14 | Deep-link consumption | implicit, intent extras | `MainActivity.kt`, `ui/navigation/AppStartupEffects.kt` | replays | SM-3 |
| M15 | Calendar screen (load, mode, day sheet) | MVI with implicit phase | `ui/calendar/CalendarViewModel.kt`, `CalendarDaySheet.kt` | fine; over-reloads | SM-1 (note) |
| M16 | Day panel's Next/Past tick | implicit timer | `ui/daydetail/DayDetailViewModel.kt:46-53,186-217` | good; untested | SM-14 |
| M17 | Agenda window and search | MVI with implicit phase | `ui/agenda/AgendaViewModel.kt` | good | — |
| M18 | Events import/export | implicit | `ui/events/EventsViewModel.kt:181-249` | no busy state, not atomic | SM-8 |
| M19 | Event editor | MVI with implicit phase | `ui/events/AddEditEventViewModel.kt` | save has no failure path | SM-5 |
| M20 | Contact-birthday editor | MVI with implicit phase | `ui/birthday/ContactBirthdayViewModel.kt` | no draft across process death | SM-10 |

Settings values that are machine inputs (the candle-lighting mode string, the selected-zmanim set) are in SM-12.

---

## 3. Explicit state machines

### X1. Date picker — `ui/datepicker/`

The model the rest of the app should copy. `DatePickerReducer.reduce` (`DatePickerReducer.kt:37-63`) is a pure function from (`DatePickerState`, `DatePickerIntent`) to state, free of Android. The view model (`DatePickerViewModel.kt:35-75`) only adds the device's today, Israel/Diaspora and the shown month's days.

| State part | Values | Changed by |
|---|---|---|
| leading | HEBREW / GREGORIAN | `SetLeading` (keeps typed input, re-seeded) |
| view month | `hebrewMonth`, `gregorianMonth` | `Previous/NextMonth` (bounded), `SetLeading`, `PickYear`, leaving input |
| mode | grid / year list / typed input (`yearListOpen: Boolean` + `input: DateInputState?`) | `ToggleYearList`, `ToggleInputMode` |
| selection | `LocalDate` within allowed Hebrew years | `SelectDay`, `PickYear`, valid `Edit*` |
| session | `Long` | `Open` (discards the previous) |

**Problems**
- The mode is two fields. `yearListOpen = true` with `input != null` can be represented, and `ToggleYearList` while typing produces it (`DatePickerReducer.kt:61`). Only the UI hiding the year button keeps it unreachable. One `mode: PickerMode` (`Grid`, `YearList`, `Input(DateInputState)`) makes it impossible.
- Process death restarts the session at the initial date, because the session key survives in `rememberSaveable` but the view-model state does not (`HebrewDatePickerDialog.kt:108-112`, `DatePickerViewModel.kt:44-57`). Acceptable for a dialog.
- Intents before the first `publish` are dropped (`DatePickerViewModel.kt:40`). Fine, since nothing can be tapped before the grid shows.

**Proposal:** SM-11 (low).

**Tests:** `ui/datepicker/DatePickerReducerTest.kt` (27 tests: bounds, Adar, year picks, typed input, switching leading calendar) and `DatePickerViewModelTest.kt` (today with override, holidays, fresh session). `screenshots/DatePickerScreenshotTest.kt`. **Missing:** `ToggleYearList` while input is open (would pin the invalid combination); process-death behaviour.

### X2. Feature walkthrough — `ui/walkthrough/`

```mermaid
stateDiagram-v2
    [*] --> Undecided: activity created (gate on)
    [*] --> Hidden: gate off
    Undecided --> Hidden: Start(deepLink) or nothing unseen
    Undecided --> Showing: Start, unseen screens
    Hidden --> Showing: Replay (About)
    Showing --> Showing: PageShown / Next / Back / NotNow / PermissionResult / AddCity
    Showing --> Hidden: Skip / Finish / Next on last page
```

`WalkthroughState` (`WalkthroughState.kt:8-26`) with a sealed `WalkthroughIntent`. The selection rules are pure (`WalkthroughRegistry.kt:75-93`). Seen IDs are persisted as each page is displayed (`WalkthroughViewModel.kt:87-110`), so a run interrupted by process death resumes from the first unseen screen. That is the right choice.

**Problems (minor)**
- Permission state has two owners. The view model holds `NOT_GRANTED / DENIED / GRANTED` (`WalkthroughViewModel.kt:124-131`); the screen holds `blockedPermissions` in `rememberSaveable` (`WalkthroughScreen.kt:72-84`). After process death the view model forgets DENIED while the UI remembers BLOCKED. Harmless; a `BLOCKED` status in the view model would remove the split (folds into SM-9).
- `started` is a plain field (`WalkthroughViewModel.kt:40`). That is correct for "once per activity", since the view model is activity-scoped.

**Tests:** `ui/walkthrough/WalkthroughViewModelTest.kt` (14: fresh install, upgrade, interrupted run, deep link, replay, reset, permissions, Not now), `WalkthroughSelectionTest.kt`, `WalkthroughLaunchTest.kt`, `WalkthroughNextScrollTest.kt`, `screenshots/WalkthroughScreenshotTest.kt`. Good coverage. **Missing:** a location grant in the walkthrough storing a fix (`WalkthroughViewModel.kt:116-120`).

### X3. Change refresh — `ui/ChangeRefresher.kt`, `data/EventDataChanges.kt`

`ChangeRefresher` has three states: **Resumed**, **Paused**, **Paused + pending**. A debounced change refreshes at once while resumed and otherwise sets `pending`; `onResume` flushes it (`ChangeRefresher.kt:24-45`). `EventDataChanges` switches which providers it observes with the permissions (`EventDataChanges.kt:52-66`), re-checked on every resume.

**Problems:** `resumed` starts `true` (`ChangeRefresher.kt:22`), so a change between view-model creation and the first resume refreshes immediately. That is benign. Fine as is.

**Tests:** `data/EventDataChangesTest.kt` (6), `ui/calendar/VerifyReactiveRefreshLifecycleTest.kt` (8: paused changes apply once, grant/revoke, shared observers), `ReactiveCalendarRefreshTest.kt`, `verifyio/VerifyBirthdayLoadLifecycleTest.kt`. `ChangeRefresher` itself has no direct unit test but is covered through the view models. Adequate.

### X4. Pane split — `ui/panes/PaneSplitViewModel.kt`

The states are `PaneSplit(stop, collapsed)`, driven by `SetStop`, `Collapse`, `Expand` and `Cycle` (`PaneSplitViewModel.kt:27-39`). It is updated optimistically, then the store echoes the value back (`:22-24`). Two quick `Cycle`s could briefly show the older stored value when its echo arrives after the second optimistic update; this was not observed and is cosmetic. Fine as is.

**Tests:** `ui/panes/PaneSplitViewModelTest.kt` (4), `screenshots/ListDetailScreenshotTest.kt`, `FoldContinuityTest.kt`.

### X5. Reminder planner types — `notifications/ReminderAlarmPlan.kt`, `ScheduledAlarmRegistry.kt`

The "planned" half of M1 is explicit already:
- a sealed `ReminderAlarm` (`ReminderAlarmPlan.kt:32-85`: `CandleLighting`, `OmerEvening`, `OmerMorning`, `PersonalEvent`), each with `triggerAt` and a wall-clock `expiresAt`;
- the pure `planReminderAlarms` / `planPersonalEventAlarms`, which split alarms into **future**, **overdue** and **due candle lighting** (`ReminderAlarmPlan.kt:119-199`, `PersonalEventReminders.kt:24-44`);
- a sealed `AlarmScope` (`ScheduledAlarmRegistry.kt:25-43`) and a persisted registry of pending `AlarmId`s;
- reconciliation as set arithmetic, `stale = candidates − wanted` (`NotificationAlarmScheduler.kt:129-153`).

This is a good design. The registry makes "pending" observable even though `AlarmManager` cannot list alarms. Overdue alarms are kept rather than cancelled, so a Doze-deferred alarm still fires. Expiry is read in the zone the device is in at delivery. Problems are in M1–M4.

**Tests:** `notifications/ReminderAlarmPlanTest.kt` (19), `PersonalEventReminderPlanTest.kt` (10), `ShiftedWindowReconciliationTest.kt` (7), `ReminderAlarmSchedulingTest.kt` (8), `ReminderExpiryTest.kt` (15), `VerifyTimeZoneCrossingTest.kt` (9), `PostMidnightCandleLightingTest.kt`, `OmerNightfallRolloverTest.kt`, `DeviceVsDisplayCityTest.kt`. Very good.

### X6. Settings-diff observers — `rebuildOnAlarmSettingsChange`, `reconcileOnEvent*`, `refreshOnDailySettingsChange`

Pure, tested functions map the preferences to a key, then `distinctUntilChanged`, `drop(1)` and `conflate` (`NotificationAlarmRebuilder.kt:67-131`, `DailyNotificationRefresh.kt:53-72`). They have the right shape. The key is wrong in one place: Fasts (and, more cheaply, `AlarmSettings` and `WidgetSettings`) compare the raw `Location` of the device position (SM-1, §5.1). The `drop(1)` is also why nothing re-plans on process start (SM-4).

**Tests:** `notifications/AlarmSettingsTest.kt`, `DailyCategorySettingsTest.kt` (asserts a position change refreshes Fasts, `:55`; correct for a move, but it pins the jitter problem too), `DailyNotificationWorkerTest.kt`, `PersonalEventReminderAlarmsTest.kt`.

### X7. Shell location-refresh throttle — `ui/navigation/ShellViewModel.kt`

A small explicit machine: `lastLocationRefresh: Long?` and `stoppedForConfigurationChange`. It refreshes on the first resume and on a return to the app at least 60 s after the last refresh, never after a configuration change (`ShellViewModel.kt:42-54`). Fine.

**Tests:** `ui/navigation/ShellViewModelTest.kt` (3).

---

## 4. Implicit state machines

### M1. Reminder alarm lifecycle (candle lighting, Omer, personal events)

```mermaid
stateDiagram-v2
    [*] --> Planned: rebuild / reconcileEvents
    Planned --> Registered: registry.add (before setting)
    Registered --> Pending: setAndAllowWhileIdle (future trigger)
    Registered --> Overdue: trigger passed, still wanted (kept, not set again)
    Pending --> Cancelled: no longer wanted (settings, event edit, window moved)
    Overdue --> Cancelled: no longer wanted
    Pending --> Fired
    Overdue --> Fired: Doze-delayed delivery
    Pending --> Lost: reboot / force-stop (registry still lists it)
    Fired --> Dropped_expired: now > expiresAt in current zone
    Fired --> Dropped_disabled: category off now
    Fired --> Dropped_stale: event deleted/changed (personal events)
    Fired --> Posted: post() true
    Fired --> NotShown: permission/channel off (post() false)
    Posted --> [*]
    Lost --> Planned: next rebuild
```

**Where:** planning in `notifications/ReminderAlarmPlan.kt` and `PersonalEventReminders.kt`; setting and cancelling in `NotificationAlarmScheduler.kt:95-153,252-283`; firing in `NotificationAlarmReceiver.kt:57-104`. The registry is `ScheduledAlarmRegistry.kt`. The legacy sweep runs once (`legacy_alarms_swept`).

**Events:** settings change, event add/edit/delete, time-zone or clock change, the daily worker, boot (through the worker), midnight under the developer override, alarm delivery.

**Problems**
- **Lost alarms are only repaired by the next rebuild.** Reboot goes through `BootReceiver → enqueueImmediate`, which is fine. Force-stop and process start have no repair (SM-4, §M4).
- **Notification permission off is not a state the plan knows.** Alarms are planned and fire; `post()` returns false (`NotificationPoster.kt:208-241`). Omer and personal events then record nothing, which is correct, so they are not lost from the log. Candle lighting records nothing either. Fine, but it is implicit: nobody can tell "fired but not shown" from "never fired". A debug log line would help support.
- **Encoding:** `candleLightingNotifyMode` is a free string. `"morning"`/`"hours_before"` are compared in four places, and any other value silently plans nothing (`ReminderAlarmPlan.kt:163,220-229`; `ui/settings/NotificationsSection.kt:140-144,155,169`). An enum removes the silent branch (SM-12).
- **Extra entry points:** `scheduleCandleLighting`, `scheduleOmerReminder`, `scheduleOmerMorningReminder` and `cancelAll` (`NotificationAlarmScheduler.kt:207-250,289-308`) set alarms without the registry or an expiry. Only tests call them (already **draft-9**).
- The candle-lighting late post can happen after the candles are lit (already **draft-20**). Alarms are inexact, up to about an hour late (already **draft-13**).

**Proposal:** keep the design; the fixes are SM-2, SM-4 and SM-12. The lifecycle above should go into `specs/ARCHITECTURE_SPEC.md` § Dates and Notifications as the contract.

**Tests:** see X5, plus `NotificationAlarmReceiverTest.kt` (disabled category drops), `ReminderExpiryTest.kt` (expired, Doze-delayed, legacy without expiry), `PersonalEventReminderAlarmsTest.kt` (stale event drops), `OmerTravelDeliveryTest.kt`. **Missing:** `Lost → Planned` after reboot, already listed in **draft-11**; the same after force-stop or process start (SM-4); `post()` false for candle lighting (nothing recorded, the worker's late post may then post it).

### M2. Reminder delivery — "has this notice already been posted?"

Four different encodings:

| Kind | Delivered state | Checked by | Written by | Key |
|---|---|---|---|---|
| Omer (evening, morning) | set `delivered_omer` (`NotificationDeliveryLog.kt:65-79`) | alarm receiver | alarm receiver | evening/morning + Hebrew year + day |
| Personal-event reminder | set `delivered_personal_events`, 60-day retention (`:86-102`) | receiver **and** daily worker | both | event id + date + days before |
| Candle lighting | single `last_candle_lighting_epoch_day` (`:53-58`) | **only** the daily worker's late post (`DailyNotificationWorker.kt:208-215`) | receiver and worker | date |
| Holiday, fast, contact birthday | **none** | — | — | (only the notification tag) |

**Problems**
- **Candle lighting can post twice on a westward move.** Example: delivered at 08:00 in Jerusalem, then the device moves to New York the same morning (02:00 local). `TimeChangeReceiver` re-plans, and Friday's 08:00 New York trigger is in the future again (`ReminderAlarmPlan.kt:159-167`). The receiver posts without checking the log (`NotificationAlarmReceiver.kt:75-78`). TASK-17 added exactly this guard for the Omer (`OmerTravelDeliveryTest` "westward travel replans the delivered morning but does not repost it"); candle lighting did not get it. Whether a re-post with the new local time is *wanted* is a product decision, but today the difference is accidental.
- **Daily notices have no delivered state at all** (M3): a reboot, a settings refresh or a second worker run on the same date posts them again, and a dismissed notice comes back.
- The `NotificationKey` tag (`NotificationKey.kt:28-72`) already *is* a stable identity of each notice ("type/date/observance/id"). It is what Android uses to replace a notice, yet the delivery log invents three other key formats.

**Proposal (SM-2):** one `ReminderDelivery` with `deliverOnce(key: NotificationKey, policy, post)`, keyed by `key.tag`, with retention per kind. Every posting path calls it: the receiver, the worker's daily categories and late posts. Policy per kind is written down:
- **Omer, personal events, candle lighting:** once per tag.
- **Holiday, fast:** once per tag per *content*, so that a changed text (days-before changed, new fast times after a real move) may update the notice silently with `setOnlyAlertOnce(true)`, and an unchanged one is not re-posted.
- **Birthday:** once per tag.

`lastCandleLightingDate` and the two sets then migrate into it.

**Tests to add:** delivery-contract tests per kind for receiver + worker + reboot + westward move. A table-driven test over `NotificationKeys` would assert that every kind goes through `deliverOnce`.

### M3. Daily worker runs and the daily notices — `notifications/DailyNotificationWorker.kt`

| Run | How | Does |
|---|---|---|
| Daily | periodic, 1 day, KEEP (`:147-158`), enqueued at every app start (`LevanaApplication.kt:41`) | `rebuild(deliveryLog, post)` + all enabled categories |
| Immediate | `BootReceiver` (`BootReceiver.kt:23`), REPLACE (`:160-169`) | same as daily |
| Refresh(category) | a category's settings changed (`NotificationAlarmRebuilder.kt:240-254`), REPLACE per category (`:172-186`) | that category only, no rebuild |

**Problems**
- Posting is unconditional for holidays (`:75-88`), fasts (`:90-109`) and contact birthdays (`:130-139`). After a reboot the Immediate run and the Daily run (overdue after boot) can both post the same day. A dismissed notice returns (SM-2).
- **Fast refresh on fix jitter** (§5.1, SM-1): `DailyCategory.FASTS.settings` holds `prefs.currentLocation` (`DailyNotificationRefresh.kt:28`), a full `Location` including coordinates, elevation and geocoded names. Every new fix differs, so every app open at least 60 s after the last one (with location permission) enqueues a Fasts refresh. On the day before a fast that re-posts and, since `post()` does not set `setOnlyAlertOnce`, re-alerts (`NotificationPoster.kt:225-237`).
- A refresh for PERSONAL_EVENTS (yahrzeit rules changed) re-posts today's contact birthdays, which did not change.
- The worker posts whenever WorkManager runs it, for example at 03:00 or 23:00. That is not a state problem, but worth knowing.

**Proposal:** SM-1 (key on the notice's content), SM-2 (delivered state). The run kinds themselves are clear; keep them.

**Tests:** `notifications/DailyNotificationWorkerTest.kt` (4: device position for fasts, stale run skips a disabled category, refresh posts only its categories, input data), `DailyCategorySettingsTest.kt`, `HolidayRemindersTest.kt`, `SettingsRebuildOverdueCandleTest.kt`. **Missing:** two runs on one date post once; a refresh with unchanged output posts nothing; boot run after a dismissed notice.

### M4. Who re-plans the alarms, and when

| Trigger | Entry point | Re-plans alarms | Posts | Also |
|---|---|---|---|---|
| Alarm settings change | `NotificationRescheduling` (`NotificationAlarmRebuilder.kt:222-227`) | `rebuild()` | no | — |
| Event settings change | `:228-233` | `reconcileEvents()` | no | — |
| Event add/edit/delete/import | `:234-239` | `reconcileEvents(ids)` | no | — |
| Daily-category settings | `:240-254` | no | refresh run | — |
| Time-zone change, clock set | `TimeChangeReceiver.kt:28-52` | `rebuild()` | no | widgets, roll-over, icon, tile |
| Midnight | `DateChangeReceiver.kt:27-45` | only under the developer override | no | roll-over, icon, widgets, tile |
| Boot | `BootReceiver.kt:21-38` | via Immediate worker | yes | roll-over, icon, update check |
| Daily | `DailyNotificationWorker` | `rebuild(log, post)` | yes | channels |
| **Process start / app open** | — | **no** (`drop(1)` at `:74,106,127`) | no | roll-over and icon only (`AppStartupEffects.kt:85-93`) |

**Problems**
- **No re-plan on process start (SM-4).** Android clears a package's alarms on force-stop; some OEM battery managers do the same. Opening the app re-sets the midnight roll-over (`AppStartupEffects.kt:85-93`) but not the reminders. The next daily run may be most of a day away. Exactly when WorkManager runs the periodic work after a force-stop should be checked on a device.
- Settings rebuilds run in a process-lifetime scope, `NotificationRescheduling.start()` with a private `CoroutineScope`. A settings change made just before the process dies may not be re-planned; the next daily run repairs it. Acceptable once SM-4 exists.
- The two in-process time-change paths both rebuild: the preferences flow re-emits on `systemTimeChanges`, which changes `AlarmSettings.devicePosition.timezoneId`, and `TimeChangeReceiver` rebuilds too. Harmless; the mutex serialises them.

**Proposal:** SM-4. Rebuild once when the process starts, by not dropping the first value in `rebuildOnAlarmSettingsChange` or by an explicit `rebuild()` in `NotificationRescheduling.start`. Document the table above in the architecture spec. SM-7 makes the receivers' fan-out one function.

**Tests:** `VerifyTimeZoneCrossingTest.kt` (receiver, manifest flags), `VerifyReschedulingEndToEndTest.kt`, `AlarmSettingsTest.kt`, `PersonalEventReminderAlarmsTest.kt`, `icon/DateRolloverTest.kt`. **Missing:** `BootReceiver` (already **draft-11**); `DateChangeReceiver` under the override; process start re-plans.

### M5. Notification permission and the Settings switches — `ui/settings/NotificationsSection.kt`

```mermaid
stateDiagram-v2
    [*] --> Idle
    Idle --> On: switch on, permission granted
    Idle --> Requesting: switch on, not granted, not blocked
    Requesting --> On: granted (pending switch turned on)
    Requesting --> Idle: denied
    Requesting --> BlockedDialog: permanently denied
    Idle --> BlockedDialog: switch on while blocked
    BlockedDialog --> InSystemSettings: Open settings
    BlockedDialog --> Idle: Cancel
    InSystemSettings --> On: resume, granted
    InSystemSettings --> Idle: resume, not granted
```

**Where:** four Compose-local variables: `pendingSwitchName`, `blockedSwitchName`, `inSystemSettings` and `PermissionRequester.blocked` (`NotificationsSection.kt:54-104`, `ui/PermissionSettings.kt:98-118`). The pure parts are `notificationPermissionResultIntent` and `showNotificationsOffNotice` (`NotificationSwitch.kt:29-49`).

**Problems**
- The states are spread over three `String?`/`Boolean` variables, so combinations such as `inSystemSettings` without a `blockedSwitchName` are representable. The code clears them consistently today, but the flow is only testable through Compose.
- `blocked` is per composable (`rememberSaveable`) and never reset to false except by a later request. If the user grants and later revokes in system settings, the first tap opens settings instead of the dialog. Minor.
- **Revocation:** reminders stay on and keep being planned; the red notice shows (TASK-57.30). That is a sensible contract, but it is not written down.
- Channel state (a channel set to "none") is handled only at post time (`NotificationPoster.kt:238-240`) and in the notice. Fine.

**Proposal (SM-9):** one pure `PermissionAsk` reducer (`Idle`, `Requesting(target)`, `Blocked(target)`, `InSystemSettings(target)`), with results `Granted(target) | Denied`. It would drive this section, Locations, the Events contacts ask and the walkthrough's blocked set (M6). The Compose side keeps only the launcher.

**Tests:** `ui/settings/NotificationSwitchTest.kt` (3), `NotificationsOffNoticeTest.kt` (5), `ui/PermissionSettingsTest.kt` (5), `screenshots/PermissionBlockedScreenshotTest.kt`, `NotificationsOffNoticeScreenshotTest.kt`. **Missing:** the blocked → system settings → granted → switch turned on round trip (only the pieces are tested).

### M6. Other permission asks — location, contacts, calendar

The same pattern appears in `ui/settings/LocationsSettingsScreen.kt:58-73` (location; a new grant fetches a fix), `ui/events/EventsScreen.kt:113-118` (contacts), `CalendarSelectionScreen`, `ContactBirthdayViewModel` (`contactsPermissionMissing`, `CheckContactsPermission`), the walkthrough (`WalkthroughScreen.kt:72-84`) and the shell's once-per-launch location ask (`AppStartupEffects.kt:50-59`, `askedForLocation`).

**Problems:** each place re-implements "asked / denied / blocked / back from settings" a little differently. The shell asks for location on *every* launch while it is not granted, and the walkthrough suppresses that only on its own launch (`LevanaApp.kt:59-60`). That matches the spec ("can always be declined"), but there is no "don't ask again for N launches". A product question, not a defect.

**Proposal:** SM-9 (shared reducer). Revocation needs no change: location revocation restarts the process and `PreferencesRepository` then ignores the fix; contacts and calendar are re-checked on resume (X3).

**Tests:** `ui/events/EventsPermissionStateTest.kt`, `EventsFileIoTest.kt` ("removing without contacts permission asks for it"), `ui/birthday/ContactBirthdayErrorsTest.kt`, `ui/calendarselection/CalendarSelectionScreenTest.kt`, `data/SavedCitiesUpgradeTest.kt` ("without permission the stored fix is ignored").

### M7. Device position — location fix or fallback city

```mermaid
stateDiagram-v2
    [*] --> Fallback: no permission or no stored fix
    Fallback --> FixFresh: grant + fix (shell resume ≥60 s, Locations grant, walkthrough grant)
    FixFresh --> FixFresh: new fix (any jitter is a change)
    FixFresh --> FixUnconfirmed: fix attempts fail / location off (silently)
    FixUnconfirmed --> FixFresh: a fix arrives
    FixFresh --> Fallback: permission revoked (stored fix kept, ignored)
    Fallback --> FixUnconfirmed: permission re-granted (old fix resurrected; draft-35)
```

**Where:** `data/PreferencesRepository.kt:150-158` reads the stored fix only while permission is granted. It always re-zones the fix to the device's current zone; without a fix it uses `CityRepository.defaultForTimeZone`. Fixes come from `data/LocationService.kt:30-45`. There are three writers: `ui/navigation/AppStartupEffects.kt:67-82`, `ui/settings/LocationsSettingsScreen.kt:59-67` and `ui/walkthrough/WalkthroughViewModel.kt:116-120`. `UserPreferences.currentLocationIsFix` is the only flag.

**Problems**
- **"Fresh" and "unconfirmed" are one state.** The stored fix has no timestamp. After a failed or timed-out fix (indoors, location services off), or after travel with the app unopened, the old fix stays the device position indefinitely. It is used for every reminder's candle lighting and nightfall, re-zoned to the new zone. The zone-mismatch notice (M12) catches only a mismatch of over 4 hours, and only in the app.
- **Re-grant resurrects an old fix** (already **draft-35**).
- **Any new reading is a change.** Fix jitter changes `AlarmSettings`, `WidgetSettings` and the Fasts key on every app open (§5.1).
- **Three writers, no single owner.** Concurrent fixes are last-write-wins. Benign, but each writer repeats permission checking and error handling.

**Proposal (SM-6):** store the fix with its time (elapsed and wall clock) and model `DevicePosition` as `Fix(location, takenAt)` / `Fallback(zone city)`. Then:
- have a single `LocationRefresher` (singleton) own "refresh now if due", called by the shell, Settings and the walkthrough;
- write a new fix only when it moved materially (for example > 500 m) or its names changed. This also fixes the jitter (SM-1) at its source;
- let the owner decide a staleness rule. For example: a fix older than N days whose solar offset no longer fits the device zone falls back to the zone city for *reminders*. Needs an owner decision; draft-35's "unconfirmed" state is the same idea.

**Tests:** `data/LocationFixerTest.kt` (12), `LocationServiceTest.kt` (3), `CurrentLocationZoneTest.kt` (4), `FallbackCityTest.kt` (4), `SavedCitiesUpgradeTest.kt`, `CurrentLocationNameTest.kt`, `ui/navigation/ShellViewModelTest.kt`. **Missing:** fix failure keeps the old fix; a same-place fix is not a change; re-grant.

### M8. Selected city — `activeLocationId`

The states are **CurrentLocation** (`activeLocationId == null`) and **Saved(id)**. `displayCity` resolves a missing id to the current location (`domain/model/UserPreferences.kt:55-56`). Transitions: the drawer selects (`setActiveLocation`, `data/PreferencesRepository.kt:270-278`); removing the active city falls back to the current location (`:259-267`); adding never selects (`:251-256`). It is cleanly separated from the device (DeviceContext), with tests (`notifications/DeviceVsDisplayCityTest.kt`, `AlarmSettingsTest.kt` "the device position matters and the selected city does not").

**Problems**
- A **dangling id** is representable: `setActiveLocation` does not validate, and an id survives if the saved list fails to decode. `displayCity` hides it, and the drawer then marks the current location as selected (`ui/navigation/AppDrawer.kt:161`), so the user sees a consistent state. Low.
- **A corrupt saved-cities value is overwritten.** `decodeSavedLocations` returns an empty list on a decode failure (`:245-248`), and the next `addSavedLocation` writes `[] + new` over the unreadable JSON. All saved cities are lost without a trace. Low probability, but it is data loss.

**Proposal (SM-13):** `sealed interface SelectedCity { CurrentLocation; Saved(id) }` resolved in one place, which repairs a dangling id by clearing it. Edits refuse to write over an undecodable list; keep the raw value and log it.

**Tests:** `data/LocationModeMigrationTest.kt` (5, including "display city falls back to the current location"), `ui/settings/SavedLocationDeleteLabelTest.kt`, `ui/location/CityPickerViewModelTest.kt`, `ui/zmanim/DisplayCityZmanimTest.kt`, `ui/agenda/AgendaViewModelTest.kt` ("selecting another city…"). **Missing:** removing the *active* city; dangling id; undecodable list.

### M9. Device date and the midnight roll-over

Four mechanisms keep "today" current:

| Mechanism | Process | Drives |
|---|---|---|
| `DeviceContext.todayUpdates` timer (`device/DeviceContext.kt:114-133`) | running app | shell theme, calendar, agenda, events, icon collector |
| `systemTimeChanges` runtime receiver (`device/SystemTimeChanges.kt:16-30`) | running app | preferences re-read (fallback city, `isInIsrael`), `todayUpdates` |
| `DateRollover` RTC alarm, 10-min window (`icon/DateRollover.kt:19-25`) → `DateChangeReceiver` | stopped app | icon, widgets, tile; alarms under the override |
| `TimeChangeReceiver` (manifest) | any | alarms, widgets, icon, tile, roll-over |

The developer override is a `devDayShift` inside `DeviceNow` (`DeviceContext.kt:96-104`). Plans are made on the device clock and mapped to the real clock (`ReminderAlarmPlan.kt:264-286`).

**Problems**
- **Uneven fan-out.** The receivers refresh different sets: `BootReceiver` does not refresh widgets or the tile and relies on the platform's boot-time widget update (to confirm on a device); `DateChangeReceiver` rebuilds alarms only under the override. Each list is reasonable, but the sets are maintained by hand in three files.
- The manifest's `DATE_CHANGED` filter (`app/src/main/AndroidManifest.xml:65-72`) is never delivered to a manifest receiver on API 26+, as `DateRollover`'s own comment says. The manifest comment ("Updates the launcher icon at midnight…") is misleading. Nit.
- 12/24-hour changes also arrive as `TIME_SET` but redraw nothing in open screens (already **draft-16**).

**Proposal (SM-7):** one `DeviceClockChanged.handle(context, reason)` that the three receivers call, with a table of surfaces per reason (alarms, icon, widgets, tile, roll-over). It should be unit-tested with fakes for each surface. Fix the manifest comment.

**Tests:** `device/DeviceTodayUpdatesTest.kt` (6), `DeviceContextTest.kt`, `icon/DateRolloverTest.kt` (2), `ui/calendar/CalendarTodayRefreshTest.kt` (6: midnight, frozen midnight, zone change, override), `VerifyTimeZoneCrossingTest.kt`. **Missing:** `DateChangeReceiver` and `BootReceiver` behaviour.

### M10. Launcher icon alias — `icon/DynamicIconManager.kt`

The state is which of `LauncherActivity` and `MainActivityDay01..30` is enabled; the target state is a function of today's Hebrew day. `update` computes the minimal diff and applies it in one atomic `setComponentEnabledSettings` (`DynamicIconManager.kt:52-75`). It is idempotent, it repairs stray aliases, and `restoreMainActivity` (`:45-50`, called first in `LevanaApplication.kt:33`) repairs older installs. **Fine as is**: a declarative "converge to target" machine.

**Tests:** `icon/DynamicIconManagerTest.kt` (11), `LauncherActivityTest.kt`.

### M11. Widgets and the quick tile

**Widgets:** each Glance session recomputes its snapshot when the preferences change or `WidgetUpdater.refreshes` increments (`widget/TodayWidget.kt:71-75`, same in Month and Zmanim), and schedules its own RTC refresh at `snapshot.refreshAt` (next zman or midnight). `WidgetRefreshing` redraws on a change to `WidgetSettings` (`widget/WidgetRefreshing.kt:32-59`). Receivers redraw on `ACTION_REFRESH` and on a locale change, and cancel their alarm on `onDisabled` (`WidgetUpdater.kt:81-94`).

**Quick tile:** stateless; redrawn on `onStartListening` and asked to rebind by the roll-over and time-change receivers (`quicktile/TileRefresh.kt`).

**Problems:** `WidgetSettings.devicePosition` is the raw fix, so jitter redraws every widget on each app open (SM-1). After a reboot the per-widget refresh alarm is gone until the platform's `APPWIDGET_UPDATE` or the roll-over; this is believed fine, to confirm on a device. Otherwise this is a clean "recompute on signal" design.

**Tests:** `widget/TodayWidgetSnapshotsTest.kt`, `ZmanimWidgetSnapshotsTest.kt`, `MonthWidgetSnapshotsTest.kt` (all assert `refreshAt`), `WidgetThemeTest.kt`, `WidgetLocationSuffixTest.kt`, `MonthWidgetScreenshotTest.kt`, `data/CurrentLocationZoneTest.kt` (today widget follows a zone change). **Missing:** `widgetSettingsChanges` (which settings redraw); none for the tile.

### M12. Zone-mismatch notice — `ui/navigation/ZoneMismatchNotice.kt`

The persisted key `zone_mismatch_notice` holds the last mismatch shown, and the screen keeps `showing` in `rememberSaveable`. A new key shows the dialog and records it at once; a cleared mismatch clears the key, so a later one shows again (`ZoneMismatchNotice.kt:38-52`, `device/ZoneMismatch.kt:42-49`). **Fine as is.**

**Tests:** `device/ZoneMismatchTest.kt` (6), `ui/navigation/ZoneMismatchNoticeTest.kt` (2).

### M13. Update check — `update/`

The flow is linear: dev build → skip; installer not GitHub → skip; fetch latest → newer? → already notified? → post → record `last_notified_update_version` only if posted (`UpdateCheckWorker.kt:24-51`). A blocked notification retries daily, which is good. **Fine as is.** Optionally add a network constraint so offline runs aren't wasted (`:56-62`).

**Tests:** `update/UpdateSourceTest.kt` (5). **Missing:** `isNewerVersion` (semver edge cases such as `-dev` and pre-release tags) and the notified-once gate (SM-14).

### M14. Deep-link consumption — `MainActivity.kt`, `ui/navigation/AppStartupEffects.kt`

States: **NoLink**, **Pending(day, openZmanim)**, **Consumed**. Today there is no Consumed. The extras are read from `intent` in every `onCreate` (`MainActivity.kt:41-45`). `LaunchedEffect(deepLinkEpochDay)` navigates to `CalendarRoute` with `popUpTo(0)`, and optionally Zmanim, whenever a composition starts (`AppStartupEffects.kt:96-105`).

**Problem (hypothesis, SM-3):** a rotation, fold/unfold, resize or process recreation of an activity opened from a notification, widget or tile re-runs it. The restored back stack (e.g. the user went on to Settings or an event) is replaced by the calendar on the old deep-linked day. The calendar's *own* initial date is already guarded by `initialDateShown` in `rememberSaveable` (`ui/calendar/CalendarScreen.kt:156-161`); navigation is not. The walkthrough's deep-link check is guarded by its activity-scoped `started` flag, so it is unaffected.

**Proposal:** consume the link once. Keep a `consumedDeepLink` flag in `ShellViewModel`'s `SavedStateHandle`, or clear the extras from the intent after handling. Handle `onNewIntent` if `MainActivity` ever becomes `singleTop`.

**Tests:** `ui/navigation/LevanaAppNavigationTest.kt` (`deepLinkedZmanimGoesBackToTheCalendar`), `ui/walkthrough/WalkthroughLaunchTest.kt`, `screenshots/FoldContinuityTest.kt` (no deep link). **To add:** open with a deep link, navigate to Settings, recreate the activity, and assert it is still on Settings.

### M15. Calendar screen — `ui/calendar/CalendarViewModel.kt`, `CalendarDaySheet.kt`

- **Load phase:** `today == null`, placeholders `YearMonth.of(2000,1)` and `LocalDate.of(2000,1,1)` (`CalendarState.kt:13,20`), `isLoading`, and a private `preferencesLoaded` (`CalendarViewModel.kt:50`): four encodings of "not ready". The screen already waits for `today`, so it works.
- **Mode:** `calendarHebrewMode` is held in both `currentPrefs` and the state, plus two month cursors (`currentMonth`, `hebrewYearMonth`), only one of which is live.
- **Reload on any preference emission** (`:239-245`): every new location fix reloads the month and its neighbours. Cost only.
- **Day sheet:** collapsed/expanded is owned by Material's `BottomSheetState` (saveable). `stepped` (`CalendarDaySheet.kt:141-149,188`) records that the last selection change came from the sheet's arrows, so it stays expanded. Genuinely UI-local. **Fine as is.**

**Proposal:** low value. If touched, use a sealed `Loading | Ready(…)` and reload only on the preferences the grid shows (Israel/Diaspora, modern holidays, selected calendars, mode). That is a by-product of SM-1's "compare outputs" rule. No separate item.

**Tests:** `ui/calendar/CalendarTodayRefreshTest.kt` (6, including process death), `CalendarMonthSwipeTest.kt`, `CalendarModeSelectorTest.kt`, `ReactiveCalendarRefreshTest.kt`, `VerifyReactiveRefreshLifecycleTest.kt`, `screenshots/FoldContinuityTest.kt`.

### M16. Day panel's Next/Past/Tonight tick — `ui/daydetail/DayDetailViewModel.kt`

States: **Idle** (not today, or paused), **Waiting(boundary)** and **Due**. The fields are `resumed`, `nextBoundary`, `lastBoundary` and `tickJob` (`:46-53`). `Pause` cancels; `Resume` reloads if the boundary passed, else waits (`:186-217`). Zone and clock changes reach it through the preferences re-emitting, which reloads and re-schedules. **Fine as is**; well commented.

**Tests:** `ui/daydetail/DayDetailTodayTest.kt` (3, static marks at noon and after sunset), `IntegrationVerifierSupersededLoadTest.kt`. **Missing (SM-14):** the tick itself: the boundary passes while resumed, so the marks move; pause, then resume after the boundary, reloads once.

### M17. Agenda window and search — `ui/agenda/AgendaViewModel.kt`

Window loading uses a version counter (`windowVersion`, `:55,174-239`), so a stale edge load is dropped. Edge loads are guarded by job activity. Search caches its range, and the overlays (`datePickerDate`, `search`) are in `SavedStateHandle` (`:72-77`). The date picker and search both being open is representable but not reachable from the UI. **Fine as is.** Any preference change refreshes the whole window (`:145`), the same cost note as M15.

**Tests:** `ui/agenda/AgendaViewModelTest.kt` (7, including process death and search), `AgendaTapTest.kt`, `screenshots/AgendaTwoPaneSelectionTest.kt`, `EventsSortAndJumpTest.kt`.

### M18. Events import/export — `ui/events/EventsViewModel.kt:181-249`

The implicit flow is **Idle → Reading → Parsing → Inserting → Result(imported, skipped) | InvalidFile | Message(failure)**, and **Idle → Writing → Exported(n) | ExportFailed**. Only the outcome is state (`importResult`, `message`).

**Problems**
- There is no busy state. The menu stays enabled, so a second import while one runs dedupes against a snapshot taken before the first one's inserts (`:234-241`) and can insert duplicates.
- Inserts are one by one, not a transaction. A failure mid-way ends the app and leaves a partial import (already **draft-39**).
- The import result is lost on process death; acceptable.

**Proposal (SM-8):** `transfer: Transfer` with `Idle`, `Importing`, `Exporting`, and the results kept as today; the menu is disabled while busy, and the inserts run in one Room transaction (`insertAll`). This subsumes draft-39.

**Tests:** `ui/events/EventsFileIoTest.kt` (14), `EventsImportTest.kt`, `EventsResultTextTest.kt`, `data/EventSerializerTest.kt`. **Missing:** two imports in a row; failure during insert.

### M19. Event editor — `ui/events/AddEditEventViewModel.kt`

The implicit phase is **Loading → Editing → Saving → Saved**, plus private `yearChosen`, `prefilled` and `preservedDate`. Process death is handled well: a draft in `SavedStateHandle` beats a load (`:60-84`), and input is ignored while loading (`:149`).

**Problems**
- **Save has no failure state.** `repository.insert/update` run without a `try` (`:285-307`). An exception ends the app; if it were caught, `isSaving` would stay true forever. `errorMessage` exists in the state but nothing ever sets it (`AddEditEventState.kt:34`).
- **No view-model guard against a second Save.** Only the button's `enabled` prevents it (`AddEditEventScreen.kt:201`); `save()` checks only the title (`:278`). Two taps in one frame insert the event twice.
- **Saved → process death** before navigation restores a draft, which for a new event saves again as a second event. A tiny window.

**Proposal (SM-5):** `phase: Loading | Editing | Saving | Saved | Failed` replacing `isLoading/isSaving/saved/errorMessage`. Save is accepted only from `Editing`/`Failed` and catches failures into `Failed` (no exception text). The draft records the phase, so `Saved` is not re-saved. `yearChosen`, `prefilled` and `preservedDate` stay private, but move into the draft-serialised editor model they already are.

**Tests:** `ui/events/AddEditEventViewModelTest.kt` (30+, loading/draft/prefill/year rules), `EventReminderEditorTest.kt`, `screenshots/EventReminderScreenshotTest.kt`. **Missing:** double Save; save failure; process death after Saved.

### M20. Contact-birthday editor — `ui/birthday/ContactBirthdayViewModel.kt`

Its flags are `isEditing`, `isSaving`, `saveComplete`, `error`, `contactsPermissionMissing`, `storedBirthdayUnchecked` and `storedBirthdayNotice` (`ContactBirthdayState.kt:8-32`). The guards are right: Save is refused while the stored birthday is unchecked or the permission is missing (`:359-362`), and failures are caught (`:381-387`).

**Problems:** no `SavedStateHandle`, so input is lost on process death, unlike the event editor (TASK-52.3 gave that to the event editor only). The seven flags allow combinations such as `saveComplete && error != null`.

**Proposal (SM-10):** keep a draft like the event editor, and fold the flags into a phase: `PickContact`, `CheckingStored`, `Editing(mode)`, `Saving`, `Saved`, plus orthogonal `permissionMissing` and `error`.

**Tests:** `ui/birthday/ContactBirthdayViewModelTest.kt` (23), `ContactBirthdayViewModelIoTest.kt`, `ContactBirthdayErrorsTest.kt`, screenshot tests. **Missing:** process death.

---

## 5. Cross-cutting: clashes and shared contracts

### 5.1 Keys made from raw inputs

Four observers decide "did something change?" from a `Location` that includes 15-digit coordinates and geocoded names:

- `DailyCategory.FASTS.settings`, at `DailyNotificationRefresh.kt:28`. **User-visible:** it re-posts and re-alerts the fast notice, as above.
- `AlarmSettings.devicePosition`, at `NotificationAlarmRebuilder.kt:43,58`. It reconciles every alarm on each open.
- `WidgetSettings.devicePosition`, at `widget/WidgetRefreshing.kt:34,46`. It redraws every widget on each open.
- The Calendar, Agenda and DayDetail view models reload on *any* preferences emission.

The shell takes a fix on each return at least 60 s after the last (`ShellViewModel.kt:59`). The fixer reuses a last-known fix only while it is under 2 minutes old (`data/LocationFix.kt:48-54`). So in practice every app open after a couple of minutes produces a "change".

**Contract to adopt (SM-1):** a refresh key is *what the consumer shows or schedules*. For Fasts that is tomorrow's fast and its start/end minutes at the device position; for alarms, the plan's `(AlarmId, trigger minute, expiry)`; for widgets, the snapshot. Comparing outputs makes jitter, re-zoning and renames irrelevant unless they change something the user sees. SM-6's "material move" threshold is the complementary fix at the source.

### 5.2 Reminders: alarms vs the daily worker

The ownership is clear and should be written into the architecture spec:
- **Scheduling** of AlarmManager reminder alarms is owned by `NotificationAlarmRebuilder` → `NotificationAlarmScheduler.scheduleAll` only, serialised by two mutexes and backed by the registry. The only bypasses are the test-only helpers (draft-9).
- **Posting** has two owners: the alarm receiver (candle lighting, Omer, personal events) and the daily worker (holidays, fasts, contact birthdays, plus *late* personal-event and morning candle-lighting posts). Both late-post paths overlap with an alarm path. That is why the "already delivered" contract matters (M2) and why it is inconsistent today (SM-2).
- **Expiry** is applied to alarms only. The worker's late candle-lighting post has no expiry check (draft-20). SM-2's `deliverOnce` is the natural place to apply expiry uniformly as well.

### 5.3 Device position vs selected city

There is no clash. `DeviceContext` is the only source of now, zone and position, and `displayCity` is read only by the Zmanim screen, the day panel, the agenda times and the pickers, as the spec requires. Tests pin it (`DeviceVsDisplayCityTest`, `AlarmSettingsTest`, `DailyNotificationWorkerTest`). The weak point is inside the device position: fix age and jitter (M7, SM-6).

### 5.4 Process death and configuration changes

| Machine | Config change | Process death |
|---|---|---|
| Calendar, Agenda | kept (view model) | kept (`SavedStateHandle`) |
| Event editor | kept | kept (draft) |
| Contact-birthday editor | kept | **lost** (SM-10) |
| Date picker | kept | restarts at the initial date (acceptable) |
| Walkthrough | kept (`started`) | resumes from the first unseen screen |
| Notification switch flow | kept (`rememberSaveable`) | kept |
| Deep link | **replayed** (SM-3) | **replayed** |
| Import/export result | kept | lost (acceptable) |
| City picker "saved" event | can be lost if emitted between collectors (`MutableSharedFlow` without replay, `ui/location/CityPickerViewModel.kt:42-43,91`); the picker then stays open | — |

### 5.5 Time, zone, permission, reboot

- **Time/zone:** handled everywhere through `DeviceContext` (read on every call) and the preferences re-emitting on `systemTimeChanges`. Expiry is read in the delivery zone. Well tested.
- **Permission revocation:** location restarts the process and the fix is ignored. Notifications: alarms keep firing and posting returns false, with a notice in Settings. Contacts and calendar are re-checked on resume. Re-grant of location resurrects an old fix (draft-35, SM-6).
- **Reboot:** alarms are restored by the Immediate worker run. Daily notices are re-posted (SM-2). The icon and roll-over are restored. Widgets rely on the platform's update (verify). The boot path has no test (draft-11).
- **Force-stop / process start:** reminder alarms are not restored until the daily run (SM-4).

### 5.6 Settings encodings that feed machines

- `candleLightingNotifyMode: String`, compared in four places, silently plans nothing for an unknown value (SM-12).
- `ToggleZman` is a read-modify-write of the view model's copy (`ui/settings/SettingsViewModel.kt:101-105`). Two quick toggles before the preferences flow catches up lose the first. It should be an atomic `edit { it + name }` in the repository (SM-12).

---

## 6. Test coverage summary

| Machine | Well covered | Gaps (item) |
|---|---|---|
| X1 Date picker | reducer, view model | year list while typing (SM-11) |
| X2 Walkthrough | launch, seen state, replay, permissions | location grant stores a fix |
| X3 Change refresh | paused/pending, grant/revoke | — |
| X4 Pane split | stops, collapse, persistence | — |
| X5/M1 Alarm lifecycle | plan, reconcile, expiry, TZ, override | boot (draft-11), process start (SM-4), post() false |
| M2 Delivery | Omer, personal events | candle lighting westward, daily notices (SM-2) |
| M3 Daily worker | categories, refresh runs | twice on one date, unchanged refresh (SM-1, SM-2) |
| M4 Triggers | time change, settings | BootReceiver, DateChangeReceiver (SM-7, draft-11) |
| M5/M6 Permission asks | pure helpers, screenshots | full blocked → settings → granted round trip (SM-9) |
| M7 Device position | fixer, zone re-read, fallback | failed fix, same-place fix, re-grant (SM-6) |
| M8 Selected city | migration, display fallback | remove active, dangling id, undecodable list (SM-13) |
| M9 Date roll-over | `todayUpdates`, roll-over alarm, calendar refresh | receivers' fan-out (SM-7) |
| M10 Icon | complete | — |
| M11 Widgets/tile | snapshots and `refreshAt` | `widgetSettingsChanges`, tile |
| M12 Zone mismatch | complete | — |
| M13 Update check | source detection | `isNewerVersion`, notify-once gate (SM-14) |
| M14 Deep link | first navigation | recreation replay (SM-3) |
| M15 Calendar | today, process death, swipe | — |
| M16 Day panel tick | static marks | the tick itself (SM-14) |
| M17 Agenda | window, search, process death | — |
| M18 Import/export | IO, errors | concurrent imports, insert failure (SM-8) |
| M19 Event editor | load/draft/year rules | double save, save failure, death after save (SM-5) |
| M20 Birthday editor | modes, errors, year rules | process death (SM-10) |

---

## 7. Proposed items (in `backlog/handover/STATE-MACHINES.md`)

| Item | Title | Value |
|---|---|---|
| SM-1 | Refresh keys from what is shown: stop the fast notice re-alerting on every app open | high |
| SM-2 | One delivery contract for every reminder kind | high |
| SM-3 | Consume notification/widget/tile deep links once | high (if confirmed) |
| SM-4 | Re-plan reminder alarms when the process starts | medium |
| SM-5 | Event editor: explicit phase, safe Save | medium |
| SM-6 | Device position with fix age and a single refresher | medium (needs owner decision) |
| SM-7 | One fan-out for boot, time and date broadcasts | medium-low |
| SM-8 | Import/export as an explicit transfer state, atomic import | medium-low |
| SM-9 | Shared permission-ask reducer | low |
| SM-10 | Contact-birthday editor keeps its draft across process death | low |
| SM-11 | Date picker mode as one field | low |
| SM-12 | Typed candle-lighting mode and atomic settings edits | low |
| SM-13 | Selected city as a type; never overwrite unreadable saved cities | low |
| SM-14 | Tests for untested machines (day-panel tick, update check, widget settings) | low |

Related existing drafts, not duplicated: draft-9 (test-only alarm API), draft-11 (boot and other notification coverage), draft-13 (inexact alarms), draft-16 (12/24-hour change), draft-20 (late candle-lighting post), draft-35 (re-granted location), draft-39 (import failure crash; SM-8 subsumes it).
