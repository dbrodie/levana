---
id: DRAFT-41
title: >-
  Israeli communities that the usual spelling still misses (not in GeoNames, or
  population 0)
status: Draft
assignee: []
created_date: '2026-12-16T13:06:38Z'
labels:
  - city-picker
  - data
  - search
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found in TASK-80 with the ~300-spelling check (`/Users/daniel/.paseo/evidence/task-80/after-check.txt`, script `search_check.py` in the same folder). After TASK-80, 290 of 302 usual spellings put the right Israeli place in the top 5. Folding transliterations cannot fix the remaining 12:
- Not in GeoNames as populated places: Shilo (only "Mevo Shillo" is), Pnei Hever, Beit Haggai, Metzoke Dragot, Kerem BeYavne. The Hebrew search cannot find them either.
- In GeoNames with population 0, so namesakes elsewhere with people rank above them: Carmel (rank 15 behind Carmel, Indiana and others), Kalya and Ro'i. GeoNames names the last two "Nahal Kalya" and "Nahal Ro'i", the names of the original Nahal outposts.
- GeoNames' own transliteration differs: "Maale Michmash" (GeoNames "Ma'ale Mikhmas", which the CBS also uses), and "Nazareth Illit", the old name of Nof HaGalil. TASK-80 now shows that place as Nof HaGalil, and "Upper Nazareth" still finds it.
- Not usual spellings: "Kisarya" (Caesarea finds the place), and "Moshav Matityahu", where "Moshav" is not part of the name.

Proposal: the owner decides whether to (a) name "Nahal X" outposts by the community's current name (Ro'i, Kalya) in english_overrides.tsv, (b) give Israeli places with population 0 a ranking floor so that an exact match on an Israeli place ranks near the top, or (c) leave these as they are. The Hebrew name already finds every bundled one.
<!-- SECTION:DESCRIPTION:END -->
