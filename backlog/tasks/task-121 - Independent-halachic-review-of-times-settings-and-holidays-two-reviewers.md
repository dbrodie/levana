---
id: TASK-121
title: Independent halachic review of times, settings and holidays (two reviewers)
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-20T21:52:46Z'
updated_date: '2026-12-23T12:56:13Z'
field_updated_at:
  content: '2026-12-23T12:56:13.779Z'
labels:
  - review
  - halacha
dependencies: []
priority: high
ordinal: 134000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner request (2026-12-20). Two independent reviewers (Fable 5.2 and GPT-6.3-Astra, both on high thinking), each in its own worktree, not seeing each other's work, review Levana from an Orthodox halachic perspective around times and holidays.

Scope: settings that change times, the Zmanim screen and day sheet, every derived time (candle lighting, havdalah, fasts, Omer, Agenda, chips, widgets, reminders) and holidays. Check how Levana uses KosherJava's API, without reviewing KosherJava itself. Compare Levana against MyZmanim, Chabad, Hebcal, OU/YWN and city luachs using scripts/dayinfo, classifying each difference as a bug, a configuration gap or a semantic difference. Survey how other apps configure this. Keep the app simple (the basics for about 90% of Orthodox users) and skip exotic edge cases.

The brief given to both is in the notes. Output: one REPORT.md per reviewer. The coordinator then compares the two and brings a combined list to the owner. No app changes and no tasks or drafts until the owner decides.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Two independent reports received
- [ ] #2 Coordinator's combined comparison presented to the owner
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Brief (identical for both reviewers):
You are an independent reviewer of Levana, an open-source Android Hebrew calendar app for Orthodox Jewish users in Israel and the Diaspora. Your cwd is a fresh worktree of the repo on its own branch. Read AGENTS.md first for the project's build commands and conventions.

This is a REVIEW. Do not change app behaviour. You may improve the debug tool `scripts/dayinfo` (and its Kotlin under `app/src/test/java/.../tools/`) if you need it for your comparisons; if you do, commit that on your branch and describe it in your report. Stage files by name only (never `git add -A` or `.`). Do not merge or push. Work only inside your own worktree and your own report folder (given at the end); do not read other worktrees or other review folders.

## The question

From an Orthodox halachic perspective, around **times and holidays**: when an ordinary user opens Levana, do they see the times they would expect and understand, and are those times right? The owner wants users to be able to trust that the times are done correctly. Concretely, for example:
- Will this show people the right time to daven mincha (e.g. mincha gedola, mincha ketana, plag, shkia as the deadline)?
- Does it show the right time Shabbat comes in and goes out? Yom Tov likewise?
- Fast start and end, Omer counting time, and the holidays themselves (which day, Israel vs Diaspora, which ones are shown).

## Scope

