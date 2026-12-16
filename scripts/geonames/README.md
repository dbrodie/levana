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
  class P) in Israel's file `IL`, so small yishuvim are included, and every Israeli community
  in Judea and Samaria that GeoNames files under the Palestinian territories (file `PS`), listed
  in `judea_samaria.tsv` (see below). Abandoned, destroyed and historical places (PPLQ, PPLW,
  PPLH, PPLCH) are left out.
- Israeli communities in Judea and Samaria are labelled Israel, region IL.WE "Judea and
  Samaria" / "יהודה ושומרון", whether GeoNames files them under IL.WE, another Israeli
  district or PS ("West Bank").
- Places inside Jerusalem's municipal boundary that GeoNames files under PS or IL.WE (East
  Jerusalem, the Old City, Shu'fat, Beit Hanina, Sur Bahir, Wadi al-Joz, Yafé Nof, Beit
  Safafa; `jerusalem.tsv`) are labelled Israel, Jerusalem District (IL.06). Other PS places
  (Palestinian towns, including those next to Jerusalem such as Abu Dis, al-Eizariya and
  Bethlehem) keep GeoNames' labels.
- Every Israeli place gets Israel's time zone, `Asia/Jerusalem`: GeoNames gives a few the zone
  of a neighbour (`Asia/Hebron`, `Asia/Damascus`), whose daylight-saving dates differ.
- For each: GeoNames id, English name (`english_overrides.tsv`, else GeoNames' preferred
  English name if it has one, otherwise its name), country code, admin1 code, latitude and longitude to 0.001° (at most
  111 m: under half a second of sunrise or sunset), time zone, population and search keys.
- Israeli places' English names (TASK-80): GeoNames spells most of them in a scholarly
  romanization (*Kfar H̱abad*, *Miẕpé Yeriẖo*, *Qiryat Arba‘*). Without a preferred English
  name, an English alternate that is the same name in a more usual spelling is used (equal
  under `fold()` and with no more romanization marks: *Kfar Chabad*, but not *Teverya* for
  Tiberias or *Ashqelon* for Ashkelon); then every diacritic is dropped and quote marks are
  dropped at the edge of a word and written `'` inside one (*Mizpe Yeriho*, *Qiryat Arba*,
  *Giv'at Ze'ev*). GeoNames' own spelling stays a search key. Elsewhere names keep GeoNames'
  spelling (accents, Vietnamese tone marks, Arabic transliteration, real apostrophes).
- Search keys: the ASCII name, English alternate names, up to six Latin-script variants
  without a language (transliterations such as *Bene Beraq*) and the Hebrew names, normalized
  as in `normalize()` (= `CityNormalizer.kt`).
- Usual spellings of Israeli places (TASK-80): the app also folds the Latin keys of Israeli
  places and the query with `fold()` (= `CityNormalizer.fold`): q, c → k; w → v; kh (so ch) → h;
  tz, ts → z; th → t; ei → e; initial yi → i, other y → i; doubled letters single; a final h
  after a vowel and an e between two consonants dropped. *Kochav Yaakov* and *Kokhav Ya‘aqov*
  both become `kohav yakov`, *Kfar*/*Kefar* `kfar`, *Tzfat*/*Ẕefat* `zfat`. A match that needs
  folding ranks like an alternate spelling, and only Israeli places are folded: folding every
  place changed the first result of common searches elsewhere (*Ne* → Nanjing, *Chi* →
  Hyderabad). The asset is not folded; the app builds the folded keys when it loads it.
- Hebrew names: GeoNames' preferred `he` name, else another `he` name (in Israel also untagged
  Hebrew-script names), without niqqud, with geresh/gershayim instead of quote marks (two apostrophes count as gershayim); then
  `hebrew_overrides.tsv`. Places without one show their English name in the Hebrew UI too.
- Counties (TASK-81): results show "Region, Country" to tell same-named places apart. Where
  two places in one region share a name (in English, or in Hebrew: the Hebrew name, else the
  English one) and GeoNames puts them in different counties (admin2), their counties are
  bundled, and the app adds the county to the results that would otherwise read alike
  (*Brentwood / Los Angeles County, California, United States*); every other row stays as it
  is. The English county is GeoNames' admin2 name (Israeli ones without romanization marks,
  like place names); the Hebrew one is GeoNames' `he` name of the county, else the app shows
  the English one. A place relabelled to another region (Judea and Samaria, Jerusalem) has no
  county: GeoNames' belongs to the region it filed it under. Some same-named places share
  their county too (the two Springfields in Delaware County, Pennsylvania, a CDP and the
  township around it, 1.4 km apart); they still read alike.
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
| `regions.tsv` | `country.admin1`, English name, Hebrew name (may be empty); `region_overrides.tsv` replaces GeoNames' names for Israel. |
| `counties.tsv` | GeoNames id, English county, Hebrew county (may be empty); sorted by id. Only places a same-named place in their region needs telling apart from (see above). |
| `zones.tsv` | Time zone, id, English name, country, admin1, latitude, longitude (thousandths), population: the most populous place of each zone that is not a city section (PPLX). The device's fallback city before a location fix; small, so it is read without loading `places.txt`. |

## Hand-maintained tables

The only hand-maintained data; the script stops if an id is not a bundled place (or a region
not in `admin1CodesASCII.txt`).

- `hebrew_overrides.tsv` (GeoNames id, Hebrew name, English name for reference) keeps the
  canonical spellings (`specs/SPELLINGS.md`) of cities the app featured before TASK-57.17 where
  GeoNames differs or has none, corrects clear typos in GeoNames' Hebrew names (GeoNames' own
  name stays searchable) and adds a few missing ones.
