# 0017 Progress: weight and measurements

Ticket: [ticket.md](ticket.md) (TOM-104 with its screen TOM-113; photos follow in change 0020
and TOM-102 in change 0021, Decision 1)
Status: agreed

## Why

The Progress tab says "Coming soon". The person can't log a weigh-in, body fat or body
measurements anywhere, so Home's weight card and Profile's header never show a weight, and
weigh-ins from a smart scale or another app in Health Connect never reach Peak.

## What Changes

Following the canvas pages "Core" (Progress) and "Progress · features":

- **Progress tab** replaces the "Coming soon" empty state:
  - **First day:** a full-screen empty state, "Your progress starts here", with Log first
    weigh-in and Add measurements, while there is no weigh-in and no measurement at all.
  - **Weight card:** the 7-day average weight with "since start" change, an 8-week chart of
    weekly averages with a goal line (when a goal weight is set in Profile), and the chips
    This week (change vs the week before), To goal (only with a goal weight) and Body fat
    (latest, only when there is one). Labelled "Health Connect" when Peak is connected.
    Empty: "No weigh-ins yet" with Log weight.
  - **Measurements card:** waist, chest, arms and thighs, each with its latest value and the
    change since the previous one, and "last <date>". Empty: "No measurements yet" with Add
    measurements.
  - **New measurement** button (FAB) and pull to refresh, which re-reads Health Connect.
- **New measurement sheet** (a design gap in the ticket, now on the canvas): today's date;
  weight with a − / + stepper and typing; body fat % (optional); waist, chest, arm and thigh
  (each optional, showing the last value). Save stores what was filled in, closes the sheet and
  shows "Measurement saved" with Undo; Cancel changes nothing. Out-of-range values show an
  inline error and keep Save disabled.
- **Health Connect, both ways** (Decisions 2 and 3): weight and body fat saved in the sheet are
  also written to Health Connect when Peak may write there, and entries saved before Peak could
  are pushed once it can; weigh-ins and body fat from Health Connect (a scale app, Samsung
  Health, Google Fit, or Peak itself before a reinstall) are read into Peak, all of the history
  on the first sync. Sync runs when Progress, Home or Profile opens, on pull to refresh, and
  every hour in the background. Body
  measurements stay in Peak: Health Connect has no record type for them.
- **Home and Profile** use the same weigh-ins, so Home's weight card and Profile's header card
  now show Health Connect weights too (closes 0010's Decision 6 follow-up).
- Units: weight in kg or lb, lengths in cm or in (following the Height setting), stored in
  metric.

## Out of Scope

- **Photos** (Photos tab, add, grid, first-vs-latest comparison): change 0020 (Decision 1). Until then Progress has no Measurements / Photos tabs and no photo card.
  Decision 5 (where photos live) is asked now, because it changes the manifest and Google
  Play's forms that the release lane is preparing (TOM-35).
- **Pace banner** and TOM-102's rules (weekly change rule, carb block advice, adaptive
  maintenance estimate): change 0021 (Decision 1). The banner needs those rules.
- Weight history and measurement history screens (tapping the chart or a row), and deleting a
  weigh-in or measurement: a new ticket. Saving again on the same day replaces that day's
  value, which corrects a typo (Assumptions).
- Logging for a past date.
- Height from or to Health Connect (TOM-140).

## Next Changes

- **0020 Photos** (TOM-104's photos, TOM-113's Photos tab): Measurements / Photos tabs, add a
  photo with the system camera app or the Photo Picker, saved to `Pictures/Peak` through
  MediaStore (Decision 5), the photo grid by pose, first-vs-latest compare; removes the two
  unused media permissions.
- **0021 TOM-102**: weekly change rule, pace banner on Progress, pace chip on Home's weight
  card, adaptive maintenance estimate with its unit tests.

## Capabilities

### New Capabilities

- `progress`: the Progress tab (first day, weight card, measurements card), the New
  measurement sheet, and weight and body fat sync with Health Connect.

### Modified Capabilities

- `shared-ui`: "Bottom navigation" (the Progress tab shows its screen, not "Coming soon").

## Impact

- Screens: Progress (new content), New measurement sheet (new). Home's weight card and
  Profile's header card read the merged weigh-ins (no visual change).
- API: none. Health Connect: reads `WeightRecord` and `BodyFatRecord`, writes them (Decision 2).
- Data on the device: weigh-ins, body fat and measurements in the existing `measurement` table
  (no schema change, no migration): Peak's own entries, plus copies of Health Connect records
  keyed on their Health Connect ID (Decision 3). A DataStore flag for the first full sync.
