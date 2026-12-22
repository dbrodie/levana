#!/usr/bin/env python3
"""
Build Levana's bundled city data (app/src/main/assets/geonames/) from a GeoNames download.

    python3 -I scripts/geonames/build_city_data.py <download-dir>

<download-dir> holds the six GeoNames files listed in scripts/geonames/sources.sha256, as
downloaded from https://download.geonames.org/export/dump/ (see scripts/geonames/README.md).
Their SHA-256 must match sources.sha256: the asset is only ever built from the pinned download.
The output depends only on those files, the hand-maintained tables beside this script
(hebrew_overrides.tsv, english_overrides.tsv, region_overrides.tsv, judea_samaria.tsv,
jerusalem.tsv, place_overrides.tsv, county_overrides.tsv, additions.tsv, coordinate_overrides.tsv) and the pinned Wikidata snapshots
(wikidata_hebrew.tsv, wikidata_counties.tsv; refreshed separately by fetch_wikidata_hebrew.py),
so running the script twice gives
byte-identical files. The app build never runs this script and never downloads anything.

Data: GeoNames (https://www.geonames.org/), CC BY 4.0; Hebrew names Wikidata
(https://www.wikidata.org/) fills in, CC0.

Places: cities5000 (every place with 5,000+ people, worldwide) plus every populated place
(feature class P) in Israel's file IL and every Israeli community in Judea and Samaria in the
Palestinian territories' file PS (judea_samaria.tsv), without abandoned, destroyed or
historical places. Israeli communities in Judea and Samaria are labelled IL.WE ("Judea and
Samaria") and places inside Jerusalem's municipal boundary IL.06 (Jerusalem District),
whichever country and region GeoNames files them under (jerusalem.tsv), and every Israeli
place has Israel's time zone. Israeli places' English names are shown without romanization
marks, in GeoNames' English spelling where it has one for the same name. Places of one region
within MERGE_KM of each other whose names are alike (the same English name up to spelling, or
the same Hebrew name) are one entry (the most populous; place_overrides.tsv handles the
oddities), and the ids of the merged entries are aliases of the kept one. additions.tsv adds a
few Israeli communities GeoNames lacks.

Output, UTF-8, '\n' line ends (the format is described in README.md):
  places.txt   column-wise: a header line ("levana-places-2", count), then one line per column,
               values separated by tabs, places ordered by country, admin1 and id:
               id (difference from the previous id), English name, country code, admin1 code,
               latitude and longitude in thousandths of a degree (difference from the
               previous place), time zone, population, extra search keys ('|'-separated;
               the normalized English and Hebrew names are left out, the app derives them),
               height in metres (see height())
  hebrew.tsv   id, Hebrew name; for places with one (the overrides, else GeoNames' 'he' names,
               else Wikidata's Hebrew label)
  regions.tsv  country.admin1, English name, Hebrew name (may be empty)
  zones.tsv    zone, id, English name, country, admin1, latitude, longitude (thousandths),
               population, height: the most populous place (not a city section) of each zone,
               ordered by population, then zone; the device's time-zone fallback city
  counties.tsv id, English county, Hebrew county (may be empty): the county (GeoNames admin2)
               of each place that another place in its region shares its name with (in
               English or Hebrew), when their counties tell them apart; sorted by id. The
               Hebrew county: county_overrides.tsv, else GeoNames', else Wikidata's label; a
               US "... County" gets "מחוז" if its Hebrew name lacks it
  aliases.tsv  dropped id, kept id: places merged into another, so a city saved with the
               dropped id still finds its entry; sorted by dropped id

Uses only the Python standard library.
"""

from __future__ import annotations

import argparse
import difflib
import hashlib
import io
import math
import sys
import unicodedata
import zipfile
from dataclasses import dataclass, field
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent.parent
DEFAULT_OUT = ROOT / "app" / "src" / "main" / "assets" / "geonames"
OVERRIDES = HERE / "hebrew_overrides.tsv"
ENGLISH_OVERRIDES = HERE / "english_overrides.tsv"
REGION_OVERRIDES = HERE / "region_overrides.tsv"
JUDEA_SAMARIA = HERE / "judea_samaria.tsv"
JERUSALEM = HERE / "jerusalem.tsv"
PLACE_OVERRIDES = HERE / "place_overrides.tsv"
WIKIDATA_HEBREW = HERE / "wikidata_hebrew.tsv"
COUNTY_OVERRIDES = HERE / "county_overrides.tsv"
WIKIDATA_COUNTIES = HERE / "wikidata_counties.tsv"
ADDITIONS = HERE / "additions.tsv"
COORDINATE_OVERRIDES = HERE / "coordinate_overrides.tsv"
SOURCES = HERE / "sources.sha256"

# Abandoned, destroyed, historical places: not somewhere anyone sets as their city
EXCLUDED_FEATURE_CODES = {"PPLQ", "PPLW", "PPLH", "PPLCH"}
# City sections (neighbourhoods, boroughs) are searchable but never a zone's fallback city
SECTION_FEATURE_CODE = "PPLX"
# GeoNames' code for an Israeli settlement; every PS place with it must be in judea_samaria.tsv
SETTLEMENT_FEATURE_CODE = "STLMT"
ISRAEL, JUDEA_SAMARIA_ADMIN1, JERUSALEM_ADMIN1 = "IL", "WE", "06"
# Israel has one time zone; GeoNames gives a few Israeli places a neighbour's (Asia/Hebron,
# Asia/Damascus), whose daylight-saving dates differ
ISRAEL_ZONE = "Asia/Jerusalem"
# Alternate-name languages kept for search: no language (mostly transliteration variants),
# English and Hebrew. Codes, links, postal codes and other languages are left out.
SEARCH_LANGUAGES = {"", "en", "he"}
MAX_LATIN_ALTERNATES = 6
PLACES_FORMAT = "levana-places-2"
# Places sharing their English name and region within this distance are one place entered twice
# (TASK-82). In the 2026-12-16 download each such group within 6 km is one place (a CDP and the
# township around it, a settlement's STLMT and PPL entries, a city and its seat), except two
# pairs of distinct communities that english_overrides.tsv names apart; the next group is 9 km
# apart, two different Holon neighbourhoods. 6 km moves sunrise and sunset by under 20 s at
# mid-latitudes.
MERGE_KM = 6.0
# GeoNames' dem value where its model has no data (over water)
DEM_NO_DATA = -9999
# Ids of the places additions.tsv adds (TASK-84) start here: far above GeoNames' (under 14
# million in 2026), so they can never collide with one
ADDITION_ID_BASE = 900_000_000

