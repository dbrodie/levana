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
OUTPUTS = ("places.txt", "hebrew.tsv", "regions.tsv", "zones.tsv", "counties.tsv", "aliases.tsv")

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
                 jerusalem: Path = TESTDATA / "jerusalem.tsv",
                 place_overrides: Path = TESTDATA / "place_overrides.tsv",
                 wikidata: Path = TESTDATA / "wikidata_hebrew.tsv",
                 hebrew_overrides: Path = TESTDATA / "hebrew_overrides.tsv",
                 county_overrides: Path = TESTDATA / "county_overrides.tsv",
                 wikidata_counties: Path = TESTDATA / "wikidata_counties.tsv",
                 additions: Path = TESTDATA / "additions.tsv",
                 coordinate_overrides: Path = TESTDATA / "coordinate_overrides.tsv") -> dict[str, int]:
    with tempfile.TemporaryDirectory() as download:
        make_download(Path(download))
        return build_city_data.build(
            Path(download), out, verify=False, overrides_path=hebrew_overrides,
            english_path=TESTDATA / "english_overrides.tsv", region_path=TESTDATA / "region_overrides.tsv",
            judea_samaria_path=judea_samaria, jerusalem_path=jerusalem,
            place_overrides_path=place_overrides, wikidata_path=wikidata,
            county_overrides_path=county_overrides, wikidata_counties_path=wikidata_counties,
            additions_path=additions, coordinate_overrides_path=coordinate_overrides,
        )


def read_places(directory: Path) -> dict[int, dict]:
    lines = (directory / "places.txt").read_text(encoding="utf-8").split("\n")
    fmt, count = lines[0].split("\t")
    assert fmt == build_city_data.PLACES_FORMAT
    columns = [line.split("\t") for line in lines[1:11]]
    places, pid, lat, lon = {}, 0, 0, 0
    for i in range(int(count)):
        pid += int(columns[0][i]); lat += int(columns[4][i]); lon += int(columns[5][i])
        places[pid] = {
            "name": columns[1][i], "country": columns[2][i], "admin1": columns[3][i],
            "lat": lat, "lon": lon, "zone": columns[6][i], "population": int(columns[7][i]),
            "keys": [k for k in columns[8][i].split("|") if k],
            "height": columns[9][i],
        }
    return places


def read_tsv(path: Path) -> list[list[str]]:
    return [line.split("\t") for line in path.read_text(encoding="utf-8").splitlines()]


