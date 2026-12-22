# TASK-132 handover

## Draft: A fixed number of candle-lighting minutes from elevation counts a GPS location from sea level
labels: candle-lighting, zmanim, location

Found in TASK-132. "A fixed number of minutes" counted "from sunset at the city's height" uses the place's custom's height (Jerusalem 786 m and the other 40-minute elevation towns) or else the bundled GeoNames height saved with a city (`Location.placeHeight`). A current-location GPS fix has neither outside those towns, and GPS altitude is never used (it varies and can be negative, DRAFT-47), so such a user counts from sea level. The Settings dialog says so ("Where none is known, sea level"), and `scripts/dayinfo` prints "elevation chosen, but no height is known here".

Proposal, for the owner to decide: give a fix the height of the nearest bundled place within a few kilometres (the table is already loaded for search; the lookup could run when the fix is stored, in `LocationService.refresh`), or keep sea level. Evidence: `CandleLightingEngineTest.anOwnNumberFromElevationNeverUsesGpsAltitude`.

## Draft: Modiin Illit's candle-lighting area is OSM's place outline, not the municipality
labels: candle-lighting, data

Found in TASK-132. OpenStreetMap has no `admin_level=8` boundary for Modiin Illit, so its custom (30, sea level) is matched by the city's `place=city` way 220261637, OSM's outline of the built-up city. Bundled points near it that fall outside: Mattityahu (282804, PS STLMT, pop 0), "Menora" (pop 0), "Horon Gimmel" (pop 0) and Hashmonaim/Kfar HaOranim (separate communities). Whether the first three are Modiin Illit neighbourhoods was not checked. Sweep output: /tmp/TASK-132/osm/sweep.txt.

Proposal: check the three points against the municipality (Hebrew Wikipedia, the Ministry of Interior's layer when it can be downloaded) and add OSM's municipal boundary when one appears; fix any point with `coordinate_overrides.tsv` or `place_overrides.tsv`.

## Draft: Tel Zion's candle-lighting height is Kokhav Ya'akov's GeoNames height
labels: candle-lighting, data

Found in TASK-132. GeoNames has no place for Tel Zion, the Haredi part of Kokhav Ya'akov. Its custom (40 from elevation) uses Kokhav Ya'akov's GeoNames height (283046, DEM 752 m), the settlement it belongs to; Tel Zion's own ground is within a few tens of metres of it (OSM way 94532257 centre 31.8796, 35.2384; Kokhav Ya'akov's point 31.881, 35.244, outside Tel Zion's area). No bundled place falls inside Tel Zion's area, so only a GPS fix or a saved Kokhav Ya'akov neighbourhood point gets it. If a luach or the community publishes a height, use it.

## Draft: Figma has no design for the candle-lighting customs table and the fixed-minutes sunset choice
labels: design, figma, settings

Found in TASK-132. The candle-lighting dialog gained the table of customs under "Follow local custom" (one line per minutes and sunset, then the places) and, under "A fixed number of minutes", the "From sunset at sea level / at the city's height" choice with a note. They were built from the existing dialog without a Figma frame. Renders: app/src/test/screenshots/settings_dialog_candle_lighting*_{en_light,he_dark}.png and /tmp/TASK-132/renders/. Proposal: add the frames to the TASK-125.3 Figma page (226:9229) or the Settings screens.