# ---------------------------------------------------------------------------------------------
# Search normalisation. CityNormalizer.kt implements the same rules; both are checked against
# testdata/normalize_cases.tsv.

_FOLD = {
    "\u00df": "ss", "\u00f8": "o", "\u0111": "d", "\u0142": "l", "\u00e6": "ae", "\u0153": "oe",
    "\u00fe": "th", "\u00f0": "d", "\u0131": "i", "\u0140": "l", "\u0127": "h", "\u0167": "t",
    "\u014b": "n", "\u0138": "k",
}
# Apostrophes, quote marks, Hebrew geresh and gershayim: dropped, so Ra'anana = Raanana
_DROP = set("'\"`\u00b4\u2018\u2019\u02b9\u02bb\u02bc\u02bd\u02be\u02bf\u05f3\u05f4")


def normalize(text: str) -> str:
    """Lower case, no accents, niqqud or apostrophes; other punctuation becomes one space."""
    decomposed = unicodedata.normalize("NFKD", text)
    out = []
    for ch in decomposed:
        if unicodedata.category(ch) == "Mn":
            continue
        ch = ch.lower()
        ch = _FOLD.get(ch, ch)
        if ch in _DROP:
            continue
        if ch.isalnum():
            out.append(ch)
        else:
            out.append(" ")
    return " ".join("".join(out).split())


# Transliteration folding, for Israeli places only. CityNormalizer.fold implements the same
# rules; both are checked against testdata/fold_cases.tsv. GeoNames spells most Israeli places
# in a scholarly romanization (Qiryat, Kefar, Ẕ, H̱, doubled letters, Tiqwa) and people type
# Kiryat, Kfar, Tz, Ch, Tikva: both sides of a match fold to one form. The app folds the
# Israeli places' search keys when it loads them, and the query; the generator uses fold() to
# recognize an English alternate name that is the same name spelled another way.

_VOWELS = "aeiou"


def _consonant(ch: str) -> bool:
    return "a" <= ch <= "z" and ch not in _VOWELS and ch != "y"


def fold_word(word: str) -> str:
    """One normalized word; words with other than a-z and digits (Hebrew) are left as they are."""
    if not all("a" <= ch <= "z" or "0" <= ch <= "9" for ch in word):
        return word
    word = word.replace("q", "k").replace("c", "k").replace("w", "v")
    for spelling, folded in (("kh", "h"), ("tz", "z"), ("ts", "z"), ("th", "t"), ("ei", "e")):
        word = word.replace(spelling, folded)
    if word.startswith("yi"):  # Yitzhak = Itzhak
        word = word[1:]
    word = word[:1] + word[1:].replace("y", "i")  # Givatayim = Givataim, Daniyyel = Daniel
    single = []
    for ch in word:  # Mevasseret = Mevaseret (letters only: 11 stays 11)
        if not single or single[-1] != ch or ch.isdigit():
            single.append(ch)
    word = "".join(single)
    if len(word) > 2 and word[-1] == "h" and word[-2] in _VOWELS:  # Tikvah = Tikva
        word = word[:-1]
    # A vowel-less e between consonants: Kefar = Kfar, Shemona = Shmona, Beraq = Brak
    return "".join(ch for i, ch in enumerate(word)
                   if not (ch == "e" and 0 < i < len(word) - 1
                           and _consonant(word[i - 1]) and _consonant(word[i + 1])))


def fold(text: str) -> str:
    """normalize()d text with each Latin word folded (see fold_word)."""
    return " ".join(fold_word(word) for word in text.split(" "))


# ---------------------------------------------------------------------------------------------

def is_hebrew(text: str) -> bool:
    letters = [ch for ch in text if ch.isalpha()]
    return bool(letters) and all(chr(0x05D0) <= ch <= chr(0x05EA) for ch in letters)


def is_latin(text: str) -> bool:
    letters = [ch for ch in unicodedata.normalize("NFKD", text) if ch.isalpha()]
    return bool(letters) and all(ch.isascii() or "LATIN" in unicodedata.name(ch, "") for ch in letters)


# Hebrew points and cantillation marks, U+0591..U+05C7, except the maqaf hyphen U+05BE
_NIQQUD = {chr(c) for c in range(0x0591, 0x05C8)} - {chr(0x05BE)}
_DIRECTION_MARKS = {chr(0x200E), chr(0x200F)}  # left-to-right / right-to-left marks
_GERESH, _GERSHAYIM = chr(0x05F3), chr(0x05F4)


def clean_hebrew(text: str) -> str:
    """A display Hebrew name: no niqqud or direction marks; geresh and gershayim, not quotes."""
    text = text.replace("'", _GERESH).replace(chr(0x2019), _GERESH).replace('"', _GERSHAYIM)
    # Two apostrophes stand for gershayim (e.g. Kfar Chabad written with ''), not two gereshes
    text = text.replace(_GERESH + _GERESH, _GERSHAYIM)
    text = "".join(ch for ch in text if ch not in _NIQQUD and ch not in _DIRECTION_MARKS)
    return " ".join(text.split())


def has_niqqud(text: str) -> bool:
    return any(ch in _NIQQUD for ch in text)


@dataclass
class Place:
    id: int
    name: str
    ascii: str
    feature: str
    country: str
    admin1: str
    lat: str
    lon: str
    zone: str
    population: int
    admin2: str = ""   # GeoNames' country.admin1.admin2 key; empty if relabelled or none
    english: list = field(default_factory=list)   # (alt id, name, preferred)
    latin: list = field(default_factory=list)     # (alt id, name)
    hebrew: list = field(default_factory=list)    # (rank tuple, name)
    merged: list = field(default_factory=list)    # Places merged into this one (TASK-82)
    height: str = ""   # metres, see height(); empty when unknown


def read_lines(data: bytes):
    for line in io.TextIOWrapper(io.BytesIO(data), encoding="utf-8", newline="\n"):
        line = line.rstrip("\n")
        if line:
            yield line.split("\t")


def zip_member(path: Path, member: str) -> bytes:
    with zipfile.ZipFile(path) as zf:
        return zf.read(member)


def verify_sources(source_dir: Path, sources: Path = SOURCES) -> None:
    for line in sources.read_text(encoding="utf-8").splitlines():
        if not line.strip() or line.startswith("#"):
            continue
        digest, name = line.split()
        actual = hashlib.sha256((source_dir / name).read_bytes()).hexdigest()
        if actual != digest:
            sys.exit(f"{name}: SHA-256 {actual} does not match the pinned {digest} in {sources.name}")


