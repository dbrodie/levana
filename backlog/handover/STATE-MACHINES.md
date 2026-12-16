# Handover: state-machine review (2026-12-16)

Drafts proposed by the state-machine review (`specs/reviews/2026-12-16-state-machines.md`, branch `state-machine-review`), ordered by value. Paths are relative to `app/src/main/java/ninja/doskey/app/levana/` and tests to `app/src/test/java/ninja/doskey/app/levana/`; line numbers are as of `b0de0b4`. "Hypothesis" means reasoned from code, not reproduced: confirm it with the first test listed before fixing.

## Draft: Fast notice re-alerts on every app open the day before a fast; make refresh keys follow what is shown
labels: state-machine, notifications, bug, location

Machine: the settings-diff observers (review §3 X6, §4 M3, §5.1).

Problem (hypothesis): `DailyCategory.FASTS.settings` holds the raw `prefs.currentLocation` (`notifications/DailyNotificationRefresh.kt:28`), a full `Location` with coordinates, elevation and geocoded names. The shell takes a new fix whenever the user returns to the app at least 60 s after the last one (`ui/navigation/AppStartupEffects.kt:70-74`, `ui/navigation/ShellViewModel.kt:42-49,59`). The fixer reuses a last-known fix only while it is under 2 minutes old (`data/LocationFix.kt:48-54`), so a new fix almost always differs by jitter. Each one enqueues a Fasts refresh (`notifications/NotificationAlarmRebuilder.kt:240-254`, `DailyNotificationWorker.kt:172-186`). On the day before a fast that run posts the fast notice again (`DailyNotificationWorker.kt:90-109`). `NotificationPoster.post` does not set `setOnlyAlertOnce` (`notifications/NotificationPoster.kt:208-241`), so the notice alerts again, and comes back if it was dismissed. The same raw-fix key makes `AlarmSettings.devicePosition` (`NotificationAlarmRebuilder.kt:43,58`) reconcile every alarm on each open, and `WidgetSettings.devicePosition` (`widget/WidgetRefreshing.kt:34,46`) redraw every widget. The Calendar, Agenda and DayDetail view models reload on any preferences emission (`ui/calendar/CalendarViewModel.kt:239-245`, `ui/agenda/AgendaViewModel.kt:145`).

Proposal: a refresh key is what the consumer shows or schedules, not its raw inputs.
- Fasts: tomorrow's fasts with their start/end minute at the device position.
- Alarm rebuild: optionally, skip `scheduleAll` when the plan's `(AlarmId, trigger minute, expiry)` set is unchanged.
- Widgets: the snapshot's displayed fields.
- Posting an update to an existing daily notice uses `setOnlyAlertOnce(true)`.

The complementary fix at the source, storing a fix only after a material move, is part of the device-position draft.

Tests to add:
- in `notifications/DailyCategorySettingsTest.kt`, a jittered fix (same place ±0.0001°, different geocoded name) triggers no Fasts refresh, while a real move that changes the fast's minutes does (`:55` today pins any position change as a refresh);
- a worker test where two Fasts refreshes with the same output post once;
- `AlarmSettingsTest` / `WidgetRefreshing` equivalents for jitter.

Review: specs/reviews/2026-12-16-state-machines.md §4 M3, §5.1.

## Draft: One delivery contract for every reminder kind (dismissed notices come back; candle lighting can post twice)
labels: state-machine, notifications, bug

Machine: reminder delivery, "has this notice already been posted?" (review §4 M2, M3, §5.2).

Problem: four encodings of "delivered".
- Omer: a set keyed evening/morning + Hebrew year + day (`notifications/NotificationDeliveryLog.kt:65-79`).
- Personal events: a set with 60-day retention (`:86-102`).
- Candle lighting: one `last_candle_lighting_epoch_day` (`:53-58`). Only the daily worker's late post checks it (`DailyNotificationWorker.kt:208-215`); the alarm receiver posts and records without checking (`NotificationAlarmReceiver.kt:75-78`).
- Holidays, fasts and contact birthdays: no record (`DailyNotificationWorker.kt:75-88,90-109,130-139`).

