# 0001 Shared UI components

Ticket: [ticket.md](ticket.md)
Status: agreed (Tomislav Miksik, 2026-12-09)

## Why

Every Peak screen needs the same header, bottom navigation, snackbar, pull to refresh and
full-screen empty and error states. Today Home has its own copies, the bottom bar is missing
Nutrition, and the other screens show a bare "Coming soon" line. Shared components built only
from the PeakTheme tokens (TOM-108) keep every screen consistent.

## What Changes

- The bottom navigation shows four tabs: Home, Activity, Nutrition, Progress. Nutrition is
  new; until its screen is designed it shows a full-screen "Coming soon" empty state.
- Home's header (date as subtitle, greeting as title, avatar that opens Profile) is the
  shared screen header. Other screens can show a settings icon in its place.
- Home's snackbars ("Health Connect connected", "Updated just now", "Couldn't sync" with
  Retry) are the shared snackbar, which also has a loading tone and takes any action label
  (Undo, Retry).
- Pull to refresh on Home uses the shared pull-to-refresh, with the Peak spinner while Health
  Connect re-syncs.
- Activity, Progress, Profile, the new Nutrition tab and the "not designed yet" detail
  screens (Steps, Sleep, Heart rate, …) use the shared empty state: title, body, and room for
  an illustration, a primary action and a text action.
- A two-segment switch (Week/Month, Measurements/Photos) exists for the screens that need
  it; no screen uses it yet.
- In dark theme the error snackbar's icon now uses the error colour that reads on its light
  background (it used the dark-theme error colour in both themes).

## Out of Scope

- The unDraw illustrations themselves (see Decisions): the empty state has the slot, no
  screen fills it yet.
- Screens that will use the two-segment switch (Activity's Week/Month, Progress's
  Measurements/Photos) and the settings icon (no settings screen exists yet).
- The design canvas boards ("Shared · …") were not available; sizes and colours follow the
  PeakTheme tokens and the existing Home components, and need a design check.

## Capabilities

### New Capabilities

- `shared-ui`: the shared screen header, two-segment switch, bottom navigation, snackbar,
  pull to refresh, empty state and illustration slot, as seen on Home, the tab screens and
  the placeholder detail screens.

## Impact

- Screens: Home (header, snackbar, pull to refresh), bottom navigation (new Nutrition tab),
  Activity, Progress, Profile, Nutrition (new, placeholder), placeholder detail screens.
- API: none.
- Data on the device: none.
- Permissions, libraries and services: none. Everything uses Material 3, already in the app.

## Decisions

### Where do the empty-state illustrations come from, and how do they look in dark theme?

- Options: (a) download the unDraw illustrations the design names with the accent set to
  #116B56, convert them to vector drawables, same colours in both themes; (b) as (a), plus a
  `drawable-night` copy of each with the accent set to the dark-theme primary (#87D6BD), so
  the accent stays readable on the dark background; (c) no illustrations until the design
  canvas is exported with the final picks.
- Recommended: (b). unDraw's licence allows free use without attribution; a night copy is a
  file per illustration and keeps colours out of Kotlin, as the token rule requires. #116B56
  on Peak's dark background (#0F1512) is low contrast.
- Means: no permission, library or store paperwork; a few kB per illustration in the APK.
  Someone has to pick the illustration for each moment from the canvas, which this run
  couldn't open.
- In the app already (renamed 2026-12-09 for reuse, still shown in onboarding):
  `illustration_climber_rope` (a woman on a climbing rope on the mountainside, looking back
  with a smile) fits the canvas's "Climber on the way up" (Progress · first day);
  `illustration_hiker_summit` (a man on the peak looking at the horizon) fits "Hiker waiting
  at the lookout" (Home climb card and Activity without Health Connect access);
  `illustration_hiker_start` (a man starting a hike) fits "Hiker setting out toward the
  summit" (Onboarding · Welcome). All three still use the accent #395B50, not #116B56.
- Decided: (c) for this change, by Tomislav Miksik, 2026-12-09. TOM-109 builds the slot
  only; each screen's ticket adds its illustrations, picked from the canvas then, likely the
  same treatment for all. Dark theme and the accent are settled with the first of them.

## Assumptions

- Shared components live in `ui/base/components`, next to the existing `PeakBox`.
- Home's "Nutrition today" card now switches to the Nutrition tab, the way its weekly chart
  already switches to the Activity tab, instead of opening a separate placeholder screen.
- The Nutrition tab icon is Material's `Restaurant`; the Nutrition tab screen is a
  "Coming soon" empty state until its own ticket.
- The loading snackbar shows a small spinner in place of the tone icon and stays until the
  screen replaces it; no screen uses it yet.
- The two-segment switch follows Peak's "segmented track" token (`shapes.extraLarge`) with
  the selected segment on `surfaceContainerLowest`, like the cards.
- The settings-icon variant of the header uses Material's `Settings` icon, labelled
  "Settings" for TalkBack.
- Pull to refresh keeps Material 3's indicator, coloured with `primary` on
  `surfaceContainerLowest`.
- One-off sizes (avatar, icons, illustration width) come from `res/values/dimens.xml`, as
  in the rest of the app; the detekt rule allows that.

## Open Questions

- None that block this change. The canvas boards should be compared with the previews by a
  person (see the verification report).