def load_judea_samaria(path: Path = JUDEA_SAMARIA) -> dict[int, bool]:
    """GeoNames id -> whether it is an Israeli community in Judea and Samaria (WE) or not (-)"""
    listed = {}
    for line in path.read_text(encoding="utf-8").splitlines():
        if not line.strip() or line.startswith("#"):
            continue
        cols = line.split("\t")
        if cols[1] not in (JUDEA_SAMARIA_ADMIN1, "-") or int(cols[0]) in listed:
            sys.exit(f"{path.name}: bad or repeated line: {line}")
        listed[int(cols[0])] = cols[1] == JUDEA_SAMARIA_ADMIN1
    return listed


def load_ids(path: Path) -> set[int]:
    """The first column of a hand-maintained list: GeoNames ids"""
    ids = set()
    for line in path.read_text(encoding="utf-8").splitlines():
        if line.strip() and not line.startswith("#"):
            ids.add(int(line.split("\t")[0]))
    return ids


def height(dem: str) -> str:
    """The height the app may count candle lighting from (TASK-132): GeoNames' dem column, the
    digital elevation model (SRTM3, else GTOPO30) at the place's point, in metres. Below sea level
    is 0 (sunset is never counted from below the horizon); GeoNames' no-data value (-9999, over
    water) and a missing value are unknown (empty). GeoNames' elevation column, filled for few
    places and by hand, is not used, so every height comes from the one model."""
    if not dem.strip():
        return ""
    value = int(dem)
    return "" if value <= DEM_NO_DATA else str(max(value, 0))


def load_places(source_dir: Path, judea_samaria: dict[int, bool], jerusalem: set[int]) -> dict[int, Place]:
    places: dict[int, Place] = {}

    def add(row):
        if row[6] != "P" or row[7] in EXCLUDED_FEATURE_CODES:
            return
        pid = int(row[0])
        if pid in places:
            return
        places[pid] = Place(
            id=pid, name=row[1], ascii=row[2], feature=row[7], country=row[8], admin1=row[10],
            lat=row[4], lon=row[5], zone=row[17], population=int(row[14] or 0),
            admin2=f"{row[8]}.{row[10]}.{row[11]}" if row[11] else "",
            height=height(row[16]),
        )

    for row in read_lines(zip_member(source_dir / "cities5000.zip", "cities5000.txt")):
        add(row)
    for row in read_lines(zip_member(source_dir / "IL.zip", "IL.txt")):
        add(row)
    unlisted = []
    for row in read_lines(zip_member(source_dir / "PS.zip", "PS.txt")):
        pid = int(row[0])
        if row[6] == "P" and row[7] == SETTLEMENT_FEATURE_CODE and pid not in judea_samaria:
            unlisted.append(f"{pid} {row[1]}")
        if judea_samaria.get(pid) or pid in jerusalem:
            add(row)
    if unlisted:
        sys.exit(f"judea_samaria.tsv: decide (WE or -) for these PS places coded "
                 f"{SETTLEMENT_FEATURE_CODE}: {unlisted}")
    missing = sorted(pid for pid, israeli in judea_samaria.items() if israeli and pid not in places)
    if missing:
        sys.exit(f"judea_samaria.tsv: ids not among the populated places of IL or PS: {missing}")
    for pid, israeli in judea_samaria.items():
        if israeli:
            relabel(places[pid], JUDEA_SAMARIA_ADMIN1)
    both = sorted(jerusalem & set(judea_samaria))
    missing = sorted(jerusalem - set(places))
    if both or missing:
        sys.exit(f"jerusalem.tsv: ids also in judea_samaria.tsv {both}, or not populated places {missing}")
    for pid in jerusalem:
        relabel(places[pid], JERUSALEM_ADMIN1)
    for place in places.values():
        if place.country == ISRAEL:
            place.zone = ISRAEL_ZONE
    return places


def load_additions(path: Path = ADDITIONS) -> list[Place]:
    """Populated places GeoNames lacks (TASK-84). Columns: id (ADDITION_ID_BASE and up), English
    name, Hebrew name, country.admin1, latitude, longitude, time zone, source of the name and
    coordinates (required). Each is a place of its own (feature PPL, no population)."""
    added = []
    for line in path.read_text(encoding="utf-8").splitlines():
        if not line.strip() or line.startswith("#"):
            continue
        cols = line.split("\t")
        if (len(cols) != 8 or not cols[0].isdigit() or int(cols[0]) < ADDITION_ID_BASE
                or not cols[1].strip() or not is_hebrew(cols[2]) or cols[3].count(".") != 1
                or not cols[7].strip() or int(cols[0]) in {p.id for p in added}):
            sys.exit(f"{path.name}: bad or repeated line (id from {ADDITION_ID_BASE}, English, Hebrew, "
                     f"country.admin1, latitude, longitude, zone, source): {line}")
        country, admin1 = cols[3].split(".")
        place = Place(id=int(cols[0]), name=cols[1].strip(), ascii=cols[1].strip(), feature="PPL",
                      country=country, admin1=admin1, lat=f"{float(cols[4]):.5f}",
                      lon=f"{float(cols[5]):.5f}", zone=cols[6].strip(), population=0)
        place.hebrew.append(((False,) * 6 + (0,), cols[2].strip()))
        added.append(place)
    return added


def load_coordinate_overrides(path: Path = COORDINATE_OVERRIDES) -> dict[int, tuple[str, str]]:
    """GeoNames id -> (latitude, longitude) for places GeoNames puts in the wrong spot
    (TASK-125.2). Columns: id, latitude, longitude, name for reference, source (required)."""
    fixes: dict[int, tuple[str, str]] = {}
    for line in path.read_text(encoding="utf-8").splitlines():
        if not line.strip() or line.startswith("#"):
            continue
        cols = line.split("\t")
        try:
            lat, lon = float(cols[1]), float(cols[2])
        except (IndexError, ValueError):
            lat = lon = math.nan
        if (len(cols) != 5 or not cols[0].isdigit() or int(cols[0]) in fixes or not cols[4].strip()
                or not -90 <= lat <= 90 or not -180 <= lon <= 180):
            sys.exit(f"{path.name}: bad or repeated line (id, latitude, longitude, name, source): {line}")
        fixes[int(cols[0])] = (f"{lat:.5f}", f"{lon:.5f}")
    return fixes