class BuildCityDataTest(unittest.TestCase):

    @classmethod
    def setUpClass(cls):
        cls.tmp = tempfile.TemporaryDirectory()
        cls.out = Path(cls.tmp.name) / "first"
        cls.counties_without_hebrew = build_sample(cls.out)
        cls.places = read_places(cls.out)
        cls.hebrew = dict(read_tsv(cls.out / "hebrew.tsv"))
        cls.aliases = {int(a): int(b) for a, b in read_tsv(cls.out / "aliases.tsv")}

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
        # 41 places in the sample and 1 from additions.tsv: 5 merged into another (aliases.tsv),
        # 1 dropped
        self.assertEqual(36, len(self.places))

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
        # Brentwood, California: two places; the county tells them apart. Hebrew from Wikidata
        # (Contra Costa County: the label's disambiguation dropped) or GeoNames (Los Angeles
        # County, "לוס אנגלס"); a US county gets the word מחוז, so it does not read as a city
        self.assertEqual(["Contra Costa County", "מחוז קונטרה קוסטה"], counties[5330642])
        self.assertEqual(["Los Angeles County", "מחוז לוס אנגלס"], counties[5330643])
        # Wikidata is asked only for bundled counties without a GeoNames Hebrew name
        self.assertEqual({"US.CA.013": 5339268}, self.counties_without_hebrew)
        # Springfield, Pennsylvania: both in Delaware County, 1.4 km apart: merged (TASK-82)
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
        places = {p.id: p for p in (
            place(1, "One", "US.XX.A"), place(2, "One", "US.XX.B"), place(3, "One", "US.XX.B"),
            place(4, "Two", "US.XX.A"), place(5, "Two", "US.XX.A"),       # same county: none
            place(6, "Three", "US.XX.A"), place(7, "Three", ""),          # one without a county
            place(8, "Four", "US.XX.A", "אותו"), place(9, "Five", "US.XX.C", "אותו"),  # alike in Hebrew only
            place(10, "Six", "US.XX.B"),                                   # unique
        )}
        shown = build_city_data.counties_to_show(places, {}, {}, admin2)
        self.assertEqual({1: "US.XX.A", 2: "US.XX.B", 3: "US.XX.B", 6: "US.XX.A", 8: "US.XX.A",
                          9: "US.XX.C"}, shown)

    def test_county_hebrew_names(self):
        admin2 = {"US.CA.037": ("Los Angeles County", 1), "US.CA.029": ("Kern County", 2),
                  "US.IL.031": ("Cook County", 3), "US.MD.510": ("City of Baltimore", 4),
                  "GB.ENG.D2": ("Derby", 5), "US.XX.1": ("Some County", 6), "US.XX.2": ("Other County", 7)}
        geonames = {key: [((False,) * 6 + (i,), name)] for i, (key, name) in enumerate((
            ("US.CA.037", "לוס אנגלס"), ("US.CA.029", "קרן"), ("US.IL.031", "מחוז קוק"), ("GB.ENG.D2", "דרבי")))}
        wikidata = {1: "ויקינתונים", 3: "ויקינתונים", 4: "בולטימור", 6: "מחוז כלשהו"}
        overrides = {"US.CA.037": "מחוז לוס אנג׳לס"}

        def hebrew(key):
            return build_city_data.county_hebrew(key, admin2[key][0], overrides, geonames, wikidata, admin2)
        self.assertEqual("מחוז לוס אנג׳לס", hebrew("US.CA.037"))  # county_overrides.tsv first
        self.assertEqual("מחוז קרן", hebrew("US.CA.029"))  # GeoNames', with מחוז added
        self.assertEqual("מחוז קוק", hebrew("US.IL.031"))  # GeoNames' before Wikidata's; has מחוז
        self.assertEqual("מחוז כלשהו", hebrew("US.XX.1"))  # Wikidata's, by the county's GeoNames id
        self.assertEqual("", hebrew("US.XX.2"))  # none: the app shows the English county
        self.assertEqual("בולטימור", hebrew("US.MD.510"))  # a US city, not a County: as it is
        self.assertEqual("דרבי", hebrew("GB.ENG.D2"))  # elsewhere: as it is (Derby is a city)

    def test_county_tables_are_checked(self):
        with tempfile.TemporaryDirectory() as tmp:
            for name, text, arg in (
                ("county_overrides.tsv", "US.PA.045\tמחוז דלאוור\tDelaware County\n", "county_overrides"),
                ("county_overrides.tsv", "US.CA.013\tContra Costa\tContra Costa County\n", "county_overrides"),
                ("wikidata_counties.tsv", "5186677\tQ1\tמחוז דלאוור\n", "wikidata_counties"),
            ):
                table = Path(tmp) / name
                table.write_text(text, encoding="utf-8")
                with self.assertRaises(SystemExit, msg=text):
                    build_sample(Path(tmp) / "out", **{arg: table})

    def test_same_named_places_of_one_region_close_together_are_merged(self):
        # Springfield, Pennsylvania: a CDP and the township around it, 1.4 km apart. The more
        # populous township stays; the CDP's id is an alias of it
        self.assertNotIn(4561407, self.places)
        self.assertEqual(7259029, self.aliases[4561407])
        self.assertEqual(25070, self.places[7259029]["population"])
        # Qalya: GeoNames' STLMT and PPL entries, no population: the lower id stays and takes the
        # Hebrew name of the merged entry, which it has none of
        self.assertEqual(282455, self.aliases[282456])
        self.assertEqual("קליה", self.hebrew["282455"])
        self.assertNotIn("282456", self.hebrew)
        # Same name elsewhere in the country, or in another region: separate places
        for pid in (4250542, 4409896, 4951788):
            self.assertIn(pid, self.places)
        self.assertEqual([5330642, 5330643], [p for p in (5330642, 5330643) if p in self.places])  # 70 km apart
        # Every alias names a bundled place
        self.assertTrue(all(kept in self.places for kept in self.aliases.values()))

    def test_places_with_alike_names_close_together_are_merged(self):
        # TASK-84. Herzliya Pituah: GeoNames' Herẕliyya Pituaẖ 0.3 km away is the same name
        # spelled another way (merge_key); the more populous entry stays
        self.assertEqual(8478264, self.aliases[8427036])
        self.assertIn("herzliyya pituah", self.places[8478264]["keys"])
        # Nahali'el / Nahliel, 1 km apart: the same Hebrew name (Wikidata's for Nahali'el,
        # GeoNames' for Nahliel) and similar English names
        self.assertEqual(8199391, self.aliases[282604])
        self.assertEqual("נחליאל", self.hebrew["8199391"])
        self.assertEqual("Nahliel", self.places[8199391]["name"])

    def test_additions_are_places_of_their_own(self):
        shilo = self.places[900000001]
        self.assertEqual(("Shilo", "IL", "WE", 32052, 35300, "Asia/Jerusalem", 0),
                         (shilo["name"], shilo["country"], shilo["admin1"], shilo["lat"], shilo["lon"],
                          shilo["zone"], shilo["population"]))
        self.assertEqual("שילה", self.hebrew["900000001"])

    def test_additions_are_checked(self):
        with tempfile.TemporaryDirectory() as tmp:
            bad = Path(tmp) / "additions.tsv"
            good = "900000001\tShilo\tשילה\tIL.WE\t32.05226\t35.30048\tAsia/Jerusalem\tsource"
            for line in (good.replace("900000001", "8199391"),          # a GeoNames-sized id
                         good.replace("שילה", "Shilo"),                  # no Hebrew name
                         good.replace("\tsource", "\t"),                 # no source
                         good.replace("IL.WE", "ILWE"),                  # no region
                         good + "\n" + good):                           # repeated
                bad.write_text(line + "\n", encoding="utf-8")
                with self.assertRaises(SystemExit, msg=line):
                    build_city_data.load_additions(bad)
            bad.write_text(good.replace("IL.WE", "IL.99") + "\n", encoding="utf-8")
            with self.assertRaises(SystemExit):  # a region GeoNames does not have
                build_sample(Path(tmp) / "out", additions=bad)
            with self.assertRaises(SystemExit):  # an id that is already a place
                build_city_data.add_places({900000001: None}, build_city_data.load_additions(TESTDATA / "additions.tsv"))

    def test_coordinate_overrides_move_a_place(self):
        # TASK-125.2: Mevo Betar moved; every other place keeps GeoNames' coordinates
        with tempfile.TemporaryDirectory() as tmp:
            table = Path(tmp) / "coordinate_overrides.tsv"
            table.write_text("# comment\n294244\t31.75406\t35.17114\tMevo Betar\tsource\n", encoding="utf-8")
            build_sample(Path(tmp) / "out", coordinate_overrides=table)
            moved = read_places(Path(tmp) / "out")
        self.assertEqual((31754, 35171), (moved[294244]["lat"], moved[294244]["lon"]))
        # It keeps GeoNames' height (TASK-132)
        self.assertEqual(self.places[294244]["height"], moved[294244]["height"])
        self.assertNotEqual((31754, 35171), (self.places[294244]["lat"], self.places[294244]["lon"]))
        for pid, place in self.places.items():
            if pid != 294244:
                self.assertEqual((place["lat"], place["lon"]), (moved[pid]["lat"], moved[pid]["lon"]))

    def test_heights_are_geonames_dem(self):
        # TASK-132: the DEM column, not GeoNames' hand-filled elevation (Modiin Illit: 280)
        self.assertEqual("786", self.places[281184]["height"])
        self.assertEqual("15", self.places[293397]["height"])
        self.assertEqual("319", self.places[8199378]["height"])
        # A place from additions.tsv has no GeoNames height
        added = [pid for pid in self.places if pid >= build_city_data.ADDITION_ID_BASE]
        self.assertTrue(added)
        for pid in added:
            self.assertEqual("", self.places[pid]["height"])
        # Every height is a whole number of metres from 0 up, or unknown
        for place in self.places.values():
            self.assertTrue(place["height"] == "" or int(place["height"]) >= 0, place)
        zones = read_tsv(self.out / "zones.tsv")
        self.assertTrue(all(len(row) == 9 for row in zones))
        self.assertEqual("786", next(row for row in zones if row[1] == "281184")[8])

    def test_height_of_a_dem_value(self):
        self.assertEqual("786", build_city_data.height("786"))
        self.assertEqual("0", build_city_data.height("0"))
        self.assertEqual("0", build_city_data.height("-355"))  # below sea level
        self.assertEqual("", build_city_data.height("-9999"))  # no data, over water
        self.assertEqual("", build_city_data.height(""))

    def test_coordinate_overrides_are_checked(self):
        with tempfile.TemporaryDirectory() as tmp:
            bad = Path(tmp) / "coordinate_overrides.tsv"
            good = "294244\t31.75406\t35.17114\tMevo Betar\tsource"
            for line in (good.replace("\tsource", "\t"),               # no source
                         good.replace("31.75406", "north"),            # not a number
                         good.replace("31.75406", "91"),               # out of range
                         good + "\n" + good):                         # repeated
                bad.write_text(line + "\n", encoding="utf-8")
                with self.assertRaises(SystemExit, msg=line):
                    build_city_data.load_coordinate_overrides(bad)
            bad.write_text(good.replace("294244", "1") + "\n", encoding="utf-8")
            with self.assertRaises(SystemExit):  # not a place
                build_sample(Path(tmp) / "out", coordinate_overrides=bad)

    def test_place_overrides_merge_or_drop_far_apart_oddities(self):
        # Tse'elim near Eilat, 187 km from the kibbutz: merged into Eilat by hand; still found
        self.assertEqual(295277, self.aliases[8469559])
        self.assertIn(293106, self.places)  # the kibbutz
        self.assertIn("tseelim", self.places[295277]["keys"])
        # Stone-cum-Ebony with Stone's population copied: dropped, no alias
        self.assertNotIn(2636826, self.places)
        self.assertNotIn(2636826, self.aliases)
        self.assertIn(2636804, self.places)
        self.assertEqual({4561407: 7259029, 282456: 282455, 8469559: 295277, 8427036: 8478264,
                          282604: 8199391}, self.aliases)

    def test_merge_rules(self):
        def place(pid, name, lat, lon, population=0, admin1="XX"):
            return build_city_data.Place(pid, name, name, "PPL", "US", admin1, str(lat), str(lon), "", population)
        places = {p.id: p for p in (
            place(1, "A", 40.0, -75.0, 100), place(2, "A", 40.03, -75.0, 500),   # 3.3 km: 1 joins 2
            place(3, "A", 40.2, -75.0, 900),                                     # 19 km from 2: stays
            place(4, "B", 40.0, -75.0, 7), place(5, "B", 40.0, -75.0, 7),        # tie: lower id stays
            place(6, "C", 40.0, -75.0), place(7, "C", 40.0, -75.0, admin1="YY"),  # other region
            place(8, "D", 40.0, -75.0), place(9, "D", 40.0, -75.0),              # 9: keep
            place(10, "E", 40.0, -75.0), place(11, "E", 41.0, -75.0),            # 11 merged into 10 by hand
            place(12, "F", 40.0, -75.0, 5), place(13, "F", 40.0, -75.0),         # 13 merged into 14 by hand,
            place(14, "G", 40.0, -75.0, 5), place(15, "G", 40.0, -75.0, 9),      # which merges into 15
        )}
        actions = {9: ("keep", None), 11: ("merge", 10), 13: ("merge", 14)}
        aliases = build_city_data.merge_places(places, {}, actions)
        self.assertEqual({1: 2, 5: 4, 11: 10, 13: 15, 14: 15}, aliases)
        self.assertEqual([2, 3, 4, 6, 7, 8, 9, 10, 12, 15], sorted(places))
        self.assertEqual([1], [p.id for p in places[2].merged])
        self.assertEqual([14, 13], [p.id for p in places[15].merged])
        with self.assertRaises(SystemExit):  # an unknown id
            build_city_data.merge_places(dict(places), {}, {99: ("drop", None)})

    def test_alike_names_are_merged_and_others_are_not(self):
        def place(pid, name, population=0, hebrew="", lat=40.0):
            p = build_city_data.Place(pid, name, name, "PPL", "US", "XX", str(lat), "-75.0", "", population)
            if hebrew:
                p.hebrew.append(((False,) * 6 + (pid,), hebrew))
            return p
        places = {p.id: p for p in (
            place(1, "Herzliya Pituah", 10), place(2, "Herẕliyya Pituaẖ"),        # spelled another way
            place(3, "Budapest XXI. kerület", 9), place(4, "Budapest XXII. kerület"),  # Roman numerals
            place(5, "Waldstadt I", 9), place(6, "Waldstadt II"),
            place(7, "Nahliel", 9, "נחליאל"), place(8, "Nahali'el"),              # Hebrew from Wikidata
            place(9, "Amidar", 9, "עמידר"), place(10, "Shikun Vatikim", 0, "עמידר"),  # not similar in English
            place(11, "Kashan", 9), place(12, "Kāshān", lat=40.06),                # 6.7 km: too far
            # Qalya has its Hebrew name only from an entry merged into it, then meets Nahal Kalya
            place(13, "Qalya"), place(14, "Qalya", 0, "קליה"), place(15, "Nahal Kalya", 0, "קליה", 40.03),
        )}
        aliases = build_city_data.merge_places(places, {}, {}, {}, {8: "נחליאל"})
        self.assertEqual({2: 1, 8: 7, 14: 13, 15: 13}, aliases)
        self.assertEqual("ab xxi xxii i ii", build_city_data.merge_key("Ab XXI XXII I II"))
        self.assertEqual(build_city_data.merge_key("Kāshān"), build_city_data.merge_key("Kashan"))

    def test_place_overrides_are_checked(self):
        with tempfile.TemporaryDirectory() as tmp:
            bad = Path(tmp) / "place_overrides.tsv"
            for line in ("2636826\tdrop\t\tStone\t",                   # no reason
                         "2636826\tmerge\t\tStone\treason",            # merge without a target
                         "2636826\tdrop\t2636804\tStone\treason",       # drop with a target
                         "2636826\trename\t\tStone\treason"):           # unknown action
                bad.write_text(line + "\n", encoding="utf-8")
                with self.assertRaises(SystemExit, msg=line):
                    build_city_data.load_place_overrides(bad)
            # A Hebrew override for a merged place would be lost: the build stops
            overrides = Path(tmp) / "hebrew_overrides.tsv"
            overrides.write_text("4561407\tספרינגפילד\tSpringfield\n", encoding="utf-8")
            with self.assertRaises(SystemExit):
                build_sample(Path(tmp) / "out", hebrew_overrides=overrides)

    def test_hebrew_names_from_wikidata_fill_in_only_where_there_is_none(self):
        self.assertEqual("פריז", self.hebrew["4717560"])  # Paris, Texas: disambiguation dropped
        self.assertEqual("ברנטווד", self.hebrew["5330642"])  # after a comma: dropped
        self.assertEqual("ברנטווד", self.hebrew["5330643"])  # the city before a slash: dropped
        self.assertEqual("סטון", self.hebrew["2636804"])  # Q1004's label is Latin: Q1005's
        self.assertNotIn("1684308", self.hebrew)  # Taguig: Latin label only
        self.assertEqual("OVERRIDE", self.hebrew["293397"])  # hebrew_overrides.tsv first
        self.assertEqual("ירושלים", self.hebrew["281184"])  # then GeoNames
        self.assertEqual("ספרינגפילד", self.hebrew["7259029"])  # GeoNames' over the merged CDP's Wikidata
        self.assertIn("פריז", self.places[4717560]["keys"] + [build_city_data.normalize(self.hebrew["4717560"])])
        # A Wikidata Hebrew name can make two places alike in Hebrew: Brentwood's counties tell them apart
        counties = {int(row[0]) for row in read_tsv(self.out / "counties.tsv")}
        self.assertEqual({5330642, 5330643}, counties)

    def test_wikidata_labels(self):
        label = build_city_data.wikidata_label
        self.assertEqual("קירובסק", label("קירובסק (מחוז מורמנסק)"))
        self.assertEqual("ברדה", label("ברדה, אזרבייג'ן"))
        self.assertEqual("פילזן", label("שיקגו/פילזן"))
        self.assertEqual("גבעת הקפיטול", label("וושינגטון די. סי./גבעת הקפיטול"))
        self.assertEqual("סאות׳ סט. פאול", label("סאות' סט. פאול"))
        self.assertEqual("ניו יורק", label("נְיוּ יוֹרְק"))  # niqqud dropped
        for refused in ("Taguig", "Jinotepe (עיר)", "בודפשט מחוז XIII", "ⵣⴰⵢⵢⵓ", "", "(עיר)"):
            self.assertEqual("", label(refused), refused)

    def test_a_wikidata_name_already_used_in_the_region_is_refused(self):
        def place(pid, name, admin1="XX", admin2="", hebrew=""):
            p = build_city_data.Place(pid, name, name, "PPL", "US", admin1, "0", "0", "", 0, admin2=admin2)
            if hebrew:
                p.hebrew.append(((False,) * 6 + (pid,), hebrew))
            return p
        places = {p.id: p for p in (
            place(1, "London", hebrew="לונדון"), place(2, "Harrow"),          # Harrow: London's item
            place(3, "Sparks", admin1="NV"),                                  # the state's item
            place(4, "Lexington", hebrew="לקסינגטון"), place(5, "Lexington-Fayette"),  # alike: kept
            place(6, "Ta‘izz", admin1="TA"),                                  # named after its region
            place(7, "The Bronx", admin2="US.XX.5"),                          # ... and its county
            place(8, "Springfield", admin1="YY"), place(9, "Springfield", admin1="ZZ"),  # other region
            place(10, "Lexington", admin1="ZZ"),
        )}
        wikidata = {2: "לונדון", 3: "נבדה", 5: "לקסינגטון", 6: "תעז", 7: "הברונקס", 9: "ספרינגפילד",
                    10: "לקסינגטון"}
        regions = {"US.NV": ("Nevada", "נבדה"), "US.TA": ("Taiz", "תעז"), "US.XX": ("Somewhere", "")}
        counties = {"US.XX.5": ("Bronx County", "הברונקס")}
        fitting = build_city_data.wikidata_for_places(wikidata, places, {}, {}, {}, regions, counties)
        self.assertEqual({5: "לקסינגטון", 6: "תעז", 7: "הברונקס", 9: "ספרינגפילד", 10: "לקסינגטון"}, fitting)
        similar = build_city_data.similar_names
        for a, b in (("Pärnu", "Pärnumaa"), ("‘Amrān", "Omran"), ("Marrakesh", "Marrakesh-Safi"),
                     ("The Bronx", "Bronx County"), ("Khōst", "Khowst")):
            self.assertTrue(similar(a, b), (a, b))
        for a, b in (("Harrow", "London"), ("Sparks", "Nevada"), ("Bear", "Delaware"), ("Yamada", "Iwate")):
            self.assertFalse(similar(a, b), (a, b))

    def test_a_wikidata_snapshot_of_other_places_is_refused(self):
        with tempfile.TemporaryDirectory() as tmp:
            stale = Path(tmp) / "wikidata_hebrew.tsv"
            stale.write_text("999999999\tQ1\tמקום\n", encoding="utf-8")
            with self.assertRaises(SystemExit):
                build_sample(Path(tmp) / "out", wikidata=stale)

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
