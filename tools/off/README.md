# Open Food Facts products for Peak

`build_off.py` makes `app/src/main/assets/foods/off-products.json`, the Open Food Facts
products Peak looks up without internet (change 0019): products sold in Croatia, Slovenia,
Bosnia and Herzegovina, Serbia and Montenegro that have a barcode, a name and kcal, protein,
carbs and fat per 100 g.

## Licence

The data comes from [Open Food Facts](https://world.openfoodfacts.org). Its database is
available under the [Open Database License 1.0](https://opendatacommons.org/licenses/odbl/1-0/)
and its contents under the [Database Contents License 1.0](https://opendatacommons.org/licenses/dbcl/1-0/).

`off-products.json` is a derived database and is itself made available under the ODbL 1.0:
anyone may use, copy and adapt it on the same terms, with attribution to Open Food Facts.
Peak credits Open Food Facts in Add food's footer and in Profile › Licences. The script here
is the means of making the file again from the public export.

## Rebuild

```sh
curl -sL https://static.openfoodfacts.org/data/en.openfoodfacts.org.products.csv.gz \
  | gunzip -c \
  | python3 -I tools/off/build_off.py --out app/src/main/assets/foods/off-products.json \
      --version 2 --countries en:croatia,en:slovenia,en:bosnia-and-herzegovina,en:serbia,en:montenegro
```

The export is about 1.6 GB compressed and is streamed, not kept. Raise `--version` and the
`offProducts` version in `app/src/main/assets/foods/manifest.json` together; publish both
files next to the server's `manifest.json` to update phones without a release.

Export of 2026-12-19: 14,273 products (1.8 MB of JSON, 0.5 MB compressed); Croatia alone
6,045.
