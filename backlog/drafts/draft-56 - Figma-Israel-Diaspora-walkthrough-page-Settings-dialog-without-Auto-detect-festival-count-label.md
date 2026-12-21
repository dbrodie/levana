---
id: DRAFT-56
title: >-
  Figma: Israel / Diaspora walkthrough page, Settings dialog without
  Auto-detect, festival count label
status: Draft
assignee: []
created_date: '2026-12-21T20:01:27Z'
labels:
  - figma
  - walkthrough
  - settings
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
TASK-126 was built from existing components without a Figma page first: the new walkthrough page `israel-diaspora` uses the permission panel's container (surfaceContainerLow, shapes.large) holding two radio rows like the Settings OptionDialog, and its illustration is the real day-sheet `DayCard` for 15 Nisan 5787. The Figma file (E1IFrxKcldXbXnvXy5Nzhd) is now behind the app in three places:

1. Onboarding: no frame or spec card for the Israel / Diaspora page (EN light, dark, Hebrew RTL), shown between "Halachic times for where you are" and "Every day, Shabbat and holiday". The days page's "Israel · detected automatically" chip was removed.
2. Onboarding: a full first run is now 10 screens, so its bottom bar shows the "1 of 10" counter instead of dots (ARCHITECTURE_SPEC page-indicator rule); frames showing dots for the full run are out of date.
3. Settings: the Israel / Diaspora dialog has two options (no Auto-detect) and the description "Affects Yom Tov Sheni and Torah readings"; the row's summary is "Israel" / "Diaspora". Day sheet: Pesach, Sukkot and Shavuot counts read "Day 1 of 7 · Israel" / "Day 1 of 8 · Diaspora".

Reference renders: /tmp/TASK-126/ (Roborazzi baselines `walkthrough_israel_diaspora*`, `settings_dialog_israel_mode*`). Proposal: a "TASK-126 — Israel or Diaspora" Figma page with these frames for the owner to accept, then move them into Onboarding/Screens. Originating task: TASK-126.
<!-- SECTION:DESCRIPTION:END -->
