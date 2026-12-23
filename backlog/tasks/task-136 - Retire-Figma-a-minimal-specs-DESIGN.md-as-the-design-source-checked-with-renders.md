---
id: TASK-136
title: >-
  Retire Figma: a minimal specs/DESIGN.md as the design source, checked with
  renders
status: Done
assignee:
  - '@claude'
created_date: '2026-12-23T14:39:26Z'
updated_date: '2026-12-23T14:59:45Z'
field_updated_at:
  status: '2026-12-23T14:59:45.492Z'
  assignee: '2026-12-23T14:39:26.486Z'
  content: '2026-12-23T14:59:45.492Z'
labels:
  - design
  - docs
  - workflow
dependencies: []
priority: medium
type: docs
ordinal: 155000
workflow_history:
  - at: '2026-12-23T14:39:26Z'
    status: To Do
  - at: '2026-12-23T14:39:26Z'
    from: To Do
    status: In Progress
  - at: '2026-12-23T14:48:59Z'
    checked: {ac: [1, 2, 3, 4]}
  - at: '2026-12-23T14:59:45Z'
    from: In Progress
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner request (2026-12-23): retire Figma from the workflow and replace it with a minimal design document in the repo. Figma didn't add enough to the workflow; now that screens can be rendered without an emulator (Roborazzi tests and `scripts/dayinfo --render`), the design language and foundations should live in `specs/DESIGN.md`, and every screen change is checked against it using those renders.

## 1. specs/DESIGN.md (minimal)
Write the design language and foundations as the app implements them today — describe what is, don't invent a new design. Source of truth is the code (`ui/theme/`, shared composables, `ui/icons/LevanaIcons.kt`); the Figma file (specs/FIGMA.md) may be read for intent, but where it differs from the code, the code wins (note any real gap as a handover draft, don't fix it here).
Keep it short — rules an agent can apply, not a component catalogue. For example:
- Principles: Material 3, the few rules that make Levana look like itself.
- Foundations: colour roles (light, dark, Material You, the holiday theme), typography scale and where each style is used, spacing and shape scale, elevation/surfaces (cards vs flat lists).
- Layout: content width, list and card patterns, top bar, sheets and dialogs, RTL/Hebrew rules (mirroring, Hebrew-only labels), font scaling and small screens.
- Components: name the shared composables to reuse for each pattern (one line each), and the rule that new UI is built from them.
- Icons: move the icon map from specs/FIGMA.md here (LevanaIcons by meaning, IconMapGuardTest), without the Figma column.
- Copy: points to specs/TERMINOLOGY.md and LANGUAGE_RULES.md.
- How to check a screen against it: which Roborazzi tests and `scripts/dayinfo --render` views to look at, in light, dark, Hebrew and large font, and what to compare.

## 2. Workflow
- AGENTS.md: replace the Figma line and the "UI design source" pointer with DESIGN.md; state that a change to how a screen looks is designed against DESIGN.md and verified by comparing the renders to it (and updates DESIGN.md when it deliberately changes a rule).
- specs/FIGMA.md: move to an archive location (e.g. `specs/archive/FIGMA.md`) with a one-line note that Figma was retired on this date and the file is kept for history; fix links to it (ARCHITECTURE_SPEC, PROJECT_SPEC, README, skills under .claude/ or .agents/ if any).
- Remove Figma steps from any project skill or template that requires them.

## 3. Backlog
- Open tasks and drafts that exist only for Figma (e.g. TASK-56 mirror the UI in Figma, TASK-95, TASK-115, DRAFT-56, DRAFT-58, DRAFT-67): archive each with a note "Figma retired (owner, 2026-12-23); see specs/DESIGN.md". List them in the task notes.
- Open tasks with a Figma acceptance criterion or step (e.g. "Figma updated"): change it to "checked against specs/DESIGN.md with renders", or remove it. Don't touch Done or archived tasks.
- Anything unclear (a task that is half Figma, half real work): ask the coordinator.

