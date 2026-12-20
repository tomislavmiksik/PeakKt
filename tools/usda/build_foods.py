#!/usr/bin/env python3
"""Builds Peak's food list from USDA FoodData Central's bulk JSON downloads.

Usage (Python 3.10+, standard library only):

    python3 -I tools/usda/build_foods.py \
        --sr-legacy  <dir>/FoodData_Central_sr_legacy_food_json_2018-04.json \
        --foundation <dir>/FoodData_Central_foundation_food_json_2026-10-29.json \
        --out app/src/main/assets/foods/usda-foods.json --version 1 \
        --hr-csv tools/usda/names-hr.csv --hr-out app/src/main/assets/foods/usda-foods-hr.json --hr-version 1

Downloads: https://fdc.nal.usda.gov/download-datasets ("SR Legacy" and "Foundation Foods",
JSON). Branded Foods are left out on purpose (US products only, about 2 GB).

Every food keeps its fdcId, so Croatian names in tools/usda/names-hr.csv stay linked when a
newer USDA release is built. Values are per 100 g of the food as described.
"""
import argparse
import json
import re
import sys
from collections import Counter

# USDA nutrient numbers.
PROTEIN, FAT, CARBS = "203", "204", "205"
ENERGY_KCAL, ATWATER_SPECIFIC, ATWATER_GENERAL = "208", "958", "957"
KCAL_ORDER = (ENERGY_KCAL, ATWATER_SPECIFIC, ATWATER_GENERAL)

# Restaurant and US brand entries: listed after generic foods in search.
BRAND_CATEGORIES = {"Fast Foods", "Restaurant Foods"}
BRAND_WORD = re.compile(r"\b[A-Z][A-Z'&]{2,}\b")
NOT_BRANDS = {"USDA", "NFS", "NS", "UHT"}


def is_brand(name, category):
    if category in BRAND_CATEGORIES:
        return True
    return any(word not in NOT_BRANDS for word in BRAND_WORD.findall(name))


def nutrients(food):
    values = {}
    for item in food.get("foodNutrients", []):
        nutrient = item.get("nutrient") or {}
        number, amount = nutrient.get("number"), item.get("amount")
        if number and amount is not None and number not in values:
            values[number] = float(amount)
    return values


def convert(food, stats):
    values = nutrients(food)
    protein, fat, carbs = (values.get(n) for n in (PROTEIN, FAT, CARBS))
    if protein is None and fat is None and carbs is None:
        stats["skipped: no macros"] += 1
        return None
    missing = [name for name, v in (("protein", protein), ("fat", fat), ("carbs", carbs)) if v is None]
    for name in missing:
        stats[f"missing {name} (0 used)"] += 1
    # "By difference" values can come out slightly below zero; nobody eats negative carbs.
    protein, fat, carbs = (max(0.0, v or 0.0) for v in (protein, fat, carbs))
    kcal, kcal_source = None, None
    for number in KCAL_ORDER:
        if number in values:
            kcal, kcal_source = values[number], number
            break
    if kcal is None:
        kcal, kcal_source = protein * 4 + carbs * 4 + fat * 9, "4-4-9"
    stats[f"kcal from {kcal_source}"] += 1
    entry = {
        "fdcId": food["fdcId"],
        "dataType": food.get("dataType"),
        "name": food["description"].strip(),
        "category": (food.get("foodCategory") or {}).get("description"),
        "kcal": round(kcal, 1),
        "protein": round(protein, 2),
        "carbs": round(carbs, 2),
        "fat": round(fat, 2),
    }
    if is_brand(entry["name"], entry["category"]):
        entry["brand"] = True
    if food.get("ndbNumber"):
        entry["ndb"] = str(food["ndbNumber"])
    if kcal_source != ENERGY_KCAL:
        entry["kcalSource"] = {"958": "atwater-specific", "957": "atwater-general"}.get(kcal_source, kcal_source)
    if missing:
        entry["missing"] = missing
    return entry