- Permissions, libraries and services: no new permission declared by Peak. Health Connect's
  weight and body fat read and write permissions are already declared and asked for in
  onboarding (TOM-111); the already declared `READ_HEALTH_DATA_IN_BACKGROUND` and
  `READ_HEALTH_DATA_HISTORY` are now also asked for (Health Connect lists them as extra access
  on its permission screen). New library: WorkManager (`androidx.work`, with Hilt's worker
  integration) for the background sync; it merges the normal (no prompt) permissions
  `WAKE_LOCK`, `RECEIVE_BOOT_COMPLETED`, `ACCESS_NETWORK_STATE` and `FOREGROUND_SERVICE` into
  the manifest, as every app using WorkManager does.

## Decisions

### 1. How to split TOM-104, TOM-113 and TOM-102

- Options: (a) three changes that merge in order: **0017** weight, body fat and measurements
  with Health Connect sync and Home (this change, 9 scenarios); **0020** photos (Photos tab,
  add from camera or gallery, grid, first-vs-latest compare, about 4 scenarios); **0019**
  TOM-102 (weekly rule, pace banner on Progress, the pace chip on Home's weight card, adaptive
  maintenance estimate with its unit tests). (b) Photos in this change too (about 13
  scenarios, new photo storage plus a new tab), TOM-102 next. (c) Everything in one change
  (16+ scenarios, two new data paths and two screens' worth of UI).
- Recommended: (a). This change is already new sync code plus a new screen and a sheet; photos
  bring their own storage decision and a system picker and camera, and TOM-102 is mostly rules
  and their tests, which read best on their own. Each change ships something usable.
- Means: (a) three reviews; Progress gets its tabs in 0018 and its banner in 0019. (b) one
  bigger review (about 2,500 lines) with two unrelated storage paths. (c) too big for one
  review by the kit's rule.
- Decided: (a) split; photos become change 0020 and TOM-102 change 0021 (0018 and 0019 went to
  other lanes) (Tomislav, 2026-12-19)

### 2. Write weight and body fat to Health Connect

- Options: (a) write on Save, as the design says ("Weight and body fat are also saved to
  Health Connect. Measurements stay in Peak."); (b) read only: Peak never writes, and the two
  write permissions are removed from the manifest and from onboarding's request.
- Recommended: (a). The permissions are already declared and asked for in onboarding (your
  comment on TOM-104), so users see no new prompt; their scale app, Samsung Health and Google
  Fit then see Peak's weigh-ins, and a reinstall gets them back.
- Means: (a) Google Play's Health Connect declaration (TOM-35, the release lane) must list
  read and write for weight and body fat, with the reason "log and show weight and body fat
  progress". A user can grant read and refuse write in Health Connect: then the entry is
  saved in Peak and a muted note says it couldn't be saved to Health Connect (scenario).
  (b) two fewer lines on Health Connect's permission screen and in the declaration; Peak's
  weigh-ins stay in Peak only.
- Decided: (a), and more: Peak writes automatically whenever the write permissions are granted,
  otherwise saves in Peak only; the moment Health Connect is connected (or the permissions are
  granted later) Peak pushes its Peak-only entries, and keeps both in sync at all times while
  the permissions are set, in the background too: a periodic WorkManager job using
  `READ_HEALTH_DATA_IN_BACKGROUND`, besides syncing when the screens open. No declared
  permission is removed (Tomislav, 2026-12-19)

### 3. How Health Connect weigh-ins and Peak's own entries combine

- Options: (a) **one list in Peak:** on opening Progress or Home and on pull to refresh, Peak
  copies Health Connect's weight and body fat records into its own table, keyed on each
  record's ID; Peak's own entries carry their own ID in Health Connect, so they are matched,
  never counted twice; a record deleted in Health Connect disappears from Peak at the next
  read (within the window read, 30 days); with Health Connect off, Peak's own entries still
  show. (b) **read Health Connect live** every time and keep only Peak's entries in its table:
  no copy, but Progress and Home show nothing from other apps while Health Connect can't be
  reached, and averages over 8 weeks mean a bigger read each time. (c) **Peak's entries only**
  for averages; Health Connect weights shown nowhere (read permission unused).
- Recommended: (a). Home, Profile and Progress read one source, work offline, and the 8-week
  chart is cheap. Per day, the latest weigh-in counts (any source); the weekly average is the
  mean of those days.
- Means: (a) the first read goes back up to a year (Peak holds Health Connect's history
  permission); later reads cover the last 30 days. Health data copied into Peak's database:
  for Google Play's Data safety form (TOM-35) it is "stored on the device, not collected or
  shared", the same as today. (b) more Health Connect reads and a loading state on Home. (c)
  the ticket's "two-way sync" is dropped.
- Decided: (a) copy Health Connect's records into Peak; the first sync reads all the history
  Health Connect gives (`READ_HEALTH_DATA_HISTORY`), not one year (Tomislav, 2026-12-19)

### 4. Who wins when two sources weigh in on the same day

- Options: (a) the latest weigh-in of the day, whichever app it came from; (b) Peak's own
  entry for that day when there is one, else the latest from Health Connect.
- Recommended: (a). It is what a scale app shows and needs no rule to explain; Peak's own entry
  also goes to Health Connect, so both apps agree.
- Means: (b) a typed weigh-in can hide a later scale reading that day.
- Decided: (a) the latest by the time it was measured, from any source; Health Connect wins a
  tie (Tomislav, 2026-12-19)

### 5. Where progress photos live (for change 0018, asked now for the store forms)

- Options: (a) **in Peak's private storage**, never in the phone's gallery: added with the
  system Photo Picker (no permission) or taken with the system camera app (an intent, no
  CAMERA permission); excluded from Android's automatic cloud backup (its 25 MB limit would
  drop them anyway); Google Drive backup later through TOM-134. The unused
  `READ_MEDIA_IMAGES` and `READ_MEDIA_VISUAL_USER_SELECTED` permissions are removed from the
  manifest in this change. (b) **`Pictures/Peak`** as the ticket and canvas say: visible in
  the Gallery app, and Google Photos may upload them to the cloud; reading them back after a
  reinstall needs `READ_MEDIA_IMAGES`, which Google Play only allows after a "Photo and video
  permissions" declaration that apps like this usually fail.
- Recommended: (a). Body photos are private; keeping them out of the gallery and out of cloud
  photo apps is what people expect, and it needs no permission or Play declaration.
- Means: (a) the canvas copy "Photos stay on your phone in Pictures/Peak" changes to "Photos
  stay in Peak on this phone"; uninstalling Peak deletes them (until TOM-134 backs them up);
  the release lane's Data safety answers list photos as "stored on the device, not
  collected". (b) the two media permissions stay, plus Play's declaration form.
- Decided: for change 0020, not built here: photos go in `Pictures/Peak` through MediaStore,
  which needs no permission on Android 10 and later; new photos come from the system camera app
  by intent (no CAMERA permission), existing ones through the Photo Picker; 0020 removes
  `READ_MEDIA_IMAGES` and `READ_MEDIA_VISUAL_USER_SELECTED`, to avoid Google Play's permission
  declarations. After a reinstall or on a new phone, photos are added again through the Picker
  until TOM-134 (Drive backup) (Tomislav, 2026-12-19)

## Assumptions

- One Peak entry per type per day: saving again today replaces today's weight (and updates
  the same record in Health Connect), body fat or measurement. Entries are always for today.
