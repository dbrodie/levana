---
id: TASK-67
title: Walkthrough day-sheet illustration still shows the removed quick tiles
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-15T21:41:56Z'
updated_date: '2026-12-15T22:37:03Z'
labels: []
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found during TASK-57.2. The walkthrough's first page (WalkthroughIllustrations.kt, the TimeTile row using sheet_netz / sheet_shkia / sheet_candles around line 155) still draws the three quick tiles (Netz / Shkia / Candles) that TASK-57.2 removed from the day sheet. After TASK-57.2 the illustration no longer matches the app. Proposal: redraw it as the new sheet (Shabbat card with candle lighting + times card rows), and re-record the walkthrough baselines; walkthrough is a store-listing feature, so label store-listing. Evidence: first launch on the TASK-57.2 build shows the old tiles (/Users/daniel/.paseo/evidence/task-57.2/ once collected).
<!-- SECTION:DESCRIPTION:END -->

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
