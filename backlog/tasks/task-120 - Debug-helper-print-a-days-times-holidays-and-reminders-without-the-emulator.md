---
id: TASK-120
title: 'Debug helper: print a day''s times, holidays and reminders without the emulator'
status: Done
assignee:
  - '@claude'
created_date: '2026-12-20T21:26:18Z'
updated_date: '2026-12-20T21:52:27Z'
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
- [x] #1 One documented command prints a day's (or range's) dates, holidays, parasha, candle lighting/havdalah, fast times, Omer and halachic times, computed by the app's own code
- [x] #2 Location, Israel/Diaspora, candle offset and language are options, with sensible defaults
- [x] #3 Reminder plan output included, or the gap documented
- [x] #4 A unit test covers the tool's core; full gate passes; docs updated
- [x] #5 Driven by UserPreferences(): any field the calculations or reminders read can be set from the command line (--set field=value / --settings file); unknown or unsupported fields fail loudly; the header shows the settings (offset, Israel mode resolved, modern holidays, selectedZmanim, reminder settings, yahrzeit rules, 12/24-hour, language)
- [x] #6 Personal events optionally read from a file in the app's JSON export format, with their day-sheet entries and reminders
- [x] #7 Evidence and unit test include a changed candle offset (40 in Jerusalem) and HOURS_BEFORE reminder mode, showing the output changes correctly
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

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
**Implementation (commit a92401d3).** Built as the plan says. Files: `app/src/test/java/ninja/doskey/app/levana/tools/{DayInfoReport,DayInfoTool,DayInfoReportTest}.kt`, `scripts/dayinfo`, one word added to `app/build.gradle.kts` (the `levana.dayinfo` forwarded property), and `fastReminders()` extracted from `DailyNotificationWorker.handleFasts` (no change in behaviour) so the tool reuses the daily run's fast rule. Docs: README "Day info (debug helper)", android-debug SKILL.md and AGENTS.md Build & Test.

**What it reuses:** CalendarRepository.getDayInfo, ZmanimRepository (getShabbatInfo, getZmanim, getFastTimes), the day sheet's buildDayCards/buildTonight, PersonalEventRepository on an in-memory LevanaDatabase (EventSerializer.fromJson for the export file), planReminderAlarms, planPersonalEventAlarms, holidayReminders, fastReminders, and the notification text builders (candleLightingNotificationText, omerNotificationText, holidayNotificationText, fastNotificationText, personalEventNotificationText), clockTimeFormat, omerCardText, moladTimeText and string resources.
**Gaps:** each card is printed as one plain-text line built from its model, not the Compose layout (some UI-only wording is approximated, e.g. the Chol HaMoed title). Contact birthdays and device-calendar events aren't read (Contacts and Calendar providers). The device is assumed to be at the city, so device position and display city are the same. Holiday and fast notices are shown as "daily run" with no time, because the worker's run time isn't fixed.

**Verification (a92401d3):** `:app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug`: BUILD SUCCESSFUL, 1287 tests, 0 failures, 9 skipped (DayInfoTool is skipped without the property). DayInfoReportTest has 6 tests, all passing. No emulator needed. A run takes about 50 s.
Evidence: /Users/daniel/.paseo/evidence/task-120/ (a full report with its settings header per file).

**Compared with earlier app evidence:** TASK-111 (emulator, NY, Diaspora, morning 8:00) posted "Candle lighting at 6:53 PM · Candle lighting Saturday night 7:50 PM · Yom Tov ends Sunday 7:49 PM" and set no alarm on Saturday. The tool (`rosh-hashanah-ny-12h.txt`) gives the identical line: `8:00 AM candle lighting (for 2026-09-11): "Candle lighting" — Candle lighting at 6:53 PM · Candle lighting Saturday night 7:50 PM · Yom Tov ends Sunday 7:49 PM`. On Sat 2026-09-12 it plans no candle-lighting reminder, the same as the emulator.

**Offset and reminder mode (Jerusalem, Fri 2026-12-18, Shkia 16:38):** offset 18 gives candle lighting 16:20. `--offset 40` gives 15:58, and nothing else in the report changes (asserted in the test). MORNING mode fires at `08:00`. `--set candleLightingNotifyMode=HOURS_BEFORE --set candleLightingHoursBefore=3` fires at `13:20`. The text is the same in both: "Candle lighting at 16:20 · Shabbat ends 17:18".

