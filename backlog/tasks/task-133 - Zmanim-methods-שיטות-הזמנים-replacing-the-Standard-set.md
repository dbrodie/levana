---
id: TASK-133
title: Zmanim methods (שיטות הזמנים) replacing the Standard set
status: Done
assignee: []
created_date: '2026-12-23T12:39:15Z'
updated_date: '2026-12-23T18:24:33Z'
field_updated_at:
  status: '2026-12-23T18:24:33.757Z'
  content: '2026-12-23T18:24:33.758Z'
labels:
  - zmanim
  - halacha
  - store-listing
dependencies: []
priority: high
type: feature
ordinal: 150000
workflow_history:
  - at: '2026-12-23T12:39:16Z'
    status: To Do
  - at: '2026-12-23T12:39:24Z'
    from: To Do
    status: In Progress
  - at: '2026-12-23T18:24:33Z'
    from: In Progress
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Replace the single "Standard" zmanim set with five **zmanim methods** ("Zmanim method" / "שיטת הזמנים"), each a complete, coherent system checked end to end against real luachs. Owner decisions and their evidence are in TASK-121's notes (Finding 8, 2026-12-23); this task is the design record for the implementation subtasks.

Owner rules that apply to every subtask:
- Each method must match its sources within 1 minute; any larger difference needs a stated reason. Check a method as a whole, not row by row.
- Hide a row we can't support well (a time that doesn't occur, or one with no source) rather than show a guess; exceptions are written below.
- Candle lighting is not part of a method: it stays the city's custom (TASK-132).
- Rounding stays TASK-124's strict-side rule.

## The five methods

**1. Ashkenaz – degrees / אשכנז – מעלות** (the MyZmanim / OU system; research /tmp/zmanim-presets-v3/REPORT.md 2.1). Sea level everywhere, Israel included.
Dawn 16.1°; misheyakir 10.2°; Shema and tefillah MGA on the 16.1°-to-16.1° day, plus GRA; chatzot; mincha gedolah = later of 6½ seasonal hours and chatzot + 30; mincha ketanah and plag GRA; weekday nightfall 8.5°; Shabbat/Yom Tov end 8.5° with a Rabbeinu Tam line at sunset + 72; minor fasts from 16.1° dawn to 6.45°; Tisha B'Av from sunset to 6.45°; Yom Kippur from candle lighting to the Shabbat end; chatzot halaylah 12 h after chatzot. When 16.1° does not occur (UK summer): hide dawn and the MGA rows, and a minor fast shows no start time.

**2. Ashkenaz – 72 minutes / אשכנז – 72 דקות**, described "Day and night counted as 72 clock minutes, as in printed Charedi luachs (HaMefarsem, Ezras Torah)" (research 2.2, /tmp/preset2-fastend/REPORT.md). Sea level.
Dawn sunrise − 72; misheyakir sunrise − 50; Shema and tefillah MGA on the 72-to-72 day (first) plus GRA; chatzot midpoint of sunrise and sunset; mincha gedolah, mincha ketanah and plag on the 72-to-72 day (no 30-minute floor), each with a GRA line under it; weekday nightfall and Shabbat/Yom Tov end sunset + 72 (no separate Rabbeinu Tam line); minor fasts from sunrise − 72 to two end rows, "Fast ends" sunset + 60 and "Fast ends (Rabbeinu Tam)" sunset + 72 (Taanit Esther too); Tisha B'Av from sunset, same two ends; Yom Kippur from candle lighting to sunset + 72; chatzot halaylah 12 h after chatzot. Rows the luachs don't print are shown, computed on the same system (owner). Verified: jewishluach.com Borough Park, winter and summer, all rows within 5 s; HaMefarsem and Luach Hatzibur fast lines within 30 s.

