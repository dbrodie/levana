---
id: TASK-120
title: 'Debug helper: print a day''s times, holidays and reminders without the emulator'
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-20T21:26:18Z'
updated_date: '2026-12-20T21:29:40Z'
labels:
  - tooling
  - testing
dependencies: []
priority: medium
ordinal: 133000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner request (2026-12-20): a small helper debug tool that shows what the app would show the user for a date or date range: candle lighting and havdalah, halachic times, holidays, parasha, fasts and so on. It's for debugging and testing without running the app in an emulator. Keep it simple.

**Requirements**
- **Reuse the app's real code** (ZmanimRepository, the calendar/holiday repository, the Agenda assembler, the reminder plan where practical) so the output is what the app computes, not a reimplementation. If a piece needs Android (Context, resources), use the same formatting rules or a thin adapter; note any gap.
- **One command** from the worktree root, for example `scripts/dayinfo 2026-09-12` or `./gradlew -Dorg.gradle.daemon.registry.base="$PWD/.gradle/daemon" :app:dayInfo --args="..."`. Use the lightest mechanism that works, such as a main function in the test source set run by a small JavaExec task or a wrapper script. Don't add a new Gradle module or restructure the build unless unavoidable (the owner doesn't want build tinkering).
- **Inputs:** a date or date range; a location (a bundled city name, or lat/lon/elevation/time zone); Israel/Diaspora; candle-lighting offset; optional English or Hebrew. Default to Jerusalem, Israel mode, today, and the app's default settings.
- **Output per day, plain text:**
  - Gregorian and Hebrew date;
  - holidays and observances (Rosh Chodesh, fasts with start and end, Omer count, Chanukah day, day n of m);
  - parasha;
  - candle lighting and havdalah (including mid-run Yom Tov lighting);
  - the halachic times the day sheet shows (default selection; a flag for all);
  - what reminders would be scheduled and their text, if the reminder plan can be called without Android.
- **Docs:** a short README section, and a line in the android-debug skill's SKILL.md and AGENTS.md (Build & Test) saying when to use it.
- **A unit test** that runs the tool's core for a known date and checks a few values, so it can't rot silently.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 One documented command prints a day's (or range's) dates, holidays, parasha, candle lighting/havdalah, fast times, Omer and halachic times, computed by the app's own code
- [ ] #2 Location, Israel/Diaspora, candle offset and language are options, with sensible defaults
- [ ] #3 Reminder plan output included, or the gap documented
- [ ] #4 A unit test covers the tool's core; full gate passes; docs updated
- [ ] #5 Driven by UserPreferences(): any field the calculations or reminders read can be set from the command line (--set field=value / --settings file); unknown or unsupported fields fail loudly; the header shows the settings (offset, Israel mode resolved, modern holidays, selectedZmanim, reminder settings, yahrzeit rules, 12/24-hour, language)
- [ ] #6 Personal events optionally read from a file in the app's JSON export format, with their day-sheet entries and reminders
- [ ] #7 Evidence and unit test include a changed candle offset (40 in Jerusalem) and HOURS_BEFORE reminder mode, showing the output changes correctly
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
**Mechanism (no new module, no new Gradle task).** The tool is a Robolectric test in the test source set, so it gets a real Context, the app's string resources, bundled cities (assets), an in-memory Room database and the app's notification text builders, all with no emulator.
- `app/src/test/.../tools/DayInfoReport.kt`: the core. It parses the options, builds `UserPreferences` and renders the report with the app's code: `CalendarRepository.getDayInfo`, `ZmanimRepository` (getShabbatInfo, getZmanim, getFastTimes), `buildDayCards`/`buildTonight` (the day sheet's card decisions), `PersonalEventRepository` on an in-memory `LevanaDatabase`, and for reminders `planReminderAlarms`, `planPersonalEventAlarms`, `holidayReminders` and the daily worker's fast rule, with the texts from `NotificationTexts.kt` (candle lighting with later lightings, Omer, holiday, fast, personal event).
- `app/src/test/.../tools/DayInfoTool.kt`: a test that is skipped unless the system property `levana.dayinfo` names an args file. It writes the report to `app/build/dayinfo/report.txt`.
- `build.gradle.kts`: add `levana.dayinfo` to the existing list of Gradle properties forwarded to unit tests (one word, the same as the levana.audit.* keys).
- `scripts/dayinfo`: writes its arguments one per line to `app/build/dayinfo/args.txt`, loads `.env`, then runs `./gradlew -Dorg.gradle.daemon.registry.base=$PWD/.gradle/daemon -q :app:testDebugUnitTest --tests '*.tools.DayInfoTool' --rerun -Plevana.dayinfo=<args file>` and prints the report. `--rerun` is needed because the property value (a path) doesn't change between runs.

**Command:** `scripts/dayinfo [FROM [TO]] [--city NAME | --location lat,lon,elev,zone] [--israel|--diaspora] [--lang en|he] [--clock 12|24] [--all-zmanim] [--events FILE.json] [--set field=value ...] [--settings FILE]`.

**Settings (owner requirement via coordinator):** start from `UserPreferences()`. `--set field=value` (and `--settings` with one field=value per line) sets any field generically by reflection on the data class: Boolean, Int, Long, Double, String, enums, LocalDate, Set<String>/Set<Long> (comma-separated), Location (lat,lon,elev,zone[,name]), `null` for nullable fields, and nested data classes by dotted path (`yahrzeitRules.leapYearAdar=ADAR_I`). An unknown field or an unsupported type fails with an error listing the fields, so a new field either works or fails loudly. `isInIsrael` is resolved from `israelMode` against the location's zone the way the device does (`resolveIsInIsrael`), unless it is set explicitly. The header prints every setting, with the changed ones marked.

**Reminders:** for each day, plan at that day's midnight (device = the city, its zone), with lookahead 0, and list the alarms that fire on that day with their notification text; holiday and fast notices from the daily run's rules. Contact birthdays come from the Contacts provider, which isn't in the export file, so they're a documented gap. Personal events come from `--events` in the app's JSON export format.

**Output:** plain text per day: Gregorian and Hebrew dates, the day sheet's cards (Shabbat/parasha/special Shabbat/molad, holidays with day n of m, Rosh Chodesh month, Omer count text, candle lighting/havdalah key times), fast start and end, the day sheet's times (selectedZmanim, or all of them with --all-zmanim), the Tonight card (Chanukah night, next day), personal events, reminders.

**Test:** `DayInfoReportTest` runs the core on fixed dates: offset 18 vs 40 in Jerusalem, HOURS_BEFORE vs MORNING, Rosh Hashanah from Shabbat lighting, and the generic setter's error for an unknown field.
<!-- SECTION:PLAN:END -->
