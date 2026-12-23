---
id: TASK-133.2
title: >-
  Zmanim method choice in settings and the walkthrough, with existing-user
  migration
status: Done
assignee:
  - '@claude'
created_date: '2026-12-23T12:39:16Z'
updated_date: '2026-12-23T18:24:27Z'
field_updated_at:
  status: '2026-12-23T18:24:05.533Z'
  assignee: '2026-12-23T15:56:33.257Z'
  labels: '2026-12-23T18:24:27.020Z'
  content: '2026-12-23T18:24:20.292Z'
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
  - at: '2026-12-23T16:30:12Z'
    checked: {ac: [1, 2, 3, 4, 5]}
  - at: '2026-12-23T18:24:05Z'
    from: In Progress
    status: Done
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
- [x] #1 Settings has a Zmanim method row and chooser with the five methods and their descriptions
- [x] #2 The walkthrough has a step to choose the method
- [x] #3 Existing users are moved to Eretz Yisrael – Ashkenaz and shown the walkthrough again once
- [x] #4 The term and method names are in specs/TERMINOLOGY.md in English and Hebrew
- [x] #5 Build, unit tests, lint and Roborazzi verification pass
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
Coordinator/owner answers (2026-12-23), first round: Q1 the preselection as proposed (new install: Israel → Eretz Yisrael – Ashkenaz, Diaspora → Ashkenaz – degrees; existing users Eretz Yisrael – Ashkenaz wherever they are). Q2 (a): existing users see only the new step, once, with Got it. Q3: names kept as they are; descriptions give each method's rule in one line, with no source names; each method in the chooser has its own entry to the details page. Q4: the line labels are confirmed as listed. Q5: an AlertDialog chooser where a tap applies the method. Details route agreed with TASK-133.3: `ZmanimMethodDetailsRoute(val method: String = "")`. TASK-133.3 declares it; this branch adds only the call site. The rule lines were sent to the coordinator for owner review; any change is a string-only edit in values/ and values-iw/zmanim_method_strings.xml.

