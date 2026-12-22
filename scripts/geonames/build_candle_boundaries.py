#!/usr/bin/env python3
"""
Build the municipal boundaries Levana's candle-lighting customs are matched by (TASK-125.1):
app/src/main/java/ninja/doskey/app/levana/domain/candle/CandleLightingBoundaries.kt.

    python3 -I scripts/geonames/build_candle_boundaries.py --fetch <download-dir>
    python3 -I scripts/geonames/build_candle_boundaries.py <download-dir>

--fetch downloads each element in RELATIONS from the OpenStreetMap API
(https://api.openstreetmap.org/api/0.6/<relation|way>/<id>/full) into <download-dir> as
<relation|way>-<id>.osm and prints the files' SHA-256 for candle_boundaries.sha256. Without it the
script reads those files and stops unless their SHA-256 match candle_boundaries.sha256, so the
Kotlin file is only ever built from the pinned download and two runs give identical output.
The app build never runs this script and never downloads anything.

Data: OpenStreetMap (https://www.openstreetmap.org/copyright), (c) OpenStreetMap contributors,
Open Database License 1.0. Each relation is an Israeli municipality's boundary
(boundary=administrative, admin_level=8), tagged source="Israel Ministry of Interior", except
for the few places OSM has no municipality for (Modiin Illit, and Meron and Tel Zion, which
belong to regional councils): their own place area, a closed way or a multipolygon relation
tagged place=*, stands in (TASK-132).

Simplification: each ring (outer and inner way chains joined end to end) is projected to
metres about the city and simplified with Douglas-Peucker to TOLERANCE_M, so every point of the
OSM boundary lies within TOLERANCE_M of the simplified one and every kept vertex is an OSM
vertex; a ring that would cross itself or another ring is simplified again at half the
tolerance. The report printed at the end gives each city's vertex count and the largest
distance from the OSM boundary of any grid point (GRID_M apart) the two polygons disagree on.

Uses only the Python standard library.
"""

from __future__ import annotations

import argparse
import hashlib
import math
import sys
import time
import urllib.request
import xml.etree.ElementTree as ET
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent.parent
PINS = HERE / "candle_boundaries.sha256"
OUTPUT = ROOT / "app/src/main/java/ninja/doskey/app/levana/domain/candle/CandleLightingBoundaries.kt"
API = "https://api.openstreetmap.org/api/0.6/{}/{}/full"
USER_AGENT = "levana-data-prep/1.0"

RELATION, WAY = "relation", "way"

# Kotlin name, OSM element type, OSM id, English name for the comment. The municipalities
# (boundary=administrative, admin_level=8) first, then the place areas standing in for one.
RELATIONS = (
    ("JERUSALEM", RELATION, 1381350, "Jerusalem"),
    ("PETACH_TIKVA", RELATION, 1382816, "Petah Tikva"),
    ("HAIFA", RELATION, 1387888, "Haifa"),
    ("ZIKHRON_YAAKOV", RELATION, 1392828, "Zikhron Ya'akov"),
    ("SAFED", RELATION, 1379335, "Safed"),
    ("TEL_AVIV", RELATION, 1382494, "Tel Aviv-Yafo"),
    ("BNEI_BRAK", RELATION, 1382817, "Bnei Brak"),
    # TASK-132
    ("BEITAR_ILLIT", RELATION, 10044900, "Beitar Illit"),
    ("EMANUEL", RELATION, 11992970, "Emanuel"),
    ("BEIT_EL", RELATION, 2265371, "Beit El"),
    ("TIBERIAS", RELATION, 1387273, "Tiberias"),
    ("KIRYAT_ATA", RELATION, 1387454, "Kiryat Ata"),
    ("KIRYAT_BIALIK", RELATION, 1387456, "Kiryat Bialik"),
    ("KIRYAT_MOTZKIN", RELATION, 1387964, "Kiryat Motzkin"),
    ("KIRYAT_YAM", RELATION, 1387931, "Kiryat Yam"),
    ("NAHARIYA", RELATION, 1932164, "Nahariya"),
    ("KARMIEL", RELATION, 1387990, "Karmiel"),
    ("MAALOT_TARSHIHA", RELATION, 1404529, "Ma'alot-Tarshiha"),
    ("KIRYAT_YEARIM", RELATION, 1381559, "Kiryat Ye'arim"),
    ("NETIVOT", RELATION, 1379103, "Netivot"),
    ("OFAKIM", RELATION, 1379102, "Ofakim"),
    ("RAMAT_GAN", RELATION, 1382493, "Ramat Gan"),
    ("GIVATAYIM", RELATION, 1382923, "Givatayim"),
    ("ASHDOD", RELATION, 1380013, "Ashdod"),
    ("MODIIN_ILLIT", WAY, 220261637, "Modiin Illit"),
    ("MERON", RELATION, 21217586, "Meron"),
    ("TEL_ZION", WAY, 94532257, "Tel Zion"),
)

