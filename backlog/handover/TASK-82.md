## Draft: THIRD_PARTY_NOTICES.md is out of date with the release dependencies
labels: docs, licences

Found during TASK-82. Running `python3 -I scripts/generate_third_party_notices.py` on the
TASK-82 branch (based on master 463eb19) changes more than TASK-82's own text: the Apache-2.0
count goes from 165 to 171 and six rows are added (androidx.compose.material3.adaptive:adaptive
and adaptive-android 1.0.0, androidx.window:window, window-core, window-core-android 1.3.0,
androidx.window.extensions.core:core 1.0.0). Some earlier change added these dependencies
without regenerating the notices. TASK-82 committed only its own paragraph (GeoNames merge,
Wikidata CC0), written identically in the generator and the file, and left the dependency rows
alone. Proposal: regenerate the notices on master, and perhaps have CI check that the
generator's output matches the committed file.

## Draft: Far-apart same-named places with a population copied from a namesake
labels: city-picker, data

Found during TASK-82. GeoNames sometimes gives a second, far-away place of the same name the
population of the real town, so both pass the 5,000 floor. TASK-82 dropped the clear cases in
one county (Stone in Kent, Red Hill SC, Vincent CA; `scripts/geonames/place_overrides.tsv`).
More pairs with an identical population remain, in different counties, so TASK-81 shows each
with its county and they don't read alike: for example Lee Acres NM (5475667 Bernalillo County
/ 5475668 San Juan County, both 5,858), Borup, Lystrup and Svenstrup in Denmark, Dondo and
Cambundi in Angola, Komárno SK, Bahawalnagar and Talagang PK, Kahrīzak and Kīā Kolā IR, and
Shiloh PA (11,218 / 11,217). One of each is probably a hamlet that should not be bundled. The
list (154 pairs in the same county or with the same population, more than 6 km apart; 86 of
them in China, where GeoNames has no counties) can be rebuilt with
/Users/daniel/.paseo/evidence/task-82/work/samecounty.py (output samecounty.txt beside it).
Proposal: owner decides whether to review these by hand (`drop` lines with a reason), or to
leave them, since each is shown with its county.

## Draft: Review Wikidata Hebrew names of Israeli places
labels: city-picker, data, hebrew

Found during TASK-82. 16 Israeli places got their Hebrew name from Wikidata
(/Users/daniel/.paseo/evidence/task-82/work/wd_israel.txt). Most are right (פסגת זאב, גילה,
קריית אונו, הרצליה פיתוח, חומש, נחליאל). One looks doubtful: Shimron (293492, Northern
District) gets "תל שמרון", the archaeological tel, while the moshav is "שמרון". GeoNames'
entry may be either. Proposal: a native speaker checks the 16 names and corrects any in
`scripts/geonames/hebrew_overrides.tsv` (which takes precedence over Wikidata).

## Draft: Same place listed under two different English names
labels: city-picker, data

Found during TASK-82. The TASK-82 merge only joins places with the same English name, so
GeoNames' duplicates spelled differently stay two rows, and with Wikidata Hebrew names some now
read alike in Hebrew. Seen on the emulator and in
/Users/daniel/.paseo/evidence/task-82/work/he_collisions.txt: Herzliya Pituah (8478264, Hebrew
from Wikidata "הרצליה פיתוח", and another entry "הרצליה פתוח"; 04-he-herzliya-pituah.png),
Nahali'el / Nahliel (282604 / 8199391), Argaman / Nahal Argaman (284902 / 282609), Peterhof /
Petrodvorets (510291 / 510225), Londonderry / Londonderry County Borough (2643736 / 2643734),
Lexington / Lexington-Fayette KY. Also GeoNames' old sub-entries of settlements such as
"Talmon B" and "Talmon C" (02-en-talmon.png). Proposal: owner decides whether to merge these by
hand (`merge` lines in scripts/geonames/place_overrides.tsv, which keep the old ids as aliases)
or to extend the automatic merge to places within 6 km whose names are alike (fold()-equal or
sharing a Hebrew name).
