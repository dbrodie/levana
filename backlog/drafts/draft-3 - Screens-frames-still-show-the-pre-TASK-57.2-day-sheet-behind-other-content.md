---
id: DRAFT-3
title: Screens frames still show the pre-TASK-57.2 day sheet behind other content
status: Draft
assignee: []
created_date: '2026-12-15T22:54:41Z'
labels: []
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found in TASK-68 (Figma promotion of the day sheet redesign, 2026-12-16). TASK-68 replaced the day sheet / day panel frames on Screens Light/Dark/Hebrew, but these frames still draw the old collapsed sheet (Shabbat chip, Netz/Shkia/Tzeit quick tiles) or the old day panel content: Screens Light 01 'Calendar / Month — Hebrew mode (Cheshvan 5787)' 21:307, 'Navigation / Drawer — over calendar' 28:1501 and the other drawer frames over the calendar; Dark 37:148 and its drawer frames; Hebrew 'Calendar / Month — Gregorian (Hebrew UI)' 44:75 and 'Navigation / Drawer (Hebrew UI)' 44:1279; all 08 Foldable frames except the default 50% Month + day (Light 95:14735, 95:15142, 95:15956, 95:16297, 95:16704, 95:17045, 95:19008; Dark 95:23825 ff.; Hebrew 95:28199 ff.). The Components 'Quick zman card' 7:80 and 'Day badge' 7:81 are used only by these old frames. Proposal: rebuild their sheet/panel area from the new Day sheet components (instances of Day sheet / Day card, Sheet zman row), then retire Quick zman card and Day badge. Evidence: /Users/daniel/.paseo/evidence/task-68/figma-after/.
<!-- SECTION:DESCRIPTION:END -->
