---
id: TASK-138
title: >-
  Holiday theme ignores the Israel mode: resolved calendar context has no single
  source
status: Done
assignee:
  - '@claude'
created_date: '2026-12-23T12:56:05Z'
updated_date: '2026-12-23T19:01:24Z'
field_updated_at:
  status: '2026-12-23T19:01:24.618Z'
  assignee: '2026-12-23T18:25:03.103Z'
  content: '2026-12-23T19:01:24.618Z'
labels:
  - architecture
  - holidays
  - theme
dependencies: []
workflow_history:
  - at: '2026-12-23T17:52:57Z'
    status: To Do
  - at: '2026-12-23T18:25:03Z'
    from: To Do
    status: In Progress
  - at: '2026-12-23T18:46:46Z'
    checked: {ac: [1, 2, 3]}
  - at: '2026-12-23T19:01:24Z'
    from: In Progress
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Origin: TASK-121 halachic review, Astra finding 12 (Low) — /tmp/task-121-reviews/astra/REPORT.md. Owner (2026-12-23): a draft; it looks like an architecture bug about where state is kept.

The holiday theme builds its own calendar without the user's Israel/Diaspora mode: ui/theme/HolidayTheme.kt creates JewishCalendar(date) with the default (Diaspora), even for a user in Israel. Festival colours can therefore stay on for the Diaspora's extra day in Israel (e.g. 2026-04-09, 2026-05-23, 2026-10-04 per the review). Core holiday dates and cards are unaffected because CalendarRepository passes the mode.

The wider problem: the resolved Israel mode (and similar resolved state: location, method) is not available from one place, so a component that needs a JewishCalendar can construct one itself and silently miss the setting. Proposal: one source for the resolved calendar context (Israel mode, location, zmanim method) that every consumer uses (theme, widgets, notifications, screens), and no direct JewishCalendar construction outside it; fix HolidayTheme through it. Related: the cleanup draft for a single calculation place (from the same review).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 HolidayTheme uses the user's Israel/Diaspora mode: no festival colours on the Diaspora's extra day in Israel (2026-04-09, 2026-05-23, 2026-10-04 checked)
- [x] #2 One source provides the resolved calendar context (Israel mode, location, zmanim method); HolidayTheme and any other consumer found building its own JewishCalendar use it
- [x] #3 A test fails if a component constructs JewishCalendar outside that source (or the remaining direct constructions are listed and justified in the notes)
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Design: the single source is domain/model/CalendarContext.kt.

1. CalendarContext (data class): the resolved context a calculation reads from the settings: israelMode (inIsrael derived from it), showModernIsraeliHolidays, the zmanim method, candle lighting, and the location. It is built from UserPreferences in one place, through two lenses:
   - prefs.deviceCalendar: at the device position (prefs.currentLocation, the same value as DeviceNow.position). Used for dates, the theme, widgets, the quick tile, and notifications.
   - prefs.displayCalendar: at the selected city (displayCity). Used for the Zmanim screen, the day panel and the agenda.
   Its jewishCalendar(date) gives a KosherJava JewishCalendar set to the mode.
2. HebrewCalendar (object, same file): the only place a JewishCalendar is constructed. It takes inIsrael and useModernHolidays explicitly, with no defaults. CalendarContext, CalendarRepository and ZmanimRepository build through it. A date-only consumer (one that needs no holiday, parsha or Omer) uses KosherJava's JewishDate, which has no Israel mode, as most of the app already does.
3. UserPreferences.isInIsrael is removed. It was a second stored copy of israelMode that a copy(israelMode = ...) leaves stale, and many tests set it against israelMode. The resolved inIsrael now exists only on CalendarContext. Settings and the walkthrough keep reading israelMode, the setting itself.
4. Consumers read the context:
   - HolidayTheme: activeHolidayTheme resolves through prefs.deviceCalendar.jewishCalendar(date). This is the bug fix.
   - HebrewDateTileService: its holiday subtitle uses the mode and the modern-holidays setting.
   - DynamicIconManager: JewishDate, since it needs only the day of the month.
   - OmerCountText: HebrewCalendar with an explicit mode, since only the Omer day is read, which is the same in Israel and the Diaspora.
   - The view models, AgendaRepository, the widget snapshots, ReminderAlarmPlan and DailyNotificationWorker: take inIsrael, method, location and candle lighting from one context instead of picking fields of prefs, device and displayCity separately.
