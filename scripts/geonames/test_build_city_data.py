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
import unittest
import zipfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
TESTDATA = HERE / "testdata"
SOURCE = TESTDATA / "source"
EXPECTED = TESTDATA / "expected"
OUTPUTS = ("places.txt", "hebrew.tsv", "regions.tsv", "zones.tsv")

spec = importlib.util.spec_from_file_location("build_city_data", HERE / "build_city_data.py")
build_city_data = importlib.util.module_from_spec(spec)
spec.loader.exec_module(build_city_data)


def make_download(directory: Path) -> None:
    """The sample laid out as a GeoNames download: the same zip and text files."""
    for archive, member in (
        ("cities5000.zip", "cities5000.txt"), ("IL.zip", "IL.txt"),
        ("alternateNamesV2.zip", "alternateNamesV2.txt"),
    ):
        with zipfile.ZipFile(directory / archive, "w") as zf:
            zf.write(SOURCE / member, member)
    (directory / "admin1CodesASCII.txt").write_bytes((SOURCE / "admin1CodesASCII.txt").read_bytes())


def build_sample(out: Path) -> None:
    with tempfile.TemporaryDirectory() as download:
        make_download(Path(download))
        build_city_data.build(Path(download), out, verify=False, overrides_path=TESTDATA / "hebrew_overrides.tsv")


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
        self.assertEqual(12, len(self.places))

    def test_english_name_is_the_preferred_english_name(self):
        self.assertEqual("New York", self.places[5128581]["name"])
        self.assertIn("new york city", self.places[5128581]["keys"])
        self.assertEqual("Jerusalem", self.places[281184]["name"])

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

    def test_normalization_matches_the_shared_cases(self):
        for line in (TESTDATA / "normalize_cases.tsv").read_text(encoding="utf-8").splitlines():
            if line.startswith("#"):
                continue
            text, expected = line.split("\t")
            self.assertEqual(expected, build_city_data.normalize(text), text)


if __name__ == "__main__":
    unittest.main()
