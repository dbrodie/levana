## Draft: dayinfo: accept a Custom zmanim method
labels: tooling, zmanim

`scripts/dayinfo --set field=value` (DayInfoReport's reflection parser) cannot set `customZmanimMethod`/`zmanimCustomSelected`, so the Custom method (TASK-134.2) can't be checked from the command line. Proposal: accept `--set customZmanimMethod=<MethodDefinitionJson | PRESET_NAME>` (a preset name meaning an unchanged copy for the city's place kind) plus `--set zmanimCustomSelected=true`, and document it in docs/DEVELOPMENT.md "Day info". Originating task: TASK-134.2.

## Draft: Custom method copied for one place kind keeps those formulas elsewhere
labels: zmanim, halacha

A Custom method is a preset resolved for the place kind (Jerusalem / elsewhere in Israel / abroad) of the city selected when it was made (`CustomMethod.copyOf`, `MethodDefinition.resolvedFor`), as decided for TASK-134.2. A user who makes it in Jerusalem from Eretz Yisrael – Ashkenaz and then travels abroad keeps Jerusalem's formulas (e.g. sunset from the city's height), while the preset would switch to its abroad branch. Proposal: decide whether Custom should keep the preset's `ByPlace` branches for rows the user hasn't changed (editor would then edit the branch for the current place), or say on the Custom screen which place kind it was copied for. Evidence: `CustomMethodEquivalenceTest` compares per place kind only. Originating task: TASK-134.2.

## Draft: Check on a device that opening the Custom editor sheet doesn't raise the keyboard
labels: zmanim, settings, verification

Under Robolectric the ModalBottomSheet's window focused the sheet's "Other" number field on opening (even in touch mode). TASK-134.2 makes the sheet take focus itself (`CustomEditorSheetContent`: focusRequester + focusable on its column, requested on open) and `CustomMethodScreenshotTest.sheetOverTheScreen` asserts the field isn't focused. Not verified on an emulator/device: open Settings → Zmanim method → Custom → tap a time; the keyboard should stay down until the field is tapped, and hardware-keyboard Tab should move from the sheet into its chips. Originating task: TASK-134.2.

## Draft: Custom details page: a "same as" time may name a hidden time
labels: zmanim, ui

On Custom's details page (TASK-134.2) a time whose formula is "Same as X" names X even when X is switched off (hidden) and so not listed, e.g. "Havdalah (Rabbeinu Tam): Same as Tzeit hakochavim (Rabbeinu Tam)" with the Rabbeinu Tam line off. The time is correct (hidden times still feed the times that refer to them). Proposal: for a hidden target, write the target's own formula instead ("72 min after sunset"), or note "(not shown)". Render: app/src/test/screenshots/custom_method_details_en_light.png. Originating task: TASK-134.2.