Outputs (day sections; the settings header is in each file):
```
##### rosh-hashanah-ny.txt (Israel mode AUTO → Diaspora · candle offset 18.0 min · language en · 24-hour clock)
== Fri 2026-09-11 · 29 Elul 5786 · כ״ט אלול תשפ״ו ==
Cards:
  Shabbat (coming, erev) | Candle lighting 18:53
  Erev Rosh Hashanah [TORAH]
Times (day sheet):
  Netz hachama               06:32
  Shkia                      19:11
  Tzeit hakochavim           19:52
Tonight (after sunset): 1 Tishrei 5787 · Shabbat · Rosh Hashanah · Candle lighting, tomorrow 19:50
Reminders:
  08:00 candle lighting (for 2026-09-11): "Candle lighting" — Candle lighting at 18:53 · Candle lighting Saturday night 19:50 · Yom Tov ends Sunday 19:49
  daily run, holiday: "Holiday" — Today is Erev Rosh Hashanah
  daily run, holiday: "Holiday" — Rosh Hashanah begins tomorrow

== Sat 2026-09-12 · 1 Tishrei 5787 · א׳ תשרי תשפ״ז ==
Cards:
  Shabbat | Candle lighting 19:50
  Rosh Hashanah [TORAH] · Day 1 of 2
Times (day sheet):
  Netz hachama               06:33
  Shkia                      19:09
  Tzeit hakochavim           19:50
Tonight (after sunset): 2 Tishrei 5787 · Rosh Hashanah · Havdalah, tomorrow 19:49
Reminders:
  daily run, holiday: "Holiday" — Today is Rosh Hashanah
##### tisha-bav-2029-jerusalem.txt (Israel mode AUTO → Israel · candle offset 18.0 min · language en · 24-hour clock)
== Fri 2029-07-20 · 8 Av 5789 · ח׳ אב תשפ״ט ==
Cards:
  Shabbat (coming, erev) · Parashat Devarim · Shabbat Chazon | Candle lighting 19:25
Times (day sheet):
  Netz hachama               05:47
  Shkia                      19:43
  Tzeit hakochavim           20:24
Tonight (after sunset): 9 Av 5789 · Shabbat · Havdalah, tomorrow 20:23
Reminders:
  08:00 candle lighting (for 2029-07-20): "Candle lighting" — Candle lighting at 19:25 · Shabbat ends 20:23

== Sat 2029-07-21 · 9 Av 5789 · ט׳ אב תשפ״ט ==
Cards:
  Shabbat · Parashat Devarim · Shabbat Chazon | Havdalah 20:23
Times (day sheet):
  Netz hachama               05:47
  Shkia                      19:42
  Tzeit hakochavim           20:23
Tonight (after sunset): 10 Av 5789 · Tisha B'Av
Reminders:
  daily run, fast: "Fast day" — Tisha B'Av · Begins 19:42 · Ends 20:22

== Sun 2029-07-22 · 10 Av 5789 · י׳ אב תשפ״ט ==
Cards:
  Tisha B'Av [FAST]
Fast: begins 19:42 (previous evening) · ends 20:22
Times (day sheet):
  Netz hachama               05:48
  Shkia                      19:42
  Tzeit hakochavim           20:22
Tonight (after sunset): 11 Av 5789
Reminders: (none with these settings)
##### chanukah-rc-shabbat-2026-jerusalem.txt (Israel mode AUTO → Israel · candle offset 18.0 min · language en · 24-hour clock · 2 personal events)
== Thu 2026-12-10 · 30 Kislev 5787 · ל׳ כסלו תשפ״ז ==
Cards:
  Chanukah [RABBINIC] · Day 6 of 8
  Rosh Chodesh Tevet [MINOR] · Day 1 of 2
Times (day sheet):
  Netz hachama               06:28
  Shkia                      16:35
  Tzeit hakochavim           17:15
Tonight (after sunset): 1 Tevet 5787 · Rosh Chodesh Tevet · Chanukah, night 7 · Candle lighting, tomorrow 16:17
Reminders:
  daily run, holiday: "Holiday" — Today is Chanukah

== Fri 2026-12-11 · 1 Tevet 5787 · א׳ טבת תשפ״ז ==
Cards:
  Shabbat (coming, erev) · Parashat Miketz | Candle lighting 16:17
  Chanukah [RABBINIC] · Day 7 of 8
  Rosh Chodesh Tevet [MINOR] · Day 2 of 2
Times (day sheet):
  Netz hachama               06:28
  Shkia                      16:35
  Tzeit hakochavim           17:15
Tonight (after sunset): 2 Tevet 5787 · Shabbat · Chanukah, night 8 · Havdalah, tomorrow 17:15
Personal events:
  Sarah's birthday
Reminders:
  08:00 candle lighting (for 2026-12-11): "Candle lighting" — Candle lighting at 16:17 · Shabbat ends 17:15
  09:00 personal event (for 2026-12-11): "Personal event" — Today is Sarah's birthday
  20:00 personal event (for 2026-12-12): "Personal event" — Yahrzeit Avraham is tomorrow
  daily run, holiday: "Holiday" — Today is Chanukah
##### shabbat-chanukah-2026-12-12-jerusalem.txt (Israel mode AUTO → Israel · candle offset 18.0 min · language en · 24-hour clock)
== Sat 2026-12-12 · 2 Tevet 5787 · ב׳ טבת תשפ״ז ==
Cards:
  Shabbat · Parashat Miketz | Havdalah 17:15
  Chanukah [RABBINIC] · Day 8 of 8
Times (day sheet):
  Netz hachama               06:29
  Shkia                      16:36
  Tzeit hakochavim           17:15
Tonight (after sunset): 3 Tevet 5787
Reminders:
  daily run, holiday: "Holiday" — Today is Chanukah
##### omer-2027-05-hebrew-12h.txt (Israel mode AUTO → Israel · candle offset 18.0 min · language he · 12-hour clock)
== Sun 2027-05-09 · 2 Iyar 5787 · ב׳ אייר תשפ״ז ==
Cards:
  ספירת העומר: היום שבעה עשר יום, שהם שני שבועות ושלושה ימים בעומר
Times (day sheet):
  הנץ החמה                   ⁨5:47 לפנה״צ⁩
  שקיעה                      ⁨7:24 אחה״צ⁩
  צאת הכוכבים                ⁨8:04 אחה״צ⁩
Tonight (after sunset): ג׳ אייר תשפ״ז · היום שמונה עשר יום, שהם שני שבועות וארבעה ימים בעומר
Reminders:
  ⁨7:00 לפנה״צ⁩ Omer morning: "ספירת העומר" — היום י״ז בעומר (שני שבועות ו־3 ימים)
  ⁨8:04 אחה״צ⁩ Omer at tzait: "ספירת העומר" — הלילה י״ח בעומר (שני שבועות ו־4 ימים)

== Mon 2027-05-10 · 3 Iyar 5787 · ג׳ אייר תשפ״ז ==
Cards:
  ספירת העומר: היום שמונה עשר יום, שהם שני שבועות וארבעה ימים בעומר
Times (day sheet):
  הנץ החמה                   ⁨5:46 לפנה״צ⁩
  שקיעה                      ⁨7:25 אחה״צ⁩
  צאת הכוכבים                ⁨8:04 אחה״צ⁩
Tonight (after sunset): ד׳ אייר תשפ״ז · יום הזיכרון · היום תשעה עשר יום, שהם שני שבועות וחמישה ימים בעומר
Reminders:
  ⁨7:00 לפנה״צ⁩ Omer morning: "ספירת העומר" — היום י״ח בעומר (שני שבועות ו־4 ימים)
  ⁨8:04 אחה״צ⁩ Omer at tzait: "ספירת העומר" — הלילה י״ט בעומר (שני שבועות ו־5 ימים)
##### offset40-jerusalem.txt (Israel mode AUTO → Israel · candle offset 40.0 min · language en · 24-hour clock)
== Fri 2026-12-18 · 8 Tevet 5787 · ח׳ טבת תשפ״ז ==
Cards:
  Shabbat (coming, erev) · Parashat Vayigash | Candle lighting 15:58
Times (day sheet):
  Netz hachama               06:33
  Shkia                      16:38
  Tzeit hakochavim           17:17
Tonight (after sunset): 9 Tevet 5787 · Shabbat · Havdalah, tomorrow 17:18
Reminders:
  08:00 candle lighting (for 2026-12-18): "Candle lighting" — Candle lighting at 15:58 · Shabbat ends 17:18
##### hours-before-jerusalem.txt (Israel mode AUTO → Israel · candle offset 18.0 min · language en · 24-hour clock)
== Fri 2026-12-18 · 8 Tevet 5787 · ח׳ טבת תשפ״ז ==
Cards:
  Shabbat (coming, erev) · Parashat Vayigash | Candle lighting 16:20
Times (day sheet):
  Netz hachama               06:33
  Shkia                      16:38
  Tzeit hakochavim           17:17
Tonight (after sunset): 9 Tevet 5787 · Shabbat · Havdalah, tomorrow 17:18
Reminders:
  13:20 candle lighting (for 2026-12-18): "Candle lighting" — Candle lighting at 16:20 · Shabbat ends 17:18
```
Note: 2026-12-11 is the Friday (Chanukah day 7, Rosh Chodesh Tevet day 2, erev Shabbat). Shabbat + Chanukah day 8 is 2026-12-12, which is included too. The 2026-12-10/11 run includes events.json (a yahrzeit with a reminder 1 day before at 20:00, and a birthday). An unknown `--set` field fails with the list of fields.
Discoveries are in backlog/handover/TASK-120.md (Tisha B'Av nidcheh notices on Shabbat / havdalah; contact birthdays not covered).

CI run 50684036597 passed on master (69b6c25535a3c1448758f11f9d15be293786cefb).
<!-- SECTION:NOTES:END -->
