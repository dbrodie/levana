#!/usr/bin/env python3
"""
Tests for build_candle_boundaries.py on small hand-made OpenStreetMap relations.

    python3 -I scripts/geonames/test_build_candle_boundaries.py
"""

from __future__ import annotations

import importlib.util
import math
import tempfile
import unittest
from pathlib import Path

HERE = Path(__file__).resolve().parent

spec = importlib.util.spec_from_file_location("build_candle_boundaries", HERE / "build_candle_boundaries.py")
build = importlib.util.module_from_spec(spec)
spec.loader.exec_module(build)


def osm(nodes: dict[int, tuple[float, float]], ways: dict[int, list[int]], members: list[tuple[int, str]]) -> str:
    """A relation/<id>/full download: nodes, ways, then relation 1."""
    lines = ['<osm version="0.6">']
    lines += [f'<node id="{i}" lat="{lat}" lon="{lon}"/>' for i, (lat, lon) in nodes.items()]
    for i, refs in ways.items():
        lines += [f'<way id="{i}">'] + [f'<nd ref="{r}"/>' for r in refs] + ["</way>"]
    lines += ['<relation id="1" version="7" timestamp="2026-12-21T00:00:00Z">']
    lines += [f'<member type="way" ref="{w}" role="{role}"/>' for w, role in members]
    lines += ['<tag k="name" v="Test"/>', "</relation>", "</osm>"]
    return "\n".join(lines)


class JoinRingsTest(unittest.TestCase):
    def test_ways_join_end_to_end_whichever_way_they_run(self):
        # A square split into three ways, the middle one reversed
        rings = build.join_rings([["1", "2"], ["3", "2"], ["3", "4", "1"]])
        self.assertEqual([["1", "2", "3", "4"]], rings)

    def test_separate_rings_stay_separate(self):
        rings = build.join_rings([["1", "2", "3", "1"], ["4", "5", "6", "4"]])
        self.assertEqual([["1", "2", "3"], ["4", "5", "6"]], rings)

    def test_a_ring_that_does_not_close_stops_the_script(self):
        with self.assertRaises(SystemExit):
            build.join_rings([["1", "2", "3"]])


class SimplifyTest(unittest.TestCase):
    def test_every_original_point_stays_within_the_tolerance(self):
        # A wobbly circle of radius 1 km
        ring = [(1000 * math.cos(t) + 15 * math.sin(9 * t), 1000 * math.sin(t))
                for t in (2 * math.pi * i / 400 for i in range(400))]
        simple = build.simplify_ring(ring, 40)
        self.assertLess(len(simple), 60)
        self.assertTrue(all(p in ring for p in simple))
        edges = build.edges(simple)
        worst = max(min(build.segment_distance(p, a, b) for a, b in edges) for p in ring)
        self.assertLessEqual(worst, 40)
        self.assertTrue(build.is_simple(simple, []))

    def test_crossing_rings_are_not_simple(self):
        square = [(0, 0), (10, 0), (10, 10), (0, 10)]
        bow_tie = [(0, 0), (10, 10), (10, 0), (0, 10)]
        self.assertTrue(build.is_simple(square, []))
        self.assertFalse(build.is_simple(bow_tie, []))
        self.assertFalse(build.is_simple([(5, 5), (15, 5), (15, 15), (5, 15)], [square]))

    def test_holes_are_outside(self):
        outer = [(0, 0), (10, 0), (10, 10), (0, 10)]
        hole = [(4, 4), (6, 4), (6, 6), (4, 6)]
        self.assertTrue(build.inside((2, 2), [outer, hole]))
        self.assertFalse(build.inside((5, 5), [outer, hole]))
        self.assertFalse(build.inside((11, 5), [outer, hole]))


class RelationTest(unittest.TestCase):
    def test_outer_and_inner_rings_from_a_download(self):
        nodes = {1: (31.0, 35.0), 2: (31.0, 35.1), 3: (31.1, 35.1), 4: (31.1, 35.0),
                 5: (31.04, 35.04), 6: (31.04, 35.06), 7: (31.06, 35.05)}
        ways = {10: [1, 2, 3], 11: [1, 4, 3], 12: [5, 6, 7, 5]}
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / "relation-1.osm"
            path.write_text(osm(nodes, ways, [(10, "outer"), (11, "outer"), (12, "inner")]), encoding="utf-8")
            relation = build.Relation(path, 1)
        self.assertEqual("7", relation.version)
        self.assertEqual(["outer", "inner"], [role for role, _ in relation.rings])
        self.assertEqual([(31.0, 35.0), (31.0, 35.1), (31.1, 35.1), (31.1, 35.0)], relation.rings[0][1])
        self.assertEqual(3, len(relation.rings[1][1]))

    def test_a_closed_way_is_one_outer_ring(self):
        # TASK-132: a place area (place=*) where OSM has no municipality
        nodes = {1: (31.0, 35.0), 2: (31.0, 35.1), 3: (31.1, 35.1)}
        lines = ['<osm version="0.6">']
        lines += [f'<node id="{i}" lat="{lat}" lon="{lon}"/>' for i, (lat, lon) in nodes.items()]
        lines += ['<way id="5" version="3" timestamp="2026-12-22T00:00:00Z">', '<nd ref="1"/>', '<nd ref="2"/>',
                  '<nd ref="3"/>', '<nd ref="1"/>', '<tag k="place" v="village"/>', "</way>", "</osm>"]
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / "way-5.osm"
            path.write_text("\n".join(lines), encoding="utf-8")
            way = build.Relation(path, 5, build.WAY)
        self.assertEqual("3", way.version)
        self.assertEqual({"place": "village"}, way.tags)
        self.assertEqual([("outer", [(31.0, 35.0), (31.0, 35.1), (31.1, 35.1)])], way.rings)

    def test_projection_round_trips(self):
        projection = build.Projection(31.77, 35.21)
        point = (31.8, 35.25)
        back = projection.to_deg(projection.to_m(point))
        self.assertAlmostEqual(point[0], back[0], places=9)
        self.assertAlmostEqual(point[1], back[1], places=9)


class PinsTest(unittest.TestCase):
    def test_every_relation_is_pinned(self):
        pinned = {line.split()[1] for line in build.PINS.read_text(encoding="utf-8").splitlines()
                  if line.strip() and not line.startswith("#")}
        self.assertEqual({build.file_name(kind, r) for _, kind, r, _ in build.RELATIONS}, pinned)

    def test_names_and_elements_are_unique(self):
        self.assertEqual(len(build.RELATIONS), len({name for name, _, _, _ in build.RELATIONS}))
        self.assertEqual(len(build.RELATIONS), len({(kind, r) for _, kind, r, _ in build.RELATIONS}))


if __name__ == "__main__":
    unittest.main()