Out of scope: redesigning screens; changing the Figma file itself (it stays as it is).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 specs/DESIGN.md describes the app's design language and foundations as implemented, briefly, including the icon map and how to check a screen against it with renders
- [x] #2 AGENTS.md and the other specs point to DESIGN.md instead of Figma; specs/FIGMA.md is archived with a note
- [x] #3 Figma-only open tasks and drafts are archived with a note, and open tasks' Figma criteria are replaced or removed; the list is in the notes
- [x] #4 The build, unit tests and lint pass
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Read theme (Theme.kt, Type.kt, HolidayTheme.kt, CalendarColor.kt), LevanaIcons.kt, shared composables (EventRow, LargeScreenLayout, SettingsComponents, DayCard, AgendaCard, LevanaTopBar, SearchTopBar), FIGMA.md, TERMINOLOGY/LANGUAGE_RULES, Roborazzi baselines and scripts/dayinfo --render all (EN light, HE dark, font 2) into /tmp/TASK-136/renders.
2. Write specs/DESIGN.md as implemented: principles, foundations (colour roles incl. Material You and holiday themes, type scale and use, spacing/shape, surfaces), layout (content width, cards vs flat lists, top bar, sheets/dialogs, RTL/Hebrew, font scaling), components (shared composables, one line each), icon map moved from FIGMA.md without the Figma column, copy pointers, how to check a screen with renders.
3. git mv specs/FIGMA.md specs/archive/FIGMA.md with a dated retirement note; AGENTS.md points to DESIGN.md (design against it, verify with renders, update it when a rule changes); fix code comments that point to Figma/FIGMA.md; check ARCHITECTURE_SPEC, PROJECT_SPEC, README, skills for links.
4. Backlog: archive Figma-only open drafts (DRAFT-56, DRAFT-58, DRAFT-67) with the note; replace Figma steps/criteria in open tasks (TASK-57, 57.20, 57.21, 57.21.1-3, 57.38; DRAFT-22's Figma sentence); ask the coordinator about mixed items (TASK-57.22 app icon). TASK-56/95/115 are already Done: untouched. List all changes in the notes.
5. Gate: assembleDebug, testDebugUnitTest, lintDebug, verifyRoborazziDebug (no visual change). Commit named files on the branch.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Merged origin/master (2439f53a, TASK-57.38's criteria already replaced there) before the backlog sweep; TASK-57.38 left alone on the coordinator's instruction.

Written: specs/DESIGN.md (principles; foundations: colour roles incl. Material You and holiday themes, type table, spacing/shape, surfaces; layout incl. RTL/Hebrew and font scaling; components; icon map moved from FIGMA.md without the Figma column; copy; how to check a screen). Sources: ui/theme/*, LevanaIcons.kt, EventRow.kt, LargeScreenLayout.kt, SettingsComponents.kt, DayCard, AgendaCard, ZmanimScreen, MonthGrid/DayChips, LevanaTopBar, CalendarDaySheet; renders: Roborazzi baselines plus scripts/dayinfo 2026-12-25 --city Jerusalem --render all (EN light, HE dark) and daysheet,month at --font-scale 2, in /tmp/TASK-136/renders/.

Moved: specs/FIGMA.md -> specs/archive/FIGMA.md with a retirement note (link to TERMINOLOGY fixed). AGENTS.md: design-source line now points to DESIGN.md (design against it, verify renders against it, update it when a rule changes); Verification bullet compares renders with DESIGN.md. No Figma links in ARCHITECTURE_SPEC, PROJECT_SPEC, README or the android-debug skill. Code comments that pointed to Figma/FIGMA.md updated (LevanaIcons.kt, Theme.kt, DayChipView.kt, DayDetailScreen.kt, scripts/colour-scheme/generate.mjs); comments only.

Backlog:
- Archived with the note 'Figma retired (owner, 2026-12-23); see specs/DESIGN.md': DRAFT-56, DRAFT-58 (TASK-125.3 Figma page), DRAFT-67.
- TASK-56, TASK-95, TASK-115 are Done: untouched.
- TASK-57.21.1, 57.21.2, 57.21.3: Process step now designs against DESIGN.md with JVM renders (57.21.2/3 note that the render tools draw only the Month widget so far); AC #3 -> 'Checked against specs/DESIGN.md with renders; baselines re-recorded'.
- TASK-57.20 AC #1 -> 'Changes designed against specs/DESIGN.md, implemented and checked with renders'.
- TASK-57.21 AC #2 -> 'Checked against specs/DESIGN.md with renders'.
- TASK-57 description: subtasks design against DESIGN.md and check with renders instead of updating Figma first (title and review references kept as history).
- DRAFT-22: dropped the sentence 'Same decision needed in the Figma Day cell.'
- DRAFT-5, DRAFT-43: Figma named only as where the finding came from; unchanged.
- Asked the coordinator: TASK-57.22 (app icon: 'New icon designed in Figma and the day-variant generator updated') - unchanged pending an answer.

Handover (backlog/handover/TASK-136.md): draft on hardcoded 16dp card radii (Agenda, calendar selection) vs the shape scale; note that archived drafts now hold two DRAFT-58 files (the id collision predates this task).

Gate on the working tree (before commit): :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug - BUILD SUCCESSFUL, no screenshot diffs (log /tmp/TASK-136/gate.log).

Committed df3e7a9a on task-136-design-md (gate above ran on this exact tree; comments and backlog only since).

TASK-57.22 AC #1 -> 'New icon designed as a vector drawable, checked against specs/DESIGN.md with launcher-icon and widget renders, and the day-variant generator updated' (coordinator approved).

CI run 51361225743 passed on master (9926a55263c9cb40655ebeb626d09c450454a8d5).
<!-- SECTION:NOTES:END -->
