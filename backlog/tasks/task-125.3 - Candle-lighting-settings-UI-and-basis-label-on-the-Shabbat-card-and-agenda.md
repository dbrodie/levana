---
id: TASK-125.3
title: Candle-lighting settings UI and basis label on the Shabbat card and agenda
status: Done
assignee:
  - '@claude'
created_date: '2026-12-21T13:41:50Z'
updated_date: '2026-12-21T20:47:45Z'
labels:
  - zmanim
  - candle-lighting
  - ui
  - store-listing
dependencies:
  - TASK-125.2
parent_task_id: TASK-125
priority: medium
ordinal: 141000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Part of TASK-125 (read the parent for the design and strings).

- **Settings row:** rename it "Candle lighting time" / "זמן הדלקת נרות".
  - LocalCustom summary: "Local custom: Jerusalem 40 min, Haifa 30, Israel 20, elsewhere 18" / "מנהג המקום: ירושלים 40 דק׳, חיפה 30, ישראל 20, חו״ל 18".
  - Own summary: "My own: 25 min before sunset, everywhere" / "מספר משלי: 25 דק׳ לפני השקיעה בכל מקום".
- **Dialog:** radio buttons "Follow local custom" and "Use my own number". The 10–60 slider appears only for the second.
- **Key-time row** on the Shabbat/Yom Tov card and the agenda card: a second line with the basis.
  - EN "40 min before sunset", "At plag hamincha", "After nightfall"
  - HE "40 דק׳ לפני השקיעה", "בפלג המנחה", "לאחר צאת הכוכבים"