Consequences:
1. After a reboot, the Immediate run (`BootReceiver.kt:23`) and the overdue Daily run can both post the same day, and a notice the user dismissed comes back. A Personal events settings refresh re-posts today's contact birthdays.
2. Westward move after delivery (hypothesis): candle lighting delivered at 08:00 in Jerusalem; the device moves to New York the same morning; `TimeChangeReceiver` re-plans Friday 08:00 New York (`ReminderAlarmPlan.kt:159-167`), and it posts again. TASK-17 guarded exactly this for the Omer (`OmerTravelDeliveryTest` "westward travel replans the delivered morning but does not repost it"), but not for candle lighting.

The `NotificationKey` tag (`notifications/NotificationKey.kt:28-72`) is already a stable identity for every kind.

Proposal: one `ReminderDelivery.deliverOnce(key: NotificationKey, policy, post)`, keyed by `key.tag`, with retention per kind and its mutex. Every posting path uses it: the alarm receiver, the worker's daily categories, the late personal-event post and the late candle-lighting post. Migrate the three existing keys into it. Write the policy per kind into `specs/ARCHITECTURE_SPEC.md` § Dates and Notifications:
- once per tag for Omer, personal events, candle lighting and birthdays;
- for holidays and fasts, once per tag, plus a silent update (`setOnlyAlertOnce`) when the text changed.

Owner decision: should candle lighting be re-posted after a real move that changes its time, or never twice per date like the Omer? `deliverOnce` is also the natural place to apply expiry to the late posts (see draft-20).

Tests to add:
- a table-driven test over `NotificationKeys` showing each kind goes through `deliverOnce`;
- per kind: alarm + late worker post → posted once;
- two worker runs on one date → posted once;
- boot after a dismissed notice → not re-posted;
- candle-lighting westward move, in `VerifyTimeZoneCrossingTest` style;
- migration of the existing DataStore keys.

Review: specs/reviews/2026-12-16-state-machines.md §4 M2, M3, §5.2.

## Draft: Notification, widget and tile deep links replay after rotation, fold or process recreation
labels: state-machine, bug, ui

Machine: deep-link consumption (review §4 M14).

Problem (hypothesis): `MainActivity.onCreate` reads `EXTRA_DATE_EPOCH_DAY` and `EXTRA_OPEN_ZMANIM` from the launching intent every time (`MainActivity.kt:41-45`). `LevanaStartupEffects` runs `LaunchedEffect(deepLinkEpochDay)`, which navigates to `CalendarRoute` with `popUpTo(0)`, then Zmanim, on every new composition (`ui/navigation/AppStartupEffects.kt:96-105`). After a rotation, a fold/unfold, a resize or process recreation of an activity opened from a notification, widget or tile, the restored back stack is replaced by the calendar on the old deep-linked day. For example, a user who moved on to Settings or an event editor loses their place. The calendar guards its own initial date with `initialDateShown` in `rememberSaveable` (`ui/calendar/CalendarScreen.kt:156-161`); navigation has no such guard. The walkthrough's deep-link check is unaffected (activity-scoped `started`).

Proposal: three explicit states, NoLink → Pending(day, openZmanim) → Consumed. Record Consumed in `ShellViewModel`'s `SavedStateHandle`, or remove the extras from `intent` once handled, so a recreation restores the back stack untouched. If `MainActivity` ever becomes `singleTop`, route `onNewIntent` through the same state.

Tests to add: a Robolectric test (in `ui/navigation/LevanaAppNavigationTest.kt` or `screenshots/FoldContinuityTest.kt` style) that opens with a notification deep link, navigates to Settings, recreates the activity and asserts Settings is still shown; the same after a simulated process death; the first-open behaviour stays as `deepLinkedZmanimGoesBackToTheCalendar` asserts.

Review: specs/reviews/2026-12-16-state-machines.md §4 M14, §5.4.

## Draft: Re-plan reminder alarms when the process starts
labels: state-machine, notifications

Machine: who re-plans the alarms and when (review §4 M4, M1).