def fix_coordinates(places: dict[int, Place], fixes: dict[int, tuple[str, str]], path: Path) -> None:
    """Moves the places of coordinate_overrides.tsv to their corrected coordinates."""
    missing = sorted(set(fixes) - set(places))
    if missing:
        sys.exit(f"{path.name}: ids not among the places: {missing}")
    for pid, (lat, lon) in fixes.items():
        # The place keeps GeoNames' height: the moves are within a town, and the height is the
        # place's in GeoNames, as the candle-lighting custom table takes it (TASK-132)
        places[pid].lat, places[pid].lon = lat, lon


def add_places(places: dict[int, Place], added: list[Place]) -> None:
    """Adds the places of additions.tsv; Israeli ones get Israel's time zone."""
    for place in added:
        if place.id in places:
            sys.exit(f"{ADDITIONS.name}: id {place.id} is already a place")
        if place.country == ISRAEL:
            place.zone = ISRAEL_ZONE
        places[place.id] = place


def relabel(place: Place, admin1: str) -> None:
    """Files [place] under an Israeli region. A county GeoNames gives it in another region
    (or under PS) is not the county of this one, so it is dropped."""
    if (place.country, place.admin1) != (ISRAEL, admin1):
        place.admin2 = ""
    place.country, place.admin1 = ISRAEL, admin1


def load_admin2(source_dir: Path) -> dict[str, tuple[str, int]]:
    """country.admin1.admin2 -> (name, GeoNames id)"""
    counties = {}
    for row in read_lines((source_dir / "admin2Codes.txt").read_bytes()):
        counties[row[0]] = (row[1], int(row[3]))
    return counties


def load_regions(source_dir: Path) -> dict[str, tuple[str, int]]:
    """country.admin1 -> (English name, GeoNames id)"""
    regions = {}
    for row in read_lines((source_dir / "admin1CodesASCII.txt").read_bytes()):
        regions[row[0]] = (row[1], int(row[3]))
    return regions


def hebrew_rank(alt_id: int, lang: str, preferred: str, short: str, colloquial: str, historic: str, name: str):
    # Preferred first, then a tagged Hebrew name, then plain (not short, colloquial or
    # historic), without niqqud, then GeoNames' own order
    return (
        preferred != "1", lang != "he", historic == "1", colloquial == "1", short == "1",
        has_niqqud(name), alt_id,
    )


def load_alternates(source_dir: Path, places: dict[int, Place], region_ids: dict[int, str],
                    county_ids: dict[int, str] | None = None):
    """Fills the places' names; returns the Hebrew names of regions and of counties (by key)"""
    region_hebrew: dict[str, list] = {}
    county_ids = county_ids or {}
    with zipfile.ZipFile(source_dir / "alternateNamesV2.zip") as zf:
        with zf.open("alternateNamesV2.txt") as raw:
            for line in io.TextIOWrapper(raw, encoding="utf-8", newline="\n"):
                row = line.rstrip("\n").split("\t")
                if len(row) < 8:
                    continue
                gid = int(row[1])
                lang, name = row[2], row[3]
                if lang not in SEARCH_LANGUAGES:
                    continue
                alt_id = int(row[0])
                preferred, short, colloquial, historic = row[4], row[5], row[6], row[7]
                county = county_ids.get(gid)
                if county is not None and lang == "he" and historic != "1":
                    region_hebrew.setdefault(county, []).append(
                        (hebrew_rank(alt_id, lang, preferred, short, colloquial, historic, name), name))
                place = places.get(gid)
                if place is None:
                    key = region_ids.get(gid)
                    if key is not None and lang == "he" and historic != "1":
                        region_hebrew.setdefault(key, []).append(
                            (hebrew_rank(alt_id, lang, preferred, short, colloquial, historic, name), name))
                    continue
                if is_hebrew(name):
                    # Untagged Hebrew-script names are Hebrew only in Israel (elsewhere they
                    # may be Yiddish)
                    if lang == "he" or (lang == "" and place.country == "IL"):
                        place.hebrew.append(
                            (hebrew_rank(alt_id, lang, preferred, short, colloquial, historic, name), name))
                elif historic == "1":
                    # Hebrew keeps historic-flagged names, ranked last: GeoNames flags some
                    # current Israeli names (Ariel, Rosh HaAyin) as everything at once
                    continue
                elif lang == "en" and is_latin(name):
                    place.english.append((alt_id, name, preferred == "1" and colloquial != "1"))
                elif lang == "" and is_latin(name):
                    place.latin.append((alt_id, name))
    return region_hebrew


def load_overrides(path: Path) -> dict[int, str]:
    """The first two columns of a hand-maintained table: GeoNames id -> name"""
    overrides = {}
    for line in path.read_text(encoding="utf-8").splitlines():
        if not line.strip() or line.startswith("#"):
            continue
        cols = line.split("\t")
        overrides[int(cols[0])] = cols[1].strip()
    return overrides


def load_region_overrides(path: Path = REGION_OVERRIDES) -> dict[str, tuple[str, str]]:
    """country.admin1 -> (English name or "", Hebrew name)"""
    overrides = {}
    for line in path.read_text(encoding="utf-8").splitlines():
        if not line.strip() or line.startswith("#"):
            continue
        key, english, hebrew = line.split("\t")
        overrides[key] = (english.strip(), hebrew.strip())
    return overrides


def load_english_overrides(path: Path = ENGLISH_OVERRIDES) -> tuple[dict[int, str], set[int]]:
    """GeoNames id -> English name, and the ids whose GeoNames name is dropped from search"""
    names, dropped = {}, set()
    for line in path.read_text(encoding="utf-8").splitlines():
        if not line.strip() or line.startswith("#"):
            continue
        cols = line.split("\t")
        if cols[2] not in ("keep", "drop"):
            sys.exit(f"{path.name}: third column must be keep or drop: {line}")
        names[int(cols[0])] = cols[1].strip()
        if cols[2] == "drop":
            dropped.add(int(cols[0]))
    return names, dropped


PLACE_ACTIONS = ("merge", "drop", "keep")


def load_place_overrides(path: Path = PLACE_OVERRIDES) -> dict[int, tuple[str, int | None]]:
    """GeoNames id -> (action, id merged into for "merge"). Columns: id, merge/drop/keep, id
    merged into (merge only), name for reference, reason (required)."""
    actions: dict[int, tuple[str, int | None]] = {}
    for line in path.read_text(encoding="utf-8").splitlines():
        if not line.strip() or line.startswith("#"):
            continue
        cols = line.split("\t")
        if (len(cols) != 5 or cols[1] not in PLACE_ACTIONS or not cols[4].strip()
                or bool(cols[2]) != (cols[1] == "merge") or int(cols[0]) in actions):
            sys.exit(f"{path.name}: bad or repeated line (id, merge/drop/keep, merged into, name, reason): {line}")
        actions[int(cols[0])] = (cols[1], int(cols[2]) if cols[2] else None)
    return actions


