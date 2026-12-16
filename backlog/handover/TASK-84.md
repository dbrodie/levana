# TASK-84 handover

## Draft: Neve Yaakov's GeoNames point is 4 km from the neighbourhood
labels: city-picker, data

Found in TASK-84 (Part A check). GeoNames 294047 "Newe Yaacov" (Hebrew נווה יעקב, from Wikidata) sits at 31.800, 35.233, next to Ammunition Hill (Hebrew Wikipedia geosearch: אמונה (פסל) 17 m, גבעת התחמושת), about 4 km south of Neve Yaakov (~31.84, 35.24). The name is right; the coordinates are GeoNames' rounded 1/60° values. Zmanim move by well under a minute, so it is minor, but a user picking Neve Yaakov gets a point in another neighbourhood. Other Jerusalem/Israeli PPLX entries with 1/60°-rounded coordinates may be similarly off (Qiryat Ono 293977 was 4.5 km off; merged in TASK-84). Evidence: /Users/daniel/.paseo/evidence/task-84/work/hewiki_geosearch.txt. Proposal: a small coordinate-override column/table in scripts/geonames (source per line), or leave it.

## Draft: Mevo Shillo (282771) is unidentified, 1.6 km from Shilo
labels: city-picker, data

Found in TASK-84. GeoNames 282771 "Mevo Shillo" (PS, STLMT, listed WE in judea_samaria.tsv; alternate keys "mevo chilo", "nahal mevo shilo") lies at 32.050, 35.283: 31 m from Hebrew Wikipedia's "התנחלות השבטים" and 1.6 km west of Shilo (TASK-84 added Shilo as 900000001 from Hebrew Wikipedia). No community "Mevo Shilo" was found; it may be an old Nahal outpost name for Shilo or a site near it. Searching "Shilo" now lists Shilo first and Mevo Shillo lower. Proposal: identify it (CBS list / Hebrew Wikipedia) and either merge it into Shilo with a place_overrides.tsv line or rename it.

## Draft: THIRD_PARTY_NOTICES.md is stale against its generator
labels: licensing, build

Found in TASK-84. Running `set -a && . ./.env && set +a && python3 scripts/generate_third_party_notices.py` on the task branch (based on master after TASK-83) rewrites more than the GeoNames paragraph TASK-84 changed: the Apache-2.0 count goes 165 → 171, adding androidx.compose.material3.adaptive:adaptive(-android) 1.0.0, androidx.window:window, window-core(-android) 1.3.0 and androidx.window.extensions.core:core 1.0.0. TASK-84 kept those out and edited only its paragraph by hand. Proposal: regenerate on master and check whether those libraries are really in the release runtime classpath (they look like real dependencies added since the last regeneration).