TOLERANCE_M = 40.0
GRID_M = 25.0
M_PER_DEG_LAT = 110_574.0
M_PER_DEG_LON_EQUATOR = 111_320.0


def file_name(kind: str, element: int) -> str:
    return f"{kind}-{element}.osm"


def sha256(path: Path) -> str:
    return hashlib.sha256(path.read_bytes()).hexdigest()


def fetch(directory: Path) -> None:
    directory.mkdir(parents=True, exist_ok=True)
    for _, kind, element, _ in RELATIONS:
        request = urllib.request.Request(API.format(kind, element), headers={"User-Agent": USER_AGENT})
        with urllib.request.urlopen(request, timeout=120) as response:
            (directory / file_name(kind, element)).write_bytes(response.read())
        time.sleep(1)
    for _, kind, element, _ in RELATIONS:
        print(f"{sha256(directory / file_name(kind, element))}  {file_name(kind, element)}")


def check_pins(directory: Path) -> None:
    pins = {}
    for line in PINS.read_text(encoding="utf-8").splitlines():
        if line.strip() and not line.startswith("#"):
            digest, name = line.split()
            pins[name] = digest
    for _, kind, element, _ in RELATIONS:
        name = file_name(kind, element)
        path = directory / name
        if not path.exists():
            sys.exit(f"missing {path}")
        if pins.get(name) != sha256(path):
            sys.exit(f"{name}: SHA-256 does not match {PINS.name}")


class Relation:
    """A relation's outer and inner rings, or a closed way's one outer ring."""

    def __init__(self, path: Path, relation: int, kind: str = RELATION):
        root = ET.parse(path).getroot()
        nodes = {n.get("id"): (float(n.get("lat")), float(n.get("lon"))) for n in root.iter("node")}
        ways = {w.get("id"): [nd.get("ref") for nd in w.findall("nd")] for w in root.iter("way")}
        element = next(r for r in root.iter(kind) if r.get("id") == str(relation))
        self.kind = kind
        self.version = element.get("version")
        self.timestamp = element.get("timestamp")
        self.tags = {t.get("k"): t.get("v") for t in element.findall("tag")}
        self.rings: list[tuple[str, list[tuple[float, float]]]] = []
        if kind == WAY:
            for ring in join_rings([ways[str(relation)]]):
                self.rings.append(("outer", [nodes[n] for n in ring]))
            return
        for role in ("outer", "inner"):
            members = [ways[m.get("ref")] for m in element.findall("member")
                       if m.get("type") == "way" and m.get("role") == role]
            for ring in join_rings(members):
                self.rings.append((role, [nodes[n] for n in ring]))


def join_rings(ways: list[list[str]]) -> list[list[str]]:
    """The closed rings the ways make end to end, each without its repeated last node."""
    rest = [list(w) for w in ways]
    rings = []
    while rest:
        ring = rest.pop(0)
        while ring[0] != ring[-1]:
            for i, way in enumerate(rest):
                if way[0] == ring[-1]:
                    ring += way[1:]
                elif way[-1] == ring[-1]:
                    ring += way[-2::-1]
                else:
                    continue
                rest.pop(i)
                break
            else:
                sys.exit(f"ring does not close at node {ring[-1]}")
        rings.append(ring[:-1])
    return rings


