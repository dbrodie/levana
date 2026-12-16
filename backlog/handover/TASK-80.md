## Draft: Puyang search lists a Zhejiang town first because GeoNames gives it Puyang City's population
labels: city-picker, data

Found in TASK-80, while checking the "Pujiang for Puyang" name that TASK-57.17 reported. The name is not wrong. GeoNames 1798425 "Puyang" (浦阳) is the subdistrict that is the seat of Pujiang County, Zhejiang (29.457 N, 119.889 E). Its preferred English name, "Pujiang", is the county's name. What is wrong is its population: 3,590,000, which is the figure for Puyang City, Henan. The Henan city is 9181182 "Puyang" (35.756 N, 115.044 E, 655,674 people). So a search for "Puyang" lists "Pujiang, Zhejiang" first and Puyang, Henan second.

Evidence: the pinned download (sources.sha256, 2026-12-16), cities5000 rows 1798425 and 9181182.

Proposal: decide whether the data script should fix clearly wrong GeoNames populations. One option is a small `population_overrides.tsv` keyed by GeoNames id, like the name overrides. The other is to leave GeoNames' figures as they are. Either way, the display name stays "Pujiang".

## Draft: Israeli communities that the usual spelling still misses (not in GeoNames, or population 0)
labels: city-picker, data, search

Found in TASK-80 with the ~300-spelling check (`/Users/daniel/.paseo/evidence/task-80/after-check.txt`, script `search_check.py` in the same folder). After TASK-80, 290 of 302 usual spellings put the right Israeli place in the top 5. Folding transliterations cannot fix the remaining 12:
- Not in GeoNames as populated places: Shilo (only "Mevo Shillo" is), Pnei Hever, Beit Haggai, Metzoke Dragot, Kerem BeYavne. The Hebrew search cannot find them either.
- In GeoNames with population 0, so namesakes elsewhere with people rank above them: Carmel (rank 15 behind Carmel, Indiana and others), Kalya and Ro'i. GeoNames names the last two "Nahal Kalya" and "Nahal Ro'i", the names of the original Nahal outposts.
- GeoNames' own transliteration differs: "Maale Michmash" (GeoNames "Ma'ale Mikhmas", which the CBS also uses), and "Nazareth Illit", the old name of Nof HaGalil. TASK-80 now shows that place as Nof HaGalil, and "Upper Nazareth" still finds it.
- Not usual spellings: "Kisarya" (Caesarea finds the place), and "Moshav Matityahu", where "Moshav" is not part of the name.

Proposal: the owner decides whether to (a) name "Nahal X" outposts by the community's current name (Ro'i, Kalya) in english_overrides.tsv, (b) give Israeli places with population 0 a ranking floor so that an exact match on an Israeli place ranks near the top, or (c) leave these as they are. The Hebrew name already finds every bundled one.
