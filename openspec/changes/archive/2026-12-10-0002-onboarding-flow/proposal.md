# 0002 Onboarding: welcome, Health Connect and block calculator

Ticket: [ticket.md](ticket.md)
Status: agreed (2026-12-09)

## Why

Today's onboarding is three swipeable pages ending in "Get Started". The Peak v1 design
replaces it with one welcome screen and two steps: connecting Health Connect, with each
data type explained, and a calculator that sets the person's daily block targets. Without
that calculator, the nutrition features coming next have no targets to show.

## What Changes

- **Welcome** replaces the three pages: the hiker illustration, "Peak", the title "A small
  climb every day", the body text, three step dots, Next and Skip. Both go to step 1.
- **Health Connect (step 1 of 2):** a progress bar, an illustration, the title "Connect to
  Health Connect", the five kinds of data Peak uses (steps and distance, sleep, heart
  rate, workouts: "Read"; weight and body fat: "Read and write"), each with what it's
  used for, a note that this can be changed later, and Connect and Later buttons.
  - Connect opens Android's Health Connect permission screen. Whether the person allows or
    denies, onboarding goes on to step 2.
  - Later goes to step 2 without asking.
- **Block calculator (step 2 of 2):** Training day and Rest day tabs. Each tab has
  one field, the day's calories. Under it, a card suggests protein, carb and fat blocks for
  that day type, with grams, and updates as the person types. Each tile has − and + to set
  its blocks by hand; the calories field then shows the blocks' total.
  - **Save and start** stores both day types' block counts and opens Home.
  - **Manual** finishes onboarding without saving blocks and opens My regimen. That screen
    isn't built yet (TOM-118), so it shows a "coming soon" placeholder; Back from there
    goes to Home.
  - Calories left empty or zero show a message and disable Save and start, as do no blocks
    at all.
  - Values that are possible but unlikely (a typo such as 9000 kcal, or 50 blocks of
    something) show a warning to check them; Save and start still works.
- System Back goes to the previous step; Back on Welcome leaves the app, as it does today.
- After onboarding, Home shows the climb if Health Connect access was allowed. Otherwise
  it shows the "Your climb starts with Health Connect" prompt it already has.

## Out of Scope

- My regimen itself (TOM-118), and the screen for changing block sizes (TOM-105). The
  block sizes are stored, with defaults protein 25 g, carbs 30 g, fat 10 g.
- Showing the saved block targets anywhere. Home's Nutrition card stays empty until
  Nutrition today is built (TOM-98, TOM-100, TOM-115).
- Writing weight and body fat to Health Connect, and showing body fat: this change only
  asks for the permissions (TOM-104 uses them).
- Moving the app off destructive migrations for good (TOM-97); this change adds one real
  migration, 3 → 4.
- A way back into onboarding after it's finished.

## Capabilities

### New Capabilities

- `onboarding`: the first-launch screens (Welcome, Health Connect, block calculator) and
  where they lead.

## Impact

- Screens: Onboarding (rewritten as three steps); a My regimen placeholder; Home is
  unchanged.
- API: none.
- Data on the device: Room gains a regimen table (block sizes) and a day type table
  (block counts and calculator inputs for training and rest days), with a migration from
  database version 3 that keeps existing data. The "onboarding completed" flag stays in
  DataStore.
- Permissions, libraries and services: three new Health Connect permissions:
  `WRITE_WEIGHT`, `READ_BODY_FAT`, `WRITE_BODY_FAT`. Google Play's Health Connect
  declaration needs updating before the next release. No new library.

## Decisions

### Where are the block targets kept?

- Options: (a) DataStore; (b) Room tables for the regimen (block sizes) and day types now,
  ahead of TOM-98; (c) nothing stored yet.
- Recommended: (a), to avoid a Room schema change while the app still wipes Room on every
  schema change (TOM-97).
- Means: (b) needs the database's schema exported and a real migration from version 3 to
  4, so the user, measurement and photo data already on phones survives the update. The
  other versions keep the destructive fallback until TOM-97.
- Decided: (b) Room, with a real 3 → 4 migration, by Tomislav Miksik, 2026-12-09
  ("keep as much as possible in Room; persistence is a must-have"). TOM-98 extends these
  tables instead of creating `DayType` itself.

### The design says weight is "Read and write" and lists body fat. What does the app ask for?

- Options: (a) only what the app uses today: weight, read; (b) follow the design: write
  weight, and read and write body fat, now.
- Recommended: (a).
- Means: (b) three new Health Connect permissions in the manifest and in the request
  (`WRITE_WEIGHT`, `READ_BODY_FAT`, `WRITE_BODY_FAT`), a longer list on Health Connect's
  permission screen, and Google Play's Health Connect declaration has to say why Peak
  writes weight and body fat before the next release. Body fat is optional: Home and the
  climb need only steps, as today.
- Decided: (b), by Tomislav Miksik, 2026-12-09, so that saving weight (TOM-104) doesn't
  need another permission round later. This change asks for the permissions only; writing
  weight and body fat comes with TOM-104.

### Where does Manual go while My regimen doesn't exist?

- Options: (a) a "My regimen · coming soon" placeholder, Back to Home; (b) hide Manual;
  (c) Manual opens Home.
- Recommended: (a).
- Decided: (a), by Tomislav Miksik, 2026-12-09.

### How does the calculator turn calories into blocks?