Problem: all three observers in `NotificationRescheduling` skip the value present at start: `drop(1)` in `notifications/NotificationAlarmRebuilder.kt:74,106` and the null-previous check at `:127`. Unconditional rebuilds happen only in the daily worker (`DailyNotificationWorker.kt:51-57`, also on boot) and `TimeChangeReceiver`. Android clears all of a package's alarms on force-stop, and some OEM battery managers do the same. After that, opening the app re-sets the midnight roll-over and the icon (`ui/navigation/AppStartupEffects.kt:85-93`) but not candle-lighting, Omer or event alarms. They return only at the next periodic worker run, which may be most of a day later; how WorkManager reschedules periodic work after a force-stop should be checked on a device.

Proposal: rebuild once when the process starts, in `NotificationRescheduling.start()`. Either call `alarmRebuilder.rebuild()` and `reconcileEvents()` once, or let the first `AlarmSettings` value through. It is idempotent (registry + `FLAG_UPDATE_CURRENT`), serialised by the mutex, and never posts. Document the trigger table from review §4 M4 in `specs/ARCHITECTURE_SPEC.md`.

Tests to add: process start with an empty AlarmManager (shadow) and a registry listing alarms → the planned alarms are set again; process start with alarms present → no duplicates, nothing posted. This overlaps draft-11's "boot rebuild" gap; a shared fixture can cover both.

Review: specs/reviews/2026-12-16-state-machines.md §4 M1, M4, §5.5.

## Draft: Event editor — explicit phase and a safe Save (no failure path, no double-save guard)
labels: state-machine, events, bug

Machine: event editor (review §4 M19).

Problem: the phase is spread over `isLoading`, `isSaving`, `saved` and an `errorMessage` that nothing ever sets (`ui/events/AddEditEventState.kt:11,32-34`).
- `save()` runs `repository.insert/update` without a `try` (`ui/events/AddEditEventViewModel.kt:285-307`). A database failure ends the app; if it were caught, `isSaving` would stay true.
- Only the button's `enabled` prevents a second Save (`ui/events/AddEditEventScreen.kt:201`); `save()` checks only the title (`:278`), so two taps in one frame insert a new event twice.
- The draft is still written after `saved` (`:80-83`). Process death between the insert and navigation restores a new-event draft, and saving it inserts a second copy (a tiny window).

Proposal: `phase: Loading | Editing | Saving | Saved | Failed` replacing the four fields.
- Save is accepted only from `Editing`/`Failed`. It moves to `Saving`, then to `Saved` or `Failed`, which shows a localized message and never exception text, as TASK-79 does.
- The draft carries the phase, so a restored `Saved` navigates away instead of saving again.
- `yearChosen`, `prefilled` and `preservedDate` stay as they are (already in the draft).

Tests to add, in `ui/events/AddEditEventViewModelTest.kt`: two Save intents → one insert; a repository that throws → `Failed`, no crash, Save possible again; process death after `Saved` → no second insert.

Review: specs/reviews/2026-12-16-state-machines.md §4 M19.

## Draft: Device position with the fix's age and a single location refresher
labels: state-machine, location, notifications

Machine: device position, location fix or fallback city (review §4 M7). Extends draft-35.

Problem:
- The stored fix has no timestamp (`data/LocationService.kt:30-45`, `data/PreferencesRepository.kt:280-284`). "Fresh" and "unconfirmed" are one state.
- When fixes fail (indoors, location services off, timeout) or the user travels without opening the app, the old fix stays the device position indefinitely. It is re-zoned to the new zone (`PreferencesRepository.kt:150-158`) and used for every reminder's candle lighting and nightfall. The zone-mismatch notice catches only a mismatch of over 4 hours, and only in the app.
- A re-grant resurrects an old fix (draft-35).
- Every reading counts as a change (see the refresh-keys draft).
- Three places fetch and store fixes independently: `ui/navigation/AppStartupEffects.kt:67-82`, `ui/settings/LocationsSettingsScreen.kt:59-67` and `ui/walkthrough/WalkthroughViewModel.kt:116-120`.

