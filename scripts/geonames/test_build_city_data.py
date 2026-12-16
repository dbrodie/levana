#!/usr/bin/env python3
"""
Tests for build_city_data.py on a fixed GeoNames sample (testdata/source, real rows from the
pinned download with the unused alternatenames column emptied).

    python3 -I scripts/geonames/test_build_city_data.py

To accept an intended change in the output: UPDATE_EXPECTED=1 python3 scripts/geonames/test_build_city_data.py
"""

from __future__ import annotations

import hashlib
import importlib.util
import os
import tempfile
import unicodedata
import unittest
import zipfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
TESTDATA = HERE / "testdata"
SOURCE = TESTDATA / "source"
EXPECTED = TESTDATA / "expected"
OUTPUTS = ("places.txt", "hebrew.tsv", "regions.tsv", "zones.tsv", "counties.tsv")

spec = importlib.util.spec_from_file_location("build_city_data", HERE / "build_city_data.py")
build_city_data = importlib.util.module_from_spec(spec)
spec.loader.exec_module(build_city_data)


def make_download(directory: Path) -> None:
    """The sample laid out as a GeoNames download: the same zip and text files."""
    for archive, member in (
        ("cities5000.zip", "cities5000.txt"), ("IL.zip", "IL.txt"), ("PS.zip", "PS.txt"),
        ("alternateNamesV2.zip", "alternateNamesV2.txt"),
    ):
        with zipfile.ZipFile(directory / archive, "w") as zf:
            zf.write(SOURCE / member, member)
    for name in ("admin1CodesASCII.txt", "admin2Codes.txt"):
        (directory / name).write_bytes((SOURCE / name).read_bytes())


def build_sample(out: Path, judea_samaria: Path = TESTDATA / "judea_samaria.tsv",
                 jerusalem: Path = TESTDATA / "jerusalem.tsv") -> None:
    with tempfile.TemporaryDirectory() as download:
        make_download(Path(download))
        build_city_data.build(
            Path(download), out, verify=False, overrides_path=TESTDATA / "hebrew_overrides.tsv",
            english_path=TESTDATA / "english_overrides.tsv", region_path=TESTDATA / "region_overrides.tsv",
            judea_samaria_path=judea_samaria, jerusalem_path=jerusalem,
        )


def read_places(directory: Path) -> dict[int, dict]:
    lines = (directory / "places.txt").read_text(encoding="utf-8").split("\n")
    fmt, count = lines[0].split("\t")
    assert fmt == build_city_data.PLACES_FORMAT
    columns = [line.split("\t") for line in lines[1:10]]
    places, pid, lat, lon = {}, 0, 0, 0
    for i in range(int(count)):
        pid += int(columns[0][i]); lat += int(columns[4][i]); lon += int(columns[5][i])
        places[pid] = {
            "name": columns[1][i], "country": columns[2][i], "admin1": columns[3][i],
            "lat": lat, "lon": lon, "zone": columns[6][i], "population": int(columns[7][i]),
            "keys": [k for k in columns[8][i].split("|") if k],
        }
    return places


def read_tsv(path: Path) -> list[list[str]]:
    return [line.split("\t") for line in path.read_text(encoding="utf-8").splitlines()]