5. The refresh keys are the context. WidgetSettings, AlarmSettings and DailyCategory.settings list the parts of the context they depend on. This fixes a gap found while surveying: none of them included the zmanim method (TASK-133), so changing the method refreshed neither the widgets, nor the reminder alarms (candle lighting after nightfall and havdalah follow the method), nor the fast and holiday notices.
6. Guard: CalendarContextSourceTest scans app/src/main for (a) a JewishCalendar constructor call, and (b) a read of the zmanim method from the preferences (.zmanimMethod), outside an allowlist. Each allowlist entry carries a reason, and an entry that no longer matches fails, so the list can't go stale. Allowed:
   - CalendarContext.kt.
   - WalkthroughIllustrations: fixed sample dates in Israel, owned by TASK-57.20 in parallel; handover note.
   - For the method only: settings, the walkthrough and PreferencesRepository, which edit the setting itself.
7. Tests: the tests that set isInIsrael move to israelMode. New tests: HolidayTheme on 2026-04-09, 2026-05-23 and 2026-10-04 in Israel (no theme) and in the Diaspora (Pesach, Shavuot, Shemini Atzeret theme); the refresh keys change on a method change; the guard.
8. Verification: the full gate plus :app:verifyRoborazziDebug, and scripts/dayinfo --render for the three dates with --israel and --diaspora.

Out of scope (handover for DRAFT-76): the repository APIs keep their primitive parameters and their inIsrael = false / method defaults, which tests rely on. Taking CalendarContext in the calculation layer is DRAFT-76's call.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner (2026-12-23): promoted and to be done. The whole-code review stays in DRAFT-76; this task fixes the theme bug and introduces the single source. Starts after TASK-133.2 merges, since the resolved context includes the zmanim method.

Implementation (commit e1baad62), task agent 2026-12-23:

Design, as planned:
- domain/model/CalendarContext.kt is the single source. CalendarContext holds the Israel mode, modern holidays, zmanim method, candle lighting and location. It is built from the preferences only via prefs.deviceCalendar or prefs.deviceCalendar(device) (the device position) or prefs.displayCalendar (the selected city).
- HebrewCalendar.of(...) is the only JewishCalendar constructor, with the mode and modern-holidays setting explicit; CalendarContext.jewishCalendar(date) gives one under the context.
- UserPreferences.isInIsrael is removed, so the resolved inIsrael exists only on CalendarContext.

Consumers routed:
- HolidayTheme: the bug fix.
- HebrewDateTileService: the holiday subtitle now follows the mode and the modern-holidays setting, as the calendar does.
- DynamicIconManager: now JewishDate.
- OmerCountText: HebrewCalendar.
- CalendarRepository and ZmanimRepository: via HebrewCalendar. getFastTimes passes inIsrael = false, since fasts are the same in both modes; molad now gets the caller's mode.
- Calendar, day panel, Zmanim, method details and date picker view models; AgendaRepository; the Today, Month and Zmanim widget snapshots and WidgetZmanim; ReminderAlarmPlan; DailyNotificationWorker (fastReminders now takes a CalendarContext); withEveningTimes takes a CalendarContext.

Found and fixed while routing: the zmanim method (TASK-133) was missing from all three refresh keys, WidgetSettings, AlarmSettings and DailyCategory.settings. A method change therefore didn't redraw the widgets, re-plan the reminder alarms (candle lighting at nightfall and havdalah follow the method), or refresh the holiday and fast notices. All three keys are now built from the device context. As a result, HOLIDAYS also refreshes on a device-position change, because its "tonight" start is the position's sunset. The refresh is quiet, since NotificationDeliveryLog posts each step once. DailyCategorySettingsTest was updated to match.