class Projection:
    """Equirectangular metres about a centre: accurate to well under 1% over a city."""

    def __init__(self, lat0: float, lon0: float):
        self.lat0, self.lon0 = lat0, lon0
        self.kx = M_PER_DEG_LON_EQUATOR * math.cos(math.radians(lat0))

    def to_m(self, p: tuple[float, float]) -> tuple[float, float]:
        return ((p[1] - self.lon0) * self.kx, (p[0] - self.lat0) * M_PER_DEG_LAT)

    def to_deg(self, q: tuple[float, float]) -> tuple[float, float]:
        return (q[1] / M_PER_DEG_LAT + self.lat0, q[0] / self.kx + self.lon0)


def segment_distance(p, a, b) -> float:
    ax, ay = a
    dx, dy = b[0] - ax, b[1] - ay
    length2 = dx * dx + dy * dy
    t = 0.0 if length2 == 0 else max(0.0, min(1.0, ((p[0] - ax) * dx + (p[1] - ay) * dy) / length2))
    return math.hypot(p[0] - ax - t * dx, p[1] - ay - t * dy)


def douglas_peucker(points: list, tolerance: float) -> list[int]:
    """Indices kept from an open polyline, its two ends included."""
    keep = {0, len(points) - 1}
    stack = [(0, len(points) - 1)]
    while stack:
        first, last = stack.pop()
        best, index = 0.0, -1
        for i in range(first + 1, last):
            d = segment_distance(points[i], points[first], points[last])
            if d > best:
                best, index = d, i
        if best > tolerance:
            keep.add(index)
            stack += [(first, index), (index, last)]
    return sorted(keep)


def simplify_ring(ring: list, tolerance: float) -> list:
    """A closed ring simplified: split at vertex 0 and the vertex farthest from it."""
    far = max(range(len(ring)), key=lambda i: math.dist(ring[0], ring[i]))
    first = douglas_peucker(ring[: far + 1], tolerance)
    second = douglas_peucker(ring[far:] + [ring[0]], tolerance)
    indices = first + [far + i for i in second[1:-1]]
    return [ring[i] for i in indices]


def crosses(a, b, c, d) -> bool:
    def orient(p, q, r):
        return (q[0] - p[0]) * (r[1] - p[1]) - (q[1] - p[1]) * (r[0] - p[0])
    return (orient(a, b, c) * orient(a, b, d) < 0) and (orient(c, d, a) * orient(c, d, b) < 0)


def edges(ring: list):
    return [(ring[i], ring[(i + 1) % len(ring)]) for i in range(len(ring))]


def is_simple(ring: list, others: list[list]) -> bool:
    own = edges(ring)
    for i, (a, b) in enumerate(own):
        for j in range(i + 2, len(own)):
            if i == 0 and j == len(own) - 1:
                continue
            if crosses(a, b, *own[j]):
                return False
        for other in others:
            if any(crosses(a, b, c, d) for c, d in edges(other)):
                return False
    return True


def inside(point, rings: list[list]) -> bool:
    """Even-odd over every ring: outer rings and their holes alike."""
    x, y = point
    result = False
    for ring in rings:
        n = len(ring)
        for i in range(n):
            (x1, y1), (x2, y2) = ring[i], ring[(i + 1) % n]
            if (y1 > y) != (y2 > y) and x < x1 + (y - y1) * (x2 - x1) / (y2 - y1):
                result = not result
    return result


def disagreement(full: list[list], simple: list[list]) -> tuple[int, float]:
    """Grid points the two polygons disagree on, and the farthest of them from the OSM boundary."""
    xs = [p[0] for r in full for p in r]
    ys = [p[1] for r in full for p in r]
    full_edges = [e for r in full for e in edges(r)]
    count, worst = 0, 0.0
    y = min(ys) - 200
    while y < max(ys) + 200:
        x = min(xs) - 200
        while x < max(xs) + 200:
            if inside((x, y), full) != inside((x, y), simple):
                count += 1
                worst = max(worst, min(segment_distance((x, y), a, b) for a, b in full_edges))
            x += GRID_M
        y += GRID_M
    return count, worst