def wikidata_label(label: str) -> str:
    """A Wikidata Hebrew label as a display name, or "" if it is none. Disambiguation, as in
    Hebrew Wikipedia titles, is dropped: a trailing parenthesis ("קירובסק (מחוז מורמנסק)"),
    whatever follows a comma ("ברדה, אזרבייג'ן") and the city before a slash ("שיקגו/פילזן", a
    neighbourhood). Labels that are not then all Hebrew letters (Latin, Tifinagh, a Roman
    numeral) are refused."""
    name = ([part for part in label.split(",")[0].split("/") if part.strip()] or [""])[-1].strip()
    if name.endswith(")") and " (" in name:
        name = name[:name.rindex(" (")]
    name = clean_hebrew(name)
    if not is_hebrew(name) or any(ch in "()[]" for ch in name):
        return ""
    return name


def load_wikidata_hebrew(path: Path = WIKIDATA_HEBREW) -> dict[int, str]:
    """GeoNames id -> Hebrew name from the pinned Wikidata snapshot (GeoNames id, Wikidata item,
    Hebrew label). Where Wikidata has several items for one GeoNames id, the lowest-numbered
    item with a usable label wins."""
    rows = []
    for line in path.read_text(encoding="utf-8").splitlines():
        if not line.strip() or line.startswith("#"):
            continue
        gid, item, label = line.split("\t")
        if not item.startswith("Q"):
            sys.exit(f"{path.name}: bad line: {line}")
        rows.append((int(gid), int(item[1:]), label))
    names: dict[int, str] = {}
    for gid, _, label in sorted(rows):
        name = wikidata_label(label)
        if name and gid not in names:
            names[gid] = name
    return names


def wikidata_for_places(wikidata: dict[int, str], places: dict[int, Place], aliases: dict[int, int],
                        english: dict[int, str], overrides: dict[int, str],
                        region_names: dict[str, tuple[str, str]],
                        county_names: dict[str, tuple[str, str]]) -> dict[int, str]:
    """The Wikidata names that fit their place. Wikidata sometimes gives a place's GeoNames id
    to the item of the city it belongs to or of its region (Harrow -> London, Sparks -> Nevada,
    Yamada -> Iwate). So a name that is already the Hebrew name of something else in the
    place's region (a place named by GeoNames or hebrew_overrides.tsv, the region itself, a
    county) is refused, unless their English names are alike (similar_names: Ta‘izz in Taiz,
    The Bronx in Bronx County, Lexington-Fayette and Lexington)."""
    taken: dict[tuple, list[str]] = {}   # (country.admin1, Hebrew name) -> English names
    for p in places.values():
        hebrew = hebrew_name(p, overrides)
        if hebrew:
            taken.setdefault((f"{p.country}.{p.admin1}", hebrew), []).append(display_name(p, english))
    for key, (name, hebrew) in region_names.items():
        if hebrew:
            taken.setdefault((key, hebrew), []).append(name)
    for key, (name, hebrew) in county_names.items():
        if hebrew:
            taken.setdefault((key.rsplit(".", 1)[0], hebrew), []).append(name)
    fitting = {}
    for gid, name in wikidata.items():
        place = places.get(gid) or places.get(aliases.get(gid, 0))
        if place is None:
            continue
        own = (display_name(place, english), place.name)
        others = taken.get((f"{place.country}.{place.admin1}", name), [])
        if all(any(similar_names(a, b) for a in own) for b in others):
            fitting[gid] = name
    return fitting


def similar_names(a: str, b: str) -> bool:
    """Whether two English names are the same name: a word of one (folded, 3+ letters, generic
    words such as County left out) is the same as, or nearly (difflib ratio 0.75+), a word of
    the other. Pärnu ~ Pärnumaa, ‘Amrān ~ Omran, Marrakesh ~ Marrakesh-Safi."""
    def words(text: str) -> set[str]:
        return {w for w in fold(normalize(text)).split(" ") if len(w) >= 3} - _AREA_WORDS
    return any(difflib.SequenceMatcher(None, x, y).ratio() >= 0.75 for x in words(a) for y in words(b))


# Generic words of place, region and county names, folded (see similar_names)
_AREA_WORDS = {fold(w) for w in (
    "the", "city", "county", "district", "province", "region", "state", "municipality",
    "governorate", "department", "prefecture", "oblast", "raion", "kommune", "greater", "new",
    "north", "south", "east", "west", "upper", "lower", "and", "del", "des", "les", "san", "saint",
    "borough", "township", "town", "village")}


def distance_km(a: Place, b: Place) -> float:
    """Great-circle distance"""
    la1, lo1, la2, lo2 = map(math.radians, (float(a.lat), float(a.lon), float(b.lat), float(b.lon)))
    cos = math.sin(la1) * math.sin(la2) + math.cos(la1) * math.cos(la2) * math.cos(lo1 - lo2)
    return 6371.0 * math.acos(max(-1.0, min(1.0, cos)))


def absorb(kept: Place, dropped: Place) -> None:
    kept.merged.append(dropped)
    kept.merged.extend(dropped.merged)
    dropped.merged = []


_ROMAN_NUMERAL = set("ivxlcdm")


def merge_key(name: str) -> str:
    """The English name as the merge compares it (TASK-84): normalize()d and fold()ed, so
    spellings of one name meet (Herzliyya Pituah / Herzliya Pituah, Kashan / Kāshān), except
    words that could be Roman numerals, which folding would make equal (Budapest XXI. / XXII.
    kerület, Waldstadt I / II)."""
    return " ".join(word if set(word) <= _ROMAN_NUMERAL else fold_word(word)
                    for word in normalize(name).split(" "))


