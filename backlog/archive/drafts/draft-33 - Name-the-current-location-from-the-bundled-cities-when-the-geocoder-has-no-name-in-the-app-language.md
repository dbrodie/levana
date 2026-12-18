---
id: DRAFT-33
title: >-
  Name the current location from the bundled cities when the geocoder has no
  name in the app language
status: Draft
assignee: []
created_date: '2026-12-16T12:14:58Z'
labels:
  - location
  - i18n
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
With the app in Hebrew, a GPS fix in Lakewood, NJ shows "Lakewood" in Latin script in the drawer and in Cities (`32-drawer-he.png`, `33-cities-he.png`): the platform geocoder returned no Hebrew name, so TASK-44's rule falls back to the English one. The fix was taken on the emulator with the app in English, then the language changed. The bundled GeoNames data now has Hebrew names for many places (לייקווד). It also works offline, where the geocoder gives no name at all.

Proposal: when the geocoder has no name in the app language (or no network), name the fix after the nearest bundled place within a few kilometres, in the app language; keep the geocoder's name when it has one.
<!-- SECTION:DESCRIPTION:END -->