**3. Eretz Yisrael – Ashkenaz / ארץ ישראל – אשכנז** (R' Tukachinsky's minhag Eretz Yisrael as Chazon Shamayim / sky-view "Ashkenazim" and Itim LeBina compute it; research 2.3, /tmp/preset3-itim/REPORT.md).
Dawn 19.75° (strict; fast start) with a second line 16.01°; misheyakir 11.5°; sunrise sea level; Shema and tefillah MGA on the 19.75°-to-19.75° day, plus GRA; chatzot (transit); mincha gedolah = later of 6½ GRA hours and chatzot + 30; mincha ketanah and plag GRA, sea level; sunset sea level, and in Jerusalem a sunset from the city's height (786 m, bundled GeoNames height); weekday nightfall 4.65° (Itim's default "צאה"כ גאונים – 18 במע'") with a stringent line (לחומרא) at 6.45°; Shabbat/Yom Tov end 8.5°, no elevation; Rabbeinu Tam sunset + 72 (from the height sunset in Jerusalem); minor fasts from 19.75° to "Fast ends" 4.65° plus a stringent line 6.45°; Tisha B'Av from the sunset (the height sunset in Jerusalem) to 6.45° only; Yom Kippur from candle lighting to 8.5°; chatzot halaylah 12 h after chatzot. Height is used in Jerusalem only (Bnei Brak and the rest at sea level). North of about 46.8°, where 19.75° doesn't occur, hide dawn and the MGA rows. Verified: Itim LeBina's website luach, Jerusalem and Bnei Brak, 15 dates incl. 4 fasts and Yom Kippur, every row within 31 s; sky-view site = its API (476 rows).

**4. Chabad / חב״ד** (Chabad.org's system, everywhere; research 2.4). Sea level.
Dawn 16.9° (getAlosBaalHatanya); misheyakir 10.2°; Shema and tefillah on the Baal HaTanya day only, no MGA line; chatzot = midpoint of sunrise and sunset (getChatzosHayomAsHalfDay); mincha gedolah, ketanah and plag on the Baal HaTanya day, no 30-minute floor; weekday nightfall 6° (getTzaisBaalHatanya); Shabbat/Yom Tov end 8.5°, no Rabbeinu Tam line; fasts from 16.9° to 6°; Tisha B'Av from sunset to 6°; Yom Kippur from candle lighting to 8.5°; chatzot halaylah = midpoint of sunset and the next sunrise. When 16.9° doesn't occur, research 4.1 recommends Chabad.org's midnight with its note; owner rule otherwise is to hide — the engine subtask brings this to the coordinator as a question.

**5. Sephardi – Rav Ovadia Yosef / ספרדי – הרב עובדיה יוסף** (Moreshet Maran's "Chazon Yosef" display, R' Nachum Hanan for R' Yitzchak Yosef; research 2.5, /tmp/preset5-sephardi/REPORT.md). Seasonal minutes (z) of the GRA day.
Dawn 72z before sunrise; misheyakir two lines, 60z (לכתחילה) and 66z (בדיעבד); sunrise row sea level, labelled as such; Shema and tefillah MGA on the 72z-to-72z day plus GRA; chatzot; mincha gedolah 30 seasonal minutes after chatzot; mincha ketanah GRA; plag 1¼ seasonal hours before nightfall; weekday nightfall 13½z; Rabbeinu Tam 72z; Shabbat/Yom Tov/Yom Kippur end: sunset + 30 fixed in Israel, the sun at 7.165° abroad; minor fasts from dawn to sunset + 20 fixed; Tisha B'Av from sunset to sunset + 20; Yom Kippur from candle lighting to the Shabbat end. Elevation: in Israel the city's bundled height on every sunrise- and sunset-based row (except the labelled sea-level sunrise row); abroad sea level everywhere. Verified: 6 Israeli + 5 US cities, 19 dates, every row within about ±1 min. Known gap: Haifa (GeoNames 101 m; print fits ~300 m). Other Sephardi systems: DRAFT-69.

Method names in English are the owner's; the Hebrew names above are proposals to confirm in subtask 2 against specs/TERMINOLOGY.md.

## Rollout (owner)
- The walkthrough asks the user to choose a method. Existing users are moved to "Eretz Yisrael – Ashkenaz" and are shown the walkthrough again so they can choose.
- A details page the user can open explains, for each method, every row: what the time is for and how this method computes it.
- Custom (user-changeable settings) is a separate task after this one.
- Not part of this task: chametz times (DRAFT-60), Yom Kippur as fast + Yom Tov (TASK-128, after the engine), other Sephardi options (DRAFT-69).

## Subtasks
1. Engine: the five methods replacing Standard (multi-line rows, elevation per row, hidden rows, second fast end on cards; tests pinned to the saved luach data).
2. Settings, walkthrough step and existing-user migration.
3. The details page.

Store listing: the zmanim screen, day cards and walkthrough change, all in store screenshots and walkthrough features.
<!-- SECTION:DESCRIPTION:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
TASK-7 (Add configurable zmanim calculation methods, from the original backlog #14) folded into this task and TASK-134, owner 2026-12-23; TASK-7 archived.

All three subtasks merged with CI passing on master (133.1, 133.3 247fc705, 133.2 5773f83e). TASK-134 (Custom) is next for this feature.
<!-- SECTION:NOTES:END -->
