---
id: DRAFT-65
title: >-
  Modiin Illit's candle-lighting area is OSM's place outline, not the
  municipality
status: Draft
assignee: []
created_date: '2026-12-22T16:37:46Z'
labels:
  - candle-lighting
  - data
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found in TASK-132. OpenStreetMap has no `admin_level=8` boundary for Modiin Illit, so its custom (30, sea level) is matched by the city's `place=city` way 220261637, OSM's outline of the built-up city. Bundled points near it that fall outside: Mattityahu (282804, PS STLMT, pop 0), "Menora" (pop 0), "Horon Gimmel" (pop 0) and Hashmonaim/Kfar HaOranim (separate communities). Whether the first three are Modiin Illit neighbourhoods was not checked. Sweep output: /tmp/TASK-132/osm/sweep.txt.

Proposal: check the three points against the municipality (Hebrew Wikipedia, the Ministry of Interior's layer when it can be downloaded) and add OSM's municipal boundary when one appears; fix any point with `coordinate_overrides.tsv` or `place_overrides.tsv`.
<!-- SECTION:DESCRIPTION:END -->