Proposal:
- Store the fix with when it was taken. Model `DevicePosition` as `Fix(location, takenAt)` / `Fallback(zoneCity)` instead of `currentLocation` + `currentLocationIsFix`.
- One `LocationRefresher` singleton owns "refresh if due" and "refresh now (after a grant)"; the shell, Settings and the walkthrough call it.
- Store a new fix only when it moved materially (e.g. > 500 m) or its names changed.
- On a re-grant, treat the stored fix as unconfirmed until a new one arrives (draft-35).

Owner decision: a staleness rule for reminders, e.g. a fix older than N days whose solar offset no longer fits the device zone falls back to the zone city.

Tests to add:
- a failed fix keeps the old one, marked with its age;
- a same-place fix writes nothing;
- a re-grant without a new fix is unconfirmed;
- the three callers go through the refresher (Koin graph test);
- the staleness rule, if adopted, in `notifications/DeviceVsDisplayCityTest.kt` style.

Review: specs/reviews/2026-12-16-state-machines.md §4 M7, §5.1, §5.3.

## Draft: One fan-out for boot, time-change and date-change broadcasts
labels: state-machine, notifications, widgets

Machine: device date and the midnight roll-over (review §4 M9, M4, M11).

Problem: three receivers each keep their own hand-written list of what to refresh.
- `BootReceiver` (`notifications/BootReceiver.kt:21-38`): worker (alarms), update check, roll-over, icon. No widgets or tile; it relies on the platform's boot-time widget update, to be confirmed.
- `TimeChangeReceiver` (`notifications/TimeChangeReceiver.kt:28-52`): widgets, alarms, roll-over, icon, tile.
- `DateChangeReceiver` (`icon/DateChangeReceiver.kt:27-45`): roll-over, icon, widgets, tile, and alarms only under the developer override.

The manifest's `DATE_CHANGED` filter (`app/src/main/AndroidManifest.xml:65-72`) is never delivered to a manifest receiver on API 26+, as `icon/DateRollover.kt:9-13` says; the manifest comment suggests otherwise. 12/24-hour changes arrive as `TIME_SET` but open screens don't redraw (draft-16).

Proposal: one `DeviceClockChanged.handle(context, reason: Boot | TimeSet | ZoneChanged | Midnight)` with an explicit table of surfaces per reason (alarms, icon, roll-over, widgets, tile). The three receivers call it. Fix the manifest comment (or drop the dead filter).

Tests to add: a unit test of the table with fake surfaces; `DateChangeReceiver` with and without the override (rebuild only with it); `BootReceiver` (also listed in draft-11).

Review: specs/reviews/2026-12-16-state-machines.md §4 M9, M4, M11, §5.5.

## Draft: Import/export as an explicit transfer state with an atomic import
labels: state-machine, events, data

Machine: events import/export (review §4 M18). Subsumes draft-39.

Problem: only the outcome is state (`importResult`, `message`); there is no busy state (`ui/events/EventsViewModel.kt:181-249`). The menu stays enabled while an import runs. A second import dedupes against a snapshot taken before the first one's inserts (`:234-241`) and can insert duplicates. Inserts are one at a time, outside a transaction, with no catch, so a failure mid-way ends the app and leaves a partial import (draft-39).

Proposal: `transfer: Idle | Importing | Exporting` in `EventsState`; import/export menu items are disabled while busy. Insert the import plan in one Room transaction (`PersonalEventDao.insertAll` under `@Transaction`). On failure show "Import failed. Nothing was imported." (no exception text) and leave the database unchanged. Existing results and messages stay as they are.

Tests to add, in `ui/events/EventsFileIoTest.kt`: two imports in a row (the second waits or is refused, with no duplicates); a DAO that throws mid-insert → nothing imported, message shown, no crash; the busy state while a slow read runs.

Review: specs/reviews/2026-12-16-state-machines.md §4 M18.

## Draft: A shared permission-ask reducer for notifications, location, contacts and calendar
labels: state-machine, ui, accessibility

Machines: notification permission and switches, other permission asks (review §4 M5, M6, §3 X2).

