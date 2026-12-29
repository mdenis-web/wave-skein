"""Saves the most popular working stations of Radio Browser for the time when the app cannot reach the directory.

Usage: python3 scripts/build-catalog-copy.py <output.jsonl.gz>
The output has one station in a line, with the field names of the directory.
"""

import gzip
import json
import sys
import urllib.request
from pathlib import Path

SERVERS = ["fi1", "de1", "at1"]
STATIONS = 20_000
# A shorter list means that the directory has a problem, so the published copy must stay.
MIN_STATIONS = 15_000
FIELDS = [
    "stationuuid", "name", "url", "url_resolved", "favicon", "tags", "country", "countrycode", "language", "codec",
    "bitrate", "hls", "clickcount",
]
# The same tags as in HiddenStations.kt, a test compares them.
ADULT_TAGS = {"erotic", "explicit", "nsfw", "porn", "xxx"}
HIDDEN = Path(__file__).parent.parent / "docs" / "blocked-stations.json"


def load(server):
    url = (
        f"https://{server}.api.radio-browser.info/json/stations/search"
        f"?limit={STATIONS}&hidebroken=true&order=clickcount&reverse=true"
    )
    headers = {"User-Agent": "WaveSkein-catalog-copy", "Accept-Encoding": "gzip"}
    with urllib.request.urlopen(urllib.request.Request(url, headers=headers), timeout=120) as response:
        body = response.read()
        if response.headers.get("Content-Encoding") == "gzip":
            body = gzip.decompress(body)
    stations = json.loads(body)
    if len(stations) < MIN_STATIONS:
        raise ValueError(f"only {len(stations)} stations")
    return stations


def load_from_any_server():
    for server in SERVERS:
        try:
            return load(server)
        except (OSError, EOFError, ValueError) as error:
            print(f"{server}: {error}", file=sys.stderr)
    sys.exit("No server gave a complete list")


def compact(station):
    """Leaves out what the app does not read and what is empty: the app has the same default values."""
    values = {field: station.get(field) for field in FIELDS}
    if values["url_resolved"]:
        del values["url"]
    # The app looks for a picture on the website of the station only when the directory has none.
    if not (values["favicon"] or "").strip().lower().startswith("http"):
        values["favicon"] = ""
        values["homepage"] = station.get("homepage")
    return {field: value for field, value in values.items() if value}


def is_for_adults(station):
    return any(tag.strip().lower() in ADULT_TAGS for tag in (station.get("tags") or "").split(","))


def main(output):
    hidden = {"station": set(), "logo": set()}
    for entry in json.loads(HIDDEN.read_text(encoding="utf-8"))["stations"]:
        hidden.get(entry["hide"], set()).add(entry["id"].strip().lower())

    lines = []
    for station in load_from_any_server():
        if station["stationuuid"] in hidden["station"] or is_for_adults(station):
            continue
        if station["stationuuid"] in hidden["logo"]:
            station["favicon"] = station["homepage"] = ""
        lines.append(json.dumps(compact(station), ensure_ascii=False, separators=(",", ":")))

    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_bytes(gzip.compress("\n".join(lines).encode("utf-8"), mtime=0))
    print(f"{len(lines)} stations, {output.stat().st_size} bytes")


if __name__ == "__main__":
    main(Path(sys.argv[1]))
