---
id: TASK-115
title: 'Figma: editor loading frames show the disabled Save and ⋮'
status: Done
assignee:
  - '@claude'
created_date: '2026-12-17T23:05:05Z'
updated_date: '2026-12-18T06:41:21Z'
labels:
  - design-review
  - figma
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
The editors register their top-bar actions before the loading return. While an existing event or birthday loads, the top bar already shows a disabled Save and the ⋮ menu (Delete is disabled). The production Figma frame "Events / Edit event" loading state (Light/Dark pages, section "05 My events") still has the old top bar with no actions. Decide which is wanted. Option 1: hide the actions until loading finishes (in code). Option 2: show the disabled actions in the loading frame (in Figma). Originating task: TASK-57.4.7.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Figma loading-state frames for Edit event and Edit birthday (Light, Dark, Hebrew where they exist) show the disabled Save and ⋮, matching the app
- [x] #2 No app code change
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Find every editor loading-state frame on Screens — Light / Dark / Hebrew (RTL). Only the event editor has a loading branch in code (AddEditEventScreen: EventLoading); the birthday editor has none, so there are no birthday loading frames.
2. Save before screenshots to /Users/daniel/.paseo/evidence/task-115/.
3. In each frame, swap the old 'Top app bar' instance for an 'Editor top bar' instance (component set 199:29321) at the same position: Direction matching the page (RTL on Hebrew), same title, Show more on, Show delete off, nested Save button State=Disabled. Remove the old instance. No hand-drawn shapes.
4. Save after screenshots, then record the frame names/ids in the task notes. Docs-only commit of the task file (no Gradle gate).
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner decision (2026-12-18): option 2. Keep the app as is (disabled Save and ⋮ while loading, so the bar doesn't jump). Update the Figma loading frames to match. No code change.

Implementation (2026-12-18, Figma file E1IFrxKcldXbXnvXy5Nzhd):

Scope: only the event editor has a loading branch (AddEditEventScreen → EventLoading). ContactBirthdayScreen has no loading screen, so no birthday loading frames exist or are needed. Searched the Light, Dark and Hebrew pages for loading/editor frames; there are three loading frames:
- Screens — Light / 05 My events: 'Events / Edit event — loading' (98:6873). Old 'Top app bar' 98:6875 → 'Editor top bar' 221:21203 (Direction=LTR)
- Screens — Dark / 05 My events — Dark: 'Events / Edit event — loading (Dark)' (98:15728). Old 98:15730 → 221:21223 (LTR; Dark comes from the section's mode, as on the other Dark frames)
- Screens — Hebrew (RTL) / key screens: 'Events / Edit event — loading (Hebrew UI)' (98:15776). Old 98:15778 → 221:21242 (Direction=RTL, title עריכת אירוע, Save שמירה; ⋮ on the left, mirrored)
Each new instance sits at the old one's index (412×64, same layout). It has the same title, Show more on and Show delete off, and its nested Save Button is State=Disabled. The old instances were removed.

Components change (needed to show a disabled Save): the Button set (19:46) had Disabled only for Style=Filled, so setting the nested Save to Disabled failed. I added two variants, 'Style=Text, State=Disabled, Direction=LTR' (221:20849) and '…RTL' (221:20852). Each clones Text/Enabled with the Label fill bound to color/state/onSurface-38 (the same token as Filled/Disabled; M3 disabled TextButton). The property bindings Label#19:0, Show icon#19:5 and Icon#19:10 are verified. The Button set description now mentions the Text disabled state. The coordinator/owner should review this Components addition.

Evidence in /Users/daniel/.paseo/evidence/task-115/: before-{light,dark,hebrew}-*.png, after-{light,dark,hebrew}-*.png, after-components-button-set-19-46.png.
No app code changed. This is a docs-only commit (the task file), so the Gradle gate was not run.

Follow-up (coordinator, 2026-12-18; done here instead of filing the handover draft, so the handover file is deleted): the empty-form frames now show Save disabled, as in the app (canSave needs a title or a contact). The nested Save in each frame's Editor top bar is set to Style=Text, State=Disabled:
- Light: 'Events / Add event — empty' (24:971; top bar 212:9085, LTR) and 'Birthday / Add birthday — no contact yet' (24:1127; top bar 212:9209, LTR)
- Dark: 'Events / Add event — empty (Dark)' (37:587; top bar 213:8131) and 'Birthday / Add birthday — no contact yet (Dark)' (37:647; top bar 213:8255)
- Hebrew: 'Events / Add event — empty (Hebrew UI)' (44:2637; top bar 213:11892, RTL, label שמירה kept). The Hebrew page has no Add birthday frame, so there's nothing to change there.
Hints: all five frames already show the app's hint. The events frames use the TASK-57.4.7 'Title field + hint' with Show hint on ('Enter a title to save' / 'יש להזין כותרת כדי לשמור'), and the birthday frames have 'Contact hint' ('Pick a contact to save'). Nothing was added.
Not changed: the date-picker frames whose editor is visible behind the dialog ('Date picker / Hebrew-led — day grid (from event form)' and others). They are outside the coordinator's scope; their top bars still show Save enabled.
Evidence: after-{light,dark}-add-event-empty-*.png, after-{light,dark}-add-birthday-no-contact-*.png and after-hebrew-add-event-empty-44-2637.png in /Users/daniel/.paseo/evidence/task-115/. This is a docs-only commit (no Gradle gate).

CI run 50241297845 passed on master (5f930e38fa1cd693e602c453867e47f2413a0c8e).
<!-- SECTION:NOTES:END -->
