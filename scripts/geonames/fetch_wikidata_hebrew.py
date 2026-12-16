#!/usr/bin/env python3
"""
Refresh wikidata_hebrew.tsv, the pinned snapshot of Wikidata's Hebrew labels that
build_city_data.py uses for bundled places without a Hebrew name (TASK-82).

    python3 -I scripts/geonames/fetch_wikidata_hebrew.py <download-dir>
    python3 -I scripts/geonames/fetch_wikidata_hebrew.py --counties <download-dir>

<download-dir> is the pinned GeoNames download (see README.md). The script works out which
bundled places (and the places merged into them) have no Hebrew name from GeoNames or
hebrew_overrides.tsv, asks the Wikidata Query Service for the Hebrew label (rdfs:label, language
"he") of every item whose GeoNames ID (P1566) is one of them, and writes the rows it gets,
unfiltered, sorted by GeoNames id and item. build_city_data.py decides which labels to use (see
wikidata_label).

With --counties it writes wikidata_counties.tsv instead (TASK-83): the labels of the items whose
GeoNames ID is a county (admin2) that counties.tsv bundles and that has no Hebrew name from
GeoNames or county_overrides.tsv. The ids are those build_city_data.build returns, after a
build into a temporary directory. This is the only step that uses the network; run it after refreshing GeoNames,
or on its own to pick up new Wikidata labels, then rebuild and review the diff.

Wikidata (https://www.wikidata.org/) is CC0. Uses only the Python standard library.
"""

from __future__ import annotations

import argparse
import datetime
import json
import sys
import tempfile
import time
import urllib.parse
import urllib.request
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import build_city_data as b  # noqa: E402

ENDPOINT = "https://query.wikidata.org/sparql"
# A generic client name (Wikidata asks for a descriptive User-Agent)
USER_AGENT = "city-data-snapshot/1.0 (Python urllib; Hebrew labels by GeoNames id)"
BATCH = 1000
QUERY = """SELECT ?gn ?item ?label WHERE {
  VALUES ?gn { %s }
  ?item wdt:P1566 ?gn ; rdfs:label ?label .
  FILTER(LANG(?label) = "he")
}"""


def ids_without_hebrew(source_dir: Path) -> list[int]:
    """GeoNames ids of the bundled places, and of the places merged into them, whose place
    gets no Hebrew name from GeoNames or hebrew_overrides.tsv: as build_city_data.build does."""
    b.verify_sources(source_dir)
    places = b.load_places(source_dir, b.load_judea_samaria(), b.load_ids(b.JERUSALEM))
    regions = b.load_regions(source_dir)
    b.load_alternates(source_dir, places, {gid: key for key, (_, gid) in regions.items()})
    b.add_places(places, b.load_additions())
    overrides = b.load_overrides(b.OVERRIDES)
    english, _ = b.load_english_overrides()
    # The merge also compares Wikidata names (TASK-84): those of the current snapshot
    b.merge_places(places, english, b.load_place_overrides(), overrides, b.load_wikidata_hebrew())
    return sorted(m.id for p in places.values() if not b.hebrew_name(p, overrides)
                  for m in [p] + p.merged if m.id < b.ADDITION_ID_BASE)


def county_ids_without_hebrew(source_dir: Path) -> list[int]:
    """GeoNames ids of the bundled counties without a Hebrew name from GeoNames or
    county_overrides.tsv: what build_city_data.build returns (built without a county snapshot,
    which decides nothing about which counties are bundled)."""
    with tempfile.TemporaryDirectory() as out:
        return sorted(b.build(source_dir, Path(out), wikidata_counties_path=None).values())


def fetch(ids: list[int]) -> list[tuple[int, str, str]]:
    rows = []
    for start in range(0, len(ids), BATCH):
        values = " ".join(f'"{gid}"' for gid in ids[start:start + BATCH])
        body = urllib.parse.urlencode({"query": QUERY % values}).encode()
        request = urllib.request.Request(ENDPOINT, data=body, headers={
            "User-Agent": USER_AGENT, "Accept": "application/sparql-results+json",
            "Content-Type": "application/x-www-form-urlencoded",
        })
        for attempt in range(4):
            try:
                with urllib.request.urlopen(request, timeout=120) as response:
                    result = json.load(response)
                break
            except OSError as error:
                if attempt == 3:
                    raise
                print(f"retrying after {error}", file=sys.stderr)
                time.sleep(10 * (attempt + 1))
        for binding in result["results"]["bindings"]:
            item = binding["item"]["value"].rsplit("/", 1)[1]
            label = " ".join(binding["label"]["value"].split())
            rows.append((int(binding["gn"]["value"]), item, label))
        print(f"{min(start + BATCH, len(ids))}/{len(ids)} ids, {len(rows)} labels", file=sys.stderr)
        time.sleep(1)  # be gentle with the public endpoint
    return sorted(set(rows), key=lambda r: (r[0], int(r[1][1:]), r[2]))


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("source_dir", type=Path, help="directory with the pinned GeoNames files")
    parser.add_argument("--counties", action="store_true",
                        help="fetch the bundled counties' labels (wikidata_counties.tsv)")
    parser.add_argument("--out", type=Path, help="snapshot to write (default: wikidata_hebrew.tsv, "
                        "or wikidata_counties.tsv with --counties)")
    args = parser.parse_args()
    out = args.out or (b.WIKIDATA_COUNTIES if args.counties else b.WIKIDATA_HEBREW)
    ids = county_ids_without_hebrew(args.source_dir) if args.counties else ids_without_hebrew(args.source_dir)
    rows = fetch(ids)
    what = (["# is a county (admin2) in counties.tsv without a Hebrew name from GeoNames or",
             "# county_overrides.tsv. Pinned snapshot: build_city_data.py reads it and never the",
             "# network. Wikidata, CC0."] if args.counties else
            ["# is a bundled place without a Hebrew name from GeoNames or hebrew_overrides.tsv. Pinned",
             "# snapshot: build_city_data.py reads it and never the network. Wikidata, CC0."])
    header = [
        "# Wikidata's Hebrew labels (rdfs:label, language he) of the items whose GeoNames ID (P1566)",
        *what,
        f"# Fetched {datetime.date.today().isoformat()} by fetch_wikidata_hebrew.py for the GeoNames",
        f"# download in sources.sha256 ({len(ids)} ids asked). Columns: GeoNames id, Wikidata item, label.",
    ]
    lines = header + [f"{gid}\t{item}\t{label}" for gid, item, label in rows]
    out.write_bytes(("\n".join(lines) + "\n").encode("utf-8"))
    print(f"{len(rows)} labels for {len({r[0] for r in rows})} of {len(ids)} ids -> {out}")


if __name__ == "__main__":
    main()
