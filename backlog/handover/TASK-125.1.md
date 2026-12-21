## Draft: GeoNames puts Ir Gannim outside Jerusalem, so it would light at 20 not 40
labels: geonames, candle-lighting, data

Found in TASK-125.1. The bundled place Ir Gannim (GeoNames 294649, IL.06) is at 31.750, 35.150,
in Mateh Yehuda land west of the neighbourhood: OpenStreetMap puts the Jerusalem neighbourhood
Ir Ganim (עיר גנים) at about 31.7557, 35.1731, some 2.2 km east. With the candle-lighting
customs resolver (municipal boundary), the bundled Ir Gannim resolves to the rest of Israel
(20) instead of Jerusalem (40), against both the full OSM boundary and the simplified one.
Repro: /tmp/TASK-125.1/scratch/classify.py over the IL places (`OUT JERUSALEM 123 294649 Ir
Gannim`). Proposal: correct its coordinates in the GeoNames build (a coordinate override in
`scripts/geonames/`, step 5 "Coordinates"), and check the other Jerusalem neighbourhoods with
no population for the same kind of error.

## Draft: GeoNames' Qiryat HaTekhniyyon point is outside Haifa
labels: geonames, candle-lighting, data

Found in TASK-125.1. The bundled place Qiryat HaTekhniyyon (GeoNames 293839, IL.04) is at
32.777, 35.033, about 260 m outside Haifa's municipal boundary (OSM relation 1387888);
the Technion campus itself (32.7767, 35.0231) is inside Haifa. The bundled place
would light at 20 (rest of Israel) instead of Haifa's 30. Proposal: move its point onto the
campus with a coordinate override in the GeoNames build, like Ir Gannim's.

## Draft: About screen credits GeoNames but not OpenStreetMap
labels: about, licensing

Found in TASK-125.1. The candle-lighting boundaries are ODbL data from OpenStreetMap
(`domain/candle/CandleLightingBoundaries.kt`), attributed in THIRD_PARTY_NOTICES.md, which the
About screen links. The About screen names GeoNames for the city data on its own line
(AboutScreen.kt:107). ODbL asks for a notice where the produced work is used; the notices link
probably covers it, but OSM's attribution guidelines prefer a visible "© OpenStreetMap
contributors". Proposal: owner decides whether to add OSM to the About data line once
TASK-125.2/125.3 make the boundaries user-visible.