Constructions and mode reads that stay, with reasons:
- ui/walkthrough/WalkthroughIllustrations.kt: JewishCalendar(date) for fixed sample dates, the Oct–Nov 2026 Shabbatot, whose date text and parasha are the same in both modes. The file is owned by TASK-57.20, which runs in parallel. It is the guard's one listed exception; the handover has a draft to route it.
- CandleLightingCustoms.isInIsrael and ZmanimMethodCalendar.inIsrael: geographic, whether the place is in Israel, not the calendar mode.
- IsraelMode.forZone: preselection and migrations only, unchanged.
- ui/settings and ui/walkthrough read and write israelMode and zmanimMethod as the settings they edit.

Guard: CalendarContextSourceTest scans app/src/main with comments and strings removed. It fails on:
(1) JewishCalendar( outside CalendarContext.kt and the walkthrough exception;
(2) setInIsrael(, setUseModernHolidays( or .inIsrael = outside CalendarContext.kt;
(3) .israelMode or .zmanimMethod outside ui/settings and ui/walkthrough.
An allowed file that stops matching also fails. A probe file with a JewishCalendar(...) call and a .zmanimMethod read made 2 of its 4 tests fail; the probe was then removed.

Verification:
- Full gate at e1baad62, run from the worktree with the daemon registry flag: :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug → BUILD SUCCESSFUL. 1484 tests, 0 failures, 0 errors, 9 skipped; lint clean; Roborazzi 296/296 unchanged (recorded 0, changed 0).
- New tests:
  - WidgetThemeTest: the three dates in Israel give no theme and in the Diaspora give PESACH, SHAVUOT and SHMINI_ATZERET; the day before has the theme in both modes. WidgetSettings changes on the method and on the mode.
  - AlarmSettingsTest.theZmanimMethodIsAnAlarmSetting.
  - DailyCategorySettingsTest: a method change refreshes HOLIDAYS and FASTS.
  - CalendarContextSourceTest.
- scripts/dayinfo --batch /tmp/task-138-dayinfo/batch.txt (Jerusalem, --israel versus --diaspora, --render month,widgets). Report: /tmp/task-138-dayinfo/report.txt; PNGs in /tmp/task-138-dayinfo/<date>-<mode>/.
  - Text: in Israel, 2026-04-09 shows only the Omer, 2026-05-23 shows Shabbat Nasso, and 2026-10-04 is an ordinary day. In the Diaspora they show Pesach day 8 of 8, Shavuot day 2 of 2 and Simchat Torah.
  - Renders: Israel uses the neutral scheme on all three dates (grey selection ring and today cell). The Diaspora shows the Pesach blue accent on the month screen, and the Shavuot green and Shemini Atzeret purple on the Month widget's today cell and labels.

Limitations:
- The quick tile change was checked by compile and review only. There is no tile test, and TileService needs a device.
- No emulator was used: the change is JVM-visible apart from the tile.

Store listing: none. The theme and tile change only on the three Diaspora-only days, and only for Israel users.

Handover: backlog/handover/TASK-138.md, with four inputs for DRAFT-76 (repository defaults, literal Diaspora flags, buildDayCards' separate mode, two modern-holiday defaults) and one draft (route the walkthrough illustrations after TASK-57.20).

Rebased on origin/master 419deeb7 (after TASK-139, 3ba536dd), 2026-12-23. The commits are now ef4a5d9f (fix) and 0f1c585e (docs); e1baad62 above is the pre-rebase hash.
- Conflicts: MonthWidgetSnapshotsTest.kt and TodayWidgetSnapshotsTest.kt, both in the New York prefs. Resolved by keeping master's Location without elevation and this task's israelMode = IsraelMode.DIASPORA.
- No other Location call site passes an elevation: main and tests compile, and the only remaining .elevation is KosherJava's GeoLocation.elevation in ZmanimRepositoryTest.
- Full gate at ef4a5d9f with the daemon registry flag (:app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug): BUILD SUCCESSFUL. 1484 tests, 0 failures, 0 errors, 9 skipped; CalendarContextSourceTest 4/4 and WidgetThemeTest 4/4 pass; lint clean; Roborazzi 296/296 unchanged.
- The dayinfo renders from before the rebase still stand: the rebase changed no theme or calendar logic.

CI run 51411993659 passed on master (d5918cb1181ef09f97508987a350773587f954b0).
<!-- SECTION:NOTES:END -->