Implementation:
- Settings: a "Zmanim method" / "שיטת הזמנים" row in the Calendar section above Halachic times (no leading icon, the current method as supporting text, chevron). It opens `ZmanimMethodDialog` (ui/settings/ZmanimMethodChooser.kt): a title, a one-line explanation and five radio rows `ZmanimMethodOptions` (the name, then its rule), plus a trailing info button (`LevanaIcons.MethodDetails`, Outlined.Info) that calls `navController.navigate(ZmanimMethodDetailsRoute(method.name))`. A tap on a row applies the method and closes the dialog.
- Owner answers, second round (2026-12-23): the five rule lines are approved, with הנץ instead of הזריחה in the Hebrew of lines 2 and 5, to match הנץ החמה. The walkthrough step gets the info buttons too, in this task, so the handover draft was dropped and the handover file deleted. The details page opens as an overlay over the walkthrough, the way the city picker does (`WalkthroughState.methodDetails`, intents `OpenMethodDetails` / `CloseMethodDetails`), and back returns to the step. The overlay calls TASK-133.3's `ZmanimMethodDetailsScreen(method = m, onClose = …)` in its overlay mode, which has its own bar and back handling (signature agreed via the coordinator). This branch is rebased on master at 247fc705 (TASK-133.3 merged), and its duplicate `ZmanimMethodDetailsRoute` is dropped, keeping 133.3's.
- Walkthrough: a new screen `zmanim-method` right after `israel-diaspora`; nothing else is reordered. `FeatureScreen.asksZmanimMethod`; `WalkthroughState.zmanimMethod` = the method picked in this run, else the stored one, else `ZmanimMethod.preselectedFor(israelMode)`. The choice is saved on leaving the page, on Skip and on Finish / Got it, as the Israel / Diaspora choice is. The illustration shows the sample day's dawn, sunrise, sunset and nightfall in Jerusalem, calculated live by the selected method. The full run is now 11 pages ("n of 11"); TASK-57.20 shortens it later.
- Migration: `ZmanimMethodMigration` runs first in the DataStore migrations, once, while neither `zmanim_method` nor the new marker `zmanim_method_unchosen` is stored. A store that had any data (an existing user) gets `ERETZ_YISRAEL_ASHKENAZ`. An empty store (a new install) gets only the marker, so a later launch isn't mistaken for an upgrade. No other key is touched. `PreferencesRepository.storedZmanimMethod()` reads the stored method, null when none is stored; saving a method clears the marker. The times use `ZmanimMethod.DEFAULT` until a method is saved, as before.
- Settings → Halachic times: `ZmanimRepository.selectableZmanim(method, location)` takes the selected city (`displayCity`), so "Shkia (from height)" is offered only in Jerusalem.
- Hebrew bidi (coordinator review, 2026-12-23): `ZmanimMethodRuleBidiTest` lays out every Hebrew rule line with Android's StaticLayout at widths from 60 to 1000 px (every wrap point, so any font size) and asserts each ° and ½ is laid out left to right with its number. A degree sign is bidi class ET, which rule W5 attaches to its number, so the angles need no marks. ½ is ON, and without marks it is drawn on the Hebrew side of 13, so 13½ keeps its LRM marks. The test pins both facts. The LRMs added around the angles in b3d90bd3 were unnecessary: my "°16.1" reading of the first render was a by-eye misreading of a downscaled image, the same one behind the review comment. They are removed, and the baselines are byte-identical with and without them. Zoomed crops (6–8×) of the committed walkthrough_zmanim_method_he_dark / _sephardi_he_dark baselines and the 200% Fold8-cover renders of the chooser and the step show every angle as "16.1°", "8.5°", "19.75°", "4.65°", "ב־8.5°" (end of paragraph), "16.9°", "6°" (wrapped to the start of a line) and "13½": /tmp/t1332/{a85b,a161b,ey1b,ey2b,ch1b,se1b,z1b,z2b,z3b,z4b,d1b,d2b}.png; 200% renders in /tmp/t1332/audit200b/.
- Specs: TERMINOLOGY.md (the term, the five names, the second-line labels, the owner's no-sources rule), DESIGN.md Components (`ZmanimMethodOptions`/`ZmanimMethodDialog`/`ZmanimMethodPanel`), ARCHITECTURE_SPEC walkthrough (the step, its preselection and the migration). The developer-settings method picker stays.

Verification (first round, tested tree = commit b3d90bd3, except a one-sentence TERMINOLOGY.md wording fix made after the gate):
- Gate `:app:assembleDebug :app:testDebugUnitTest :app:lintDebug`: BUILD SUCCESSFUL; 1444 tests, 0 failed, 9 skipped (/tmp/t1332/gate1.log).
- `:app:verifyRoborazziDebug`: BUILD SUCCESSFUL (/tmp/t1332/verify1.log), after recording the changed baselines.
- New tests: ZmanimMethodMigrationTest (existing user → Eretz Yisrael – Ashkenaz with Israel mode, seen IDs, candle-lighting mode and selected zmanim kept; same in Israel; new install → marker only, then not migrated again after the Israel migration filled the store; a stored method is left alone; repository read/save clears the marker). WalkthroughViewModelTest (step order; a new install's preselection follows Israel / Diaspora until a method is picked; saved on leaving; Skip saves the preselection; an existing user sees only the step with no indicator, starting from the stored method, and Got it saves the choice; a replay starts from the stored method). WalkthroughSelectionTest (the registry order; an updated user gets only `zmanim-method`). SelectableZmanimByCityTest (Shkia (from height) only in Jerusalem; other methods the same everywhere). ZmanimMethodStringsTest (resource names = the enum's English/Hebrew; no source names in the rules).
- Roborazzi baselines (EN light, HE dark): new settings_dialog_zmanim_method, walkthrough_zmanim_method (new-install run, Ashkenaz – degrees preselected on the New York device), walkthrough_zmanim_method_update (existing user: the one-page run, Eretz Yisrael – Ashkenaz, Got it) and walkthrough_zmanim_method_sephardi (after picking Sephardi: Shkia moves 4:51 → 4:55 with Jerusalem's height). Changed: settings_main_1_top (the new row), the settings dialogs whose backdrop shows the shifted rows, foldable_settings_* (the new row), and every walkthrough page ("n of 10" → "n of 11"). Before copies: /tmp/t1332/before/.
- Other variants, not committed (TASK-69): EN dark and HE light of the chooser, the settings rows and the update/Sephardi steps in /tmp/t1332/renders/. 200% font on the Fold8 cover: /tmp/t1332/audit200/. The dialog scrolls, rows wrap and nothing is clipped.
- Checked against DESIGN.md: theme roles only (rules `bodyMedium` `onSurfaceVariant`, panel `surfaceContainerLow`, `shapes.large`); no leading icon in Settings; Hebrew mirrored and Hebrew-only, with the info button at the trailing end and the radio at the start; the icon comes from LevanaIcons.
- Limitations: no emulator (the change has no widget, notification, alarm or permission part).

Re-verification after the bidi review (the tree of the commit after 605ca9e4; the only changes are the Hebrew strings file and ZmanimMethodRuleBidiTest):
- Gate: BUILD SUCCESSFUL, 1446 tests, 0 failed, 9 skipped (/tmp/t1332/gate2.log). `:app:verifyRoborazziDebug`: BUILD SUCCESSFUL (/tmp/t1332/verify2.log). A full `recordRoborazziDebug --tests '*.screenshots.*'` changed no baseline (/tmp/t1332/record3.log).

Walkthrough details overlay, verified on a scratch merge (2026-12-23): /tmp/t1332/scratch, outside both worktrees. It is this branch at 48c02604 merged with task-133.3-method-details at ea80023e (onClose overlay mode), plus one scratch commit dropping this branch's duplicate ZmanimMethodDetailsRoute.
- `recordRoborazziDebug --tests '*.screenshots.*'`, then the gate and `verifyRoborazziDebug`, all BUILD SUCCESSFUL. Gate: 1469 tests, 0 failed, 9 skipped (/tmp/t1332/s_record.log, s_gate.log, s_verify.log).
- Baselines changed by this round: walkthrough_zmanim_method{,_update,_sephardi}_{en_light,he_dark} (info buttons on the step's rows), settings_dialog_zmanim_method_he_dark (הנץ), and the new walkthrough_zmanim_method_details_{en_light,he_dark} (the overlay over the step, opened from Eretz Yisrael – Ashkenaz's info button). Copies: /tmp/t1332/scratch-renders/. They were recorded again on this branch after the rebase, and are byte-identical to these copies.
- Checked against DESIGN.md: the overlay's top bar (titleLarge title, LevanaIcons.Back mirrored in Hebrew) is 133.3's overlay mode, and its cards sit on theme surfaces. Hebrew is mirrored and Hebrew-only. The step's rows wrap at 100% with nothing clipped. A zoomed crop of the overlay's Hebrew angles (/tmp/t1332/o1b.png, o2b.png) reads "19.75°".
- The screenshot test also presses the overlay's back arrow and waits for the step again; WalkthroughViewModelTest covers open/close (opening details doesn't choose the method; closing returns to the same page).

Rebase on master 247fc705 (TASK-133.3 merged), 2026-12-23: the 8 commits rebased cleanly. The duplicate `ZmanimMethodDetailsRoute` is dropped from Routes.kt, so only 133.3's remains. A new screenshot test checks the Settings path end to end.
- `SettingsScreenshotTest.zmanimMethodDetailsFromTheChooser`: it opens the chooser and taps Chabad's info button. It then checks that the dialog has closed and that the details page shows Chabad's rules, captures `settings_zmanim_method_details_chabad_{en_light,he_dark}` and presses back to return to Settings. This verifies AC #2 of TASK-133.3, "the page opens from the method chooser", through the real NavHost. `WalkthroughScreenshotTest.zmanimMethodDetails` covers the walkthrough overlay.
- `recordRoborazziDebug --tests '*.screenshots.*'`: BUILD SUCCESSFUL.
  - Changed baselines: settings_dialog_zmanim_method_he_dark and walkthrough_zmanim_method{,_sephardi,_update}_{en_light,he_dark}.
  - New baselines: walkthrough_zmanim_method_details_{en_light,he_dark} and settings_zmanim_method_details_chabad_{en_light,he_dark}.
  - The nine renders also made on the scratch merge are byte-identical to it.
- Gate on the rebased tree, the tree of the commit after 97a7b384: BUILD SUCCESSFUL, 1478 tests, 0 failed, 9 skipped (/tmp/t1332/gate-rebased.log). `:app:verifyRoborazziDebug`: BUILD SUCCESSFUL (/tmp/t1332/verify-rebased.log).

CI run 51404419790 passed on master (5773f83ea117cb4ed98ec48ffc3edc3804d377bb).

Store listing: adds the Zmanim method walkthrough step and the Settings row.
<!-- SECTION:NOTES:END -->
