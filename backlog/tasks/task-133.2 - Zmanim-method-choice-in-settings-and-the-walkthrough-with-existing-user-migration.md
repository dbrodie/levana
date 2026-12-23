---
id: TASK-133.2
title: >-
  Zmanim method choice in settings and the walkthrough, with existing-user
  migration
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-23T12:39:16Z'
updated_date: '2026-12-23T16:00:00Z'
field_updated_at:
  status: '2026-12-23T15:56:33.257Z'
  assignee: '2026-12-23T15:56:33.257Z'
  content: '2026-12-23T16:00:00.293Z'
labels:
  - zmanim
  - settings
  - walkthrough
  - store-listing
dependencies:
  - TASK-133.1
parent_task_id: TASK-133
priority: high
type: feature
ordinal: 152000
workflow_history:
  - at: '2026-12-23T12:39:16Z'
    status: To Do
  - at: '2026-12-23T15:56:33Z'
    from: To Do
    status: In Progress
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Let the user choose the zmanim method (parent task; engine from subtask 1).

- Settings: a "Zmanim method" / "שיטת הזמנים" row showing the current method, opening a chooser with the five methods, each with its one-line description. Add the term and the method names (English and Hebrew) to specs/TERMINOLOGY.md, following its rules (ארץ ישראל / חוץ לארץ etc.).
- Walkthrough: a step where the user chooses the method. It needs a sensible preselection (propose one, e.g. by Israel mode, and bring it to the coordinator as a question).
- Existing users: moved to "Eretz Yisrael – Ashkenaz" (the engine's default) and shown the walkthrough again once after the update, so they can choose. Their other settings are kept.
- A link from the chooser to the details page (subtask 3), if it has landed; otherwise leave a clear hook.
- Roborazzi renders for the settings row, the chooser and the walkthrough step, in English and Hebrew, light and dark.

Out of scope: Custom (its own task).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Settings has a Zmanim method row and chooser with the five methods and their descriptions
- [ ] #2 The walkthrough has a step to choose the method
- [ ] #3 Existing users are moved to Eretz Yisrael – Ashkenaz and shown the walkthrough again once
- [ ] #4 The term and method names are in specs/TERMINOLOGY.md in English and Hebrew
- [ ] #5 Build, unit tests, lint and Roborazzi verification pass
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Shared chooser UI: `ZmanimMethodOptions` (ui/settings/ZmanimMethodChooser.kt), five radio rows, each the method's name and its one-line description, used by the Settings dialog and the walkthrough panel. Name/description strings in values and values-iw (the enum keeps english/hebrew for dev tools and dayinfo, kept in step).
2. Settings: a "Zmanim method" / "שיטת הזמנים" row in the Calendar section, above Halachic times (headline, current method as supporting text, OpenDetail chevron, no leading icon). It opens an OptionDialog-style AlertDialog: title, one-line explanation, the five options, applied on tap (like the other choice dialogs), plus a text button that opens the details page (`navController.navigate(ZmanimMethodDetailsRoute(method.name))`, TASK-133.3; only the identical route data class is added to Routes.kt, no NavHost entry).
3. Walkthrough: a new screen `zmanim-method` placed right after `israel-diaspora` (nothing else reordered). FeatureScreen gains `asksZmanimMethod`; WalkthroughState gains `zmanimMethod`; intent `ChooseZmanimMethod`; the choice is saved when the screen is left, on Skip and on Finish, as the Israel / Diaspora choice is. Illustration: a live sample day's few rows (dawn, sunrise, sunset, nightfall) computed by ZmanimRepository for the chosen method, in the app's own ZmanRow look. Preselection: per the coordinator's answer (proposal: stored method if one is stored, else by the run's Israel / Diaspora choice).
4. Existing users: `ZmanimMethodMigration` (first in the DataStore migration list): when `zmanim_method` is unset and the store already had data (an existing user), write ERETZ_YISRAEL_ASHKENAZ; a new install's empty store gets a marker so later launches aren't mistaken for an upgrade. Other keys untouched. The new screen ID shows the step once to everyone who hasn't seen it (registry rule); whether the whole walkthrough is replayed is a coordinator question.
5. Settings → Halachic times: `selectableZmanim(method, location)` from the selected city (`displayCity`), so "Shkia (from height)" is offered only in Jerusalem.
6. TERMINOLOGY.md: the term, the five method names and the line labels (after the coordinator confirms them).
7. Tests: migration (existing store → EY-Ashkenaz kept with other keys; new install → unset, preselection rule; second launch not re-migrated); WalkthroughViewModel saves the method on leave/Skip/Finish; selectableZmanim by city; Roborazzi: settings row (existing settings baselines), chooser dialog, walkthrough step, EN light / HE dark plus EN dark / HE light for the new ones.
8. Verify: full gate + :app:verifyRoborazziDebug; review renders against DESIGN.md; evidence in notes; handover file for discoveries.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
From TASK-133.1 (coordinator, 2026-12-23): (1) Confirm the labels of the methods' new lines against TERMINOLOGY (defined in ZmanimRepository's companion; agent proposals): "Alot hashachar (90 min.)" / "עלות השחר (90 דק׳)" and "(72 min.)" for method 3's 19.75°/16.01°; "Misheyakir (lechatchila/bedieved)"; "Netz hachama (sea level)" / "הנץ החמה (מישורי)"; "Sof zman Shema/tefillah (Baal HaTanya)"; method 2's mincha/plag "(MGA)"/"(GRA)"; "Shkia (from height)" / "שקיעה (מהגובה)"; "Tzeit hakochavim (lechumra)" / "(לחומרא)", "(Rabbeinu Tam)" / "(ר״ת)", "Havdalah (Rabbeinu Tam)", "Fast ends (Rabbeinu Tam)", "Fast ends (lechumra)". Existing users of the default method now see "Alot hashachar (90 min.)" where they selected Alot hashachar. (2) Settings → Halachic times lists ZmanimRepository.selectableZmanim(method), built from a sample day in Jerusalem, so method 3 offers "Shkia (from height)" everywhere though it exists only in Jerusalem; list the lines for the selected city when reworking the settings screen.
<!-- SECTION:NOTES:END -->
