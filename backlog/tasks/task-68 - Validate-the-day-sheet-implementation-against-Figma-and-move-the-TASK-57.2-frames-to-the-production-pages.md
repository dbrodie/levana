---
id: TASK-68
title: >-
  Validate the day sheet implementation against Figma and move the TASK-57.2
  frames to the production pages
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-15T22:34:19Z'
updated_date: '2026-12-15T22:55:19Z'
labels:
  - design-review
  - store-listing
dependencies: []
priority: medium
ordinal: 110000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner request (2026-12-16) after TASK-57.2 merged (86c8d29). The implementing agent could not open Figma and built from the design text recorded in TASK-57.2. Compare the running app (phone sheet collapsed/expanded, tablet panel, all day kinds, EN/HE, light/dark) against the frames on the Figma page 'TASK-57.2 — Redesign the day sheet and Zmanim screen' (https://www.figma.com/design/E1IFrxKcldXbXnvXy5Nzhd/?node-id=126-73). Fix discrepancies in the app where the Figma is the approved design; record any deliberate divergence with a reason. Then, per specs/FIGMA.md, move the page's building blocks into Components and replace the old day sheet / day panel frames in Screens (Light, Dark, Hebrew) with the new ones; leave the task page as a record or remove it per FIGMA.md. Include the open design point: the Tonight card on Friday evening shows Saturday's havdalah with no day label; propose and record a decision in Figma and the task.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 App matches the approved Figma frames, or each divergence is recorded with a reason
- [x] #2 Building blocks moved to Components; Screens (Light, Dark, Hebrew) show the new day sheet and day panel; task page handled per specs/FIGMA.md
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Confirm Figma access (create_session on E1IFrxKcldXbXnvXy5Nzhd; page 126:73 readable).
2. Export every TASK-57.2 frame and the building-block specs (text styles, variables, spacing) and compare them with the day_panel_* / app_day_sheet_* / foldable baselines in EN/HE, light/dark.
3. Fix real discrepancies in DayDetailScreen/DayCards/VM where Figma is the approved design; where the app follows specs/TERMINOLOGY.md or the component description, correct Figma instead and record the divergence.
4. Settle the Tonight open point (Figma already labels key times ', tomorrow'); implement it with tests.
5. Re-record baselines; run assemble/test/lint/verifyRoborazzi.
6. Promote: move the building blocks to Components, fold the zman row State axis into the production Sheet zman row (swap all instances, retire the old set), replace the old day sheet / day panel frames on Screens Light/Dark/Hebrew, leave a pointer on the task page; screenshot the updated sections.
7. Record evidence, divergences and drafts; commit.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
2026-12-16 — Validation and promotion (task agent).

Figma access: confirmed (session created; page 126:73 read through get_metadata/use_figma/get_screenshot).
Tested commit: 320442a. `./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug` → BUILD SUCCESSFUL; 1374 unit tests, 0 failures; lint clean; all baselines verify.

Discrepancies found (Figma frame → app) and what was done:
1. Day card: title titleMedium 16sp → titleSmall Bold 14sp; icon 22 → 24dp; padding 16/14 → 16 all, 8dp gaps; key times / highlight / detail were indented 34dp → full width. Fixed in app.
2. Key time row: Hebrew name inline + time titleLarge 22sp → Hebrew name under the label (bodySmall onSurfaceVariant), time titleMedium SemiBold. Fixed in app.
3. Shabbat card: title 'Shabbat Mevarchim X' / 'Erev Shabbat' with molad as a subtitle → title 'Shabbat' (Friday too), highlight 'Shabbat Mevarchim X' (joined with any special Shabbat), detail 'Molad: …' bodyMedium onSurface. Hebrew string 'שבת מברכים חודש X' → 'שבת מברכים X' as in the frame. Fixed in app.
4. Parasha subtitle 'Parashat X · פרשת X' → 'Parashat X · X'. Fixed in app.
5. Icons: Shabbat LocalFireDepartment → MenuBook; Rosh Chodesh DarkMode → NightsStay; Omer Grain → Stars; Tonight Bedtime → DarkMode. Fixed in app.
6. Chol Hamoed: title 'Chol HaMoed Pesach' + 'Day n of m' → title 'Pesach', subtitle 'Chol Hamoed · Day n of m'. Rosh Chodesh subtitle adds the Hebrew name in the English UI ('Day 2 of 2 · ראש חודש טבת'). Fixed in app.
7. Times card Next/Past: row tinted primaryContainer 45%, badge primary/onPrimary r6, bold; past rows alpha 0.5 → no row tint, badge primaryContainer/onPrimaryContainer r8 (radius/badge), name and time in primary; past rows onSurfaceVariant. Fixed in app.
8. Header: 'Saturday, January 2, 2027' → weekday + day and month without year (locale skeleton dMMMM; the month bar has the year), Saturday shown as 'Shabbat' / 'שבת'; clock note tertiary → onSurfaceVariant; header → first card 12 → 20dp. Fixed in app.
9. Tonight card: title 'Tonight' with stacked lines, secondaryContainer → 'Tonight: Shabbat' (or the holiday / Rosh Chodesh / Chanukah night that begins; plain 'Tonight' otherwise), subtitle 'Hebrew date · Parashat X', surfaceContainerHigh, highlight Mevarchim of the incoming Shabbat, and tomorrow's first selected zman once today's rows are all past ('Netz hachama, tomorrow'). Hebrew title 'הערב' → 'הלילה'. Fixed in app (VM + fixture + DayCardsTest).
10. Open point settled: the Figma Tonight frame already labels its key times ', tomorrow' / ', מחר'. Implemented as KeyTime.tomorrow: Friday evening reads 'Havdalah, tomorrow' (Saturday's), Thursday evening 'Candle lighting, tomorrow'. All Tonight key times are on the next civil day, so the label is always right. Chosen over 'Havdalah · Shabbat' because it was already the approved design and also covers weekday evenings. Test: DayCardsTest 'Friday evening's havdalah and tomorrow's first zman are labelled tomorrow'.

Deliberate divergences (Figma corrected to match the app):
- Hebrew date in the English header was Hebrew script → transliterated '27 Cheshvan 5787' (specs/TERMINOLOGY.md: English full Hebrew dates are transliterated). All LTR header instances updated, body/medium style.
- Next badge 'NEXT' → 'Next' (TERMINOLOGY: no uppercase labels).
- Day card radius was bound to radius/large (24) while its description and the neighbouring cards say 18 → rebound to radius/medium.
- Tonight subtitle 'ליל שבת, <date> · …' → '<date> · …' (the title already says Shabbat).
Deliberate divergences left in Figma as the target (drafts filed):
- Omer card: Figma subtitle 'Day 3' + Hebrew nusach detail; app keeps the English count text (no Hebrew nusach formatter yet) → DRAFT-4.
- 'Shabbat Chanukah · Rosh Chodesh' highlight: not computed by DayInfo.specialShabbat → DRAFT-5.
- Chanukah candle-count detail ('Tonight: 8 candles…'): designed placeholder, follow-up already recorded in TASK-57.2.

Figma promotion (Part 2):
- Components page: Day sheet / Header 119:905, Day sheet / Key time 119:911, Day sheet / Day card 115:404, Day sheet / Calendar event row 119:959, and the State set renamed 'Sheet zman row' 126:76 (Default/Next/Past × LTR/RTL). All 105 instances of the old Sheet zman row 40:435 on Screens Light (42), Dark (39), Hebrew (24) were swapped to State=Default, then 40:435 was removed. Variables and text styles stay bound (moved, not recreated).
- Screens — Light, section 01 (11:8): 11:9 → 128:4146 (Month, sheet collapsed); 21:660 → 117:7269 (Day sheet expanded, ordinary weekday today); 76:11177 → 116:6980 (Shabbat Mevarchim); added 117:7642 Friday, 117:7996 Chanukah & Rosh Chodesh, 117:8397 Chol Hamoed + Omer, 117:8775 Tonight, 118:8607 Shabbat peek. Section 08 (95:14327): 95:14328 → 118:8949 (Month + day, default).
- Screens — Dark, section 01 (37:74, Dark mode): 37:75 → 128:4457; 37:211 → 120:15798; added 120:15719 Mevarchim, 120:16120 Tonight, 120:16451 Shabbat peek.
- Screens — Hebrew, section 44:74: 44:657 → 120:20408; 76:11516 → 120:20026; added 122:3444 Tonight.
- Task page 126:73: all its sections were emptied by the move and removed; it now holds only a pointer note (154:73) listing where the design went. FIGMA.md does not say whether to keep or delete it; kept as a pointer so the owner can delete it.
- Not replaced (other screens that draw the old sheet behind them: Hebrew-mode month, drawers over the calendar, non-default foldable frames; Quick zman card / Day badge still used there) → DRAFT-3.

Evidence (/Users/daniel/.paseo/evidence/task-68/):
- figma/: the TASK-57.2 frames as approved (before the corrections): 116-6980 Mevarchim, 117-7269 ordinary today, 117-7642 Friday, 117-7996 Chanukah+RC, 117-8397 Chol Hamoed+Omer, 117-8775 Tonight, 118-8607 / 128-4146 peeks, 118-8949 fold panel, 120-15719 / 120-16120 dark, 120-20026 / 122-3444 Hebrew, 126-74 building blocks.
- app/: the re-recorded baselines from 320442a for the same states (day_panel_* EN/HE × light/dark, app_day_sheet_shabbat_peek/expanded_*, foldable_calendar_fold8_inner_landscape_en_light).
- figma-after/: Screens Light/Dark/Hebrew sections and the fold frame after promotion.

Limitations: the comparison used Roborazzi renders (same DayDetailContent as the device), not a new emulator run; the Roborazzi fixtures use New York and different dates than the Figma mock data, so values differ by design. The DayPanelScreenshotTest fixture mirrors the VM's tomorrow-zman rule rather than running the VM.

Store listing: the day sheet changes again visibly (card typography, Shabbat card, Tonight) in store screenshots 2 and 5; the coordinator regenerates them at release with owner approval. Nothing under fastlane/ was touched.
<!-- SECTION:NOTES:END -->