class BuildCityDataTest(unittest.TestCase):

    @classmethod
    def setUpClass(cls):
        cls.tmp = tempfile.TemporaryDirectory()
        cls.out = Path(cls.tmp.name) / "first"
        build_sample(cls.out)
        cls.places = read_places(cls.out)
        cls.hebrew = dict(read_tsv(cls.out / "hebrew.tsv"))

    @classmethod
    def tearDownClass(cls):
        cls.tmp.cleanup()

    def test_output_is_deterministic_and_matches_the_expected_files(self):
        second = Path(self.tmp.name) / "second"
        build_sample(second)
        for name in OUTPUTS:
            self.assertEqual((self.out / name).read_bytes(), (second / name).read_bytes(), name)
        if os.environ.get("UPDATE_EXPECTED"):
            EXPECTED.mkdir(exist_ok=True)
            for name in OUTPUTS:
                (EXPECTED / name).write_bytes((self.out / name).read_bytes())
        for name in OUTPUTS:
            self.assertEqual((EXPECTED / name).read_bytes(), (self.out / name).read_bytes(), name)

    def test_places_are_cities5000_plus_israeli_populated_places_without_abandoned_ones(self):
        self.assertIn(294244, self.places)  # Mevo Betar: in IL.txt only (pop. 1,153)
        self.assertIn(4409896, self.places)  # Springfield, Missouri: cities5000
        self.assertNotIn(1721, self.places)  # an abandoned village (PPLQ)
        self.assertNotIn(1728, self.places)  # a ruin (feature class S)
        self.assertEqual(30, len(self.places))

    def test_english_name_is_the_preferred_english_name(self):
        self.assertEqual("New York", self.places[5128581]["name"])
        self.assertIn("new york city", self.places[5128581]["keys"])
        self.assertEqual("Jerusalem", self.places[281184]["name"])

    def test_israeli_english_names_have_no_romanization_marks(self):
        # GeoNames' English alternate when it is the same name in a more usual spelling
        self.assertEqual("Kfar Chabad", self.places[294545]["name"])  # GeoNames: Kfar H̱abad
        self.assertIn("kfar habad", self.places[294545]["keys"])  # GeoNames' spelling still finds it
        # ... but not another name (Ashquelon, Ashqelon: more romanization marks)
        self.assertEqual("Ashkelon", self.places[295620]["name"])
        # Otherwise GeoNames' name without diacritics; quote marks inside a word become '
        self.assertEqual("Mizpe Yeriho", self.places[282727]["name"])  # Miẕpé Yeriẖo
        self.assertEqual("Kokhav Ya'aqov", self.places[283046]["name"])  # Kokhav Ya‘aqov
        self.assertEqual("Qiryat Arba", self.places[282340]["name"])  # Qiryat Arba‘
        self.assertEqual("Kokhav HaShahar", self.places[283047]["name"])  # Kokhav HaShaẖar
        for place in self.places.values():
            if place["country"] == "IL":
                self.assertEqual(0, sum(1 for ch in unicodedata.normalize("NFD", place["name"])
                                        if unicodedata.category(ch) == "Mn" or ch in "‘’`ʻʼ"), place["name"])
        # Elsewhere GeoNames' spelling stays, diacritics and all
        self.assertEqual("São Paulo", self.places[3448439]["name"])
        # An administrative title as GeoNames' preferred English name (english_overrides.tsv)
        self.assertEqual("Taguig", self.places[1684308]["name"])
        self.assertIn("city of taguig", self.places[1684308]["keys"])

    def test_alternate_spellings_are_search_keys_and_names_are_derived(self):
        bnei_brak = self.places[295514]
        self.assertIn("bene beraq", bnei_brak["keys"])
        self.assertNotIn("bnei brak", bnei_brak["keys"])  # the app derives it from the name
        for place in self.places.values():
            self.assertTrue(all(k == build_city_data.normalize(k) for k in place["keys"]))

    def test_hebrew_names(self):
        self.assertEqual(chr(0x5d9) + chr(0x5e8) + chr(0x5d5) + chr(0x5e9) + chr(0x5dc) + chr(0x5d9) + chr(0x5dd),
                         self.hebrew["281184"])
        self.assertEqual("OVERRIDE", self.hebrew["293397"])  # testdata/hebrew_overrides.tsv
        self.assertIn("8199378", self.hebrew)  # Modi'in Illit: GeoNames flags its only name historic
        # An English override that only respells keeps GeoNames' name searchable
        self.assertEqual("Modi'in Illit", self.places[8199378]["name"])
        self.assertIn("modiin ilit", self.places[8199378]["keys"])
        self.assertIn("294244", self.hebrew)  # an untagged Hebrew-script name in Israel
        for name in self.hebrew.values():
            self.assertFalse(build_city_data.has_niqqud(name), name)
            self.assertNotIn("'", name)

    def test_hebrew_punctuation(self):
        geresh, gershayim = chr(0x5f3), chr(0x5f4)
        kaf, pe, resh, het, bet, dalet = (chr(c) for c in (0x5db, 0x5e4, 0x5e8, 0x5d7, 0x5d1, 0x5d3))
        kfar = kaf + pe + resh
        self.assertEqual(kfar + " " + het + bet + gershayim + dalet,
                         build_city_data.clean_hebrew(kfar + " " + het + bet + "''" + dalet))
        self.assertEqual(kfar + " " + het + bet + gershayim + dalet,
                         build_city_data.clean_hebrew(kfar + " " + het + bet + geresh + geresh + dalet))
        self.assertEqual(het + bet + gershayim + dalet, build_city_data.clean_hebrew(het + bet + '"' + dalet))
        self.assertEqual(geresh + het, build_city_data.clean_hebrew("'" + het))

    def test_coordinates_zones_and_regions(self):
        jerusalem = self.places[281184]
        self.assertEqual((31769, 35216), (jerusalem["lat"], jerusalem["lon"]))
        self.assertEqual(("IL", "06", "Asia/Jerusalem"), (jerusalem["country"], jerusalem["admin1"], jerusalem["zone"]))
        regions = {row[0]: row for row in read_tsv(self.out / "regions.tsv")}
        self.assertEqual("Missouri", regions["US.MO"][1])
        self.assertTrue(regions["IL.06"][2])  # Jerusalem District has a Hebrew name

    def test_zone_fallback_is_the_most_populous_place_of_each_zone(self):
        zones = {row[0]: row for row in read_tsv(self.out / "zones.tsv")}
        self.assertEqual("281184", zones["Asia/Jerusalem"][1])
        self.assertEqual("5128581", zones["America/New_York"][1])
        self.assertEqual("4409896", zones["America/Chicago"][1])  # Springfield MO > Paris TX, Springfield IL

    def test_israeli_communities_in_judea_and_samaria_are_labelled_israel(self):
        # Ariel: GeoNames files it under IL.WE
        self.assertEqual(("IL", "WE"), (self.places[8199394]["country"], self.places[8199394]["admin1"]))
        # Kokhav HaShahar: under the Jerusalem District (IL.06); in judea_samaria.tsv
        self.assertEqual(("IL", "WE"), (self.places[283047]["country"], self.places[283047]["admin1"]))
        # Beitar Illit: PS STLMT, in cities5000, named after the Palestinian village next to it
        beitar = self.places[284375]
        self.assertEqual(("Beitar Illit", "IL", "WE", "Asia/Jerusalem"),
                         (beitar["name"], beitar["country"], beitar["admin1"], beitar["zone"]))
        self.assertNotIn("battir", beitar["keys"])  # the wrong name is no longer a search key
        self.assertIn("betar illit", beitar["keys"])
        self.assertEqual("ביתר עילית", self.hebrew["284375"])
        # Kiryat Arba: PS, coded PPLL, no population: bundled because it is listed
        kiryat_arba = self.places[282340]
        self.assertEqual(("IL", "WE", "Asia/Jerusalem"),
                         (kiryat_arba["country"], kiryat_arba["admin1"], kiryat_arba["zone"]))

    def test_places_in_jerusalem_are_labelled_jerusalem_district(self):
        # Old City: PS.WE in GeoNames; Yafé Nof (West Jerusalem): IL.WE in GeoNames
        for pid in (6945291, 281289):
            self.assertEqual(("IL", "06", "Asia/Jerusalem"),
                             tuple(self.places[pid][k] for k in ("country", "admin1", "zone")), pid)
        self.assertEqual("העיר העתיקה", self.hebrew["6945291"])
        with tempfile.TemporaryDirectory() as tmp:
            clash = Path(tmp) / "jerusalem.tsv"
            clash.write_text("284375\tPS.WE\tSTLMT\tBattir\n", encoding="utf-8")
            with self.assertRaises(SystemExit):  # an id in both lists
                build_sample(Path(tmp) / "out", jerusalem=clash)

    def test_other_ps_places_keep_geonames_labels(self):
        self.assertEqual(("PS", "WE", "Asia/Hebron"),
                         tuple(self.places[284315][k] for k in ("country", "admin1", "zone")))  # Bethlehem
        self.assertNotIn(284376, self.places)  # the village Battir: PS, under 5,000, not listed
        self.assertNotIn(282908, self.places)  # Mamilla: PS STLMT listed "-", not bundled

    def test_israeli_places_have_israels_time_zone(self):
        self.assertEqual("Asia/Jerusalem", self.places[10794005]["zone"])  # GeoNames: Asia/Damascus

    def test_region_names(self):
        regions = {row[0]: row[1:] for row in read_tsv(self.out / "regions.tsv")}
        self.assertEqual(["Judea and Samaria", "יהודה ושומרון"], regions["IL.WE"])
        self.assertEqual(["Northern District", "מחוז הצפון"], regions["IL.03"])  # English from GeoNames
        self.assertEqual("West Bank", regions["PS.WE"][0])

    def test_counties_tell_apart_same_named_places_of_one_region(self):
        counties = {int(row[0]): row[1:] for row in read_tsv(self.out / "counties.tsv")}
        # Brentwood, California: two places; the county tells them apart. Hebrew where GeoNames
        # has a Hebrew name for the county (Los Angeles County), else empty (the app shows English)
        self.assertEqual(["Contra Costa County", ""], counties[5330642])
        self.assertEqual(["Los Angeles County", "לוס אנגלס"], counties[5330643])
        # Springfield, Pennsylvania: both in Delaware County, so the county doesn't help
        self.assertNotIn(4561407, counties)
        self.assertNotIn(7259029, counties)
        # A name unique in its region needs no county
        self.assertNotIn(4409896, counties)  # Springfield, Missouri
        self.assertNotIn(284315, counties)  # Bethlehem
        self.assertEqual([5330642, 5330643], sorted(counties))

    def test_a_place_relabelled_to_another_region_loses_its_geonames_county(self):
        with tempfile.TemporaryDirectory() as download:
            make_download(Path(download))
            places = build_city_data.load_places(
                Path(download), build_city_data.load_judea_samaria(TESTDATA / "judea_samaria.tsv"),
                build_city_data.load_ids(TESTDATA / "jerusalem.tsv"))
        self.assertEqual("PS.WE.7870463", places[284315].admin2)  # Bethlehem keeps GeoNames' labels
        self.assertEqual("", places[284375].admin2)  # Beitar Illit: PS.WE.7870463 in GeoNames
        self.assertEqual("US.CA.037", places[5330643].admin2)

    def test_counties_are_shown_only_where_they_tell_places_apart(self):
        def place(pid, name, admin2, hebrew=""):
            p = build_city_data.Place(pid, name, name, "PPL", "US", "XX", "0", "0", "", 0, admin2=admin2)
            if hebrew:
                p.hebrew.append(((False,) * 6 + (pid,), hebrew))
            return p
        admin2 = {f"US.XX.{c}": (f"{c} County", 9000 + i) for i, c in enumerate("ABC")}
        names_hebrew = {"US.XX.A": [((False,) * 6 + (1,), "מחוז א")]}
        places = {p.id: p for p in (
            place(1, "One", "US.XX.A"), place(2, "One", "US.XX.B"), place(3, "One", "US.XX.B"),
            place(4, "Two", "US.XX.A"), place(5, "Two", "US.XX.A"),       # same county: none
            place(6, "Three", "US.XX.A"), place(7, "Three", ""),          # one without a county
            place(8, "Four", "US.XX.A", "אותו"), place(9, "Five", "US.XX.C", "אותו"),  # alike in Hebrew only
            place(10, "Six", "US.XX.B"),                                   # unique
        )}
        shown = build_city_data.counties_to_show(places, {}, {}, admin2, names_hebrew)
        self.assertEqual({1: ("A County", "מחוז א"), 2: ("B County", ""), 3: ("B County", ""),
                          6: ("A County", "מחוז א"), 8: ("A County", "מחוז א"), 9: ("C County", "")}, shown)

    def test_every_ps_settlement_must_be_decided(self):
        with tempfile.TemporaryDirectory() as tmp:
            partial = Path(tmp) / "judea_samaria.tsv"
            lines = (TESTDATA / "judea_samaria.tsv").read_text(encoding="utf-8").splitlines()
            partial.write_text("\n".join(l for l in lines if not l.startswith("282908")) + "\n", encoding="utf-8")
            with self.assertRaises(SystemExit):  # Mamilla (STLMT) is neither WE nor -
                build_sample(Path(tmp) / "out", partial)
            partial.write_text("\n".join(lines + ["1728\tWE\tIL\tRUIN\tEl Khashash\t"]) + "\n", encoding="utf-8")
            with self.assertRaises(SystemExit):  # a WE id that is not a populated place
                build_sample(Path(tmp) / "out", partial)

    def test_pinned_sources_are_verified(self):
        with tempfile.TemporaryDirectory() as download:
            make_download(Path(download))
            sums = Path(download) / "sources.sha256"
            good = hashlib.sha256((Path(download) / "IL.zip").read_bytes()).hexdigest()
            sums.write_text(f"{good}  IL.zip\n", encoding="utf-8")
            build_city_data.verify_sources(Path(download), sums)
            sums.write_text(f"{'0' * 64}  IL.zip\n", encoding="utf-8")
            with self.assertRaises(SystemExit):
                build_city_data.verify_sources(Path(download), sums)

    def test_folding_matches_the_shared_cases(self):
        cases = [line.split("\t") for line in (TESTDATA / "fold_cases.tsv").read_text(encoding="utf-8").splitlines()
                 if not line.startswith("#")]
        self.assertGreater(len(cases), 30)
        for text, expected in cases:
            self.assertEqual(expected, build_city_data.fold(text), text)

    def test_usual_spellings_fold_like_geonames_ones(self):
        fold = lambda text: build_city_data.fold(build_city_data.normalize(text))
        for usual, geonames in (("Kochav Yaakov", "Kokhav Ya‘aqov"), ("Kfar Chabad", "Kfar H̱abad"),
                                ("Mitzpe Yericho", "Miẕpé Yeriẖo"), ("Kiryat Shmona", "Qiryat Shemona"),
                                ("Beit Aryeh", "Bet Arye"), ("Tzfat", "Ẕefat"), ("Neve Tzuf", "Neve Ẕuf"),
                                ("Kfar Tapuach", "Kefar Tappuaẖ"), ("Maskiot", "Maskiyyot"),
                                ("Shaarei Tikva", "Sha‘are Tiqwa"), ("Bnei Brak", "Bené Beraq")):
            self.assertEqual(fold(geonames), fold(usual), usual)
        self.assertNotEqual(fold("Tiberias"), fold("Teverya"))

    def test_normalization_matches_the_shared_cases(self):
        for line in (TESTDATA / "normalize_cases.tsv").read_text(encoding="utf-8").splitlines():
            if line.startswith("#"):
                continue
            text, expected = line.split("\t")
            self.assertEqual(expected, build_city_data.normalize(text), text)


if __name__ == "__main__":
    unittest.main()
