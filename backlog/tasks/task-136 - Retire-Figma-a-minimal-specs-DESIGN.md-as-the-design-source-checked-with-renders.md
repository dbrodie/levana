---
id: TASK-136
title: >-
  Retire Figma: a minimal specs/DESIGN.md as the design source, checked with
  renders
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-23T14:39:26Z'
updated_date: '2026-12-23T14:39:26Z'
field_updated_at:
  status: '2026-12-23T14:39:26.486Z'
  assignee: '2026-12-23T14:39:26.486Z'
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
- [ ] #1 specs/DESIGN.md describes the app's design language and foundations as implemented, briefly, including the icon map and how to check a screen against it with renders
- [ ] #2 AGENTS.md and the other specs point to DESIGN.md instead of Figma; specs/FIGMA.md is archived with a note
- [ ] #3 Figma-only open tasks and drafts are archived with a note, and open tasks' Figma criteria are replaced or removed; the list is in the notes
- [ ] #4 The build, unit tests and lint pass
<!-- AC:END -->