1. **Settings that change halachic times or holidays**: location (current location vs saved cities, elevation, time zone), Israel/Diaspora (and AUTO), candle-lighting minutes before sunset, which zmanim are shown, modern Israeli holidays, reminder settings that carry times. Look at how each is set, what it affects, and how easy it is to get it wrong.
2. **The Halachic times (Zmanim) screen and day sheet**: which zmanim exist, which opinion each one uses (e.g. alot 16.1° vs 72 min, sof zman shma MGA vs GRA, tzeit 8.5° vs 3 stars vs 72 min, sunrise/sunset sea-level vs elevation), how they are labelled, and whether the label tells the user which opinion it is.
3. **Every other time derived from them**: candle lighting, havdalah / Shabbat and Yom Tov end, mid-run Yom Tov candle lighting (after nightfall), fast start/end (incl. Tisha B'Av and nidcheh), Omer, the Agenda, the month-grid chips, widgets, and the reminder notifications.
4. **Holidays**: correct days and naming in Israel and the Diaspora, Yom Tov Sheni, Chol HaMoed, minor holidays and fasts (incl. postponed fasts), Rosh Chodesh, special Shabbatot if shown, modern Israeli holidays and their postponement rules.

The kind of issues we want, as **examples only (do not fixate on them; find others of the same type across the app)**:
- A setting that is right in one place silently becomes wrong elsewhere. E.g. a user in Tel Aviv sets 20 minutes before sunset for candle lighting, then travels to Jerusalem where the custom is 40 minutes (or Haifa 30), and the app keeps 20 without making that visible.
- Holiday-timing logic, e.g. Yom Tov on Sunday: candle lighting that night is after nightfall, not before sunset (already fixed; verify, don't dwell).

**Out of scope**: polar and high-latitude cases, and other exotic edge cases. Focus on what an average Orthodox user in Israel, the US, the UK and other common Diaspora communities experiences week to week. The app should stay simple: the basics that cover about 90% of Orthodox users, not a large set of preferences. Recommend a new setting only when a large group of users clearly needs it, and prefer good defaults, clear labels and per-city behaviour over options.

## KosherJava

Assume KosherJava's astronomy and calendar code is correct; do not hunt for bugs in it. DO verify how Levana uses its API: which calculator and methods it calls (e.g. `getSunset` vs `getSeaLevelSunset`, `getAlos16Point1Degrees` vs `getAlos72`, `getTzais` variants, `getCandleLighting` and `setCandleLightingOffset`, `JewishCalendar.setInIsrael`, `setUseModernHolidays`, `isAssurBemelacha`, `hasCandleLighting`, `isTomorrowShabbosOrYomTov`, elevation handling, `ComplexZmanimCalendar` options). Research what KosherJava already provides (its docs and Javadoc, e.g. https://kosherjava.com and the GitHub repo), so you can say where Levana re-implements or contradicts something KosherJava already handles. There is no point "fixing" what the API already does.

## Method

- Read the code: start at `data/ZmanimRepository.kt`, the calendar/holiday repository, `domain/` models, `UserPreferences`, the Settings and Zmanim screens, the day sheet, the Agenda assembler, `notifications/ReminderAlarmPlan.kt`, and the widgets. Read `specs/PROJECT_SPEC.md` and `specs/ARCHITECTURE_SPEC.md` for intended behaviour.
- Use the debug tool `scripts/dayinfo` (see README and `scripts/dayinfo --help`; it runs the app's own code; any `UserPreferences` field can be set with `--set`). It takes about a minute per run, so batch date ranges.
- **Compare with other sources** for several real cities and dates: e.g. Jerusalem, Tel Aviv, Haifa, Bnei Brak, New York, Lakewood, Los Angeles, London, Manchester, Antwerp, Johannesburg, Melbourne. Use a normal Shabbat, a Yom Tov starting on a Sunday or from Shabbat, a two-day Yom Tov in the Diaspora, a fast day, Tisha B'Av, and an Omer day. Sources: MyZmanim, Chabad.org, Hebcal, Yeshiva World / OU, and printed or official city luachs where available (e.g. Jerusalem 40 minutes). For each difference, explain WHY and classify it:
  - **Bug**: the app is wrong.
  - **Configuration gap**: the app could be right, but the user can't easily set it, or the default is wrong for them.
  - **Semantic difference**: a different opinion or definition, legitimately different, but perhaps poorly labelled.
  Note the source's assumptions (offset, elevation, opinion) when you can tell.
- **Research how other Jewish calendar apps and websites let users configure these things** (e.g. MyZmanim, Chabad, Hebcal, Luach apps, Zmanim apps based on KosherJava, Outlook/Google Hebrew calendar add-ons): what they expose, the defaults, how they handle per-city candle-lighting customs, and how they label opinions. Draw ideas from them that fit a simple app.

## Report

Write one Markdown report, `REPORT.md`, in your report folder, plus any supporting files (tool outputs, comparison tables). Structure it as:
1. **Summary**: can an ordinary Orthodox user trust the times today? The top 5 issues.
2. **Findings**: each with a title; severity (High: a user would daven or light at the wrong time, or miss a holiday / Medium: confusing or misleading / Low: polish); bug / configuration gap / semantic; evidence (code paths with file:line, dayinfo output, source comparisons with URLs and dates); who is affected; and a recommended fix that keeps the app simple.
3. **Comparison tables**: the app vs the sources, per city and date.
4. **How other apps configure this**: a short survey and what Levana should borrow.
5. **KosherJava usage**: what Levana uses, what it could use instead of its own code, and any misuse.
6. **What is already right**: so we don't change it.

Be concrete and verifiable. Do not pad. When you are unsure, say so and say what would settle it.

Combined comparison presented to the owner 2026-12-21. Outcomes so far:
- Finding 1, negative elevation: DRAFT-47
- Finding 2, location: DRAFT-48
- Finding 3, candle lighting: TASK-125 (.1–.4)
- Finding 4, Israel/Diaspora: TASK-126
- Finding 5, fast times on the card: TASK-122. The fast-end opinion (8.5° vs 7.083°) awaits the owner.
- Finding 6, rounding: TASK-124. The starred directions await the owner.
- Finding 7, tonight/tomorrow wording: TASK-123
Open: opinion labels and rulings on MGA, misheyakir, mincha gedolah and the fast end; the small holiday items; Astra-only findings (widget tap city, Omer link, hours-before-sunset string, chatzot halaylah next, HolidayTheme mode). Fable's dayinfo tool commit 04d92076 on task-121-review-fable is not yet merged.

Finding 8 (presets), owner decisions 2026-12-23 on preset 1 'Ashkenaz, degrees' (the MyZmanim/OU system; research /tmp/zmanim-presets-v3/REPORT.md section 2.1):
- Rows: dawn 16.1°; misheyakir 10.2°; sunrise/sunset sea level (also for users in Israel; elevation stays with candle lighting and the Israeli presets); MGA Shema/tefillah on the 16.1° day plus GRA; chatzot midday; mincha gedolah = later of 6½ seasonal hours and chatzot + 30 (MyZmanim default); mincha ketanah and plag GRA; weekday tzeit 8.5°; end of Shabbat and Yom Tov 8.5° with the Rabbeinu Tam line at 72 min; fast start 16.1° dawn; fast end and Tisha B'Av end 6.45° only; Yom Kippur from candle lighting to the Shabbat end; chatzot halaylah 12 h after midday.
- When 16.1° does not occur (UK summer): dawn and the MGA rows are hidden, and a minor fast shows no start time (the OU and MyZmanim show none).
- Chametz times are separate, after the presets (DRAFT-60). Hide any row that isn't supported well (owner rule).

Finding 8 (presets), owner decision 2026-12-23 on preset 4 'Chabad': implement Chabad.org's system everywhere, Israel included (research section 2.4): dawn 16.9° (getAlosBaalHatanya); misheyakir 10.2°; Shema and tefillah on the Baal HaTanya day only, no MGA line; chatzot = midpoint of sea-level sunrise and sunset (getChatzosHayomAsHalfDay); mincha gedolah, ketanah and plag on the Baal HaTanya day, no 30-minute floor; weekday tzeit 6° (getTzaisBaalHatanya); end of Shabbat and Yom Tov 8.5°, no Rabbeinu Tam line; fasts from 16.9° dawn to 6°; Tisha B'Av from sea-level sunset to 6°; Yom Kippur from candle lighting to 8.5°; chatzot halaylah = midpoint of sunset and the next sunrise; sea level throughout. The Israeli Hiskashrus weekly differs on dawn, misheyakir and mincha gedolah; not followed.

Finding 8 (presets), owner decisions 2026-12-23 on preset 2:
- Name: 'Ashkenaz – 72 minutes' / 'אשכנז – 72 דקות', described as 'Day and night counted as 72 clock minutes, as in printed Charedi luachs (HaMefarsem, Ezras Torah)'. Not 'Rabbeinu Tam' (that names only the night, and it has several versions) and not 'strict' (its Shema is later than preset 1's).
- Rows (research section 2.2): dawn sunrise − 72; sea level; MGA Shema/tefillah on the 72-to-72 day (listed first) plus GRA; chatzot midpoint; mincha gedolah and ketanah on the MGA day, no 30-minute floor; weekday tzeit and end of Shabbat/Yom Tov sunset + 72 (no separate Rabbeinu Tam line); fast start sunrise − 72; Yom Kippur candle lighting to sunset + 72; Tisha B'Av from sunset; chatzot halaylah 12 h after midday.
- Rows the luachs don't print are shown, computed on the same system (owner: don't hide): plag on the 72-to-72 day. Misheyakir and the fast end (minor fasts and Tisha B'Av) wait for a small research pass under way (/tmp/preset2-fastend/).
- Offered everywhere; verified against US luachs only. Candle lighting follows the city's custom (community 15-minute customs not supported).

Owner decision (2026-12-23), preset 2 "Ashkenaz – 72 minutes", fast end: show both printed times, as HaMefarsem and Luach Hatzibur Lakewood print them (/tmp/preset2-fastend/REPORT.md). "Fast ends" = sea-level sunset + 60 fixed minutes (getTzais60); a second row "Fast ends (Rabbeinu Tam)" = sunset + 72 (getTzais72). Applies to every minor fast and Tisha B'Av (Taanit Esther too, same system). Yom Kippur ends at sunset + 72 like Shabbat. Fast start = the preset's dawn (sunrise − 72); Tisha B'Av starts at sea-level sunset. Implementation note: FastTimes today has one end; add an optional second end, shown as an extra row on the fast card and the Tisha B'Av eve card; the fast notification keeps the first (60) time only. Build it in the presets engine, together with preset 1's Rabbeinu Tam line for the end of Shabbat. Still open for preset 2: misheyakir (60 before sunrise recommended) and plag (72-to-72 day recommended, vs Ezras Torah's GRA plag).

Owner decisions (2026-12-23), preset 2 "Ashkenaz – 72 minutes", last rows: follow jewishluach.com (default Kiryas Joel; rules page saved at /tmp/preset2-fastend/sources/copied_from_v3/jewishluach/). Misheyakir = sea-level sunrise − 50 fixed minutes (its "22 minutes after alos"). Plag = 10¾ hours of the 72-to-72 day (getPlagHamincha72Minutes), listed first. Add GRA lines under mincha gedolah (no 30-minute floor), mincha ketanah and plag, as it does under Shema and tefillah. This completes preset 2. Verification: jewishluach.com Borough Park (40.6323, -73.9929), 2026-12-23 and 2026-06-23, with seconds, every row including the GRA lines, against these rules computed from Levana's sea-level sunrise and sunset at the same point: all within 5 s (winter −2 to +5 s, summer −3 to +2 s; the spread comes from their sunrise/sunset differing from KosherJava's by 2-5 s). Not used from jewishluach.com: its 15-minute candle lighting (candle lighting stays the city's custom) and its nearest-minute rounding for alos, chatzot and tzeit (Levana rounds towards the stricter side, up to 1 minute apart).

Owner decisions (2026-12-23), preset 3 "Eretz Yisrael, Ashkenaz": it is sky-view's (Chazon Shamayim) "Ashkenazim" method, with Itim LeBina as the second calculator of the same Tukachinsky system. Weekday nightfall follows Itim LeBina (its definitions describe 6.45°, "medium stars, about 30 minutes"); the exact printed default is being pinned down by a browser check of Itim LeBina and sky-view (/tmp/preset3-itim/REPORT.md), which also covers its fast end, sunrise and elevation rows. Kipa / Yeshiva.org.il (Dati-Leumi sites) are not this system and are not a preset.

Owner decision (2026-12-23), preset 5: named "Sephardi – Rav Ovadia Yosef" (not "Sephardi" in general; other Sephardi systems, e.g. Ben Ish Chai or R' Ben Tzion Abba Shaul, are not covered). A verification pass is running (/tmp/preset5-sephardi/REPORT.md): more printed Israeli data, elevation rows, fast end, mincha gedolah, misheyakir, sunrise, and what Rav Ovadia-following communities print abroad (New York, Paris/Amudei Horaah, London, Montreal).

Owner decision (2026-12-23), preset 3 "Eretz Yisrael, Ashkenaz", after the Itim LeBina / sky-view browser check (/tmp/preset3-itim/REPORT.md: every row within 31 s of Itim's website luach, Jerusalem and Bnei Brak, 15 dates incl. 4 fasts and Yom Kippur; sky-view site = its API, 476 rows): weekday nightfall = Itim's default "צאה"כ גאונים – 18 במע'" as a fixed 4.65° (18 minutes after sea-level sunset at the equinox in central Israel; fits Itim within 2 s on its own sunset, 0-30 s on Levana's), with a second, stringent line (לחומרא) at 6.45°. Minor fast end the same: "Fast ends" 4.65° (Itim's "צאת הצום (הנהוג)") plus a 6.45° line for stringency (Itim's "וי"א"; Chazon Shamayim's only time). Tisha B'Av ends at 6.45° (Itim shows only that); it begins at the luach's sunset (the height sunset in Jerusalem). Sunrise stays sea level (Itim's visible sunrise is not shown; Bnei Brak's is 4-7 min later). Jerusalem height stays 786 m (fits within 14 s; Itim uses 798 m). Sunset from the height in Jerusalem only; Bnei Brak sea level.

Owner decision (2026-12-23), preset 5 "Sephardi – Rav Ovadia Yosef": follow Moreshet Maran's "Chazon Yosef" zmanim (moreshet-maran.com/todays-times, royzmanim.com/hazon-yosef-calendar; R' Nachum Hanan for R' Yitzchak Yosef), in Israel and abroad. Verified (/tmp/preset5-sephardi/REPORT.md): 6 Israeli + 5 US cities, 19 dates incl. 4 fasts, Tisha B'Av, Yom Kippur, every row within about ±1 min. Rows: seasonal minutes of the GRA day; dawn 72z before sunrise; misheyakir two lines, 60z (לכתחילה) and 66z (בדיעבד); MGA day 72z to 72z; chatzot; mincha gedolah 30 seasonal minutes after chatzot (Moreshet Maran's display, its code's "Ikar"; not the luach text's later-of rule, up to ~5 min earlier Oct-Mar); mincha ketana GRA; plag 1¼ seasonal hours before 13½z nightfall; weekday nightfall 13½z; Rabbeinu Tam 72z; minor fasts from dawn to sunset + 20 fixed minutes, Tisha B'Av from sunset to sunset + 20; Yom Kippur from candle lighting to the Shabbat end. Elevation: in Israel the city's height (GeoNames, bundled) on every sunrise- and sunset-based row; abroad sea level. Shabbat / Yom Tov / Yom Kippur end: sunset + 30 fixed in Israel, the sun at 7.165° abroad. Sunrise row: sea level, labelled as such (the luachs' visible sunrise needs horizon data we don't have). Candle lighting stays the city's custom (Moreshet Maran shows 20 in Jerusalem; DRAFT-68). Known gap: Haifa height, GeoNames 101 m vs Moreshet Maran 40 m vs ~300 m fitting the 2020 print; keep GeoNames. Outside the US no Moreshet Maran output exists to check against. Other Sephardi systems abroad (Zemaneh Yosef / Amudei Horaah) go to a draft.

Owner decisions (2026-12-23), presets rollout: (1) Custom is a separate task, after the presets ship. (2) The walkthrough lets the user choose the preset. (3) Existing users are moved to "Eretz Yisrael, Ashkenaz" and still get the walkthrough (so they can choose). (4) A "more details" page the user can open: for each preset, an explanation of every row (what the time is for and how this preset computes it). (5) The feature needs a better user-facing name than "presets" (naming in progress).

Owner decision (2026-12-23): the user-facing name for the presets is "Zmanim method" / "שיטת הזמנים" (settings row, walkthrough step, details page). Add it to specs/TERMINOLOGY.md in the implementing task.

Owner decisions (2026-12-23) on the remaining review findings: Omer link (Astra 9) DRAFT-70; hours-before-sunset wording (Astra 11) DRAFT-71; next zman and chatzot halaylah after civil midnight (Astra 13) DRAFT-72; Yom Tov into Shabbat end wording (Astra 10) DRAFT-73; holiday names, postponed fasts, Shushan Purim Katan, Isru Chag, Purim Meshulash with KosherJava 3.1.0 support (Astra 12, Fable 11) DRAFT-74; HolidayTheme without the Israel mode, as an architecture issue (Astra 12) DRAFT-75; one place for every calculation, a whole-code review after TASK-133 (Fable and Astra KosherJava sections) DRAFT-76. Review reports copied to /tmp/task-121-reviews/{fable,astra}/.
<!-- SECTION:NOTES:END -->