- Update the walkthrough sample (`SAMPLE_CANDLES` 16:23, Jerusalem at 18).
- Update the Figma Key-time and Settings frames (`specs/FIGMA.md`).
- Re-record the Roborazzi baselines.
- Store listing: the Jerusalem Shabbat card in the store screenshots and walkthrough changes. The coordinator handles that at release (`specs/STORE_LISTING.md`).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Settings shows the two choices with the summaries in English and Hebrew; the slider only for Use my own number
- [x] #2 The Shabbat/Yom Tov card and agenda show the basis line in English and Hebrew
- [x] #3 Figma frames updated; Roborazzi baselines re-recorded and reviewed; emulator screenshots in the notes
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Shared basis text: candleLightingBasisText(context, basis) in ui/ with strings EN/HE ('%d min before sunset' / '%d דק׳ לפני השקיעה', 'At plag hamincha' / 'בפלג המנחה', 'After nightfall' / 'לאחר צאת הכוכבים').
2. Key-time row: KeyTime gains basis: CandleLightingBasis?; keyTimes(ShabbatInfo) fills it for candle lighting (also on Tonight's 'tomorrow' copy); KeyTimeRow draws it as a bodySmall onSurfaceVariant line under the name (and its Hebrew name in the EN UI).
3. Agenda: AgendaItem.CandleLighting gains basis; AgendaAssembler passes shabbatInfo.candleLightingBasis; the card's secondary line is 'basis · city clock', and the spoken description includes it.
4. Settings: row 'Candle lighting time' / 'זמן הדלקת נרות' with the LocalCustom or Own summary (numbers from CandleLightingCustom); SettingsIntent.SetCandleLighting(setting) replaces SetCandleLightingOffset and the 18-means-LocalCustom shim; the dialog has radios 'Follow local custom' / 'Use my own number', the 10–60 slider only under the second, OK/Cancel. Own minutes default to 18 when switching from local custom.
5. Walkthrough: SAMPLE_CANDLES = sample sunset − 40 (16:01, Jerusalem custom) with basis BeforeSunset(40) on the sample Shabbat card and agenda.
6. About: data line adds '© OpenStreetMap contributors, ODbL' (HE '© תורמי OpenStreetMap, ODbL').
7. Tests: unit tests for keyTimes basis, agenda assembler basis, settings intent and summaries; Roborazzi: re-record affected Settings/day panel/agenda/walkthrough/About baselines, add a dialog screenshot for both choices; dayinfo --render daysheet,agenda EN/HE for Jerusalem 2026-12-25, London --offset 60 2026-12-18 (At plag), 2026-09-12 (After nightfall). Evidence in /tmp/TASK-125.3/.
8. Figma: a TASK-125.3 page with the Key time and Settings frames updated, per specs/FIGMA.md; if not possible, a handover draft naming the frames.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
From TASK-125.1: the boundaries are OpenStreetMap ODbL data, attributed in THIRD_PARTY_NOTICES.md, which the About screen links. The About screen names GeoNames on its own data line (AboutScreen.kt:107). OSM's attribution guidelines prefer a visible '© OpenStreetMap contributors', so add OSM to that line when the per-place minutes become visible.

## Implementation (TASK-125.3)
- KeyTime.basis (DayDetailState) filled by keyTimes(ShabbatInfo) for candle lighting, including Tonight's "tomorrow" copy; KeyTimeRow draws it as a bodySmall onSurfaceVariant line under the name. Shared text: ui/CandleLightingBasisText.kt.
- AgendaItem.CandleLighting(time, basis); AgendaAssembler passes the basis. The card shows the basis as its secondary line and the city's clock (when it differs) on the line under it, so neither is cut off; TalkBack reads both.
- Settings: row "Candle lighting time" with the local-custom or own summary (numbers from CandleLightingCustom, no-break spaces keep each place with its number). SettingsIntent.SetCandleLighting(setting) replaces SetCandleLightingOffset and the 18-means-local shim; SettingsState.candleLightingOffset removed. CandleLightingDialog: radios, the 10–60 slider only for my own number (starts at 18 when switching from local custom), applied on OK.
- Walkthrough: SAMPLE_CANDLES = sample sunset 16:41 − 40 = 16:01 with BeforeSunset(40) on the Shabbat card and agenda sample. (Real Jerusalem 2026-10-30 is 16:11 by dayinfo; the sample's sunset was already a sample value, so the sample stays self-consistent.)
- About: city data line gains "© OpenStreetMap contributors, ODbL" on its own line.
- Tests: DayCardsTest (basis on Friday, none on havdalah, AfterNightfall on Rosh Hashanah's second evening), AgendaAssemblerTest (basis carried). SettingsScreenshotTest captures the dialog in both states (settings_dialog_candle_lighting[_own]); the old candle_offset baselines are removed.

## Strings for owner review
| Key | English | Hebrew |
|---|---|---|
| settings_candle_lighting_label (row and dialog title) | Candle lighting time | זמן הדלקת נרות |
| settings_candle_lighting_local_summary | Local custom: Jerusalem 40 min, Haifa 30, Israel 20, elsewhere 18 | מנהג המקום: ירושלים 40 דק׳, חיפה 30, ישראל 20, חו״ל 18 |
| settings_candle_lighting_own_summary | My own: 25 min before sunset, everywhere | מספר משלי: 25 דק׳ לפני השקיעה בכל מקום |
| settings_candle_lighting_follow_local | Follow local custom | לפי מנהג המקום |
| settings_candle_lighting_use_own | Use my own number | מספר משלי |
| candle_basis_before_sunset (also the slider's value) | 40 min before sunset | 40 דק׳ לפני השקיעה |
| candle_basis_at_plag | At plag hamincha | בפלג המנחה |
| candle_basis_after_nightfall | After nightfall | לאחר צאת הכוכבים |
| about_city_data_summary | GeoNames (geonames.org), CC BY 4.0 / © OpenStreetMap contributors, ODbL | GeoNames (geonames.org), CC BY 4.0 / © תורמי OpenStreetMap, ODbL |
The two radio labels in Hebrew were not given in the parent; "לפי מנהג המקום" and "מספר משלי" are proposals.

## Verification (no emulator, per the task brief)
- Full gate passed on the task commit: assembleDebug, testDebugUnitTest, lintDebug, verifyRoborazziDebug (log /tmp/TASK-125.3/gate.log).
- Roborazzi: 71 baselines re-recorded (only those that failed verify against the old ones, list /tmp/TASK-125.3/accepted_sorted.txt; compare images of the first round in /tmp/TASK-125.3/compare/), 4 new (settings_dialog_candle_lighting[_own]_{en_light,he_dark}), 2 removed. Reviewed: day panel Friday/evening EN+HE, agenda EN+HE, Settings top HE, both dialogs, About HE, walkthrough welcome/agenda.
- scripts/dayinfo --render daysheet,agenda, EN and HE (/tmp/TASK-125.3/dayinfo/, report.txt): Jerusalem 2026-12-25 16:01 "40 min before sunset"; London --offset 60 2026-12-18 15:03 "At plag hamincha" / "בפלג המנחה"; London 2026-09-12 20:12 "After nightfall".
- AC #3 "emulator screenshots": not taken; the brief ruled out the emulator, and the Roborazzi and dayinfo renders above stand in for them.
- Figma: page "TASK-125.3 — Candle lighting time setting and basis line" (226:9229) with the Key time building block (Basis property, EN/HE examples), the Settings top frame and both dialog frames. Promoting them into Components/Screens awaits the owner (handover draft).
- Limitation: the walkthrough's English agenda illustration cuts the basis to "40 min before sun…" (handover draft).

Tested commit: aefbf055 (the gate ran on this tree before the commit; only the task notes changed after).

## Merge of origin/master (TASK-126) into the task branch
- Only screenshot baselines conflicted (26). Each was re-recorded on the merged code, keeping only images that failed verification (rounds until clean): 32 re-recorded in total, the 26 conflicts plus 6 TASK-126 walkthrough images (walkthrough_israel_diaspora[_update]_*, walkthrough_run_12_*). List: /tmp/TASK-125.3/merge/accepted_sorted.txt; first-round compares in /tmp/TASK-125.3/merge/compare/.
- Code merged without conflicts: SettingsIntent/SettingsScreen/SettingsDialogs carry both the candle-lighting dialog and 126's two-choice Israel dialog; keyTimes/KeyTimeRow keep the basis next to 126's festival count label.
- Integration fix: 126's Israel/Diaspora walkthrough page shows the Diaspora second-night candle lighting; it now carries "After nightfall" as the app labels that time.
- Walkthrough sample 16:01 / 40 min still fits: the agenda page (now 5 of 10) and the welcome Shabbat card use it; 126's new page uses its own Pesach sample.
- Reviewed: settings_main_1_top_en_light, settings_main_2_middle_he_dark, settings_dialog_israel_mode_he_dark, walkthrough_israel_diaspora_en_light, walkthrough_agenda_en_light — candle row and 126's Israel/Diaspora row without Auto-detect together.
- Full gate (assembleDebug, testDebugUnitTest, lintDebug, verifyRoborazziDebug) passed on the merged tree: /tmp/TASK-125.3/merge/gate.log.
- AC #3: per AGENTS.md, renders are the evidence for how a screen looks: the Roborazzi baselines in app/src/test/screenshots (listed above and in /tmp/TASK-125.3/accepted_sorted.txt) and the dayinfo renders in /tmp/TASK-125.3/dayinfo/. No emulator screenshots.

CI run 50894322152 passed on master (68778cc0b80d2618539562b63411747bec1e5fc0).
<!-- SECTION:NOTES:END -->
