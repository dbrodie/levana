---
id: TASK-133.1
title: 'Zmanim methods engine: the five methods replacing Standard'
status: Done
assignee:
  - '@claude'
created_date: '2026-12-23T12:39:16Z'
updated_date: '2026-12-23T15:31:37Z'
field_updated_at:
  status: '2026-12-23T15:31:37.792Z'
  assignee: '2026-12-23T12:39:24.450Z'
  content: '2026-12-23T15:31:37.792Z'
labels:
  - zmanim
  - halacha
  - store-listing
dependencies: []
parent_task_id: TASK-133
priority: high
type: feature
ordinal: 151000
workflow_history:
  - at: '2026-12-23T12:39:16Z'
    status: To Do
  - at: '2026-12-23T12:39:24Z'
    from: To Do
    status: In Progress
  - at: '2026-12-23T15:04:18Z'
    checked: {ac: [1, 2, 3, 4, 5, 6]}
  - at: '2026-12-23T15:31:37Z'
    from: In Progress
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Implement the five zmanim methods of the parent task in the calculation layer, replacing the current "Standard" set. Read the parent task first; it is the specification. The evidence behind every row is in TASK-121's notes and the research reports under /tmp (/tmp/zmanim-presets-v3/REPORT.md, /tmp/preset2-fastend/REPORT.md, /tmp/preset3-itim/REPORT.md, /tmp/preset5-sephardi/REPORT.md, with their sources/ and tables/ directories).

