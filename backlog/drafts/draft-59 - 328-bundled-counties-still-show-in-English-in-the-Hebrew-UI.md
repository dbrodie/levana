---
id: DRAFT-59
title: 328 bundled counties still show in English in the Hebrew UI
status: Draft
assignee: []
created_date: '2026-12-16T15:56:44Z'
labels:
  - city-picker
  - data
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found in TASK-83. After Wikidata county names, 150 of the 478 counties in counties.tsv have a Hebrew name; the other 328 (mostly Indian districts, Brazilian and Mexican municipalities, Philippine provinces) have no Hebrew label on Wikidata either and show their English name inside Hebrew rows (e.g. 'Delaware County, פנסילבניה, ארצות הברית'). Only rows of same-named places in one region show a county. Proposal: leave as is (low value), or add Hebrew names for the US ones by hand in scripts/geonames/county_overrides.tsv (12 US counties remain in English: Barnwell, Calhoun, Dorchester, Lexington, Limestone, Marion, Marshall, Muhlenberg, Ohio, Rowan, Shelby and Spartanburg Counties, about 12 rows), or add Wikidata labels upstream and refresh the snapshot.
<!-- SECTION:DESCRIPTION:END -->
