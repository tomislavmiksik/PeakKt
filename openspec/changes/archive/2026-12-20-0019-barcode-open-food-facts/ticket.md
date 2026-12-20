# Ticket

Source: Linear TOM-103 (https://linear.app/tomislav/issue/TOM-103/open-food-facts-barcode-lookup-for-eu-croatian-products),
with the parts of TOM-116 that change 0016 left out (barcode button, source chips, offline
state). Tomislav, in chat on 2026-12-19, decided F6 of change 0016 this way: barcode scanning
now, through Google's code scanner without the camera permission; Open Food Facts looked up
from the app with a custom User-Agent, its rate limits respected and ODbL attribution; when a
barcode isn't found, search USDA and remember the barcode for that food on the phone; USDA and
Open Food Facts together, results labelled by source; an offline state when Open Food Facts
can't be reached; and an offline copy of the Open Food Facts products sold in Croatia, from
its data export, checked first.

This overrides TOM-103's note that lookups go through the Food API (TOM-106): there is no
Worker yet, so the app calls Open Food Facts directly, and TOM-106 can take that over later.

## TOM-103: Open Food Facts: barcode lookup for EU / Croatian products

> [!NOTE]
> Lookup goes through the Food API (TOM-106, `GET /barcode/{ean}`), which caches and
> normalizes the response. The app doesn't call OFF directly.

USDA doesn't have Croatian and EU brands (Dukat skyr, Lidl pudding, cereals). Open Food Facts
covers those.

- [ ] Barcode scanning (CameraX + ML Kit) → OFF API (read without authentication) → save as
  `Food` with `source = OFF`
- [ ] Manual entry from the label as a fallback
- [ ] **License:** OFF is ODbL (share-alike). Not a problem for a personal app, but watch out
  if the app is ever commercialized.

## From TOM-116 (left out of change 0016)

* **Search:** field with barcode button, source chips (All, Mine, USDA, Open Food Facts).
* **Results:** states: offline (banner + Retry, saved foods only, skeleton for live search),
  noResults ("Add by hand", "Scan barcode").