Scope:
- A method model: for each method, which calculation fills each row (KosherJava 3.1.0 ready-made methods where they exist, our own building blocks — degree offsets, seasonal-minute offsets, custom day bounds — where they don't), and whether each row uses sea level or the city's bundled height (never GPS altitude).
- Rows with more than one time: GRA lines, Rabbeinu Tam lines, the stringent nightfall line (method 3), two misheyakir rows (method 5), a second fast end (methods 2 and 3).
- Rows that don't occur at the place and date are hidden as the parent says (no substitute time); the Chabad no-dawn case is a question for the coordinator.
- Fast times per method: start, one or two ends, Tisha B'Av and its eve card. FastTimes gains an optional second end, shown as an extra row on the fast card and the Tisha B'Av eve card; the fast notification keeps the first end only.
- End of Shabbat/Yom Tov (havdalah) per method, with the Rabbeinu Tam line where the method has one.
- The method is a stored preference with "Eretz Yisrael – Ashkenaz" as the value existing and new users get until subtask 2 adds the user-facing choice. Expose it in developer settings and in `scripts/dayinfo --set` so every method can be checked. Existing selectedZmanim (stored by row name) must keep working or be migrated.
- Tests pinned to the saved luach data: for each method, fixture times from the sources it was verified against (several cities, seasons and fast days), asserting every row within 60 s, and within the stated tolerance where the reports give a reason. Copy only the needed values into test resources and credit the sources in THIRD_PARTY_NOTICES as was done for the Ministry data (TASK-132).
- Update the Zmanim screen, day cards, widgets and notifications to the new rows; record the Roborazzi baselines that change.

Out of scope: the user-facing method choice, walkthrough and migration UI (subtask 2), the details page (subtask 3), Custom, chametz times (DRAFT-60), Yom Kippur as a fast (TASK-128).

Bring as questions to the coordinator, not guesses: any row the specification leaves unclear, any source row that misses by more than a minute, and any change to what existing users see beyond the method switch.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Every row of each of the five methods is computed as the parent task specifies, with sea level or the city's height per row
- [x] #2 Rows that don't occur at the place and date are hidden, as the parent specifies
- [x] #3 Fast cards and the Tisha B'Av eve card show a second end time where the method has one; the fast notification keeps the first
- [x] #4 The method is a stored preference defaulting to Eretz Yisrael – Ashkenaz, settable in developer settings and scripts/dayinfo
- [x] #5 Tests pin each method to its sources' saved times within 60 s (or a stated tolerance with its reason), and the sources are credited in THIRD_PARTY_NOTICES
- [x] #6 Build, unit tests, lint and Roborazzi verification pass; changed baselines recorded
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Model: `ZmanimMethod` enum (five methods, English/Hebrew names, DEFAULT = ERETZ_YISRAEL_ASHKENAZ) stored as DataStore string `zmanim_method`, unknown/unset reads as the default; `UserPreferences.zmanimMethod`; developer-settings picker; `scripts/dayinfo --set zmanimMethod=...` (enum via the existing reflection).
2. Engine (`data/ZmanimMethods.kt`): per method, a list of rows, each with one or more lines (`ZmanName` label + rounding, persisted selection keys, the calculation, sea level or a height). Sea-level calendar plus a height calendar (`setUseElevation(true)`): method 5 in Israel uses the place's height (the candle custom's height, else the bundled GeoNames height, never GPS) on every sunrise/sunset-based row; method 3 uses Jerusalem's custom height (786 m) for a second "Shkia (from height)" line, Rabbeinu Tam and the Tisha B'Av start. KosherJava 3.1.0 ready-made getters where they exist; seasonal-minute offsets (`getZmanisBasedOffset`), degree offsets and custom day bounds (`getSofZmanShma(start, end, true)`) otherwise. Polar-day guard on every degree time as today.
3. Hidden rows: `getZmanim` leaves out lines with no time (dawn and MGA when the angle doesn't occur; Chabad no-dawn = hidden, one rule, owner question pending). Fast with no start shows no "Fast begins" key time.
4. Fasts: `FastTimes` gains `secondEnd` (method 2: sunset+60 / +72; method 3 minor fasts 4.65° / 6.45°). Fast card and Erev Tisha B'Av card show "Fast ends" and a second end row; notification keeps `end`. Tisha B'Av start = the method's sunset.
5. Havdalah per method (`ShabbatInfo` / `ObservanceEnd` / widget), plus `havdalahRabbeinuTam` key time on the Shabbat/Yom Tov card in methods 1, 3, 5; daily Rabbeinu Tam row in 1, 3, 5 (coordinator Q2). Candles after nightfall use the method's Shabbat end; the plag floor stays GRA sea level.
6. Selection: per-line keys; existing keys keep meaning the same line in every method; new lines off by default; Chabad's single Shema/tefillah line answers to the MGA or GRA key (coordinator Q3). Settings → Halachic times lists the current method's lines.
7. Callers: Zmanim screen, day panel, widgets, notifications (Omer at the method's main weekday nightfall, one rule; owner question pending), agenda, tonight boundary = method's sunset row (Q5).
8. Tests: fixtures copied from the saved luach data (jewishluach.com, HaMefarsem/Luach Hatzibur fast lines, Itim LeBina, Moreshet Maran Chazon Yosef, OU/MyZmanim, Chabad.org) into app/src/test/resources/zmanim/, a test per method within 60 s or a stated tolerance; THIRD_PARTY_NOTICES credits. Update existing Standard tests to the methods.
9. Verify: full gate + verifyRoborazziDebug (record changed baselines, review renders); dayinfo --set zmanimMethod for each method in Jerusalem, Bnei Brak, Brooklyn, London, Manchester, Paris; notes with tested commit and evidence paths.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner decisions 2026-12-23: Chabad with no 16.9° dawn is hidden like every unsupported row; reminders use one generic nightfall function, 8.5° at sea level, independent of the method. Coordinator accepted Q2, Q3 and Q5 as proposed.

Implementation (TASK-133.1):
- Engine: `data/ZmanimMethodCalendar.kt` gives each method's lines (name, rounding, selection keys, calculation) on a sea-level calendar and a height calendar. The height is never `Location.elevation`. Method 5 in Israel uses the candle custom's height, else the bundled `placeHeight`. Method 3 uses Jerusalem's custom height (786 m) only for "Shkia (from height)", Rabbeinu Tam and the start of Tisha B'Av. `ZmanimRepository` takes a `method` parameter (default `ZmanimMethod.DEFAULT` = Eretz Yisrael – Ashkenaz) on getZmanim, getShabbatInfo, getCandleLighting(Instant), getObservanceStart/End and getFastTimes. Every caller passes `prefs.zmanimMethod`.
- Model: `domain/model/ZmanimMethod.kt`; DataStore key `zmanim_method` (an unknown value reads as the default); `UserPreferences.zmanimMethod`; a picker in developer settings; `scripts/dayinfo --set zmanimMethod=...`, with the method named in the report header (README updated).
- Hidden rows: a line with no time is left out everywhere: day panel, Zmanim screen, widgets, and "Fast begins" on fast cards.
- Fasts: `FastTimes.secondEnd`/`secondEndName` (method 2: sunset+60 then +72, also on Tisha B'Av; method 3 minor fasts: 4.65° then 6.45°; method 3 Tisha B'Av: 6.45° only). The fast and Erev Tisha B'Av cards show the second end. The fast notification keeps the first end. `DayCard` no longer cuts key times at two.
- Havdalah: each method's Shabbat/Yom Tov end, plus `ShabbatInfo.havdalahRabbeinuTamTime` in methods 1, 3 and 5, shown as "Havdalah (Rabbeinu Tam)" on the card. Candles lit after nightfall use the method's Shabbat end; the plag floor stays the GRA sea-level plag.
- Selection: per-line keys (`ZmanTime.keys`, `isSelectedIn`). Existing keys keep meaning the same line, new lines are off by default, and Chabad's Shema/tefillah lines answer to the MGA or GRA key. Settings → Halachic times lists the method's lines.
- Reminder nightfall: `ZmanimRepository.getReminderNightfall(date, location)` is 8.5° at sea level, independent of the method, with the polar guard (owner decision). Its users are `ReminderAlarmPlan`'s Omer evening reminder trigger and the Omer morning reminder's expiry. It is never printed as a time in a notification. `getTzaitTime`/`getTzaitInstant` were removed.
- Tests: `ZmanimMethodSourcesTest` pins each method to the saved luach data in `app/src/test/resources/zmanim/*.tsv` (969 rows; sources, dates and rounding in each header; credited in THIRD_PARTY_NOTICES.md and scripts/generate_third_party_notices.py). A source to the second must be within 60 s; a whole-minute source within 60 s of the interval its minute stands for. Worst rows: Ashkenaz – degrees 66 s (MyZmanim misheyakir in Manchester at midsummer, MyZmanim's 10.13° angle; a stated 70 s gap), Ashkenaz – 72 minutes 16 s (HaMefarsem Boro Park, Luach Hatzibur Lakewood), Eretz Yisrael – Ashkenaz 30 s (Itim LeBina Jerusalem, Bnei Brak), Chabad 0 s (Chabad.org Brooklyn, London, Jerusalem, Melbourne), Sephardi 40 s (Moreshet Maran Jerusalem, Tel Aviv, Haifa, Bnei Brak, New York, Los Angeles). There is no jewishluach.com fixture, since no copy of its times was saved. `ZmanimRepositoryTest` checks every method's rows against KosherJava's getters: heights, fasts, havdalah, Tisha B'Av (including nidcheh), hidden rows, chronological order, and that the GPS altitude is never used. Standard-era tests were ported to the methods.

Verification (all on the final tree):
- `:app:assembleDebug :app:testDebugUnitTest :app:lintDebug`: BUILD SUCCESSFUL; 1421 tests, 0 failed, 9 skipped. Log: /tmp/t1331/gate2.log.
- `:app:verifyRoborazziDebug`: passes after recording 66 changed baselines. The changes are the default method's times and labels ("Alot hashachar (90 min.)", Tzeit at 4.65°), the second fast end, the Rabbeinu Tam havdalah line, the developer-settings picker and Settings → Halachic times' method lines. Before/after renders: /tmp/t1331/renders/ (`<name>_before.png`, `<name>_after.png`). The DayPanel screenshot test now selects rows by key, as the view model does.
- dayinfo: every method in Jerusalem, Bnei Brak, Brooklyn, London, Manchester and Paris, 18–20 Dec 2026 (Shabbat, havdalah, 10 Tevet), plus Tisha B'Av nidcheh 5789 under Sephardi in Jerusalem and 17 Tammuz 5787 under Chabad in London. Output: /tmp/t1331/dayinfo/all.txt (batch: /tmp/t1331/dayinfo/batch.txt).
- Limitation: Roborazzi and dayinfo run on the JVM. No emulator was used: no widget-on-launcher or notification-delivery check, since the change is in calculation and display data.
- Open question for the owner, in the handover: under Sephardi outside Israel in winter at high latitude, Havdalah (Rabbeinu Tam) can be earlier than the 7.165° havdalah (London, 19 Dec 2026: 16:40 against 16:42).

Tested commit: 637fd5bf. The gate and Roborazzi ran on its tree except for one KDoc-only merge in PreferencesRepository.toggleSelectedZman, after which :app:compileDebugKotlin was re-run.

Owner decision 2026-12-23 (via the coordinator): a Rabbeinu Tam line is shown only when it is later than the main time it accompanies, otherwise hidden like every time we can't show well. Implemented in ZmanimMethodCalendar.ifLaterThan for: Havdalah (Rabbeinu Tam) against the method's havdalah (havdalahRabbeinuTam); the daily Tzeit hakochavim (Rabbeinu Tam) against the method's Tzeit; and a fast's second end against its first end, which doesn't happen with today's rules but is guarded. Cases it hides: Sephardi abroad, Shabbat 19 Dec 2026 in London and Manchester (72 seasonal minutes before 7.165°); Ashkenaz – degrees in London at midsummer (sunset + 72 before 8.5°). Tests in ZmanimRepositoryTest cover both, plus a year-wide check that every shown line is later than its main time. The handover file was removed: the coordinator recorded its other drafts in TASK-133.2/133.3, and this was its last section.

Re-verified after merging origin/master (TASK-136, TASK-57.38) and the Rabbeinu Tam rule. Tested commit: 57f99bdf.
- Gate: BUILD SUCCESSFUL, 1423 tests, 0 failed, 9 skipped (/tmp/t1331/gate4.log).
- verifyRoborazziDebug: passes; only settings_developer_{en_light,he_dark} were re-recorded on master's icon-free Settings rows (/tmp/t1331/roborazzi7.log).
- dayinfo, Sephardi, Shabbat 19 Dec 2026: London shows Havdalah 16:42 and Manchester 16:43, with no Rabbeinu Tam line; Brooklyn shows Havdalah 17:09 and Havdalah (Rabbeinu Tam) 17:27 (/tmp/t1331/dayinfo/rt.txt).
- specs/DESIGN.md: DayCard now shows every key time.

CI run 51368032988 passed on master (319f99475ac888c77f8b9fb747f97a66823e8258).
<!-- SECTION:NOTES:END -->