Problem: "asked, denied, permanently denied, in system settings, back" is re-implemented per screen.
- Notifications: three Compose-local variables (`pendingSwitchName`, `blockedSwitchName`, `inSystemSettings`) plus `PermissionRequester.blocked` (`ui/settings/NotificationsSection.kt:54-104`, `ui/PermissionSettings.kt:98-118`).
- Location: `ui/settings/LocationsSettingsScreen.kt:58-73`.
- Contacts: `ui/events/EventsScreen.kt:113-118`.
- The walkthrough: `blockedPermissions` in the UI and `PermissionStatus` in the view model (`ui/walkthrough/WalkthroughScreen.kt:72-84`, `WalkthroughViewModel.kt:124-131`).

Invalid combinations are representable (e.g. `inSystemSettings` with no pending switch), and the flows can only be tested through Compose. `blocked` is never reset except by a later request.

Proposal: a pure `PermissionAsk` reducer.
- States: `Idle`, `Requesting(target)`, `Blocked(target)` (dialog), `InSystemSettings(target)`.
- Events: `Ask(target, granted, blocked)`, `Result(grants, permanentlyDenied)`, `OpenSettings`, `Cancel`, `Resumed(granted)`.
- Effects: `TurnOn(target)` / nothing.

Each screen keeps only its launcher and maps `TurnOn` to its intent. The walkthrough gains a `BLOCKED` `PermissionStatus` instead of the UI-held set. Behaviour stays the same.

Tests to add: reducer tests for every transition, including the full blocked → system settings → granted → switch turned on round trip, which today is only covered in pieces (`ui/settings/NotificationSwitchTest.kt`, `ui/PermissionSettingsTest.kt`). Existing screenshots must not change.

Review: specs/reviews/2026-12-16-state-machines.md §4 M5, M6, §3 X2.

## Draft: Contact-birthday editor keeps its draft across process death, with one phase field
labels: state-machine, events

Machine: contact-birthday editor (review §4 M20).

Problem: `ContactBirthdayViewModel` has no `SavedStateHandle`, so the picked contact and the chosen date are lost on process death. TASK-52.3 gave the event editor a draft; this editor was left out. Its seven flags (`isEditing`, `isSaving`, `saveComplete`, `error`, `contactsPermissionMissing`, `storedBirthdayUnchecked`, `storedBirthdayNotice`; `ui/birthday/ContactBirthdayState.kt:8-32`) allow combinations such as `saveComplete` with an `error`.

Proposal: a serialisable draft in `SavedStateHandle`, as in `AddEditEventViewModel` (contact key and name, date, mode, notice, preserved date). On restore, re-check the stored birthday before Save is enabled (`storedBirthdayUnchecked` semantics). Fold the flags into `phase: PickContact | CheckingStored | Editing(add|edit) | Saving | Saved`, with `permissionMissing` and `error` orthogonal.

Tests to add, in `ui/birthday/ContactBirthdayViewModelTest.kt`: input survives process death; a restored draft re-checks the stored birthday before Save; Saved is not saved again.

Review: specs/reviews/2026-12-16-state-machines.md §4 M20, §5.4.

## Draft: Date picker mode as one field (grid, year list, typed input)
labels: state-machine, ui

Machine: date picker reducer (review §3 X1).

Problem: the picker's mode is two fields, `yearListOpen: Boolean` and `input: DateInputState?` (`ui/datepicker/DatePickerState.kt:21-23`). `ToggleYearList` while typed input is open produces `yearListOpen = true` with `input != null` (`DatePickerReducer.kt:61`). It is unreachable only because the UI hides the year button in input mode.

Proposal: `mode: PickerMode` with `Grid`, `YearList` and `Input(DateInputState)`. The reducer's existing transitions map one-to-one; `ToggleYearList` is ignored in `Input`. No visible change.

Tests to add, in `ui/datepicker/DatePickerReducerTest.kt`: `ToggleYearList` in input mode is a no-op; every existing test passes unchanged. `screenshots/DatePickerScreenshotTest.kt` stays identical.

Review: specs/reviews/2026-12-16-state-machines.md §3 X1.

## Draft: Typed candle-lighting reminder mode and atomic settings edits
labels: state-machine, notifications, data