- `english_overrides.tsv` (GeoNames id, English name, `keep`/`drop`, note) corrects clearly
  wrong English names: another place's name (GeoNames calls Beitar Illit "Battir", the
  Palestinian village next to it; `drop` takes it out of search), an old or incomplete name
  (Nof HaGalil, Tene Omarim), broken capitalization, an administrative title as GeoNames'
  preferred English name (*City of Taguig*), and the official name of a big community whose
  usual spelling did not find GeoNames' (Ma'ale Adumim, Modi'in Illit). GeoNames' own names
  stay searchable (`keep`). Israeli names are otherwise GeoNames' spelling without
  romanization marks (*Qiryat*, *Ma'ale*), see above.
- `region_overrides.tsv` (`country.admin1`, English name or empty for GeoNames', Hebrew name)
  names every Israeli region, so no Israeli place shows a region in another script in the
  Hebrew UI, and IL.WE reads "Judea and Samaria" / "יהודה ושומרון".
- `judea_samaria.tsv` (GeoNames id, `WE` or `-`, then GeoNames file, feature code, name and a
  note for reference): which places are Israeli communities in Judea and Samaria.
- `jerusalem.tsv` (GeoNames id, then GeoNames file, feature code and name for reference): the
  bundled places inside Jerusalem's municipal boundary that GeoNames files outside IL.06
  (owner decision 2026-12-16). It lists the 8 such places among those bundled anyway (PS
  places of 5,000+ people and IL places); PS neighbourhoods with no population are not
  bundled. An id may not be in both lists.

### How `judea_samaria.tsv` was made, and its limits

No GeoNames field separates Israeli communities from Palestinian towns cleanly, so the list
is explicit and reviewed by hand (2026-12-16 download):

1. Every populated place in `PS` with feature code `STLMT` ("Israeli settlement", 193 places)
   is listed. 179 are marked `WE`, including GeoNames' duplicate and old entries of the same
   community (e.g. *Talmon C*, *Bet El B*), as duplicates are kept for the rest of Israel too.
   14 are marked `-`: Jerusalem neighbourhoods GeoNames also codes `STLMT` (Mamilla in West
   Jerusalem, French Hill, Har Homa, Neve Ya'akov…; the Israeli file has its own entries for
   the Jerusalem neighbourhoods), a park, a yeshiva, an industrial zone and *Jiftlik*, which
   could not be identified (the Arabic name of the Palestinian village next to it).
2. `PS` places with other feature codes were searched for Israeli communities: those with a
   Hebrew name (Palestinian towns have Hebrew names too, so each was checked) and Israeli
   names (*Kfar*, *Giv'at*, *Ma'ale*, *Neve*, *Beit*…). 12 are added as `WE`: Kiryat Arba
   (coded PPLL), Giv'at Ze'ev, Beit El, Oranit, Itamar, Elon Moreh, Karnei Shomron (PPLA2),
   Ganei Modi'in, Kalya, Argaman, Vered Yeriho and Avnat. *Tekoa* (7870610) is left out: it is
   the Palestinian village Tuqu', the Israeli Tekoa is in `IL`.
3. `IL` places outside IL.WE were checked when most of their 15 nearest GeoNames features
   (both files) are in `PS`: 29 Israeli communities in Judea and Samaria that GeoNames files
   under another district or none (Modi'in Illit, Ma'ale Adumim's second entry, Tekoa,
   Kokhav HaShahar, Har Adar, Dolev…) are added as `WE`. Places inside the Green Line or in
   Jerusalem stay as GeoNames has them.

The script stops when a `PS` place coded `STLMT` is missing from the list, so a refreshed
download cannot add one unnoticed. It does not notice new Israeli communities GeoNames codes
otherwise (steps 2 and 3 need repeating by hand), and IL.WE places are labelled "Judea and
Samaria" as GeoNames has them (except the two Jerusalem neighbourhoods in `jerusalem.tsv`),
including Shilat, in the former no man's land.

## Refreshing the data

1. Download into a new, empty directory outside the repository:
   `cities5000.zip`, `IL.zip`, `PS.zip`, `admin1CodesASCII.txt`, `admin2Codes.txt` and `alternateNamesV2.zip` from
   <https://download.geonames.org/export/dump/> (GeoNames updates them daily and keeps no
   old versions, so the hashes below pin one download).
2. Update `sources.sha256`: `(cd <dir> && shasum -a 256 cities5000.zip IL.zip PS.zip admin1CodesASCII.txt alternateNamesV2.zip admin2Codes.txt) > scripts/geonames/sources.sha256`, and the download date below.
3. Build: `python3 -I scripts/geonames/build_city_data.py <dir>` (about 15 s). If it stops on
   `judea_samaria.tsv`, decide the new `STLMT` places, and repeat steps 2 and 3 of its method.
4. Test: `python3 -I scripts/geonames/test_build_city_data.py`, then the app's unit tests
   (`CityRepositoryTest` checks the asset: zones parse, overrides applied, known cities).
5. Check the APK size and commit the asset, `sources.sha256` and any override changes together.

Current download: **2026-12-16** (71,895 places, 5,799 Hebrew names, 371 zones, 596 counties;
`admin2Codes.txt` was added to the same download directory on 2026-12-16 for TASK-81).

## Tests

`test_build_city_data.py` builds a fixed sample of real GeoNames rows (`testdata/source`) twice
and compares the output with `testdata/expected` byte for byte. After an intended change in
the output, run it with `UPDATE_EXPECTED=1` and review the diff.
`testdata/normalize_cases.tsv` and `testdata/fold_cases.tsv` are shared with the Kotlin
`CityNormalizerTest`, so both sides normalize and fold the same way.
