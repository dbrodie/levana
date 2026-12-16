## Draft: THIRD_PARTY_NOTICES.md dependency list is out of date on master
labels: licensing, docs

Found in TASK-83. Running `scripts/generate_third_party_notices.py` on the TASK-83 branch (based on master after TASK-82) adds six libraries to THIRD_PARTY_NOTICES.md that the committed file lacks: androidx.compose.material3.adaptive:adaptive and adaptive-android 1.0.0, androidx.window:window, window-core and window-core-android 1.3.0, androidx.window.extensions.core:core 1.0.0 (Apache-2.0 count 165 -> 171). TASK-83 only edited the Wikidata/GeoNames text (by hand, identically in the generator) and left the list alone. Proposal: regenerate the file on master and commit it; consider a CI check that the generated file is current.

## Draft: 328 bundled counties still show in English in the Hebrew UI
labels: city-picker, data

Found in TASK-83. After Wikidata county names, 150 of the 478 counties in counties.tsv have a Hebrew name; the other 328 (mostly Indian districts, Brazilian and Mexican municipalities, Philippine provinces) have no Hebrew label on Wikidata either and show their English name inside Hebrew rows (e.g. 'Delaware County, פנסילבניה, ארצות הברית'). Only rows of same-named places in one region show a county. Proposal: leave as is (low value), or add Hebrew names for the US ones by hand in scripts/geonames/county_overrides.tsv (12 US counties remain in English: Barnwell, Calhoun, Dorchester, Lexington, Limestone, Marion, Marshall, Muhlenberg, Ohio, Rowan, Shelby and Spartanburg Counties, about 12 rows), or add Wikidata labels upstream and refresh the snapshot.
