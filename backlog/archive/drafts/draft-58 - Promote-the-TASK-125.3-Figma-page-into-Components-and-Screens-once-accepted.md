---
id: DRAFT-58
title: Promote the TASK-125.3 Figma page into Components and Screens once accepted
status: Draft
assignee: []
created_date: '2026-12-21T20:36:43Z'
updated_date: '2026-12-23T14:43:51Z'
labels:
  - figma
  - design
  - candle-lighting
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
From TASK-125.3. The design is on the Figma page "TASK-125.3 — Candle lighting time setting and basis line" (page 226:9229 in Levana — Android App UI), following specs/FIGMA.md:
- Building block "Day sheet / Key time (with basis)" (226:9230): the Key time component with a `Basis` text and `Show basis` boolean property, LTR and RTL, plus examples in EN and HE.
- "Settings — top (viewport), candle lighting time" (226:9243) with the renamed row and local-custom summary.
- "Settings / Dialog — Candle lighting time (local custom)" (226:9503) and "(my own number)" (226:9863).

When the owner accepts, the production pages need changing:
- Components: `Day sheet / Key time` (119:911) gains the Basis line and properties.
- Screens — Light: every Settings frame whose candle row says "Candle lighting offset / 18 min before sunset" (204:12570, 204:12607, 49:3379, 49:3451, 49:3524), and "Settings / Dialog — Candle lighting offset" (49:3592) is replaced by the two dialog frames.
- Screens — Dark and Hebrew (RTL): the same Settings frames, and the day-sheet Shabbat card frames that show candle lighting (add the basis line).
- Onboarding: the walkthrough Shabbat card and agenda sample (candle lighting 4:01 PM, "40 min before sunset").
<!-- SECTION:DESCRIPTION:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Figma retired (owner, 2026-12-23); see specs/DESIGN.md
<!-- SECTION:NOTES:END -->
