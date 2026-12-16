---
id: TASK-95
title: >-
  Figma: move the My events list card and frames from the TASK-57.16 page to
  production
status: Done
assignee:
  - '@claude'
created_date: '2026-12-16T08:31:29Z'
updated_date: '2026-12-16T19:33:36Z'
labels:
  - figma
  - design-review
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
The TASK-57.16 page (node 161:11939) has a building block "My events / List card — with Show in calendar (TASK-57.16)" (161:11940) and six My events frames (light/dark/Hebrew × Events/Birthdays). Per specs/FIGMA.md, once the owner accepts the design the building block should replace "My events / List card" (20:190) in Components and the frames should replace the My events frames in Screens — Light / Dark / Hebrew (the Hebrew page has no Birthdays-list frame today). The app already implements the design.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The TASK-57.16 list card replaces 'My events / List card' (20:190) in Components, with instances updated
- [x] #2 The six My events frames replace the old ones in Screens Light / Dark / Hebrew (Hebrew gains the Birthdays list frame); the TASK-57.16 page holds nothing that is still needed
- [x] #3 Screenshots of the result recorded in the task notes
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Components (4:2): move the TASK-57.16 set 161:11940 into the old set's slot (1040,1800), rename it 'My events / List card', production description (drop 'Building block for TASK-57.16').
2. Swap the remaining old-card instances (only Screens Light/Dark 'My events / Events — overflow menu open' frames) to the matching Kind/Direction variant of the new set; delete old set 20:190 once it has no instances.
3. Screens Light / Dark: replace 'My events / Birthdays — list' and 'My events / Events — list' with the TASK-57.16 Birthdays/Events frames (same slots, production names).
4. Screens Hebrew: replace 'My events / Events — list (Hebrew UI)' and add the Birthdays list frame next to it, shifting later frames and widening the section.
5. TASK-57.16 page: keep only what is still needed (jump-result reference frames + spec note), or delete the page if nothing is.
6. Screenshots to /Users/daniel/.paseo/evidence/task-95/, node ids and results in the notes.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner, 2026-12-16: promoted; the design is accepted (TASK-57.16 shipped). Follow specs/FIGMA.md. Figma need not be data-perfect.

Figma work, 2026-12-16 (file E1IFrxKcldXbXnvXy5Nzhd). No app code changed, so no Gradle gate.
- Components (4:2): the TASK-57.16 set 161:11940 is now 'My events / List card' in the old set's slot (1040,1800), with a production description (EventCard / BirthdayCard in ui/events/EventsScreen.kt, ShowInCalendarButton before Delete). The old set 20:190 is deleted after a check found it had 0 remaining instances. The new set has 25 instances. Its properties (Kind, Direction, Name#20:53, Hebrew date#20:57) are the same keys as the old set's, so the swaps kept the text overrides. Nothing was cloned, so no bindings were lost.
- Old-card instances outside the replaced frames were only in 'My events / Events — overflow menu open' on Light (23:988: 23:1020, 23:1036) and Dark (37:573: 37:582, 37:583). They now use the matching new variants, with names and dates unchanged. No other page used the old card.
- Screens — Light, section 23:793: 162:250 'My events / Birthdays — list' replaces 23:876, and 162:109 'My events / Events — list' replaces 23:920.
- Screens — Dark, section 37:515: 162:459 replaces 37:548, and 162:333 replaces 37:560 (names end in '(Dark)').
- Screens — Hebrew (RTL), section 44:74: 162:680 'My events / Birthdays — list (Hebrew UI)' is new at x=2540, and 162:540 'My events / Events — list (Hebrew UI)' replaces 44:2528 at x=3032. The seven later frames moved right by 492 and the section widened to 6968.
- TASK-57.16 page 161:11939 deleted. Besides the moved nodes it held only three 'Jump result' reference frames, which show the existing Month, day-sheet and foldable day-panel screens already on the production pages, and the reasoning note, which is recorded in TASK-57.16's implementation notes.
Evidence (/Users/daniel/.paseo/evidence/task-95/): components-my-events-list-card-161-11940.png; {light,dark}-{birthdays,events}-list-*.png; hebrew-{birthdays,events}-list-*.png; {light,dark}-events-overflow-*.png; section overviews light-section-05-my-events-23-793.png, dark-section-05-my-events-37-515.png, hebrew-section-key-screens-44-74.png. Checked visually: all six variants show the calendar button before Delete (mirrored in RTL), and the frames sit in their slots without overlap.
Store listing: none (Figma only).

Coordinator: reviewed the screenshots; merged (task file only, no app change). Done.
<!-- SECTION:NOTES:END -->
