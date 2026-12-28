---
id: DRAFT-94
title: >-
  Check on a device that opening the Custom editor sheet doesn't raise the
  keyboard
status: Draft
assignee: []
created_date: '2026-12-28T19:29:42Z'
labels:
  - zmanim
  - settings
  - verification
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Under Robolectric the ModalBottomSheet's window focused the sheet's "Other" number field on opening (even in touch mode). TASK-134.2 makes the sheet take focus itself (`CustomEditorSheetContent`: focusRequester + focusable on its column, requested on open) and `CustomMethodScreenshotTest.sheetOverTheScreen` asserts the field isn't focused. Not verified on an emulator/device: open Settings → Zmanim method → Custom → tap a time; the keyboard should stay down until the field is tapped, and hardware-keyboard Tab should move from the sheet into its chips. Originating task: TASK-134.2.

Originating task: TASK-134.2.
<!-- SECTION:DESCRIPTION:END -->
