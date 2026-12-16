# Bundled city data (GeoNames)

The city picker, the Cities settings and the time-zone fallback city use
`app/src/main/assets/geonames/`, built by `build_city_data.py` from a pinned GeoNames
download. GeoNames (<https://www.geonames.org/>) is the only city source; its data is
licensed under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) and attributed in
About and in `THIRD_PARTY_NOTICES.md`.

The asset is committed. **The app build never downloads or generates anything** (F-Droid
builds the tagged source and must get the same APK, see `docs/fdroid/`). The script only runs
when someone refreshes the data, and the same input files always give byte-identical output.

## What is bundled

- Every place in `cities5000` (5,000+ people, worldwide) and every populated place (feature
  class P) in Israel's file `IL`, so small yishuvim are included. Abandoned, destroyed and
  historical places (PPLQ, PPLW, PPLH, PPLCH) are left out.
- For each: GeoNames id, English name (GeoNames' preferred English name if it has one,
  otherwise its name), country code, admin1 code, latitude and longitude to 0.001° (at most
  111 m: under half a second of sunrise or sunset), time zone, population and search keys.
- Search keys: the ASCII name, English alternate names, up to six Latin-script variants
  without a language (transliterations such as *Bene Beraq*) and the Hebrew names, normalized
  as in `normalize()` (= `CityNormalizer.kt`).
- Hebrew names: GeoNames' preferred `he` name, else another `he` name (in Israel also untagged
  Hebrew-script names), without niqqud, with geresh/gershayim instead of quote marks (two apostrophes count as gershayim); then
  `hebrew_overrides.tsv`. Places without one show their English name in the Hebrew UI too.
- **No elevation.** Every zman the app shows uses sea-level sunrise and sunset (KosherJava's
  `useElevation` is off), so a city's elevation has no effect except the Tisha B'Av start,
  which DRAFT-8 reports as an inconsistency. New cities get elevation 0; saved cities and GPS
  fixes keep theirs.

## Files

All UTF-8 with `\n` line ends.

| File | Content |
|---|---|
| `places.txt` | Column-wise. Line 1: `levana-places-1<TAB><count>`. Lines 2–10: one column each, values separated by tabs, places ordered by country, admin1, id: id (difference from the previous id), English name, country code, admin1 code, latitude, longitude (thousandths of a degree, difference from the previous place), time zone, population, extra search keys (`\|`-separated; the normalized English and Hebrew names are left out, the app derives them). Column-wise and delta-encoded, it compresses to about 1.3 MB in the APK. |
| `hebrew.tsv` | GeoNames id, Hebrew name; sorted by id. |
| `regions.tsv` | `country.admin1`, English name, Hebrew name (may be empty). |
| `zones.tsv` | Time zone, id, English name, country, admin1, latitude, longitude (thousandths), population: the most populous place of each zone that is not a city section (PPLX). The device's fallback city before a location fix; small, so it is read without loading `places.txt`. |

## Hebrew overrides

`hebrew_overrides.tsv` (GeoNames id, Hebrew name, English name for reference) is the only
hand-maintained data. It keeps the canonical spellings (`specs/SPELLINGS.md`) of cities the app
featured before TASK-57.17 where GeoNames differs or has none, and corrects clear typos in
GeoNames' Hebrew names (GeoNames' own name stays searchable). Ids must be bundled places; the
script stops otherwise.

## Refreshing the data

1. Download into a new, empty directory outside the repository:
   `cities5000.zip`, `IL.zip`, `admin1CodesASCII.txt` and `alternateNamesV2.zip` from
   <https://download.geonames.org/export/dump/> (GeoNames updates them daily and keeps no
   old versions, so the hashes below pin one download).
2. Update `sources.sha256`: `(cd <dir> && shasum -a 256 cities5000.zip IL.zip admin1CodesASCII.txt alternateNamesV2.zip) > scripts/geonames/sources.sha256`, and the download date below.
3. Build: `python3 -I scripts/geonames/build_city_data.py <dir>` (about 15 s).
4. Test: `python3 -I scripts/geonames/test_build_city_data.py`, then the app's unit tests
   (`CityRepositoryTest` checks the asset: zones parse, overrides applied, known cities).
5. Check the APK size and commit the asset, `sources.sha256` and any override changes together.

Current download: **2026-12-16** (71,715 places, 5,678 Hebrew names, 371 zones).

## Tests

`test_build_city_data.py` builds a fixed sample of real GeoNames rows (`testdata/source`) twice
and compares the output with `testdata/expected` byte for byte. After an intended change in
the output, run it with `UPDATE_EXPECTED=1` and review the diff.
`testdata/normalize_cases.tsv` is shared with the Kotlin `CityNormalizerTest`, so both sides
normalize the same way.