- Options: (a) the canvas's method: protein blocks = protein ÷ protein block size; the
  calories left after protein (4 kcal/g), minus 15% for hidden macros, are split 75 / 25
  into carbs (4 kcal/g) and fat (9 kcal/g); each count rounds to the nearest whole
  block; the total is the blocks' calories plus 15%, rounded to the nearest 100 kcal;
  (b) the same without the 15%.
- Recommended: (a); it reproduces the canvas (1700 / 170 / 75 gives 7, 5, 2).
- Means: block sizes are customisable. They are stored in Room with the defaults protein
  25 g, carbs 30 g, fat 10 g, and the calculator reads them from there; the screen to
  change them is My regimen (TOM-105, TOM-118).
- Decided: (a), with block sizes read from the stored regimen, by Tomislav Miksik,
  2026-12-09. Replaced on 2026-12-10 by "Calories only, every block adjustable" below.

### Illustrations for the two steps

- Options: (a) unDraw "connected" and "healthy options" with dark-theme copies; (b) reuse
  the app's hiker illustrations; (c) empty slots.
- Recommended: (a).
- Decided: (a), by Tomislav Miksik, 2026-12-09: he added `illustration_connect` (step 1)
  and `illustration_blocks` (step 2), accent #116B56. Both are decorative (no TalkBack
  description); there is no dark-theme copy yet, as for the hiker illustrations.

### What does step 1 offer when Health Connect isn't on the phone?

On Android 11 to 13 (the app supports Android 11 and later) Health Connect is a separate
app from Google Play, and may be missing or need an update. From Android 14 it is part of
the system.

- Options: (a) as today: Connect goes straight on to step 2, and Home shows "Health
  Connect isn't installed" with a button to Google Play; (b) step 1 says Health Connect
  isn't installed and its main button becomes "Get Health Connect", which opens Health
  Connect in Google Play; back in Peak with it installed, the button is Connect again;
  Later still goes on; (c) as (b), plus Peak's own fallback without Health Connect: steps
  from the phone's step sensor and weight and body fat typed in by hand.
- Recommended: (b). The person learns at the start why the dashboard will be empty, and
  installing takes one tap. (c) is a feature of its own: the step sensor needs the
  "Physical activity" permission, and the app's screens would need a second data source;
  it belongs in a separate ticket if wanted.
- Means: (b) no permission; it uses Health Connect's own Play Store link.
- Decided: (b), Tomislav, 2026-12-09

### What does Back do on the app's first screen?

- Options: (a) leave the app at once, as Android does by default; (b) the first Back shows
  "Press back again to exit", a second within 2 seconds leaves; (c) a "Leave Peak?" dialog.
- Recommended: (b), if leaving by accident is a problem; it costs one extra gesture and
  turns off Android's predictive back animation on Welcome and Home.
- Means: no permission; a change to the agreed "Back between steps" requirement.
- Decided: (b), on Welcome and Home, Tomislav, 2026-12-09

### How are carbs and fat set by hand?

- Options: (a) − and + on the carb and fat tiles, the slider kept; (b) gram fields for
  carbs and fat instead of the slider; (c) both.
- Recommended: (a).
- Decided: (a), Tomislav, 2026-12-09. Then, as three kinds of input were confusing, the
  carbs/fat slider was removed: the suggestion always starts at 75 / 25 and the steppers
  sit inside the tiles (Tomislav, 2026-12-09). Replaced on 2026-12-10, below.

### Calories only, every block adjustable

- Context: entering calories and protein, then adjusting only carbs and fat, still felt
  like too many controls. Tomislav, 2026-12-10: enter only the calories, make all three
  block counts adjustable, and let the calories follow the blocks.
- How the protein starts. Options: (a) 40% of calories (reproduces the canvas's 7 / 5 / 2);
  (b) from body weight in Health Connect; (c) a fixed 30 / 40 / 30 split of calories.
  Recommended: (a). Decided: (c), Tomislav, 2026-12-10. The split applies after the 15%
  hidden-macro share, so the blocks add up close to the calories typed: 1700 kcal gives
  4 / 5 / 5, worth 1670 kcal.
- What − and + do to the calories. Options: (a) the field takes the blocks' total;
  (b) only a total line under the tiles changes. Recommended: (a). Decided: (a),
  Tomislav, 2026-12-10. The total is the blocks' calories plus 15%, to the nearest 10 kcal.
- Means: the protein field, Reset to suggestion and the "works out to about" line go; a
  note says the calories include the hidden macros. Stored calculator inputs: the calories
  field, the protein the blocks hold, and 40 (the carbs' percent of the split). No schema
  change.

## Assumptions

- Both tabs start at 1700 kcal. Save and start stores both day types, whether or not the
  person opened the Rest day tab.
- Blocks set by hand go down to 0, and up as long as the total fits the field's four
  digits (9999 kcal). Typing calories drops them. Each day type keeps its own.
- Calories accept 1 to 9999, whole numbers. The keyboard is the number pad.
- The "check these numbers" warning shows when the blocks' total is under 1200 or over
  5000 kcal, or any count is over 15 blocks.
- If the app is closed during onboarding, it starts again at Welcome. Nothing is stored
  until the last step.
- "Get Health Connect" is also what step 1 shows when Health Connect is installed but needs
  an update (Android reports both the same way to Peak); the Play Store page then offers
  Update. Step 1 checks again each time Peak comes back to the front.
- Welcome keeps `illustration_hiker_start` and the test ID `onboarding-title` on its title,
  so the existing flows keep finding it.
- The 15% for hidden macros is a fixed number, not a setting.
- The step dots on Welcome only show position (1 of 3); they aren't buttons, and the
  screen doesn't swipe.

## Open Questions

- None beyond the decisions above.
