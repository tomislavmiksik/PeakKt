# 0024 Food fixes: focus, chip padding, keyboard gap, instant search, product photo

Ticket: [ticket.md](ticket.md)
Status: agreed

## Why

Tomislav's feedback on Add food (2026-12-20, Pixel 10): the keyboard stays up after tapping
away from a field, the source chips are cramped, a gap the height of the bottom bar sits
between Add food's list and the keyboard, search waits after each letter, and Open Food Facts
products show no picture in the food sheet.

## What Changes

- Tapping anywhere outside a text field clears its focus and hides the keyboard, on every
  screen and sheet with fields. One shared modifier does it: applied once at the app's root
  and once inside each bottom sheet that has fields (a sheet is its own window, so the root
  doesn't reach it).
- Add food's source chips (All, USDA, Open Food Facts) get the theme's spacing inside: more
  room left and right of the label.
- With the keyboard up, Add food's list ends right on top of the keyboard. The bottom bar's
  height is no longer added on top of the keyboard's: the screens under the bottom bar treat
  its space as handled, so their keyboard padding adds only what is left. This also removes
  the same gap from My regimen's fields.
- Search follows every keystroke without waiting. Each new letter starts a new search and
  cancels the one before, so an older search's result never replaces a newer one.
- The food sheet shows the product's photo next to its name for Open Food Facts products.
  USDA and own foods have none. Without a photo, offline, or when the photo fails to load,
  the sheet looks as it does today.

## Out of Scope

- Corner radii of chips, meal cards, the snackbar and the header avatar: TOM-149 (change
  0031), right after this one.
- Photos in the result rows of Add food (only the sheet, as the ticket says).
- The barcode lookup's short wait after a typed barcode (400 ms, so the first 8 of 13 digits
  aren't looked up as a barcode): it is a network lookup, not the search.

## Capabilities

### Modified Capabilities

- `food`: instant search, the product photo in the food sheet, Add food's chips and keyboard
  gap.
- `shared-ui`: tapping outside a field clears focus, on every screen with fields.

## Impact

- Screens: Add food and its food sheet; every screen and sheet with text fields (onboarding's
  About you, Your goal and calculator, My regimen and its day-type sheet, Profile's edit
  sheet, Progress's new measurement sheet) through the shared modifier; My regimen's
  keyboard padding.
- API: Open Food Facts' product read (`/api/v2/product/<barcode>`) gains the photo fields
  (`image_front_small_url`, `image_small_url`); the photo itself loads from
  `images.openfoodfacts.org`. A product from the offline list, whose photo address isn't
  stored, costs one product read when its sheet opens (within the existing limit of 100 a
  minute).
- Data on the device: nothing new is stored. Coil keeps its own image cache.
- Permissions, libraries and services: none new. Coil (`io.coil-kt:coil-compose` 2.7.0) is
  already a dependency of the app; this is its first use.

## Decisions

### Where does the photo's address come from?

- Options: (a) read it from Open Food Facts when the sheet opens, using the address an online
  search or barcode lookup already returned; (b) store photo addresses with the offline
  products (the product list files and the catalogue database gain a column, the list is
  regenerated, a catalogue migration); (c) photos only for products found online.
- Recommended: (a), because nothing new is stored, offline products get photos too, and
  offline the sheet simply has no photo, as the ticket asks.
- Means: one product read per sheet opened on an offline product; no stored data, no
  migration.
- Decided: (a) (agent's recommendation, accepted by Tomislav's standing instruction
  2026-12-22)

### How big is the photo, given no fixed sizes?

- Options: (a) a square a quarter of the sheet's width, beside the name and values;
  (b) a full-width banner above the name; (c) a fixed 56 dp square (against AGENTS.md's
  2026-12-18 rule).
- Recommended: (a), because it scales with the screen through a weight and a 1:1 aspect
  ratio, keeps the sheet's height close to today's, and reads like a thumbnail.
- Means: no dp size; rounded with the theme's `large` shape on a neutral
  `surfaceContainerLowest` fill.
- Decided: (a) (agent's recommendation, accepted by Tomislav's standing instruction
  2026-12-22)

### Chip padding

- Options: (a) `PeakSpacing.sm` (8 dp) more on each side of the label, inside Material's
  chip, making 16 dp from edge to label; (b) `PeakSpacing.xs` (4 dp) more.
- Recommended: (a), matching the screen's 16 dp rhythm (`lg`) between edge and text.
- Decided: (a) (agent's recommendation, accepted by Tomislav's standing instruction
  2026-12-22)

## Assumptions

- "Every screen with fields" includes the sheets: they get the same modifier inside, since
  the root's doesn't reach their windows. Dialogs have no text fields today.
- Tapping a button, chip or row still does only what it does: the tap goes to it, not to the
  focus-clearing area. Scrolling a list doesn't clear focus; only a tap does.
- The photo has the content description "Product photo" ("Fotografija proizvoda") for
  TalkBack.
- The photo request carries Coil's default headers; Open Food Facts asks for Peak's
  User-Agent on its API, which the product read keeps sending.
- Without the debounce, a slow phone would queue a search per letter, and a query that has
  started can't be stopped. So the catalogue runs one search at a time, and a search that is
  no longer the latest skips its query: the latest text waits for at most the one query
  already running, and an older result never replaces it.