def load(path, key):
    with open(path, encoding="utf-8") as handle:
        return json.load(handle)[key]


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--sr-legacy", required=True)
    parser.add_argument("--foundation", required=True)
    parser.add_argument("--out", required=True)
    parser.add_argument("--version", type=int, required=True,
                        help="dataset version; raise it with every published change (the app re-seeds when it grows)")
    parser.add_argument("--hr-version", type=int, help="version of the Croatian names file")
    parser.add_argument("--hr-csv", help="tools/usda/names-hr.csv: Croatian names by fdcId")
    parser.add_argument("--hr-out", help="where to write the Croatian names as JSON, e.g. app/src/main/assets/foods/usda-foods-hr.json")
    parser.add_argument("--names-csv", help="also write fdcId,dataType,category,name for translating")
    args = parser.parse_args()

    stats = Counter()
    foods = {}
    for path, key, release in (
        (args.sr_legacy, "SRLegacyFoods", "sr_legacy_2018-04"),
        (args.foundation, "FoundationFoods", "foundation_" + args.foundation.rsplit("_", 1)[-1].removesuffix(".json")),
    ):
        for food in load(path, key):
            entry = convert(food, stats)
            if entry:
                foods[str(entry["fdcId"])] = entry
                stats[f"kept {entry['dataType']}"] += 1
        stats["release " + release] += 1

    # Foundation re-analyses some SR Legacy foods under the same NDB number: point the older
    # row at the newer one so the app can hide it from search, but keep it (old logs link to it).
    foundation_by_ndb = {f["ndb"]: f["fdcId"] for f in foods.values() if f["dataType"] == "Foundation" and "ndb" in f}
    for entry in foods.values():
        if entry["dataType"] == "SR Legacy" and entry.get("ndb") in foundation_by_ndb:
            entry["replacedBy"] = foundation_by_ndb[entry["ndb"]]
            stats["SR Legacy replaced by Foundation"] += 1

    releases = sorted(k.removeprefix("release ") for k in stats if k.startswith("release "))
    document = {
        "version": args.version,
        "source": "USDA FoodData Central (public domain, CC0 1.0). U.S. Department of Agriculture, "
                  "Agricultural Research Service. FoodData Central. fdc.nal.usda.gov.",
        "releases": releases,
        "per": "100 g",
        "count": len(foods),
        "foods": dict(sorted(foods.items(), key=lambda kv: int(kv[0]))),
    }
    with open(args.out, "w", encoding="utf-8") as handle:
        json.dump(document, handle, ensure_ascii=False, separators=(",", ":"))
        handle.write("\n")

    if args.hr_out:
        import os
        manifest_path = os.path.join(os.path.dirname(args.out), "manifest.json")
        manifest = {}
        if os.path.exists(manifest_path):
            with open(manifest_path, encoding="utf-8") as handle:
                manifest = json.load(handle)  # keeps entries other scripts own (offProducts)
        manifest["foods"] = {"version": args.version, "path": os.path.basename(args.out)}
        manifest["namesHr"] = {"version": args.hr_version or 1, "path": os.path.basename(args.hr_out)}
        with open(manifest_path, "w", encoding="utf-8") as handle:
            json.dump(manifest, handle, indent=2)
            handle.write("\n")

    if args.names_csv:
        import csv
        with open(args.names_csv, "w", encoding="utf-8", newline="") as handle:
            writer = csv.writer(handle)
            writer.writerow(["fdcId", "dataType", "category", "name"])
            for entry in document["foods"].values():
                writer.writerow([entry["fdcId"], entry["dataType"], entry["category"], entry["name"]])

    if args.hr_csv and args.hr_out:
        import csv
        names = {}
        with open(args.hr_csv, encoding="utf-8", newline="") as handle:
            for row in csv.DictReader(handle):
                if row["name_hr"].strip() and row["fdcId"] in document["foods"]:
                    names[row["fdcId"]] = row["name_hr"].strip()
                elif row["fdcId"] not in document["foods"]:
                    stats["Croatian name for an unknown fdcId (dropped)"] += 1
        with open(args.hr_out, "w", encoding="utf-8") as handle:
            json.dump({"version": args.hr_version or 1, "language": "hr", "count": len(names), "names": dict(sorted(names.items(), key=lambda kv: int(kv[0])))},
                      handle, ensure_ascii=False, separators=(",", ":"))
            handle.write("\n")
        stats["Croatian names"] = len(names)

    for key, value in sorted(stats.items()):
        print(f"{key}: {value}", file=sys.stderr)
    print(f"foods: {len(foods)}", file=sys.stderr)


if __name__ == "__main__":
    main()
