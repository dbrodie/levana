---
id: TASK-130
title: Migrate to the newest KosherJava release
status: Done
assignee:
  - '@claude'
created_date: '2026-12-21T21:32:41Z'
updated_date: '2026-12-22T12:09:32Z'
labels:
  - dependencies
  - zmanim
  - halacha
dependencies: []
priority: high
ordinal: 147000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner request (2026-12-21): move Levana from KosherJava 2.5.0 to the newest KosherJava release.

Scope:
- Find the newest release (Maven Central / GitHub releases of KosherJava/zmanim) and read its changelog and the API changes between 2.5.0 and it (renamed or removed classes and methods, e.g. changes around ComplexZmanimCalendar/ZmanimCalendar, elevation handling, new methods, deprecations, behaviour changes in existing methods).
- Update the dependency and every call site (ZmanimRepository, CalendarRepository, HolidayMapper, candle-lighting code, Omer, notifications, widgets, dayinfo tools, tests).
- **Behaviour must not change silently.** Where the new version computes a different time or holiday result for the same call, or a method's meaning changed, do not pick an answer: list it as an owner question with the evidence (dates, cities, old vs new value, the KosherJava commit or changelog entry). Prove 'no change' with a before/after comparison of dayinfo output (e.g. a year of --all-zmanim --all-reminders for Jerusalem, New York, London and one southern-hemisphere city) and the existing tests.
- Note new capabilities relevant to open work: the zmanim presets (finding 8 of TASK-121), negative elevation (DRAFT-47), Ta'anit Bechorot, chametz times, Shemini Atzeret/Simchat Torah in Israel, rounding.
- Check the licence (LGPL) and THIRD_PARTY_NOTICES, APK size and minSdk/desugaring compatibility.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The app builds against the newest KosherJava release; the gate and Roborazzi verification pass
- [x] #2 A before/after dayinfo comparison over a year for several cities shows no unexplained difference; every difference is listed as an owner question with evidence
- [x] #3 API renames, removals and deprecations are handled; no deprecated KosherJava call remains without a recorded reason
- [x] #4 THIRD_PARTY_NOTICES and the specs name the new version; new capabilities relevant to open work are listed in the notes
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Version: newest release is 3.1.0 (Maven Central + GitHub release, 2026-11-02). GitHub master is 30 commits ahead (unreleased: Purim Meshulash, fast Hebrew-date algorithm, Android<12 Duration fix, formatter fixes) - not used without owner approval.
2. Baseline before any code change: scripts/dayinfo --batch, 2026-09-01..2027-09-30, --all-zmanim --all-reminders --seconds for Jerusalem (Israel), New York, London, Johannesburg, Bnei Brak (Israel), Manchester UK (Diaspora), plus Tromso and Reykjavik (polar, since 3.1.0 changes polar handling) and Jerusalem at 754 m -> /tmp/TASK-130/before/.
3. Bump gradle/libs.versions.toml kosherjava 2.5.0 -> 3.1.0 and migrate every call site to the 3.x API: ComplexZmanimCalendar -> ComprehensiveZmanimCalendar, Date -> Instant, TimeZone -> ZoneId, GregorianCalendar -> LocalDate, Parsha -> Parshah, renamed zmanim getters (getAlosHashachar -> getAlos16Point1Degrees, getTzais -> getTzaisGeonim8Point5Degrees, getSofZmanShmaMGA -> ...72Minutes, getMinchaGedola -> ...GRA, getChatzos -> getChatzosHayom, getSolarMidnight -> ?), removed JewishDate Gregorian getters / forward() / Calendar constructors. Keep each call's meaning; no deprecated call without a recorded reason.
4. Where 3.x changed a default that changes results (e.g. per-day apparent solar radius, astronomical chatzos settings, chatzos halayla), first keep 2.5.0 results with the library's own switches if they exist, and measure the new defaults separately; every difference goes to the owner as a question, not decided here.
5. Independent JVM check of JewishCalendar results (yomTovIndex, isAssurBemelacha, isYomTovAssurBemelacha, isErevYomTov(Sheni), isRoshChodesh, isShabbosMevorchim, dayOfOmer, parshah, specialShabbos, molad) 2.5.0 vs 3.1.0 over many Hebrew years, Israel and Diaspora.
6. After: rerun the same dayinfo batch -> /tmp/TASK-130/after/, diff, explain every difference by a changelog entry/commit.
7. Licence (still LGPL-2.1), THIRD_PARTY_NOTICES (regenerate), specs version mentions, APK size before/after, minSdk 34 / Java 11 bytecode / desugaring compatibility.
8. Gate: assembleDebug testDebugUnitTest lintDebug + verifyRoborazziDebug. Any screenshot or result change -> stop and ask.
9. Notes: new capabilities relevant to open work (TASK-121 finding 8 presets, DRAFT-47 negative elevation, Ta'anit Bechorot, chametz times, Shemini Atzeret/Simchat Torah in Israel, Purim Meshulash, rounding). Discoveries -> backlog/handover/TASK-130.md.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
## Version
- **3.1.0**: newest release on Maven Central and GitHub (2026-11-02), LGPL-2.1 as before, Java 11 bytecode (`<release>11`), no runtime dependencies. Uses `java.time` natively; minSdk 34 has it, so no core-library desugaring is needed. GitHub master (b51b3b54, 2026-12-21) is 30 commits ahead and unreleased (Purim Meshulash, fast Hebrew-date algorithm, Android<12 fix, formatter fixes). **Not used**; it comes with KosherJava's next release (owner, 2026-12-22).

## What changed in code
- `libs.versions.toml` 2.5.0 → 3.1.0. Every call site moved to the 3.x API: `ComplexZmanimCalendar` → `ComprehensiveZmanimCalendar`; `Date` → `Instant`; `TimeZone` → `ZoneId`; `GregorianCalendar` → `LocalDate` (`setLocalDate`, `JewishDate(LocalDate)`, `JewishCalendar(LocalDate)`, `.localDate`, the molad's `.localDate.dayOfWeek`); `Parsha` → `Parshah`, `formatParsha` → `formatParshah`, `formatSpecialParsha` → `formatSpecialParshah`, `transliteratedParshiosList` → `transliteratedParshiyosList`. The 71 Parshah constants have the same names and order (javap).
- Renamed zmanim getters, same zmanim (3.0.0 changelog): `getAlosHashachar` → `getAlos16Point1Degrees`, `getTzais` → `getTzaisGeonim8Point5Degrees`, `getSofZmanShmaMGA`/`getSofZmanTfilaMGA` → `...72Minutes`, `getChatzos` → `getChatzosHayom` (astronomical by default, as in 2.5.0), `getMinchaGedola`/`getMinchaKetana`/`getPlagHamincha` → `...GRA`, `getSolarMidnight` (CZC, the midpoint of two noons) → `getChatzosHalayla` (= `getSolarMidnight`, the lower transit; within 0.1 s of the midpoint of 3.1.0's noons).
- `ZmanimRepository.createCalendar` sets `astronomicalCalculator.isUseApparentSolarRadius = USE_APPARENT_SOLAR_RADIUS`, which is `false`. That keeps 2.5.0's fixed 16′ solar radius (owner question Q2, still open). `ZmanimRepository.USE_APPARENT_SOLAR_RADIUS` is the only place the choice is made: the test oracles that build KosherJava calendars directly (ZmanimRepositoryTest, HolyDayTransitionsTest, VerifyHolyDayTransitionsTest, ZmanimHighLatitudeTest, PostMidnightCandleLightingTest) read the same constant. Following KosherJava's default later is a one-line change.
- Tests that read an alarm back from AlarmManager (millisecond triggers) now compare against the expected instant truncated to milliseconds, because 3.x instants carry nanoseconds. Production is unaffected: alarm identity is the data URI (action + date), and `ZmanClock.encode`/`decode` round-trip nanoseconds.
- No deprecated KosherJava method is called: none of the 3.1.0 `@Deprecated` methods (various plag/alos/tzais opinions, `getSunrise/SunsetSolarDipFromOffset`, `SunTimesCalculator`) is used.
- THIRD_PARTY_NOTICES regenerated (only the version changes); ARCHITECTURE_SPEC names 3.1.0; two stale comments updated (`getMoladAsInstant`, PostMidnight test header).

## Verification (code tested: commit 04862270; artifacts in /tmp/TASK-130/)
- Gate `assembleDebug testDebugUnitTest lintDebug` plus `verifyRoborazziDebug` on 04862270: **passes** (1383 tests, 0 failed, 9 skipped; lint clean; Roborazzi verify clean). Log: /tmp/TASK-130/gate-final2.log.
  - The run before that, on the same commit (/tmp/TASK-130/gate-final.log), failed one test: `EventsFileIoTest.repositoryStreamsOnItsIoDispatcher`, which expected `file-io` and got `file-io @coroutine#96703`. The thread had kotlinx-coroutines' debug-mode name while a coroutine was still on it. That test and its code are unchanged on this branch and nothing in them uses KosherJava, so it is a timing race; it passed on the re-run. It may come back; it is not in the handover file.
- Roborazzi baselines re-recorded after the owner accepted Q1: AppShellScreenshotTest.zmanimFromDeepLink[EN_LIGHT, HE_DARK] and FoldableScreenshotTest.zmanim[FOLD8_COVER, INNER_PORTRAIT, INNER_LANDSCAPE, ULTRA_INNER_PORTRAIT]. In each, the only change is Chatzot hayom 11:23 → 11:24 AM (Jerusalem); all 6 compare images checked (/tmp/TASK-130/roborazzi/*_compare.png). The recording changed exactly those 6 files and removed none.
- dayinfo, 2026-09-01..2027-09-30, `--all-zmanim --all-reminders`, with and without `--seconds`: Jerusalem (Israel), New York, London, Johannesburg, Bnei Brak (Israel), Manchester UK, Tromsø, Reykjavik, and Jerusalem at 754 m. Batch: /tmp/TASK-130/batch.txt. Outputs: before/ (base 94b2f6b3), after-defaults/ (3.1.0 defaults), after-compat/ (this commit). Analyzer: /tmp/TASK-130/tools/analyze.py; results in analysis-seconds.txt and analysis-display.txt in each folder.
  - **This commit vs 2.5.0:** sunrise, sunset, candle lighting, havdalah, fast begin/end, Alot, Misheyakir, Tzeit, every reminder, every holiday, parasha, Omer, molad and Rosh Chodesh are identical to the second. What remains:
    1. Chatzot hayom and Chatzot halaylah move −11..+15 s every day in every city. The displayed minute changes on 31–62 days a year per city (Q1).
    2. Sof zman Shema/Tefillah, Mincha gedolah/ketanah and Plag sometimes show +1 s at seconds precision; **no displayed minute changes**. Cause: 2.5.0 truncated the sha'ah zmanit to whole milliseconds (`long`); 3.x uses `Duration` nanoseconds (3.0.0 changelog, "sha'os zmaniyos now return java.time.Duration"), a difference of ≤10 ms. No question.
    3. 5 polar-edge days where 2.5.0 showed "--:--" now have a time (Q3): London 2027-06-04 Alot 01:04; Tromsø 2027-04-14 Misheyakir 01:10, 2027-05-18 Netz 01:01 (Shkia stays --:--); Reykjavik 2027-04-15 Alot 01:50, 2027-08-03 Tzeit 01:23.
  - **3.1.0 defaults (no switch) vs 2.5.0:** additionally, sunrise and sunset move ±1.4 s (Jerusalem), ±2.3 s (London), −53..+21 s (Tromsø). Times built from them follow, including candle lighting (shown minute changes on 0–5 Fridays/erev days per city per year) (Q2).
- Solar harness (/tmp/TASK-130/harness/Sun2.java, Sun3.java, sun-compare.txt), 2026-09..2027-09 for 5 cities:
  - Noon: 2.5.0 NOAA vs 3.1.0 SPA (the high-accuracy reference KosherJava now ships) −13..+14 s; 3.1.0 NOAA vs SPA −2.8..+2.3 s. 3.1.0 is the more accurate.
  - Sunrise: 3.1.0 with the fixed radius = 2.5.0 to 0.00 s.
  - The 5 polar-edge zmanim also exist under 3.1.0's SPA and Meeus calculators, within 40 s of NOAA (edge-cases.txt).
- Hebrew-calendar harness (Heb2.java/Heb3.java, heb-diff.txt): every day 1840-01-01..2240-12-31, Israel and Diaspora. Compared: Hebrew y/m/d, yomTovIndex, isAssurBemelacha, isYomTovAssurBemelacha, isErevYomTov(Sheni), isRoshChodesh, isShabbosMevorchim, dayOfOmer, parshah, specialShabbos, dayOfChanukah, isTaanis, isCholHamoed, molad (date, h:m:chalakim), the HebrewDateFormatter strings Levana uses (date, month, parasha he/en, special parasha, Omer, day number) and formatHebrewNumber 1..9999. **Only difference: `isYomTov()` on 20 Nisan, false → true (802 days)**, the upstream fix 4e5abe6e "isYomTov() now returns true for 20 Nissan". Levana does not call `JewishCalendar.isYomTov()` (its `HebrewDay.isYomTov` comes from `isYomTovAssurBemelacha`), so nothing changes in the app.
- APK size (unsigned release, minified): 7,363,117 → 7,428,653 B (+65,536, +0.9%). Debug: the uncompressed contents grow 67 KB; the debug file grew 75.5 → 86.9 MB from packaging differences, not code. APKs: /tmp/TASK-130/apk-before, apk-after.

## Owner questions and decisions
- **Q1, Chatzot hayom / halaylah (changes a displayed time; no switch exists).** 3.x fixed a bug in the NOAA noon: 2.5.0 evaluated the equation of time at 0h UT instead of at noon (commit b93eea33, 2025-01-01, "NOAACalculator - Implement getUTCMidnight", which removed the `julianDay - 0.5` epoch; refined further in f073b0c2 / #266 and 99367378). Chatzot moves −11..+15 s, and the shown minute changes on about 31–62 days a year per city. Examples: Jerusalem 2026-09-02 12:39 → 12:38, London 2026-09-03 13:00 → 12:59; the 6 Roborazzi baselines show 11:23 → 11:24. Against the SPA reference the new value is within 3 s and the old one was off by up to 14 s. Keeping the old value would mean re-implementing 2.5.0's NOAA noon in Levana. **Owner decision (2026-12-22): accepted.** The new chatzot is taken, and the 6 baselines are re-recorded in 04862270.
- **Q2, solar radius (changes displayed times if the 3.x default is taken).** 3.0.0 "Use and Default to Using The sun's apparent angular semi-diameter for that day" (911d58ea, a84badf5). This commit keeps 2.5.0's fixed 16′ (`isUseApparentSolarRadius = false`), so nothing moves. With the default, sunrise and sunset and everything built on them move ±1–3 s at mid-latitudes, and up to about 50 s near the Arctic Circle. Shown minutes change for sunrise and sunset on 2–23 days a year per city, and for candle lighting on these days: none in Jerusalem, New York or Johannesburg; Bnei Brak 1 (Fri 2027-02-19, 17:09 → 17:10); London 1 (2027-06-11, 20:59 → 20:58); Manchester 2 (2027-05-07, 2027-07-23); Reykjavik 5; Tromsø 4 (/tmp/TASK-130/after-defaults/analysis-display.txt). Keep the fixed 16′ (as now) or follow KosherJava's new default? **Still open with the owner (2026-12-22).** Until the owner decides, the app keeps the fixed 16′, set only in `ZmanimRepository.USE_APPARENT_SOLAR_RADIUS`.
- **Q3, white-night edge zmanim (changes displayed times: a time instead of "--:--").** 3.1.0 "NOAACalculator, MeeusCalculator: Don't miss zmanim the sun only just reaches" (0bd78932) and "check solar midnight before reporting no event" (ac7b4fb5). On the last or first day the sun reaches a depression, 3.1.0 returns the crossing a few minutes from solar midnight where 2.5.0 returned none. SPA and Meeus agree within 40 s. Cases are the 5 above; the Reykjavik Tzeit case would also make nightfall-based items (havdalah, candles after Shabbat, Omer) available on such a day. There is no switch to restore the old behaviour. **Owner decision (2026-12-22): accepted.**

## New capabilities relevant to open work
- TASK-121 finding 8 (zmanim presets): KosherJava has no preset or opinion-set API in 3.1.0 (or on master). Every opinion is still its own method. New building blocks: `setUseAstronomicalChatzosForOtherZmanim`, `getHalfDayBasedZman`, `getPercentOfShaahZmanisFromDegrees`, `getMisheyakir12Point85Degrees`, `getMinchaGedolaGreaterThan30(Instant)`. Opinion renames: `getTzaisGeonim4Point37` → `4Point42`, `4Point61` → `4Point66`, `5Point88` removed.
- DRAFT-47 (negative elevation): **not fixed.** `GeoLocation.setElevation` still throws below 0 in 3.1.0 and on master. New `horizonElevationAtSunrise/Sunset` (and `getSunrise/SunsetElevation`, clamped ≥ 0) only matter for elevation-adjusted sunrise, which Levana doesn't use. DRAFT-47's own fix (pass 0) still applies.
- Ta'anit Bechorot: `isTaanisBechoros()` existed in 2.5.0, unchanged; Levana doesn't show it; now TASK-131.
- Chametz: chametz zmanim are now null except on Erev Pesach, plus generic `getSofZmanAchilasChametz/BiurChametz(start, end, synchronous)` and `...MGA72MinutesZmanis` (handover draft).
- Shemini Atzeret / Simchat Torah in Israel: unchanged. Israel still gets `SHEMINI_ATZERES` only, never `SIMCHAS_TORAH`, so Levana's Israel label shows only Shemini Atzeret.
- Purim Meshulash: master only, unreleased (`PURIM_MESHULASH` = 38); not in 3.1.0.
- Rounding helpers: none in 3.1.0. `ZmanimFormatter` only formats; TASK-124's own rounding stays.
- Also new: `TefilaRules.isMizmorLesodaRecited`, `JewishCalendar.isTonightMutarBemelacha` (renamed from `isHavdalahRecited`), `getTekufa`/`getTekufaAsInstant`, `HebrewDateFormatter.setHebrewMonthList`, calculators `SPACalculator`/`MeeusCalculator`, and calculator result caching (on by default, same results).

Discoveries: backlog/handover/TASK-130.md (1 draft: the chametz deadlines on Erev Pesach, including the Friday burn time when Erev Pesach is Shabbat).

Owner decision (2026-12-22): the drafts for the Israel 22 Tishrei label (Shemini Atzeret only) and for the KosherJava changes waiting on master (Purim Meshulash and the rest) are dropped for now; the master changes come with KosherJava's next release. Ta'anit Bechorot is TASK-131, so the chametz draft no longer includes it.

CI run 51052579489 passed on master (36891190b44add855949f8741f2439eec5a4994c).
<!-- SECTION:NOTES:END -->
