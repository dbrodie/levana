# Bundled city data (GeoNames, Wikidata)

The city picker, the Cities settings and the time-zone fallback city use the files in
`app/src/main/assets/geonames/`. This folder holds everything needed to recreate them from
scratch: the generator, its hand-maintained inputs, pinned Wikidata snapshots and the tests.

- Places, English names, regions, counties, coordinates, zones: **GeoNames**
  (<https://www.geonames.org/>), [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/).
  It is the list of places, except the few in `additions.tsv`.
- Hebrew names of places and counties GeoNames has none for: **Wikidata**
  (<https://www.wikidata.org/>), [CC0](https://creativecommons.org/publicdomain/zero/1.0/).
- A few Israeli communities GeoNames lacks: `additions.tsv`, each with its source (Hebrew
  Wikipedia's article: name and coordinates).

The asset is committed. **The app build never downloads or generates anything** (F-Droid
builds the tagged source and must get the same APK, see `docs/fdroid/`). The generator runs
only when someone refreshes the data, and the same inputs always give byte-identical output.

Contents: [Quick start](#quick-start) · [Prerequisites](#prerequisites) ·
[Inputs](#inputs) · [Pipeline](#pipeline) · [Outputs](#outputs) · [Refreshing](#refreshing) ·
[Tests](#tests) · [Checking a result](#checking-a-result) ·
[Candle-lighting boundaries](#candle-lighting-boundaries-openstreetmap) · [Licences](#licences-and-attribution)

## Quick start

Rebuild the committed asset from the pinned download (no network needed once the files are
there):

```bash
mkdir -p ~/.cache/levana-geonames/2026-12-16      # any new, empty directory outside the repo
cd ~/.cache/levana-geonames/2026-12-16
# Download the six files listed in sources.sha256 (see "Inputs"); GeoNames keeps no old
# versions, so a fresh download only matches the pins on the day they were taken
cd -                                              # back to the repository root
python3 -I scripts/geonames/build_city_data.py ~/.cache/levana-geonames/2026-12-16
git status app/src/main/assets/geonames           # no change: byte-identical
```

The build checks every downloaded file against `sources.sha256` and stops on a mismatch. A
fresh download (different hashes) is a refresh: see [Refreshing](#refreshing).

## Prerequisites

- Python 3.9+ (standard library only; macOS's and any Linux distribution's are fine).
- `shasum` (macOS) or `sha256sum` (Linux) to pin a download.
- About 2 GB of free disk for the download (`alternateNamesV2.zip` is the big one).
- Network access only to download GeoNames and to refresh the Wikidata snapshot. Neither the
  build nor the app needs it.
- To run the app's tests: the Android build environment described in `AGENTS.md`.

Run the scripts with `python3 -I` (isolated mode: nothing from the current or download
directory is imported) and keep the download outside the repository.

## Inputs

### GeoNames download (pinned by `sources.sha256`)

From <https://download.geonames.org/export/dump/>; `sources.sha256` holds the SHA-256 of each:

| File | What is used |
|---|---|
| `cities5000.zip` | Every place with 5,000+ people, worldwide. Its `dem` column is each place's height (step 5). |
| `IL.zip` | Every GeoNames feature in Israel: all its populated places are bundled. |
| `PS.zip` | The Palestinian territories: the Israeli communities in Judea and Samaria listed in `judea_samaria.tsv` and the Jerusalem places in `jerusalem.tsv` are bundled from it, and every place coded `STLMT` must be listed. |
| `admin1CodesASCII.txt` | Region (admin1) names and their GeoNames ids. |
| `admin2Codes.txt` | County (admin2) names and ids (TASK-81; the ids find a county's Wikidata item, TASK-83). |
| `alternateNamesV2.zip` | Alternate names: English, Hebrew and untagged (transliteration) names of places, regions and counties. |

Current download: **2026-12-16** (`admin2Codes.txt` was added to the same download directory
on 2026-12-16 for TASK-81).

### Hand-maintained tables

All are UTF-8 TSV with `#` comment lines. The build stops if an id is not a bundled place (or
a region is not in `admin1CodesASCII.txt`), so a refresh cannot silently lose a fix.

| File | Columns | Purpose |
|---|---|---|
| `judea_samaria.tsv` | id, `WE` or `-`, GeoNames file, feature code, name, note | Which places are Israeli communities in Judea and Samaria (see [below](#how-judea_samariatsv-was-made-and-its-limits)). |
| `jerusalem.tsv` | id, GeoNames file, feature code, name | Bundled places inside Jerusalem's municipal boundary that GeoNames files outside IL.06 (East Jerusalem, the Old City, Shu'fat, Beit Hanina, Sur Bahir, Wadi al-Joz, Yafé Nof, Beit Safafa; owner decision 2026-12-16). An id may not be in both lists. |
| `english_overrides.tsv` | id, English name, `keep`/`drop`, note | Clearly wrong English names: another place's name (GeoNames calls Beitar Illit "Battir", the Palestinian village next to it; `drop` takes that name out of search), an old or incomplete name (Nof HaGalil, Tene Omarim), broken capitalization, an administrative title (*City of Taguig*), the official name of a big community whose usual spelling did not find GeoNames' (Ma'ale Adumim, Modi'in Illit), and names that tell two different communities apart (Ben Shemen Youth Village, Moshav Merhavya). With `keep`, GeoNames' own name stays searchable. An override may name a place that is then merged into another (it decides what the merge compares). |
| `hebrew_overrides.tsv` | id, Hebrew name, English name for reference | The canonical spellings (`specs/SPELLINGS.md`) of cities the app featured before TASK-57.17 where GeoNames differs or has none, clear typos in GeoNames' Hebrew names (GeoNames' own name stays searchable) and a few missing names. It must name the place that stays, not a merged one. |
| `region_overrides.tsv` | `country.admin1`, English name or empty for GeoNames', Hebrew name | Names every Israeli region, so no Israeli place shows a region in another script in the Hebrew UI, and IL.WE reads "Judea and Samaria" / "יהודה ושומרון". |
| `place_overrides.tsv` | id, `merge`/`drop`/`keep`, id merged into (merge only), name, reason | Hand fixes the automatic merge doesn't make (TASK-82, TASK-84): `merge` a place into another however far apart or differently named (its id becomes an alias; also to choose which entry stays), `drop` a place GeoNames has wrongly (no alias), `keep` a place out of the automatic merge. Every line needs a reason. See [Merging near-duplicates](#6-merge-near-duplicates). |
| `additions.tsv` | id, English name, Hebrew name, `country.admin1`, latitude, longitude, time zone, source | Populated places GeoNames lacks (TASK-84: Shilo, Kerem BeYavne). Ids start at 900,000,000 (`ADDITION_ID_BASE`), far above GeoNames' (under 14 million), and are never reused or renumbered (saved cities keep them). Every line needs a source. A community GeoNames has under an old name is renamed with the two override tables instead (Pnei Hever, GeoNames' *Ma'ale Hever*). |
| `coordinate_overrides.tsv` | id, latitude, longitude, name for reference, source | Places GeoNames puts in the wrong spot (TASK-125.2), found by the candle-lighting boundaries: Ir Gannim (2 km west of the neighbourhood, outside Jerusalem) and Qiryat HaTekhniyyon (1 km east of the Technion, outside Haifa). Every line needs a source. See [Coordinates](#5-coordinates). |
| `county_overrides.tsv` | `country.admin1.admin2`, Hebrew name, English name and reason for reference | Hebrew county names (TASK-83) where GeoNames and Wikidata are wrong or read as the city: a Wikidata label of the city's item (Rajkot), a typo (Anne Arundel), an Indian district without "מחוז" (Bhavnagar), Los Angeles County in the city's usual spelling. Only counties in `counties.tsv`. Final: the "מחוז" rule of [step 8](#8-counties) does not apply. |

### Wikidata snapshots (`wikidata_hebrew.tsv`, `wikidata_counties.tsv`)

Columns: GeoNames id, Wikidata item, Hebrew label, sorted by id and item; `#` lines record when
and how it was fetched. It holds Wikidata's Hebrew label (`rdfs:label`, language `he`) of every
item whose GeoNames ID (property P1566) is a bundled place, or a place merged into one, that
has no Hebrew name from GeoNames or `hebrew_overrides.tsv`. The labels are stored as Wikidata
has them; the build decides which to use. It is a pinned snapshot: the build reads only this
file, never the network. `fetch_wikidata_hebrew.py` writes it (see
[Refreshing Wikidata](#refreshing-wikidata)); the query it runs, for each batch of 1,000 ids:

```sparql
SELECT ?gn ?item ?label WHERE {
  VALUES ?gn { "293106" "2636804" ... }
  ?item wdt:P1566 ?gn ; rdfs:label ?label .
  FILTER(LANG(?label) = "he")
}
```

The current snapshot (2026-12-16) asked for 66,078 ids and holds 9,794 labels for 9,775 of
them.

`wikidata_counties.tsv` (TASK-83) has the same columns and query, for counties: the GeoNames
ids (from `admin2Codes.txt`) of the counties `counties.tsv` bundles that have no Hebrew name
from GeoNames or `county_overrides.tsv`, nothing else. The 2026-12-16 snapshot asked for 451
ids and holds 123 labels, one each.

## Pipeline

`build_city_data.py <download-dir> [--out <dir>]` runs these steps in order (about 10 s):

### 1. Verify the download

Each file's SHA-256 must match `sources.sha256`.

### 2. Select places

Every feature of class P (populated place) in `cities5000` and `IL`, and the `PS` places listed
`WE` in `judea_samaria.tsv` or in `jerusalem.tsv`. Abandoned, destroyed and historical places
(PPLQ, PPLW, PPLH, PPLCH) are left out. A place in two files is taken once. Then the places
of `additions.tsv` (feature PPL, no population; Israeli ones get `Asia/Jerusalem`); the build
stops if an id is taken, a region is not in `admin1CodesASCII.txt` or a line has no source.
Coverage is a
deliberate owner decision (2026-12-16): raising the 5,000 floor would drop communities such as
New Square, Cedarhurst, Highland Park NJ, Beachwood OH, Edgware and Caulfield.

### 3. Israel, Judea and Samaria, Jerusalem

- Israeli communities in Judea and Samaria (`judea_samaria.tsv`) are labelled Israel, region
  IL.WE "Judea and Samaria" / "יהודה ושומרון", whether GeoNames files them under IL.WE,
  another Israeli district or PS ("West Bank"). The build stops if a `PS` place coded `STLMT`
  is not listed (`WE` or `-`).
- Places in `jerusalem.tsv` are labelled Israel, Jerusalem District (IL.06). Other PS places
  (Palestinian towns, including those next to Jerusalem such as Abu Dis, al-Eizariya and
  Bethlehem) keep GeoNames' labels.
- A relabelled place loses its GeoNames county, which belongs to the region it was filed
  under.
- Every Israeli place gets `Asia/Jerusalem`: GeoNames gives a few a neighbour's zone
  (`Asia/Hebron`, `Asia/Damascus`), whose daylight-saving dates differ.

### 4. Names

Read from `alternateNamesV2.txt`, for places, regions and counties:

- **English name**: `english_overrides.tsv`, else GeoNames' preferred English name, else its
  name. Elsewhere than Israel names keep GeoNames' spelling (accents, Vietnamese tone marks,
  Arabic transliteration, real apostrophes).
- **Israeli English names** (TASK-80): GeoNames spells most in a scholarly romanization
  (*Kfar H̱abad*, *Miẕpé Yeriẖo*, *Qiryat Arba‘*). Without a preferred English name, an English
  alternate that is the same name in a more usual spelling is used (equal under `fold()` and
  with no more romanization marks: *Kfar Chabad*, but not *Teverya* for Tiberias or *Ashqelon*
  for Ashkelon); then every diacritic is dropped and quote marks are dropped at the edge of a
  word and written `'` inside one (*Mizpe Yeriho*, *Qiryat Arba*, *Giv'at Ze'ev*). GeoNames'
  own spelling stays a search key.
- **Hebrew name** (GeoNames): the preferred `he` name, else another `he` name (in Israel also
  untagged Hebrew-script names, which elsewhere may be Yiddish), ranked plain before short,
  colloquial or historic and without niqqud first; among equals the spelling GeoNames lists
  most often. Cleaned: no niqqud or direction marks, geresh/gershayim instead of quote marks
  (two apostrophes count as gershayim). Steps 6 and 7 add further sources.
- **Search keys**: the ASCII name, English alternate names, up to six Latin-script variants
  without a language (transliterations such as *Bene Beraq*) and the Hebrew names, normalized
  as in `normalize()` (= `CityNormalizer.kt`): lower case, no accents, niqqud or apostrophes,
  other punctuation a single space.
- **Folding** (TASK-80): the app also folds the Latin keys of Israeli places and the query with
  `fold()` (= `CityNormalizer.fold`): q, c → k; w → v; kh (so ch) → h; tz, ts → z; th → t;
  ei → e; initial yi → i, other y → i; doubled letters single; a final h after a vowel and an
  e between two consonants dropped. *Kochav Yaakov* and *Kokhav Ya‘aqov* both become
  `kohav yakov`. Only Israeli places are folded (folding every place changed the first result
  of common searches elsewhere: *Ne* → Nanjing). The asset is not folded; the app folds the
  keys when it loads it.

### 5. Coordinates

Latitude and longitude are kept to 0.001° (at most 111 m, under half a second of sunrise or
sunset). **No elevation for the zmanim**: every zman the app shows uses sea-level sunrise and
sunset (KosherJava's `useElevation` is off), so new cities get elevation 0; saved cities and GPS
fixes keep theirs (DRAFT-8 notes the Tisha B'Av start as the one exception).

**Height for candle lighting** (TASK-132): each place keeps a height in metres, the last
column of `places.txt` and `zones.tsv`, saved with a city as `Location.placeHeight`. Only
candle lighting reads it, and only when the user counts a fixed number of minutes from the
sunset at the city's height (a custom with a height of its own, like Jerusalem's 786 m, uses
that). It is GeoNames' `dem` column, the digital elevation model (SRTM3, else GTOPO30) at the
place's point: filled for every place, so every height comes from one model. GeoNames' own
`elevation` column, filled by hand for few places, is not used. Below sea level is 0 (Tiberias,
the Dead Sea); GeoNames' no-data value (-9999, over water) and the places of `additions.tsv`
have no height (empty), and the app then counts from sea level. A place moved by
`coordinate_overrides.tsv` keeps GeoNames' height. The column adds about 105 kB to the
compressed asset. GPS altitude is never used for candle lighting: it varies from fix to fix
and can be below zero (DRAFT-47).

`coordinate_overrides.tsv` replaces GeoNames' coordinates of the places it lists, before the merge
(TASK-125.2). A neighbourhood GeoNames puts outside its own city would get the wrong
candle-lighting custom, since the custom follows the municipal boundary (see
[Candle-lighting boundaries](#candle-lighting-boundaries-openstreetmap)). To find such places,
list the bundled neighbourhoods (population 0) of a city's district that fall outside its
boundary and compare each with its Wikipedia or OpenStreetMap position; in the 2026-12-16 data
Ir Gannim was the only one in Jerusalem's district. TASK-132 added Beitar Illit itself: GeoNames
has it at 31.700, 35.117 (rounded to the minute), in a hole of its municipal boundary.

### 6. Merge near-duplicates

TASK-82. GeoNames has some places twice: a census-designated place and the township around it
(the Pennsylvania Springfields, 1.4 km apart), an Israeli settlement as both `STLMT` and `PPL`
(Talmon, Dolev, Oranit, Har Adar…), a city and its administrative seat. They would show as two
identical rows.

1. **Hand fixes** from `place_overrides.tsv`: `drop` removes the place; `merge` merges it into
   the given place.
2. **Automatic merge**: places of one country and admin1 that lie within `MERGE_KM` (6 km) of
   each other and whose names are alike are one place. Alike (TASK-84, `merge_places()`):
   - the same English name (step 4, after overrides) up to spelling: equal under
     `merge_key()`, i.e. `normalize()` and `fold()` (*Herzliyya Pituah* / *Herzliya Pituah*,
     *Kāshān* / *Kashan*, *Otni'el* / *Otniel*), except that words that could be Roman numerals
     are not folded (*Budapest XXI.* / *XXII. kerület*, *Waldstadt I* / *II* stay apart);
   - or the same Hebrew name (`hebrew_overrides.tsv`, GeoNames, else the Wikidata label of
     step 7, before its wrong-match check) and English names that `similar_names()` finds alike
     (*Nahali'el* / *Nahliel*, both נחליאל; *Qalya* / *Nahal Kalya*). Different places that
     merely share a Hebrew name (two *Amidar* housing estates, both עמידר) are not merged: the
     English names differ, or a `keep` line separates them.

   Going from the most populous (tie: the lower id), each place joins the first place already
   kept within 6 km that it is alike, or is kept. Places marked `keep` are never merged into
   another. Where the tie would keep the worse-named entry (*Noqedim* over *Nokdim*, the
   borough over the city of Londonderry), a `merge` line picks the other.

The place that stays keeps its own names, coordinates, zone and population; the merged places'
names become extra search keys, and their Hebrew name is used if the kept place has none. Each
merged id becomes an **alias** of the kept one (`aliases.tsv`), so a city saved with it still
finds its entry (the app reads the kept place's Hebrew name and marks it saved in the picker).
A dropped place has no alias: it was a different place, and a city saved with it keeps its own
stored name and coordinates.

Why 6 km: in the 2026-12-16 download, 31 same-name groups lie within 6 km and each is one place
entered twice (the farthest are Sammamish WA 5.2 km, La Ceiba 5.5 km and Ma'ale Adumim's
second entry 5.6 km); the next group is 9 km apart, two different Holon neighbourhoods. Two
pairs within range are distinct communities and are told apart by name instead
(`english_overrides.tsv`: Ben Shemen youth village / moshav, Merhavya moshav / kibbutz). The
far-apart groups (same name and region, more than 6 km apart: 416 in that download) were
reviewed by hand, looking first at pairs in the same county or with exactly the same population
(GeoNames sometimes copies a town's population to a far-away namesake); the clear errors are in
`place_overrides.tsv`, and the rest are real, separate places. The TASK-82 result: 30 places
merged (aliases), 3 dropped.

TASK-84 (same download) added alike names and more hand fixes: 101 places merged, 4 dropped.
The 71 new merges were each checked (list in the TASK-84 notes): 40 automatic, 19 of them
in Israel (*Herzliyya Pituah*, *Nahali'el*, *Nahal Kalya*, *Otni'el*, *Bet El*…) and 21
elsewhere (respellings such as *Bañga* / *Banga* and *Dzerzhinskiy* / *Dzerzhinsky*, a city and its seat such as
*Kāshān*, *Londonderry*; the farthest *Adolfo Ruiz Cortines*, 6.0 km, with nearly equal
populations), and 31 by hand: GeoNames' sub-entries of Israeli communities (*Talmon C*,
*Bet Horon B*, *Elqana D*, *Barqan B*…), respellings the rules miss (*Chorazim* / *Korazim*,
*Qadima* and *Kadima* into *Kadima Zoran*), *Lexington-Fayette*, *Petrodvorets* (Peterhof's
Soviet name) and two Budapest districts listed under both names. *Shimron* is dropped (the
depopulated Simuniyya by Tel Shimron: no community has that name). *Talmon B* is not merged:
GeoNames' Hebrew name for it is נריה, the community Neria, and it is named so.

### 7. Hebrew names from Wikidata

TASK-82. A place with no Hebrew name from `hebrew_overrides.tsv` or GeoNames (its own, then its
merged places') gets Wikidata's Hebrew label from `wikidata_hebrew.tsv` (its own id, then its
merged places'). Where Wikidata has several items for one id, the lowest-numbered item with a
usable label wins. A label is used as follows (`wikidata_label()`):

- Disambiguation in the style of Hebrew Wikipedia titles is removed: a trailing parenthesis
  (*קירובסק (מחוז מורמנסק)* → *קירובסק*), anything after a comma (*ברדה, אזרבייג'ן* → *ברדה*) and
  the city before a slash (*שיקגו/פילזן* → *פילזן*, a neighbourhood).
- It is cleaned like GeoNames' Hebrew names (niqqud, quote marks).
- A label that is not then made of Hebrew letters only is refused (Latin labels, Tifinagh,
  *בודפשט מחוז XIII*).
- A wrong match is refused (`wikidata_for_places()`): Wikidata sometimes gives a place's
  GeoNames id to the item of the city it belongs to or of its region (Harrow → *לונדון*,
  Sparks NV → *נבדה*, Yamada → *איווטה*, Iwate). A name that is already the Hebrew name of
  something else in the place's region (a place named by GeoNames or the overrides, the region
  itself, a county) is refused, unless their English names are alike (`similar_names()`: a
  shared or nearly equal word, folded, generic words such as *County* left out; Pärnu in
  Pärnumaa, Ta‘izz in Taiz, The Bronx in Bronx County). Right names this refuses, and wrong
  labels it can't detect, are set in `hebrew_overrides.tsv` (Staten Island, Al Khawr; Stratford
  NJ, whose Wikidata label reads *Stanford*).

2026-12-16 (TASK-82): 9,753 places got a Hebrew name from Wikidata, taking the bundled Hebrew
names from 5,796 to 15,552 (after TASK-84's merges: 9,737 and 15,524); 10 labels were refused
as not Hebrew and 10 as wrong matches (2 of them right,
now in the overrides). A random sample of 40, all 16 Israeli additions and every Wikidata name
that another place in the same country shares (36 groups, mostly real homophones such as
Tempe/Tampa) were checked by hand. TASK-84 checked the 16 Israeli ones against Hebrew Wikipedia
(the article at the entry's coordinates): 14 are right; *Fiq* (פיק, the Syrian village
abandoned in 1967) lies 180 m from kibbutz Afik, which GeoNames lacks, so the entry is named
Afik / אפיק; *Shimron* (תל שמרון) is dropped (see step 6). The Hebrew name is also a search
key, so these places are now
found by their Hebrew name.

### 8. Counties

TASK-81. Results show "Region, Country" to tell same-named places apart. Where two places in
one region share a name (in English, or in Hebrew: the Hebrew name, else the English one) and
GeoNames puts them in different counties (admin2), their counties are bundled, and the app adds
the county to the results that would otherwise read alike (*Brentwood / Los Angeles County,
California, United States*); every other row stays as it is. The English county is GeoNames'
admin2 name (Israeli ones without romanization marks, like place names). Computed after the
merge and the Wikidata names (a Hebrew name can make two places alike in Hebrew).

The Hebrew county (TASK-83, `county_hebrew()`): `county_overrides.tsv`, else GeoNames' `he`
name of the county (ranked like place names), else Wikidata's label from
`wikidata_counties.tsv` (by the county's GeoNames id; disambiguation dropped and Hebrew letters
only, as in [step 7](#7-hebrew-names-from-wikidata)), else none and the app shows the English
county. A US county whose English name ends in *County* and whose Hebrew name does not start
with "מחוז" gets it, so the row does not read as the city the county is named after (GeoNames
calls Kern County "קרן": *מחוז קרן*). Other countries' units stay as they are: many are a city
(Derby, Liverpool, Shenzhen, Toluca, São Paulo) or are named like one in Hebrew too (Kent,
Surrey), and the US *City of Baltimore* is a city.

2026-12-16 (TASK-83): 478 counties are bundled (for 603 places; 474 for 599 after TASK-84's
merges); 23 had a Hebrew name from GeoNames, 150
have one now: 123 from Wikidata, 4 from `county_overrides.tsv` (plus Los Angeles County's
spelling) and Kern County's "מחוז" from the rule. All 127 added or changed names were checked
by hand; 3 Wikidata labels were wrong (Rajkot's is the city's item, Camarines Sur reads
"Camarines islands", Anne Arundel has a typo) and one Indian district's (Bhavnagar) lacked
"מחוז": all four are in the overrides. The other 328 counties show in English.

### 9. Zone fallback cities

For each time zone, the most populous place that is not a city section (PPLX): the device's
city before a location fix.

### 10. Write the files

See [Outputs](#outputs). The build prints the counts, e.g.
`71792 places (101 merged into another), 15524 Hebrew names (9737 from Wikidata), 3743 regions,
371 zones, 599 places with a county (474 counties, 150 in Hebrew)`.

## Outputs

`app/src/main/assets/geonames/`, all UTF-8 with `\n` line ends:

| File | Content |
|---|---|
| `places.txt` | Column-wise. Line 1: `levana-places-2<TAB><count>`. Lines 2–11: one column each, values separated by tabs, places ordered by country, admin1, id: id (difference from the previous id), English name, country code, admin1 code, latitude, longitude (thousandths of a degree, difference from the previous place), time zone, population, extra search keys (`\|`-separated; the normalized English and Hebrew names are left out, the app derives them), height in metres (empty when unknown, step 5). Column-wise and delta-encoded, it compresses to about 1.4 MB in the APK. Read by `CityTable.parse`. |
| `hebrew.tsv` | GeoNames id, Hebrew name; sorted by id. Places without one show their English name in the Hebrew UI too. |
| `regions.tsv` | `country.admin1`, English name, Hebrew name (may be empty). |
| `counties.tsv` | GeoNames id of the place, English county, Hebrew county (may be empty); sorted by id. Only places a same-named place in their region needs telling apart from. |
| `zones.tsv` | Time zone, id, English name, country, admin1, latitude, longitude (thousandths), population, height: one fallback city per zone, most populous first. Small, so it is read without loading `places.txt`. |
| `aliases.tsv` | Merged id, id of the place that stayed; sorted by merged id. `CityRepository.localize` resolves a saved city's id through it. |

A saved city stores its own name, coordinates, zone, GeoNames id, country and region codes
(`Location`), so the asset only supplies its names in the app language; changing or merging a
place never moves a saved city.

## Refreshing

### Refreshing GeoNames

1. Download into a new, empty directory outside the repository: `cities5000.zip`, `IL.zip`,
   `PS.zip`, `admin1CodesASCII.txt`, `admin2Codes.txt` and `alternateNamesV2.zip` from
   <https://download.geonames.org/export/dump/>. GeoNames updates them daily and keeps no old
   versions, so keep the directory (e.g. `~/.cache/levana-geonames/<date>`) for as long as the
   pins are current.
2. Pin it: `(cd <dir> && shasum -a 256 cities5000.zip IL.zip PS.zip admin1CodesASCII.txt alternateNamesV2.zip admin2Codes.txt) > scripts/geonames/sources.sha256`,
   and update the download date in this README.
3. Build: `python3 -I scripts/geonames/build_city_data.py <dir>`. It stops when a table no
   longer fits the download:
   - `judea_samaria.tsv`: decide (`WE` or `-`) for new `PS` places coded `STLMT`, and repeat
     steps 2 and 3 of [its method](#how-judea_samariatsv-was-made-and-its-limits).
   - An override naming an id that is gone, or that is now merged into another place: move or
     remove the line.
   - `additions.tsv` naming an id GeoNames now has, or a place GeoNames now lists: remove the
     line (a saved city keeps its stored data; merge the GeoNames entry by hand if needed).
   - `wikidata_hebrew.tsv` naming ids that are no longer bundled, or `wikidata_counties.tsv`
     naming counties no longer in `counties.tsv`: refresh it (next section).
   - `county_overrides.tsv` naming a county no longer in `counties.tsv`: remove the line.
4. Refresh both Wikidata snapshots (next section): places and counties without a Hebrew name
   change with the download.
5. Review the merge: compare `aliases.tsv` with the previous one (every new alias is a place
   no longer listed on its own: check that it is the same place and that the entry kept has
   the better name), and look for new far-apart same-name groups that are clearly errors
   (`place_overrides.tsv`). Keep the table small.
6. Run the [tests](#tests), [check the result](#checking-a-result) and commit the asset,
   `sources.sha256`, the snapshots and any table changes together.

### Refreshing Wikidata

On its own (to pick up new Wikidata labels) or after a GeoNames refresh:

```bash
python3 -I scripts/geonames/fetch_wikidata_hebrew.py <download-dir>   # ~7 min, 67 queries
python3 -I scripts/geonames/build_city_data.py <download-dir>
python3 -I scripts/geonames/fetch_wikidata_hebrew.py --counties <download-dir>   # ~20 s, 1 query
python3 -I scripts/geonames/build_city_data.py <download-dir>
git diff --stat scripts/geonames/wikidata_*.tsv app/src/main/assets/geonames/
```

Fetch the counties after the places and the build: which counties are bundled depends on the
places' Hebrew names. `--counties` builds into a temporary directory without the county
snapshot and asks for the ids `build()` returns (bundled counties without a Hebrew name from
GeoNames or `county_overrides.tsv`). Adding a county override makes its id drop out at the next
county fetch; the build does not mind it staying in the snapshot meanwhile.

The fetch works out the ids exactly as the build does (bundled places, after the merge, with
no Hebrew name from GeoNames or the overrides, and the ids merged into them) and queries the
public endpoint <https://query.wikidata.org/sparql> in batches of 1,000, with a generic
User-Agent, a pause between batches and retries. Review a sample of the new names in
`hebrew.tsv` (Hebrew script, no disambiguation left, the right place), and the names another
place in the same country or region now shares, before committing.
Wrong Wikidata labels are fixed in `hebrew_overrides.tsv` (or on Wikidata, then refresh). For
counties, read every new or changed Hebrew county in `counties.tsv` (a few hundred at most):
the label of the county, not of its main city, and a US *County* reading as a county; fix
others in `county_overrides.tsv`.

## Tests

```bash
cd scripts/geonames && python3 -m unittest test_build_city_data   # or: python3 -I scripts/geonames/test_build_city_data.py
```

`test_build_city_data.py` builds a fixed sample of real GeoNames rows (`testdata/source`, the
unused alternatenames column emptied) with its own small tables (`testdata/*.tsv`, including a
test Wikidata snapshot whose items are made up) twice, and compares the output with
`testdata/expected` byte for byte. Other tests cover each rule: selection, names, folding,
Judea and Samaria and Jerusalem, counties and their Hebrew names (overrides, GeoNames,
Wikidata, the "מחוז" rule, the table checks), the merge (same name, alike names, Roman
numerals, same Hebrew name) and its overrides, aliases, additions and the Wikidata labels.
After an intended change in the output, run it with `UPDATE_EXPECTED=1` and
review the diff. `testdata/normalize_cases.tsv` and `testdata/fold_cases.tsv` are shared with
the Kotlin `CityNormalizerTest`, so both sides normalize and fold the same way.

The app's unit tests check the real asset (`set -a && . ./.env && set +a && ./gradlew
:app:testDebugUnitTest`): `CityRepositoryTest` (search ranking, known cities, overrides applied,
Judea and Samaria, counties and their Hebrew names, merged duplicates, aliases, Wikidata names,
TASK-84's merges, additions and renamed communities, zones parse),
`CityTableTest`, `CityNormalizerTest` and `CityPickerViewModelTest` (a city saved with a merged
id shows as saved).

## Checking a result

- **Reproducible**: build twice (or rebuild after committing); `git status` shows no change in
  `app/src/main/assets/geonames/`.
- **Counts**: compare the printed line with the one above; a large change needs a reason.
- **Size**: `ls -l app/src/main/assets/geonames/` and the APK
  (`./gradlew :app:assembleRelease`, then `ls -l app/build/outputs/apk/release/`). `places.txt`
  compresses to about 1.3 MB; TASK-82 added 80 KB to the release APK (7,178,580 → 7,260,089
  bytes), nearly all of it the Wikidata Hebrew names. TASK-84 made the asset 2.2 KB smaller
  (places.txt −2,640 bytes, hebrew.tsv −649, counties.tsv −75, aliases.tsv +1,113).
- **Sample searches** in the app (English and Hebrew UI): Springfield (Missouri first; one row
  for Pennsylvania), Brentwood (two California rows with their counties; in Hebrew
*מחוז לוס אנג׳לס* and *מחוז קונטרה קוסטה*), Alta Sierra (*מחוז קרן*, *מחוז נבאדה*), Talmon and Har Adar
  (one row each, Judea and Samaria, Israel), Herzliya Pituah and Nahali'el (one row each),
  Shilo, Carmel (the Judea and Samaria moshav in the top 5), Kochav Yaakov, Kiryat Arba,
  Beitar Illit, Old City
  (Jerusalem District), Bethlehem (West Bank), New Square, Edgware, and a Hebrew search for a
  name from Wikidata (e.g. הרצליה פיתוח).
- **Diff review**: `git diff --word-diff app/src/main/assets/geonames/hebrew.tsv`,
  `counties.tsv` and `aliases.tsv` are small enough to read.

## How `judea_samaria.tsv` was made, and its limits

No GeoNames field separates Israeli communities from Palestinian towns cleanly, so the list
is explicit and reviewed by hand (2026-12-16 download):

1. Every populated place in `PS` with feature code `STLMT` ("Israeli settlement", 193 places)
   is listed. 179 are marked `WE`, including GeoNames' duplicate and old entries of the same
   community (e.g. *Talmon C*, *Bet El B*; those within 6 km of the main entry and named alike
   are merged into it, step 6). 14 are marked `-`: Jerusalem neighbourhoods GeoNames also codes
   `STLMT` (Mamilla in West Jerusalem, French Hill, Har Homa, Neve Ya'akov…; the Israeli file has
   its own entries for the Jerusalem neighbourhoods), a park, a yeshiva, an industrial zone and
   *Jiftlik*, which could not be identified (the Arabic name of the Palestinian village next
   to it).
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

The build stops when a `PS` place coded `STLMT` is missing from the list, so a refreshed
download cannot add one unnoticed. It does not notice new Israeli communities GeoNames codes
otherwise (steps 2 and 3 need repeating by hand), and IL.WE places are labelled "Judea and
Samaria" as GeoNames has them (except the two Jerusalem neighbourhoods in `jerusalem.tsv`),
including Shilat, in the former no man's land.

## Candle-lighting boundaries (OpenStreetMap)

Candle lighting follows the local custom (TASK-125, TASK-132): each place's minutes and the
sunset they count from, as its rabbinate chose (`CandleLightingCustom`). A place is matched to
its custom by municipal boundary, so a bundled city, a Jerusalem neighbourhood and a GPS fix
resolve alike, and Ramot is Jerusalem while Mevaseret Zion is not (`CandleLightingCustoms`,
`app/src/main/java/ninja/doskey/app/levana/domain/candle/`).

- **Source**: the OpenStreetMap elements listed in `RELATIONS` in `build_candle_boundaries.py`.
  - Municipalities (`boundary=administrative`, `admin_level=8` relations, those inside the Green
    Line tagged `source=Israel Ministry of Interior`): Jerusalem 1381350, Petah Tikva 1382816,
    Haifa 1387888, Zikhron Ya'akov 1392828, Safed 1379335, Tel Aviv-Yafo 1382494, Bnei Brak
    1382817 (TASK-125); Beitar Illit 10044900, Emanuel 11992970, Beit El 2265371 (no `source`
    tag), Tiberias 1387273, Kiryat Ata 1387454, Kiryat Bialik 1387456, Kiryat Motzkin 1387964,
    Kiryat Yam 1387931, Nahariya 1932164, Karmiel 1387990, Ma'alot-Tarshiha 1404529, Kiryat
    Ye'arim 1381559, Netivot 1379103, Ofakim 1379102, Ramat Gan 1382493, Givatayim 1382923,
    Ashdod 1380013 (TASK-132).
  - Place areas, where OSM has no municipality (TASK-132): Modiin Illit, a city with no
    `admin_level=8` relation in OSM (way 220261637, `place=city`); Meron, a moshav of the Merom
    HaGalil regional council (relation 21217586, `place=village` multipolygon); Tel Zion, the
    Haredi part of Kokhav Ya'akov in the Mateh Binyamin regional council (way 94532257,
    `place=village`). A place area is OSM's outline of the built-up place, not a legal
    boundary.
  - The Ministry's own layer on data.gov.il was not used: its downloads refuse scripted clients
    (CloudFront 403, 2026-12-21). Found by name with OSM Nominatim (TASK-132).
- **Licence**: (c) OpenStreetMap contributors, ODbL 1.0. The generated
  `CandleLightingBoundaries.kt` is a derivative database under ODbL; attributed in
  `THIRD_PARTY_NOTICES.md` (text in `scripts/generate_third_party_notices.py`).
- **Download**: `python3 -I scripts/geonames/build_candle_boundaries.py --fetch <dir>` saves
  each `<relation|way>/<id>/full` from the OSM API and prints its SHA-256; the pins in
  `candle_boundaries.sha256` are for the 2026-12-22 download (element versions are in the
  generated file's comments). The download is not committed. The API's files name the server
  that answered, so a new download of unchanged elements has new hashes: the TASK-125 cities
  were refetched for TASK-132 at the same relation versions and their generated boundaries did
  not change.
- **Build**: `python3 -I scripts/geonames/build_candle_boundaries.py <dir>` checks the pins
  and writes `CandleLightingBoundaries.kt` (about 2 minutes, most of it the check below).
- **Simplification**: the outer and inner ways are joined into rings (Jerusalem has two outer
  rings and two holes: Ramat Rachel and land by Beit Zayit, both Mateh Yehuda), projected to
  metres and simplified with Douglas-Peucker at 40 m, so the simplified boundary is within 40 m
  of OSM's everywhere and keeps only OSM vertices; a ring that would cross itself or another is
  redone at half the tolerance (TASK-132: Tiberias at 10 m, a few of Beitar Illit's and
  Nahariya's rings at 20 m). The script prints, per place, the vertex counts and the farthest
  point of a 25 m grid where the simplified and full boundaries disagree (8–37 m). 2026-12-22
  result: 12,679 OSM vertices → 2,262 (the TASK-125 cities as before, 916; Beitar Illit 230,
  Tiberias 171, Karmiel 111, Ma'alot-Tarshiha 108, Ramat Gan 82, Kiryat Ata 80, Ashdod 80,
  Nahariya 78, Netivot 68, Emanuel 66, Kiryat Bialik 45, Modiin Illit 45, Givatayim 32, Meron 28,
  Beit El 27, Kiryat Yam 20, Ofakim 20, Tel Zion 20, Kiryat Ye'arim 18, Kiryat Motzkin 17).
  The generated file grew from 314 to about 900 lines. With the city heights, the unsigned
  release APK grew from 7,428,653 to 7,582,721 bytes (+154 KB: `places.txt` +105 KB compressed,
  code +33 KB, strings +15 KB).
- **Tests**: `test_build_candle_boundaries.py` (ring joining, simplification bound, holes, a
  closed way, pins) and the app's `CandleLightingCustomsTest` (the table, the cities and new
  towns, Jerusalem's neighbourhoods including `jerusalem.tsv`, GPS points, the towns just
  outside, fixes without a country, places abroad, and every bundled place).
- **Refreshing**: fetch, check that the elements are still the municipalities or places (the
  tags in the generated comments), update the pins, build, and read the diff of the generated
  file and the printed report. A new custom place needs its element in `RELATIONS`, a constant
  in `CandleLightingCustom` (minutes, sunset, height), an entry in `CandleLightingCustoms`, a
  name in the strings (`candle_custom_*`) and Settings' table follows.

## Licences and attribution

- **GeoNames**: CC BY 4.0. Attributed in the app (About → city data, linking to GeoNames) and
  in `THIRD_PARTY_NOTICES.md` (generated by `scripts/generate_third_party_notices.py`; edit the
  text there), which also lists the changes Levana makes and the tables that make them. Keep
  both when changing the data.
- **Wikidata**: CC0 1.0 (public domain dedication); no attribution required. It is credited in
  `THIRD_PARTY_NOTICES.md` anyway. The snapshots hold only the labels of the places and
  counties Levana bundles.
- **OpenStreetMap** (candle-lighting boundaries): ODbL 1.0, see
  [above](#candle-lighting-boundaries-openstreetmap).
- The scripts, tables and tests in this folder are part of Levana (MIT).
