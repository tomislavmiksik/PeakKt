#!/usr/bin/env python3
"""Builds Peak's offline Open Food Facts subset (change 0019) from OFF's CSV export.

Reads the export (tab separated, `en.openfoodfacts.org.products.csv.gz`, streamed: about
1.6 GB compressed) and keeps products whose `countries_tags` include one of --countries and
that have a name and kcal, protein, carbs and fat per 100 g. Writes one JSON keyed by barcode:

  {"version": N, "source": "Open Food Facts", "licence": "ODbL 1.0", "exported": "...",
   "countries": [...], "count": n, "products": {"<code>": {"name", "brands", "quantity",
   "kcal", "protein", "carbs", "fat"}}}

Usage:
  curl -sL https://static.openfoodfacts.org/data/en.openfoodfacts.org.products.csv.gz \\
    | gunzip -c | python3 -I tools/off/build_off.py --out app/src/main/assets/foods/off-products.json \\
      --version 1 --countries en:croatia
"""
import argparse
import csv
import json
import sys
from datetime import datetime, timezone

MAX_KCAL = 950.0
MAX_GRAMS = 100.0


def number(row, idx, name):
    i = idx.get(name)
    if i is None or i >= len(row) or row[i] == "":
        return None
    try:
        value = float(row[i])
    except ValueError:
        return None
    return value


JSONL_COLUMNS = ["code", "product_name", "brands", "quantity", "countries_tags", "energy-kcal_100g",
                 "proteins_100g", "carbohydrates_100g", "fat_100g"]


def rows(jsonl_paths):
    """Yields (row, column index) from the CSV export on stdin, or from filtered JSON lines."""
    if jsonl_paths:
        idx = {name: i for i, name in enumerate(JSONL_COLUMNS)}
        for path in jsonl_paths:
            with open(path, encoding="utf-8") as handle:
                for line in handle:
                    r = json.loads(line)
                    values = [r["code"], r["name"] or "", r["brands"] or "", r["quantity"] or "",
                              ",".join(r["countries"])]
                    values += ["" if r[k] is None else str(r[k]) for k in ("kcal", "protein", "carbs", "fat")]
                    yield values, idx
        return
    csv.field_size_limit(10**9)
    reader = csv.reader(sys.stdin, delimiter="\t", quoting=csv.QUOTE_NONE)
    header = next(reader)
    idx = {name: i for i, name in enumerate(header)}
    for row in reader:
        yield row, idx


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--out", required=True)
    parser.add_argument("--version", type=int, required=True)
    parser.add_argument("--countries", default="en:croatia")
    parser.add_argument("--exported", default="")
    parser.add_argument("--jsonl", nargs="*", default=[],
                        help="read rows already filtered to JSON lines (code, name, brands, "
                             "quantity, kcal, protein, carbs, fat, countries) instead of stdin")
    args = parser.parse_args()
    countries = set(args.countries.split(","))

    products = {}
    skipped = {"no name": 0, "no values": 0, "implausible": 0, "bad code": 0}
    for row, idx in rows(args.jsonl):
        if len(row) <= idx["countries_tags"]:
            continue
        if not countries.intersection(row[idx["countries_tags"]].split(",")):
            continue
        code = row[idx["code"]].strip()
        name = row[idx["product_name"]].strip()
        if not code.isdigit() or not 8 <= len(code) <= 14:
            skipped["bad code"] += 1
            continue
        if not name:
            skipped["no name"] += 1
            continue
        values = [number(row, idx, n) for n in
                  ("energy-kcal_100g", "proteins_100g", "carbohydrates_100g", "fat_100g")]
        if None in values:
            skipped["no values"] += 1
            continue
        kcal, protein, carbs, fat = values
        if not (0 <= kcal <= MAX_KCAL and all(0 <= v <= MAX_GRAMS for v in (protein, carbs, fat))
                and protein + carbs + fat <= MAX_GRAMS + 1):
            skipped["implausible"] += 1
            continue
        brands = row[idx["brands"]].split(",")[0].strip() if idx.get("brands") is not None else ""
        quantity = row[idx["quantity"]].strip() if idx.get("quantity") is not None else ""
        product = {"name": name, "kcal": round(kcal, 1), "protein": round(protein, 2),
                   "carbs": round(carbs, 2), "fat": round(fat, 2)}
        if brands:
            product["brands"] = brands
        if quantity:
            product["quantity"] = quantity
        products[code] = product

    doc = {
        "version": args.version,
        "source": "Open Food Facts",
        "licence": "ODbL 1.0 (database), DbCL 1.0 (contents)",
        "exported": args.exported or datetime.now(timezone.utc).date().isoformat(),
        "countries": sorted(countries),
        "count": len(products),
        "products": dict(sorted(products.items())),
    }
    with open(args.out, "w", encoding="utf-8") as handle:
        json.dump(doc, handle, ensure_ascii=False, separators=(",", ":"))
    print(f"{len(products)} products, skipped {skipped}", file=sys.stderr)


if __name__ == "__main__":
    main()
