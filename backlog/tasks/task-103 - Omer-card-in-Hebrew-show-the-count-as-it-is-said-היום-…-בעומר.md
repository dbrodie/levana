---
id: TASK-103
title: 'Omer card in Hebrew: show the count as it is said (היום … בעומר)'
status: Done
assignee:
  - '@claude'
created_date: '2026-12-15T22:54:41Z'
updated_date: '2026-12-17T08:56:32Z'
labels:
  - omer
  - hebrew
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner decision 2026-12-17: don't follow the Figma Omer frame; pick a simple, solid solution.

Today the Hebrew Omer card (day panel, ui/OmerCountText.kt omerCardText) shows the short KosherJava label plus weeks, e.g. 'ט״ז בעומר, שהם שבועיים ושני ימים'. Hebrew users expect the count as it is said.

Decision:
- Hebrew only: the card text becomes the full counting sentence, one fixed nusach with בעומר (matches the app's existing ל״ג בעומר labels; no setting):
  - day 1: 'היום יום אחד בעומר'
  - days 2–6: 'היום שלושה ימים בעומר'
  - day 7+: 'היום שמונה ימים, שהם שבוע אחד ויום אחד בעומר'; whole weeks 'שהם שני שבועות בעומר' etc.
  - numbers in words with correct gender and the traditional forms (e.g. אחד עשר יום, עשרים יום, שלושים ושלושה יום, ארבעים ותשעה יום; days 11+ use 'יום', 2–10 use 'ימים').
- English unchanged. Card layout unchanged (no subtitle/second line). Omer notifications unchanged unless they already reuse omerCardText.
- Implementation: a small pure formatter (no Context) with a unit test covering all 49 days against a hand-checked table; Hebrew screenshot baselines re-recorded.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Hebrew Omer card shows the full count sentence (היום … בעומר) for every day 1–49, e.g. day 1 'היום יום אחד בעומר', day 8 'היום שמונה ימים, שהם שבוע אחד ויום אחד בעומר', day 14 'היום ארבעה עשר יום, שהם שני שבועות בעומר'
- [x] #2 A pure formatter (no Context) produces the sentence; a unit test checks all 49 days against a hand-written table
- [x] #3 English card text, card layout and Omer notifications are unchanged
- [x] #4 Affected Hebrew screenshot baselines re-recorded; gate (assembleDebug, testDebugUnitTest, lintDebug, verifyRoborazziDebug) passes
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Add ui/HebrewOmerCount.kt: hebrewOmerCount(day): String, pure, with word tables for 1–49 (days: masculine, 2–10 ימים, 11+ יום) and weeks/remaining-day phrases; spellings per a standard Ashkenaz siddur (Artscroll/Koren: שלושה, שנים עשר, שישה).
2. omerCardText: in Hebrew return hebrewOmerCount(day); English path untouched. omerDayLabel/omerWeeksText (used by notifications) untouched - notifications do not use omerCardText.
3. Tests: new HebrewOmerCountTest with the full 49-row hand table; update OmerCardTextTest Hebrew expectations.
4. Re-record only affected Hebrew day-panel baselines (rosh_chodesh_omer he, any others verify flags); before/after to evidence dir.
5. Gate + verifyRoborazziDebug; emulator check in Hebrew on an Omer date; notes, store-listing check, commit.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Tested commit: 0828e716 (code, tests, baseline).

Implementation: ui/HebrewOmerCount.kt hebrewOmerCount(day) is pure (no Context); omerCardText returns it in Hebrew, the English path is untouched. Used by the Omer card and by the Tonight card's Omer line (DayDetailScreen TonightCard), so that line also reads "היום … בעומר", which is what is said that night.

Notifications: they do NOT reuse omerCardText (omerNotificationText uses omerDayLabel + omerWeeksText), so they are unchanged ("הלילה ח׳ בעומר (שבוע אחד ויום אחד)"); NotificationTextsTest passes unchanged. The Hebrew omer_card_day/omer_card_day_with_weeks translations are now unused but kept, because removing them would trip lint's MissingTranslation.

Spelling source: the count in a standard Ashkenaz siddur (Artscroll / Koren: שְׁלֹשָׁה, חֲמִשָּׁה, שִׁשָּׁה, שְׁנֵים עָשָׂר), written unpointed in plene spelling per the Academy of the Hebrew Language rules for unpointed text: שלושה, חמישה, שישה, שלושים, used the same way throughout. יום is masculine: 2–10 ימים (שני, שלושה … עשרה), 11+ יום (אחד עשר, שנים עשר …); weeks שבוע אחד, שני/שלושה … שבעה שבועות; remaining days ויום אחד, ושני ימים … ושישה ימים. Compound numbers put the units first, as the Ashkenaz siddur does ("אחד ועשרים יום", "שלושה ושלושים יום", "תשעה וארבעים יום"). This was the coordinator's decision on 2026-12-17, after the first version followed the decision text's tens-first examples; the handover question was resolved and the handover file removed.

Verification:
- HebrewOmerCountTest: all 49 days against a hand-written table, plus out-of-range days rejected. OmerCardTextTest updated (Hebrew equals hebrewOmerCount for 1–49; English unchanged).
- verifyRoborazziDebug before re-recording: only day_panel_rosh_chodesh_omer_he_dark differed (Omer day 16). Re-recorded with recordRoborazziDebug --tests '*DayPanelScreenshotTest*'; no other baseline changed. Before: "ט״ז בעומר, שהם שני שבועות ושני ימים". After: "היום שישה עשר יום, שהם שני שבועות ושני ימים בעומר" (wraps to 2 lines, card layout unchanged).
- Gate: :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug, BUILD SUCCESSFUL.
- Emulator (run on 0828e716, before the order change; days 28 and 33 then read tens first) (Levana_Agent_Template_API_36_1, app locale iw; the clock couldn't be set without root, so the dates were picked in the date picker): 2027-05-20 shows "היום עשרים ושמונה יום, שהם ארבעה שבועות בעומר"; 2027-05-25 shows "היום שלושים ושלושה יום, שהם ארבעה שבועות וחמישה ימים בעומר" (text confirmed from the uiautomator dump). The emulator was slow (host load ~15, System UI ANR dialogs), unrelated to the app.
- Evidence: /Users/daniel/.paseo/evidence/task-103/ (before_/after_day_panel_rosh_chodesh_omer_he_dark.png, day_panel_rosh_chodesh_omer_he_dark_compare.png, emulator_he_2027-05-20_omer28.png, emulator_he_2027-05-25_omer33.png).

Store listing: no label. No store screenshot shows the Omer card (3_hebrew-interface is Kislev), the walkthrough illustrations use their own sample strings, and the store text is unchanged.

CI run 50014113947 passed on master (16db54bb7d459f0d58877225be52790357c1888d).
<!-- SECTION:NOTES:END -->

Units-first follow-up (commit after 92374db0): updated the formatter, the 49-row table (27 rows for days 21–49, excluding 30 and 40) and OmerCardTextTest (days 33 and 49). Gate :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug: BUILD SUCCESSFUL. No baseline changes, since the only Hebrew Omer screenshot is day 16. Now: day 28 "היום שמונה ועשרים יום, שהם ארבעה שבועות בעומר", day 33 "היום שלושה ושלושים יום, שהם ארבעה שבועות וחמישה ימים בעומר" (unit-tested; emulator not re-run).
