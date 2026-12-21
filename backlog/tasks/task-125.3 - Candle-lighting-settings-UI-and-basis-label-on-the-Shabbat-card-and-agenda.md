---
id: TASK-125.3
title: Candle-lighting settings UI and basis label on the Shabbat card and agenda
status: To Do
assignee: []
created_date: '2026-12-21T13:41:50Z'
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
- [ ] #1 Settings shows the two choices with the summaries in English and Hebrew; the slider only for Use my own number
- [ ] #2 The Shabbat/Yom Tov card and agenda show the basis line in English and Hebrew
- [ ] #3 Figma frames updated; Roborazzi baselines re-recorded and reviewed; emulator screenshots in the notes
<!-- AC:END -->