def merge_places(places: dict[int, Place], english: dict[int, str],
                 actions: dict[int, tuple[str, int | None]], overrides: dict[int, str] | None = None,
                 wikidata: dict[int, str] | None = None) -> dict[int, int]:
    """Removes duplicate places from [places]; returns dropped id -> kept id (aliases).

    First the hand fixes (place_overrides.tsv): "drop" removes a place GeoNames has wrongly
    (no alias: it was another place), "merge" merges it into the given place, "keep" exempts
    it from what follows. Then places of one country and admin1 within MERGE_KM of each other
    whose names are alike are merged: the same English name up to spelling (merge_key), or the
    same Hebrew name (hebrew_overrides.tsv, GeoNames, else the Wikidata label: [overrides],
    [wikidata]) with similar English names (similar_names; Nahali'el / Nahliel, Londonderry /
    Londonderry County Borough). The most populous stays (tie: the lower id) and the others
    join the first kept place within reach. A kept place keeps its own names, coordinates and
    population; the merged ones add their names as search keys and their Hebrew name where it
    has none (see hebrew_name)."""
    unknown = sorted(pid for pid, (_, into) in actions.items()
                     if pid not in places or (into is not None and (into not in places or into == pid)))
    if unknown:
        sys.exit(f"{PLACE_OVERRIDES.name}: ids not among the places (or merged into themselves): {unknown}")
    aliases: dict[int, int] = {}
    for pid, (action, into) in sorted(actions.items()):
        if action == "drop":
            del places[pid]
        elif action == "merge":
            absorb(places[into], places.pop(pid))
            aliases[pid] = into
    missing = sorted(into for into in aliases.values() if into not in places)
    if missing:
        sys.exit(f"{PLACE_OVERRIDES.name}: merged into a place dropped or merged itself: {missing}")
    keep = {pid for pid, (action, _) in actions.items() if action == "keep"}
    overrides = overrides or {}
    # Kept places by region and English merge key, and by region and Hebrew name, in the order
    # they were kept
    kept: dict[tuple, list[tuple[int, Place]]] = {}
    count, rank = 0, {}
    for p in sorted(places.values(), key=lambda p: (-p.population, p.id)):
        name = display_name(p, english)
        by_name = (p.country, p.admin1, "en", merge_key(name))
        hebrew = hebrew_name(p, overrides, wikidata)
        by_hebrew = (p.country, p.admin1, "he", hebrew)
        candidates = [] if p.id in keep else kept.get(by_name, []) + [
            (order, k) for order, k in kept.get(by_hebrew, []) if hebrew
            and similar_names(display_name(k, english), name)]
        target = min(((order, k) for order, k in candidates if distance_km(k, p) <= MERGE_KM),
                     key=lambda c: c[0], default=(0, None))[1]
        if target is None:
            count += 1
            rank[p.id] = count
            kept.setdefault(by_name, []).append((count, p))
            if hebrew:
                kept.setdefault(by_hebrew, []).append((count, p))
        else:
            had = hebrew_name(target, overrides, wikidata)
            absorb(target, places.pop(p.id))
            aliases[p.id] = target.id
            # A kept place without a Hebrew name takes the merged one's (Qalya, then Nahal Kalya)
            now = hebrew_name(target, overrides, wikidata)
            if now and now != had:
                kept.setdefault((p.country, p.admin1, "he", now), []).append((rank[target.id], target))
    # A place merged by hand into one merged automatically: alias the place that stays
    for pid in aliases:
        while aliases[pid] not in places:
            aliases[pid] = aliases[aliases[pid]]
    return aliases


# Quote marks of romanizations (ayin, alef, soft sign), and the apostrophe
_QUOTE_MARKS = "‘’`´ʹʻʼ'"


def romanization_marks(name: str) -> int:
    """How many romanization marks a name has: diacritics, quote marks other than ', and q."""
    return sum(1 for ch in unicodedata.normalize("NFD", name)
               if unicodedata.category(ch) == "Mn" or (ch in _QUOTE_MARKS and ch != "'") or ch in "qQ")


def plain_english(name: str) -> str:
    """An Israeli place's English name without romanization marks: no diacritics (H̱, ẕ, é, ā),
    and quote marks dropped at the edge of a word and written ' inside one (Ma'ale, Be'er)."""
    text = unicodedata.normalize(
        "NFC", "".join(ch for ch in unicodedata.normalize("NFD", name) if unicodedata.category(ch) != "Mn"))
    out = []
    for i, ch in enumerate(text):
        if ch in _QUOTE_MARKS:
            if 0 < i < len(text) - 1 and text[i - 1].isalpha() and text[i + 1].isalpha():
                out.append("'")
            continue
        out.append(ch)
    return "".join(out)


def same_name_in_english(place: Place) -> str:
    """GeoNames' name, or an English alternate name that is the same name in a more usual
    spelling (equal under fold(), no more romanization marks; Kfar H̱abad -> Kfar Chabad, but
    not Tiberias -> Teverya or Ashkelon -> Ashqelon), the first in GeoNames' order."""
    alternates = [name for _, name, _ in sorted(place.english)]
    if place.name in alternates:
        return place.name
    forms = {fold(normalize(place.name)), fold(normalize(place.ascii))}
    same = [name for name in alternates if fold(normalize(name)) in forms]
    best = min(same, key=romanization_marks, default=None)
    if best is not None and romanization_marks(best) <= romanization_marks(place.name):
        return best
    return place.name


def display_name(place: Place, english: dict[int, str]) -> str:
    """The English name: the override, else GeoNames' preferred English name, else its name.
    Israeli places: else the same name as an English alternate, and without romanization marks."""
    if place.id in english:
        return english[place.id]
    preferred = sorted((alt_id, name) for alt_id, name, pref in place.english if pref)
    if place.country != ISRAEL:
        return preferred[0][1] if preferred else place.name
    return plain_english(preferred[0][1] if preferred else same_name_in_english(place))


def best_hebrew(candidates: list) -> str:
    """The best-ranked name; among equals, the spelling listed most often once cleaned
    (with and without niqqud), so a one-off typo loses to the usual spelling."""
    counts: dict[str, int] = {}
    for _, name in candidates:
        counts[clean_hebrew(name)] = counts.get(clean_hebrew(name), 0) + 1
    rank, name = min(candidates, key=lambda c: (c[0][:5], -counts[clean_hebrew(c[1])], c[0][5:]))
    return clean_hebrew(name)


def hebrew_name(place: Place, overrides: dict[int, str], wikidata: dict[int, str] | None = None) -> str:
    """hebrew_overrides.tsv, else GeoNames' Hebrew names, else Wikidata's Hebrew label (TASK-82);
    a place's own before those of the places merged into it."""
    if place.id in overrides:
        return overrides[place.id]
    for p in [place] + place.merged:
        if p.hebrew:
            return best_hebrew(p.hebrew)
    for p in [place] + place.merged:
        if wikidata and p.id in wikidata:
            return wikidata[p.id]
    return ""