def build(directory: Path) -> tuple[str, list[str]]:
    blocks, report = [], []
    for name, kind, relation_id, english in RELATIONS:
        relation = Relation(directory / file_name(kind, relation_id), relation_id, kind)
        lats = [p[0] for _, r in relation.rings for p in r]
        lons = [p[1] for _, r in relation.rings for p in r]
        projection = Projection((min(lats) + max(lats)) / 2, (min(lons) + max(lons)) / 2)
        full = [[projection.to_m(p) for p in ring] for _, ring in relation.rings]
        simple: list[list] = []
        tolerances = []
        for i, ring in enumerate(full):
            tolerance = TOLERANCE_M
            while True:
                candidate = simplify_ring(ring, tolerance)
                if len(candidate) >= 3 and is_simple(candidate, simple):
                    break
                tolerance /= 2
            simple.append(candidate)
            tolerances.append(tolerance)
        count, worst = disagreement(full, simple)
        vertices = sum(len(r) for r in simple)
        roles = ", ".join(f"{role} {len(s)}" for (role, _), s in zip(relation.rings, simple))
        report.append(
            f"{english}: {kind} {relation_id} v{relation.version}, {sum(len(r) for r in full)} -> "
            f"{vertices} vertices ({roles}); tolerance {', '.join(f'{t:g}' for t in tolerances)} m; "
            f"{count} grid points differ, farthest {worst:.0f} m from the OSM boundary"
        )
        rings = []
        for ring in simple:
            values = []
            for q in ring:
                lat, lon = projection.to_deg(q)
                values += [f"{lat:.5f}", f"{lon:.5f}"]
            lines = [", ".join(values[i:i + 8]) for i in range(0, len(values), 8)]
            rings.append("        doubleArrayOf(\n" + ",\n".join(f"            {l}" for l in lines) + ",\n        ),")
        what = "" if "boundary" in relation.tags else f", the place area (place={relation.tags.get('place')})"
        blocks.append(
            f"    /**\n"
            f"     * {english} ({relation.tags.get('name', '')}): OSM {kind} {relation_id} version "
            f"{relation.version} ({relation.timestamp[:10]}){what},\n"
            f"     * {len(simple)} ring{'s' if len(simple) > 1 else ''}, {vertices} vertices.\n"
            f"     */\n"
            f"    val {name}: List<DoubleArray> = listOf(\n" + "\n".join(rings) + "\n    )\n"
        )
    text = (
        "// Generated by scripts/geonames/build_candle_boundaries.py from OpenStreetMap; do not edit\n"
        "// by hand. Boundary data (c) OpenStreetMap contributors, ODbL 1.0\n"
        "// (https://www.openstreetmap.org/copyright).\n"
        "package ninja.doskey.app.levana.domain.candle\n\n"
        "/**\n"
        " * The municipal boundaries of the places with their own candle-lighting custom (or, where OSM\n"
        " * has no municipality, the place's own area): each a list of rings (outer boundaries and holes,\n"
        " * matched even-odd), each ring latitude, longitude pairs in degrees. Simplified to within\n"
        f" * {TOLERANCE_M:g} m of the OpenStreetMap boundary (see scripts/geonames/README.md).\n"
        " */\n"
        "internal object CandleLightingBoundaries {\n" + "\n".join(blocks) + "}\n"
    )
    return text, report


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__.split("\n\n")[0])
    parser.add_argument("directory", type=Path)
    parser.add_argument("--fetch", action="store_true", help="download the relations first")
    args = parser.parse_args()
    if args.fetch:
        fetch(args.directory)
        return
    check_pins(args.directory)
    text, report = build(args.directory)
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    OUTPUT.write_text(text, encoding="utf-8")
    print("\n".join(report))


if __name__ == "__main__":
    main()
