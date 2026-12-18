# 0009 Units: metric and imperial

Ticket: [ticket.md](ticket.md)
Status: agreed

## Why

Profile's Units settings (TOM-114) let people pick the unit for weight (kg or lb), height (cm or
ft and in) and distance (km or mi), each on its own.
Peak stores everything in metric and shows it that way, and its only unit helpers
(`UnitExtensions.kt`) are unfinished: `WeightUnit.toPounds` returns kilograms. The conversions
and the stored choice come first, so Profile only has to add the dialog.

## What Changes

- Three unit settings, stored on the device, each chosen on its own: weight (kg or lb), height
  (cm, or feet and inches) and distance (km or mi). kg, cm and km stay the defaults.
- With lb, Home's weight card shows pounds (94.1 kg reads "207.5 lb"); with mi, the climb card
  shows miles (7.5 km reads "4.7 mi"). The weekly change in percent doesn't change.
- Heights read in feet and inches with ft and in (186 cm reads "6 ft 1 in") and in whole
  centimetres with cm.
- Weights and heights typed in lb or ft and in are stored in metric without drifting: 207.5 lb
  is stored as 94.12 kg and shows as 207.5 lb again.

## Out of Scope

- The Units settings on the Profile screen (TOM-114): until then nothing on screen picks lb,
  ft and in or mi, so those scenarios are checked by unit tests.
- A Metric or Imperial switch that sets all three at once.
- Edit sheets that take typed weights and heights (TOM-114, TOM-133). This change gives them
  the conversion.
- Energy in kJ, and food in ounces.
- Height from Health Connect (TOM-140).

## Capabilities

### New Capabilities

- `units`: the three unit settings, and how weight, height and distance are shown and typed in
  them.

## Impact

- Screens: Home's weight card and climb card.
- Stored data: weight and height use the user table's existing `weightUnit` and `lengthUnit`
  columns (no database update); distance is one new value in DataStore
  (`PeakPreferencesDataSource`).
- API: none.

## Decisions

### One Units switch or separate settings?

- Options: one Metric or Imperial switch that sets every unit; separate weight and length
  settings, with distance following length; three settings: weight, height and distance.
- Recommended: two settings (weight, and length with distance following it).
- Means: each of weight, height and distance has its own setting; someone can keep cm for
  height and use miles for distance. Profile (TOM-114) shows three Units choices.
- Decided: three settings (Tomislav, 2026-12-18; replaces the one switch in the first draft)

### Where are the settings stored?

- Options: weight and height in the user table's existing `weightUnit` and `lengthUnit`
  columns, distance in DataStore; all three in Room, with a new column.
- Recommended: existing columns plus DataStore: no database update, so TOM-114's Room
  migration from 6 to 7 has nothing to collide with.
- Means: distance is a `distance_unit` key in `PeakPreferencesDataSource`, km when missing.
- Decided: existing columns plus DataStore; distance needs no database of its own (Tomislav,
  2026-12-18)

### How does a height read in feet and inches?

- Options: feet and inches ("6 ft 1 in"); inches only ("73 in").
- Recommended: feet and inches, the way people in the US and UK give their height.
- Means: the Edit profile sheet (TOM-114) gets a feet and an inches field with ft and in.
- Decided: feet and inches (Tomislav, 2026-12-18)

## Assumptions

- Factors: 1 lb = 0.45359237 kg, 1 in = 2.54 cm, 1 mi = 1.609344 km (the exact definitions).
- Rounding: halves round up (182.5 cm reads "183 cm"); weight to 0.1 in either unit; height to whole centimetres, or to whole inches
  shown as feet and inches (never "5 ft 12 in"); distance to 0.1.
- Typed values are stored unrounded in metric, so a height of 6 ft 1 in is stored as
  185.42 cm and reads "185 cm" with cm. A value the person didn't change is never converted
  back and forth (the sheets in TOM-114 keep the stored value).
- Numbers follow the phone's locale for the decimal separator, as Home does today.
- The unused `stats_kg` string stays; Stats has no screen yet.