def search_keys(place: Place, name: str, hebrew: str, drop_geonames_name: bool) -> list[str]:
    keys: list[str] = []
    # Another place's name (english_overrides.tsv "drop") is no search key, wherever it is listed
    wrong = {normalize(place.name), normalize(place.ascii)} - {normalize(name)} if drop_geonames_name else set()

    def add(text: str) -> bool:
        key = normalize(text)
        if key and "|" not in key and key not in keys and key not in wrong:
            keys.append(key)
            return True
        return False

    add(name)
    # The place's own names, then those of the places merged into it (TASK-82)
    for p in [place] + place.merged:
        add(p.name)
        add(p.ascii)
        for _, alt, _ in sorted(p.english):
            add(alt)
        latin = 0
        for _, alt in sorted(p.latin):
            if latin >= MAX_LATIN_ALTERNATES:
                break
            if add(alt):
                latin += 1
        if p is place and hebrew:
            add(hebrew)
        for _, alt in sorted(p.hebrew):
            add(clean_hebrew(alt))
    return keys


def county_english(place: Place, admin2: dict[str, tuple[str, int]]) -> str:
    """A place's county (GeoNames admin2) in English; "" if it has none. Israeli counties are
    spelled like Israeli place names, without romanization marks."""
    if place.admin2 not in admin2:
        return ""
    name = admin2[place.admin2][0]
    return plain_english(name) if place.country == ISRAEL else name


def counties_to_show(places: dict[int, Place], english: dict[int, str], overrides: dict[int, str],
                     admin2: dict[str, tuple[str, int]],
                     wikidata: dict[int, str] | None = None) -> dict[int, str]:
    """id -> county key (country.admin1.admin2) for each place that another place in the same
    country and region shares its shown name with, in English or in Hebrew (the Hebrew name,
    else the English one), when the counties tell that group apart (not all the same). The app
    adds the county only when two such places are among the results; everything else needs none,
    which keeps the asset small."""
    groups: dict[tuple, list[Place]] = {}
    for p in places.values():
        name = display_name(p, english)
        for key in (("en", name), ("he", hebrew_name(p, overrides, wikidata) or name)):
            groups.setdefault(key + (p.country, p.admin1), []).append(p)
    shown: dict[int, str] = {}
    for members in groups.values():
        if len(members) < 2:
            continue
        if len({county_english(p, admin2) for p in members}) < 2:
            continue
        shown.update((p.id, p.admin2) for p in members if county_english(p, admin2))
    return shown


COUNTY_WORD = "מחוז"


def county_hebrew(key: str, english_county: str, overrides: dict[str, str], geonames: dict[str, list],
                  wikidata: dict[int, str], admin2: dict[str, tuple[str, int]]) -> str:
    """A county's Hebrew name (TASK-83): county_overrides.tsv, else GeoNames' Hebrew name, else
    Wikidata's label (wikidata_counties.tsv, by the county's GeoNames id); "" if none. A US
    "... County" whose Hebrew name lacks the word מחוז gets it, so it does not read as the city
    it is named after (Los Angeles County: GeoNames' "לוס אנגלס"). Other countries' units are
    left as they are: many are a city (Derby, Liverpool, Shenzhen, Toluca)."""
    if key in overrides:
        return overrides[key]
    name = best_hebrew(geonames[key]) if key in geonames else wikidata.get(admin2[key][1], "")
    if (name and key.startswith("US.") and english_county.endswith(" County")
            and name.split(" ")[0] != COUNTY_WORD):
        name = f"{COUNTY_WORD} {name}"
    return name


def load_county_overrides(path: Path = COUNTY_OVERRIDES) -> dict[str, str]:
    """country.admin1.admin2 -> Hebrew name. Columns: county key, Hebrew name, English name for
    reference."""
    overrides = {}
    for line in path.read_text(encoding="utf-8").splitlines():
        if not line.strip() or line.startswith("#"):
            continue
        cols = line.split("\t")
        if len(cols) != 3 or not is_hebrew(cols[1]) or cols[0] in overrides:
            sys.exit(f"{path.name}: bad or repeated line (county key, Hebrew name, English name): {line}")
        overrides[cols[0]] = cols[1].strip()
    return overrides


def millidegrees(value: str) -> int:
    """Thousandths of a degree (at most 111 m): under half a second of sunrise or sunset."""
    return round(float(value) * 1000)


