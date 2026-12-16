---
id: DRAFT-21
title: Device-calendar colours converge after harmonise + tone mapping
status: Draft
assignee: []
created_date: '2026-12-16T11:17:40Z'
labels:
  - design-review
  - ui
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found while implementing TASK-57.19 (`calendarDisplayColor`, harmonise toward `scheme.primary` then T40 light / T80 dark, chroma capped at 48).
Several Google Calendar defaults become nearly identical, which makes calendars harder to tell apart in the agenda, day sheet and System calendars:
- Dark: Blueberry `#ABC7FF` vs Lavender `#A9C7FF`; Tomato `#FFB2B9`, Flamingo `#FFB2BD`, Tangerine `#FFB3B1` and the walkthrough FAMILY colour are within a few units of each other.
- Light: Banana becomes olive `#6B5F00`.
- Under a holiday theme or Material You the hues rotate toward that primary (up to 15°), so warm colours drift further together (e.g. Rosh Hashanah: Banana, Tangerine and Flamingo all read brown/gold; see `/Users/daniel/.paseo/evidence/task-57.19/impl/emulator/rh_light_agenda.png`).
Data: `/Users/daniel/.paseo/evidence/task-57.19/impl/harmonised-mcu.json`.
Proposal: decide whether distinguishability matters more than the M3 custom-colour recipe. Options: keep the input tone when it already passes 3:1, harmonise toward Levana's fixed primary instead of the holiday/wallpaper primary, or skip harmonisation and only tone-map.
<!-- SECTION:DESCRIPTION:END -->
