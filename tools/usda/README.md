# USDA foods

Peak's built-in foods come from USDA FoodData Central: every food in **SR Legacy** (April
2018, final release) and **Foundation Foods** (October 2026 release). **Branded Foods** are
left out on purpose: they are US-market products only and the download is about 2 GB.
Survey Foods (FNDDS) are left out too: they are American mixed dishes.

## Licence

FoodData Central is in the public domain (CC0 1.0). USDA asks for this citation, which the
app shows in short form ("Data: USDA FoodData Central"):

> U.S. Department of Agriculture, Agricultural Research Service. FoodData Central.
> fdc.nal.usda.gov.

## Files

| File | What it is |
|---|---|
| `build_foods.py` | Turns USDA's bulk JSON into the app's asset. Python 3.10+, standard library only. Run by hand; the output is committed, so builds need no network. |
| `names-hr.csv` | Croatian names, linked by `fdcId` (`fdcId,name_hr,status,name_en`). `status` is `draft` (written by an agent) or `reviewed`. A food without a row shows its English name. `name_en` is there only to make reviewing easier. |
| `app/src/main/assets/foods/usda-foods.json` | Every food, keyed by `fdcId`: name, category, kcal, protein, carbs and fat per 100 g. |
| `app/src/main/assets/foods/usda-foods-hr.json` | The Croatian names from `names-hr.csv`, keyed by `fdcId`. |
| `app/src/main/assets/foods/manifest.json` | The two files' versions. The app fills its catalogue again when a version grows; a server copy of this manifest (with the files next to it) updates phones without a release. |

Notes on the values:

- kcal is USDA's "Energy (kcal)" (nutrient 208). Foundation foods often only have Atwater
  energy: then the specific factors (958) are used, else the general ones (957), else
  4/4/9 from the macros (`kcalSource` says which).
- Missing protein, fat or carbs count as 0 and are listed in `missing`. Small negative
  "by difference" carbs are set to 0.
- Foundation re-analysed some SR Legacy foods under the same NDB number. The older SR
  Legacy row gets `replacedBy: <Foundation fdcId>`, so the app can hide it from search while
  keeping it for anything already logged.

## Rebuilding

1. Download the JSON zips for "SR Legacy" and "Foundation Foods" from
   https://fdc.nal.usda.gov/download-datasets into a folder outside the repo, and unzip them.
2. Run:

   ```sh
   python3 -I tools/usda/build_foods.py \
       --sr-legacy  ~/Downloads/FoodData_Central_sr_legacy_food_json_2018-04.json \
       --foundation ~/Downloads/FoodData_Central_foundation_food_json_2026-10-29.json \
       --out app/src/main/assets/foods/usda-foods.json --version 1 \
       --hr-csv tools/usda/names-hr.csv --hr-out app/src/main/assets/foods/usda-foods-hr.json --hr-version 1
   ```

3. Raise `--version` when the foods change and `--hr-version` when the Croatian names change.
4. The script prints counts (foods kept, kcal sources, missing values). A Croatian name for
   an `fdcId` that is no longer in USDA's data is dropped and counted.
