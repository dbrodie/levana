## Draft: Near-duplicate same-named places still read alike (e.g. the Pennsylvania Springfields)
labels: city-picker, data

Found in TASK-81. The county (GeoNames admin2) can't tell apart the example TASK-81 was filed for. GeoNames puts both Pennsylvania Springfields in Delaware County (admin2 045, same admin3 73032): 4561407 is Springfield CDP (pop. 23,363, no English or Hebrew alternate name), and 7259029 is Springfield Township around it (pop. 25,070, English alternate "Springfield Township", Hebrew "ספרינגפילד"). They are 1.4 km apart. In the 2026-12-16 download, 447 groups of same-named places share a region. The county tells apart 291 of them fully and 4 partly. 152 groups share a county, or have none; in 28 of those, every place is within 5 km of the others (near-duplicate entries). The other 124 are mostly Chinese towns in one prefecture (Chongqing), whose admin2 is the prefecture itself. Analysis scripts: /Users/daniel/.paseo/evidence/task-81/analyze.py, pick.py.

Proposal: for the near-duplicates (same name, same region, within a few km), either bundle only the more populous entry (one place for zmanim purposes; saved ids of the dropped one would need a mapping) or show a distinguishing English alternate GeoNames has (e.g. "Springfield Township"). For the 124 farther groups, consider admin3 or showing nothing more. Owner decision needed.

## Draft: Hebrew county names that are just the city name (e.g. "לוס אנגלס" for Los Angeles County)
labels: city-picker, data

Found in TASK-81. In the Hebrew UI, a county's name is GeoNames' `he` name for the county, else the English one (36 of 596 bundled counties have a Hebrew name). Some Hebrew names drop the word for county: Brentwood, Los Angeles County reads "לוס אנגלס, קליפורניה, ארצות הברית" in Hebrew, which looks like a city. Others have it ("מחוז קוק", "מחוז נסאו"). Evidence: /Users/daniel/.paseo/evidence/task-81/03-he-brentwood.png; the list is in app/src/main/assets/geonames/counties.tsv (third column). Proposal: a small county override table in scripts/geonames (like region_overrides.tsv), or prefix "מחוז" when the Hebrew county name equals the Hebrew name of the county's main city. Low priority.