def build(source_dir: Path, out_dir: Path, verify: bool = True, overrides_path: Path = OVERRIDES,
          english_path: Path = ENGLISH_OVERRIDES, region_path: Path = REGION_OVERRIDES,
          judea_samaria_path: Path = JUDEA_SAMARIA, jerusalem_path: Path = JERUSALEM,
          place_overrides_path: Path = PLACE_OVERRIDES, wikidata_path: Path = WIKIDATA_HEBREW,
          county_overrides_path: Path = COUNTY_OVERRIDES,
          wikidata_counties_path: Path | None = WIKIDATA_COUNTIES,
          additions_path: Path = ADDITIONS,
          coordinate_overrides_path: Path = COORDINATE_OVERRIDES) -> dict[str, int]:
    """Writes the asset to out_dir. Returns the bundled counties without a Hebrew name from
    county_overrides.tsv or GeoNames (key -> GeoNames id): the ids fetch_wikidata_hebrew.py
    --counties asks Wikidata for. wikidata_counties_path None: no county snapshot."""
    if verify:
        verify_sources(source_dir)
    places = load_places(source_dir, load_judea_samaria(judea_samaria_path), load_ids(jerusalem_path))
    regions = load_regions(source_dir)
    region_ids = {gid: key for key, (_, gid) in regions.items()}
    admin2 = load_admin2(source_dir)
    used_counties = {p.admin2 for p in places.values()}
    county_ids = {gid: key for key, (_, gid) in admin2.items() if key in used_counties}
    names_hebrew = load_alternates(source_dir, places, region_ids, county_ids)
    added = load_additions(additions_path)
    unknown = sorted(f"{p.country}.{p.admin1}" for p in added if f"{p.country}.{p.admin1}" not in regions)
    if unknown:
        sys.exit(f"{additions_path.name}: regions not in admin1CodesASCII.txt: {unknown}")
    add_places(places, added)
    fix_coordinates(places, load_coordinate_overrides(coordinate_overrides_path), coordinate_overrides_path)
    overrides = load_overrides(overrides_path)
    english, dropped = load_english_overrides(english_path)
    region_overrides = load_region_overrides(region_path)
    wikidata = load_wikidata_hebrew(wikidata_path)
    aliases = merge_places(places, english, load_place_overrides(place_overrides_path), overrides, wikidata)
    # An English override may name a merged place (it decides what the merge compares); a
    # Hebrew one would be ignored there and belongs on the place that stays
    for path, ids, known in ((overrides_path, overrides, set(places)),
                             (english_path, english, set(places) | set(aliases))):
        missing = sorted(set(ids) - known)
        if missing:
            sys.exit(f"{path.name}: ids not among the places, or merged into another or dropped "
                     f"(place_overrides.tsv, see aliases.tsv): {missing}")
    unknown = sorted(set(wikidata) - set(places) - set(aliases))
    if unknown:
        sys.exit(f"{wikidata_path.name}: ids not among the places, refresh it "
                 f"(fetch_wikidata_hebrew.py): {unknown[:20]}")
    region_names = {key: (region_overrides.get(key, ("", ""))[0] or name,
                          region_overrides.get(key, ("", ""))[1] or
                          (best_hebrew(names_hebrew[key]) if key in names_hebrew else ""))
                    for key, (name, _) in regions.items()}
    county_names = {key: (name, best_hebrew(names_hebrew[key]) if key in names_hebrew else "")
                    for key, (name, _) in admin2.items() if key in used_counties}
    wikidata = wikidata_for_places(wikidata, places, aliases, english, overrides, region_names, county_names)
    from_wikidata = 0
    unknown = sorted(set(region_overrides) - set(regions))
    if unknown:
        sys.exit(f"{region_path.name}: regions not in admin1CodesASCII.txt: {unknown}")

    out_dir.mkdir(parents=True, exist_ok=True)
    # By country, region and id: neighbouring values are alike, so the columns compress well
    ordered = sorted(places.values(), key=lambda p: (p.country, p.admin1, p.id))
    columns: list[list[str]] = [[] for _ in range(10)]
    hebrew_lines = []
    prev_id = prev_lat = prev_lon = 0
    for p in ordered:
        name = display_name(p, english)
        hebrew = hebrew_name(p, overrides, wikidata)
        from_wikidata += bool(hebrew) and not hebrew_name(p, overrides)
        derived = {normalize(name), normalize(hebrew)}
        extra = [key for key in search_keys(p, name, hebrew, p.id in dropped) if key not in derived]
        lat, lon = millidegrees(p.lat), millidegrees(p.lon)
        for column, value in zip(columns, (
            p.id - prev_id, name, p.country, p.admin1, lat - prev_lat, lon - prev_lon,
            p.zone, p.population, "|".join(extra), p.height,
        )):
            column.append(str(value))
        prev_id, prev_lat, prev_lon = p.id, lat, lon
        if hebrew:
            hebrew_lines.append(f"{p.id}\t{hebrew}")
    place_lines = [f"{PLACES_FORMAT}\t{len(ordered)}"] + ["\t".join(column) for column in columns]

    used_regions = sorted({f"{p.country}.{p.admin1}" for p in places.values()} & set(regions))
    region_lines = []
    for key in used_regions:
        he = names_hebrew.get(key)
        english_region, hebrew_region = region_overrides.get(key, ("", ""))
        region_lines.append(f"{key}\t{english_region or regions[key][0]}\t"
                            f"{hebrew_region or (best_hebrew(he) if he else '')}")

    shown_counties = counties_to_show(places, english, overrides, admin2, wikidata)
    bundled_counties = set(shown_counties.values())
    county_overrides = load_county_overrides(county_overrides_path)
    unknown = sorted(set(county_overrides) - bundled_counties)
    if unknown:
        sys.exit(f"{county_overrides_path.name}: counties not in counties.tsv: {unknown}")
    wikidata_counties = load_wikidata_hebrew(wikidata_counties_path) if wikidata_counties_path else {}
    unknown = sorted(set(wikidata_counties) - {admin2[key][1] for key in bundled_counties})
    if unknown:
        sys.exit(f"{wikidata_counties_path.name}: ids not among the bundled counties, refresh it "
                 f"(fetch_wikidata_hebrew.py --counties): {unknown[:20]}")
    hebrew_counties = {key: county_hebrew(key, admin2[key][0], county_overrides, names_hebrew,
                                          wikidata_counties, admin2) for key in sorted(bundled_counties)}
    county_lines = [
        f"{pid}\t{county_english(places[pid], admin2)}\t{hebrew_counties[key]}"
        for pid, key in sorted(shown_counties.items())
    ]
    alias_lines = [f"{dropped}\t{kept}" for dropped, kept in sorted(aliases.items())]

    best: dict[str, Place] = {}
    for p in sorted(places.values(), key=lambda p: (-p.population, p.id)):
        if p.feature != SECTION_FEATURE_CODE and p.zone and p.zone not in best:
            best[p.zone] = p
    zone_lines = [
        "\t".join([zone, str(p.id), display_name(p, english), p.country, p.admin1,
                   str(millidegrees(p.lat)), str(millidegrees(p.lon)), str(p.population), p.height])
        for zone, p in sorted(best.items(), key=lambda item: (-item[1].population, item[0]))
    ]

    hebrew_lines.sort(key=lambda line: int(line.split("\t")[0]))
    for filename, lines in (
        ("places.txt", place_lines), ("hebrew.tsv", hebrew_lines),
        ("regions.tsv", region_lines), ("zones.tsv", zone_lines), ("counties.tsv", county_lines),
        ("aliases.tsv", alias_lines),
    ):
        (out_dir / filename).write_bytes(("\n".join(lines) + "\n").encode("utf-8"))
    print(f"{len(ordered)} places ({len(alias_lines)} merged into another), {len(hebrew_lines)} Hebrew names "
          f"({from_wikidata} from Wikidata), {len(region_lines)} regions, {len(zone_lines)} zones, "
          f"{len(county_lines)} places with a county ({len(bundled_counties)} counties, "
          f"{sum(map(bool, hebrew_counties.values()))} in Hebrew) -> {out_dir}")
    return {key: admin2[key][1] for key in sorted(bundled_counties)
            if key not in county_overrides and key not in names_hebrew}


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("source_dir", type=Path, help="directory with the pinned GeoNames files")
    parser.add_argument("--out", type=Path, default=DEFAULT_OUT, help="output directory")
    args = parser.parse_args()
    build(args.source_dir, args.out)


if __name__ == "__main__":
    main()
