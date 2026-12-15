---
id: TASK-67
title: Walkthrough day-sheet illustration still shows the removed quick tiles
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-15T21:41:56Z'
updated_date: '2026-12-15T22:46:02Z'
labels:
  - store-listing
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found during TASK-57.2. The walkthrough's first page (WalkthroughIllustrations.kt, the TimeTile row using sheet_netz / sheet_shkia / sheet_candles around line 155) still draws the three quick tiles (Netz / Shkia / Candles) that TASK-57.2 removed from the day sheet. After TASK-57.2 the illustration no longer matches the app. Proposal: redraw it as the new sheet (Shabbat card with candle lighting + times card rows), and re-record the walkthrough baselines; walkthrough is a store-listing feature, so label store-listing. Evidence: first launch on the TASK-57.2 build shows the old tiles (/Users/daniel/.paseo/evidence/task-57.2/ once collected).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Page 1 illustration shows the redesigned sheet (Erev Shabbat card with candle lighting, times card rows) instead of the quick tiles
- [x] #2 Every walkthrough illustration checked against TASK-57.2; page 3 updated to the new sheet
- [x] #3 Figma Onboarding reference frame and spec cards updated
- [x] #4 Walkthrough Roborazzi baselines re-recorded (EN/HE, light/dark); full Gradle check passes
- [x] #5 Verified on an emulator in English and Hebrew from a fresh walkthrough
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Implementation plan (task agent, 2026-12-16)

Audit of the walkthrough illustrations against TASK-57.2:
- Page 1 Welcome: the Netz / Shkia / Candles quick tiles under the month strip were removed from the sheet. Redraw as the sheet's peek on erev Shabbat: Erev Shabbat card (parasha line, Candle lighting 16:23) and the times card rows (Netz hachama past/dimmed, Shkia marked Next, Tzeit hakochavim), as on today's sheet.
- Page 3 Every day, Shabbat and holiday: the old panel (Torah reading / Candle lighting / Havdalah detail rows on a Friday) is the pre-57.2 sheet, and Friday no longer shows havdalah. Redraw as the expanded sheet's header (weekday + date, Hebrew date · city, ‹ › arrows) and the Shabbat card of Saturday 31 Oct (Parashat Vayera, Havdalah 17:34). The zman selection chips stay (Candle lighting/Havdalah were never chips; they are no longer selectable, which the chips already reflect).
- Agenda, Events, Reminders, Widgets (Today widget still shows candle lighting on its own), Appearance, Location: not affected by TASK-57.2. Calendars page shows a combined day like the Agenda list: still accurate.

Implementation:
- Reuse the real sheet composables so the illustration stays in step: `DayCard`/`KeyTimeRow` gain an optional time formatter (illustrations use fixed 24-hour sample times), `HalachicTimesSection` becomes internal with an optional formatter and an optional "All halachic times" action (hidden in the illustration); `parashaLine` internal. Render at the Agenda illustration's 0.85 font scale inside `Decorative` (no semantics, static: nothing animates, so reduced motion is unaffected).
- Remove the now-unused strings (sheet_netz, sheet_shkia, sheet_candles, walkthrough_sample_parasha) in EN/HE.
- Figma first: Onboarding page reference frames and spec cards for pages 1 and 3.
- Re-record walkthrough Roborazzi baselines (EN/HE × light/dark and the other walkthrough shots that include pages 1/3), run the full Gradle check incl. verifyRoborazziDebug, verify on an emulator (fresh walkthrough, EN and HE), evidence in /Users/daniel/.paseo/evidence/task-67/.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
2026-12-16 — Implementation and verification (task agent).

Tested commit: 0ad4652. `./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug` passed: 1373 unit tests, 0 failures (8 skipped); lint clean; all baselines verify.

Audit of the walkthrough illustrations against TASK-57.2:
- Page 1 (Your Hebrew calendar): quick tiles replaced by today's sheet: Erev Shabbat card (Parashat Vayera · פרשת וירא, Candle lighting 16:23) and the times card (Netz hachama 06:12 dimmed as past, Shkia 16:41 marked Next, Tzeit hakochavim 17:13), without "All halachic times".
- Page 3 (Every day, Shabbat and holiday): the old Friday panel (Torah reading / Candle lighting / Havdalah rows, havdalah on a Friday) is replaced by the expanded sheet's header (Saturday 31 October · 20 Cheshvan 5787 · Jerusalem, ‹ › arrows) and the Shabbat card with Havdalah 17:34. Zman chips and the Israel pill unchanged (Candle lighting/Havdalah were never chips).
- Agenda, Location, Events, Reminders, Calendars (a combined day like the Agenda list), Widgets (the Today widget still shows candle lighting itself), Appearance: unaffected.

Implementation: the illustrations reuse the real `DayCard` and `HalachicTimesSection` at the Agenda illustration's 0.85 font scale (`SheetScale`), so they follow future sheet changes. Production changes are additive: `DayCard`/`KeyTimeRow`/`HalachicTimesSection` take an optional `formatTime` (fixed 24-hour sample times), `HalachicTimesSection` is internal with a nullable `onShowAll` (no button or divider when null), `parashaLine` internal. Static content inside `Decorative` (semantics cleared, nothing animates), so reduced motion is unaffected. Removed unused strings sheet_netz, sheet_shkia, sheet_candles, walkthrough_sample_parasha (EN/HE).

Figma (reachable this session): Onboarding page, reference frame "Walkthrough 1/9 — Your Hebrew calendar" (52:76): Time tiles replaced by instances of the TASK-57.2 building blocks (Day card 149:4793, times card 149:4814 with Explore / Sheet zman row Past/Next/Default). Spec cards updated: page 1 illustration text (53:203), page 3 illustration text (53:233) and status (53:239). Page 3 has no reference frame (spec only), as before. Note: the Figma Day card building block shows a book icon and the Key time Hebrew label stacked; the app shows the flame and the label inline (TASK-57.2 implementation).

Baselines re-recorded deliberately: walkthrough_welcome_hebrew_calendar_{en,he}_{light,dark}, walkthrough_days_shabbat_holidays_{en,he}_{light,dark}, walkthrough_run_12_{en,he}_{light,dark} (12-page run shows page 3).

Emulator (Levana_Agent_Template_API_36_1, fresh install / pm clear): English light pages 1 and 3; Hebrew (per-app locale iw) dark pages 1 and 3; no crashes in logcat. UI dump of page 3 shows only title, body and buttons to accessibility (illustration hidden).

Limitations: foldable/cover walkthrough shots only cover the Appearance page, so pages 1/3 on the Fold8 cover were not checked on device; page 1's illustration is ~200dp taller than before, which on short screens pushes the body text further down (the page scrolls, see WalkthroughNextScrollTest). Hebrew chip "הנץ" vs row "הנץ החמה" is pre-existing sample text.

Evidence: /Users/daniel/.paseo/evidence/task-67/ (phone_en_light_page1_welcome.png, phone_en_light_page3_days.png, phone_he_dark_page1_welcome.png, phone_he_dark_page3_days.png, a11y_page3_en.xml, copies of the re-recorded baselines).

Store listing: the walkthrough illustrations of page 1 (Your Hebrew calendar) and page 3 (Every day, Shabbat and holiday) changed; walkthrough wording unchanged. Any store screenshot or text showing these walkthrough pages needs refreshing at release. Nothing under fastlane/ touched.
<!-- SECTION:NOTES:END -->