Machine: settings values that feed the reminder machines (review §4 M1, §5.6).

Problem:
1. `candleLightingNotifyMode` is a free `String` (`domain/model/UserPreferences.kt:34`) compared as `"morning"`/`"hours_before"` in `notifications/ReminderAlarmPlan.kt:163,220-229` and `ui/settings/NotificationsSection.kt:140-144,155,169`. Any other stored value silently plans no candle-lighting alarm (`ReminderAlarmPlan.kt:228`).
2. `SettingsIntent.ToggleZman` reads the view model's copy of `selectedZmanim` and writes the whole set back (`ui/settings/SettingsViewModel.kt:101-105`). Two quick toggles before the preferences flow catches up lose the first.

Proposal: an enum `CandleLightingNotifyMode { MORNING, HOURS_BEFORE }`, parsed with a default like `parseThemeMode` (`data/PreferencesRepository.kt:542-543`), keeping the stored strings. `PreferencesRepository.toggleSelectedZman(name, enabled)` edits the set inside one `dataStore.edit`.

Tests to add: an unknown stored mode reads as MORNING and plans the alarm; two `ToggleZman` intents in a row keep both changes (`SettingsViewModel` test with a real DataStore).

Review: specs/reviews/2026-12-16-state-machines.md §4 M1, §5.6.

## Draft: Selected city as a type; never overwrite an unreadable saved-cities value
labels: state-machine, location, data

Machine: selected city (review §4 M8).

Problem:
- `activeLocationId: String?` can dangle: `setActiveLocation` does not validate (`data/PreferencesRepository.kt:270-278`), and an id survives a failed decode. `displayCity` hides it (`domain/model/UserPreferences.kt:55-56`), and the drawer then marks the current location as selected (`ui/navigation/AppDrawer.kt:161`).
- `decodeSavedLocations` returns an empty list when the stored JSON cannot be decoded (`PreferencesRepository.kt:245-248`). The next `addSavedLocation` or `removeSavedLocation` (`:251-267`) writes `[] + new` over it, and every saved city is lost without a trace.

Proposal: `sealed interface SelectedCity { CurrentLocation; Saved(id) }`, resolved in one place that clears a dangling id. Saved-city edits refuse to write over an undecodable value; keep the raw value, log it and leave the list read-only until it can be read.

Tests to add: removing the *active* city falls back to the current location; a dangling id is cleared and the current location is selected; adding a city to an undecodable store leaves the stored value untouched.

Review: specs/reviews/2026-12-16-state-machines.md §4 M8.

## Draft: Tests for untested machines: day-panel tick, update check, widget settings, tile
labels: state-machine, test

Machines: day panel tick (review §4 M16), update check (M13), widgets and tile (M11).

Problem: these machines work and are simple, but their transitions have no tests.
- Day panel: the Next/Past/Tonight tick (`ui/daydetail/DayDetailViewModel.kt:46-53,186-217`). `DayDetailTodayTest` checks static marks only.
- Update check: `UpdateChecker.isNewerVersion` and the notify-once gate (`update/UpdateChecker.kt:66-79`, `update/UpdateCheckWorker.kt:24-51`). Only `UpdateSourceTest` exists.
- Widgets: which settings trigger a redraw (`widget/WidgetRefreshing.kt:32-59`).
- Quick tile: its contents (`quicktile/HebrewDateTileService.kt:35-72`).

Proposal: tests only, no behaviour change.
- Day panel: with a controllable clock and dispatcher, the boundary passing while resumed re-marks once; pause cancels the wait; resume after the boundary reloads once; a non-today date schedules nothing.
- `isNewerVersion`: `0.9.9` < `0.10.0`, equal, `-dev` suffixes, malformed tags.
- Update worker: posts once per version, retries next run when posting fails, skips non-GitHub sources.
- `widgetSettingsChanges`: each widget setting emits, an unrelated setting doesn't (and, after the refresh-keys draft, jitter doesn't).
- Tile: label and subtitle for a holiday, Rosh Chodesh and a plain day.

Review: specs/reviews/2026-12-16-state-machines.md §4 M11, M13, M16, §6.