- Ranges: weight 30–300 kg (66–661 lb) in 0.1 steps, body fat 3–60 %, lengths 10–250 cm
  (4–98 in). Out-of-range input shows "Enter 30–300 kg" (and the like) and keeps Save
  disabled, as Profile's sheets do. Save needs at least one value.
- The weight field starts empty, with "last 94.2 kg" under it, so opening the sheet for body
  measurements never logs a weight by accident. The first − or + fills in the latest weigh-in
  (else 70.0 kg, 154.3 lb); then they step by 0.1 kg or 0.2 lb. (Refined while building,
  2026-12-19; scenario "First day shows the empty state" says so.)
- Lengths follow the Height setting: cm, or inches when height is in ft and in, both to 0.1.
  Weight follows the Weight setting.
- The design's hips measurement (in the data model, not on the canvas) isn't shown.
- With Health Connect not connected, the weight card has no "Health Connect" label and the
  sheet's note reads "Saved in Peak." instead of the Health Connect sentence.
- "Since start" is the change from the earliest weigh-in Peak holds to the current weekly
  average; "This week" compares this 7-day average with the 7 days before (as Home does).
- The 8-week chart draws one point per week that has a weigh-in; weeks without one are gaps.
- A failed Health Connect read keeps what Peak already shows and uses the shared error
  snackbar with Retry, like Home; it never empties the cards.
- Snackbars and notes use the muted style (neutral surface, outlined info icon); the error
  colour only for input that blocks Save.

## Open Questions

- None blocking. How flows seed Health Connect is still open project-wide (AGENTS.md); this
  change's flows avoid seeding (design.md, Risks).
