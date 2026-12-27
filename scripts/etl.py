#!/usr/bin/env python3
"""ETL: columnar files in /data/places -> COPY-ready TSV for commercial_venues.

Line N of every column file describes venue N (1-based id = line number).
Only the columns used by the API are loaded: name, coords (lat,lng).

Usage:
    python3 scripts/etl.py --data-dir /data/places --output /tmp/venues.tsv
    psql "$DB_URL" -v ON_ERROR_STOP=1 -f db/schema.sql
    psql "$DB_URL" -v ON_ERROR_STOP=1 \
        -c "\\copy commercial_venues (id, name, lat, lng) FROM /tmp/venues.tsv"
"""
import argparse
import sys
from itertools import zip_longest


def escape_copy_text(value: str) -> str:
    return (
        value.replace("\\", "\\\\")
        .replace("\t", "\\t")
        .replace("\n", "\\n")
        .replace("\r", "\\r")
    )


def parse_coords(raw: str, line_no: int) -> tuple[str, str]:
    parts = raw.strip().split(",")
    if len(parts) != 2:
        raise ValueError(f"line {line_no}: coords must be 'lat,lng', got {raw!r}")
    lat_s, lng_s = parts
    lat, lng = float(lat_s), float(lng_s)
    if not (-90.0 <= lat <= 90.0):
        raise ValueError(f"line {line_no}: lat out of range: {lat_s!r}")
    if not (-180.0 <= lng <= 180.0):
        raise ValueError(f"line {line_no}: lng out of range: {lng_s!r}")
    return lat_s, lng_s


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--data-dir", default="/data/places")
    parser.add_argument("--output", required=True, help="TSV file for COPY")
    parser.add_argument(
        "--expected-rows",
        type=int,
        default=None,
        help="fail unless exactly this many rows were read (full dataset: 30499465)",
    )
    args = parser.parse_args()

    names_path = f"{args.data_dir}/name.txt"
    coords_path = f"{args.data_dir}/coords.txt"

    count = 0
    with open(names_path, encoding="utf-8") as names, open(
        coords_path, encoding="utf-8"
    ) as coords, open(args.output, "w", encoding="utf-8") as out:
        for line_no, (name_line, coords_line) in enumerate(
            zip_longest(names, coords), start=1
        ):
            if name_line is None or coords_line is None:
                print(f"error: column files have different lengths at line {line_no}", file=sys.stderr)
                return 1
            name = name_line.rstrip("\n")
            if not name:
                print(f"error: empty name at line {line_no}", file=sys.stderr)
                return 1
            try:
                lat_s, lng_s = parse_coords(coords_line.rstrip("\n"), line_no)
            except ValueError as e:
                print(f"error: {e}", file=sys.stderr)
                return 1
            out.write(f"{line_no}\t{escape_copy_text(name)}\t{lat_s}\t{lng_s}\n")
            count += 1

    if args.expected_rows is not None and count != args.expected_rows:
        print(f"error: expected {args.expected_rows} rows, got {count}", file=sys.stderr)
        return 1

    print(f"rows={count}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
