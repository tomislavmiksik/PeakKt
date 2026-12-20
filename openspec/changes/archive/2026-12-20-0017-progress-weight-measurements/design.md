# Design: 0017 Progress: weight and measurements

The proposal says what changes and why; the specs hold the scenarios. This file covers how.
Canvas: "Peak v1 design canvas", artboards `ProgressEmpty`, `ProgressWeight`,
`ProgressMeasurements`, `NewMeasurement`, `NewMeasurementInvalid`, `NewMeasurementSaving`,
`ProgressSaved`, `ProgressSaveHCFailed`, `ProgressRefresh*`, `ProgressFlows`,
`ProgressStatesMap`.

## Screens and States

**Progress** (`ui/progress/ProgressScreen.kt`, `ProgressViewModel`): `ScreenHeader` titled
"Progress", a `PeakPullRefresh` around a `LazyColumn`, and an extended FAB "New measurement".

| State | Shows |
|---|---|
| Loading (first read) | the header and an empty list; cards appear when Room emits (Room is local, so this is brief) |
| First day (no weigh-in, no measurement) | `EmptyState` "Your progress starts here", primary Log first weigh-in, text action Add measurements; no FAB |
| Loaded | weight card, measurements card (each with its own empty variant) |
| Refreshing | the shared pull-refresh spinner; cards keep their data |
| Read failed | cards keep their data; shared error snackbar with Retry (`ProgressRefreshFailed`) |

**Weight card** (`ui/progress/components/WeightProgressCard.kt`): title "Weight", the "Health
Connect" source label when connected, the weekly average large, "−3.2 kg since start", the
8-week chart (Canvas drawing, weights and fill only, a `contentDescription` listing the weekly
averages), the goal line with "goal 90 kg", and the three chips. Empty variant: body text and
Log weight.

**Measurements card** (`components/MeasurementsCard.kt`): rows Waist, Chest, Arms, Thighs with
the change ("−3") and value; "last <date>"; empty variant with Add measurements.

**New measurement sheet** (`components/NewMeasurementSheet.kt`, a `ModalBottomSheet`): "Today",
the weight stepper (reusing the Edit goal sheet's stepper), Body fat % (Optional), the four
length fields with "last 98.5 cm" hints, the note on Health Connect, Cancel and Save. Saving
locks the fields and shows a spinner on Save (`NewMeasurementSaving`). Inline errors as Profile's
sheets (TOM-133). `imePadding()` so the keyboard doesn't cover the fields.

No fixed sizes: the chart takes `fillMaxWidth()` and an `aspectRatio`, chips wrap content, touch
targets use minimums (AGENTS.md, 2026-12-18).

Test IDs (`testTagsAsResourceId` again inside the sheet):

| Element | Tag |
|---|---|
| Empty state | `empty-state-title`, `empty-state-primary`, `empty-state-secondary` (shared) |
| Weight card | `progress-weight-average`, `progress-weight-since-start`, `progress-weight-source`, `progress-weight-chip-week`, `progress-weight-chip-goal`, `progress-weight-chip-body-fat`, `progress-weight-log` (empty) |
| Measurements | `progress-measurements-last`, `progress-measurement-<waist|chest|arms|thighs>-value`, `-change`, `progress-measurements-add` (empty) |
| FAB | `progress-new-measurement` |
| Sheet | `measurement-sheet`, `measurement-date`, `measurement-weight`, `measurement-weight-minus`, `measurement-weight-plus`, `measurement-weight-error`, `measurement-body-fat`, `measurement-body-fat-error`, `measurement-<waist|chest|arm|thigh>`, `measurement-hc-note`, `measurement-cancel`, `measurement-save` |

## Navigation

Progress is a bottom-bar tab (`ProgressRoute`, already wired). The sheet is a sheet on Progress,
not a destination: Back or a swipe down closes it like Cancel. Log weight / Add measurements open
the sheet (focused on the weight field or the waist field). The weight chart and measurement
rows are not clickable yet (history screens are a later ticket).

## Data and API

No API. Everything lives in Room's existing `measurement` table (version 7, no migration):

- Peak's own entry: `sourceApp = null`, `date` = today, one per `type` per day (replaced on save).
  Weight and body fat written to Health Connect get `healthConnectId` back.
- A Health Connect record from another app: `healthConnectId` = the record's ID, `sourceApp` =
  its package. Upserted by `healthConnectId` (unique index exists).
- Peak's own records in Health Connect carry `metadata.clientRecordId = "peak-<type>-<date>"`
  and a `clientRecordVersion` (epoch millis), so writing again on the same day replaces the
  record in Health Connect, and reading them back matches Peak's row instead of adding one
  (also after `clearState`, when Room is empty: the record then becomes Peak's row for that day).
- Sync (`MeasurementRepository.sync()`, one at a time behind a `Mutex`): reads `WeightRecord`
  and `BodyFatRecord` for the window (first sync: everything Health Connect gives, which is all
  history with `READ_HEALTH_DATA_HISTORY`, recorded as done in DataStore; later: the last 30
  days), keeps the latest per Health Connect ID, upserts other apps' records, matches Peak's own
  by `clientRecordId` (re-creating Peak's row after `clearState`; when Peak's entry of that day
  was logged later, offline or after a failed write, Peak's entry wins and replaces the record;
  otherwise Health Connect's wins, ties included), and deletes rows whose
  record is gone inside the window. Then it pushes Peak's rows that have no Health Connect ID
  yet, if the write permission is granted. Runs when Progress, Home or Profile starts, on pull to
  refresh, right after Health Connect is connected, and hourly in the background. A failed read
  throws; the screen keeps its data and shows the error snackbar.
- Background: `HealthSyncWorker` (`@HiltWorker` `CoroutineWorker`), unique periodic work every
  hour, enqueued with `KEEP` when the app starts. It does nothing without the read permissions;
  outside the foreground Health Connect only answers with `READ_HEALTH_DATA_IN_BACKGROUND`.
  A failure returns `retry()`.
- Write (`MeasurementRepository.save(entry)`): Room first, then Health Connect for weight and
  body fat if the write permission is granted. A Health Connect failure returns
  `SavedLocallyOnly`, which shows the note snackbar; the Room row stays.
- Derived values (`core/domain/WeightTrend.kt`, pure functions with unit tests): daily value =
  latest weigh-in that day; weekly average = mean of daily values in the last 7 days; This week
  = vs the 7 days before; since start = weekly average − earliest weigh-in; 8 weekly points;
  To goal = weekly average − goal weight. Home's existing `buildWeeklyWeight` moves here so Home
  and Progress agree.
- `HealthConnectRepository` gains `readBodyRecords(type, since)`, `writeBodyRecord(...)`,
  `deleteBodyRecord(...)` and `grantedPermissions()`. `HealthConnectClientWrapper.PERMISSIONS`
  adds the already declared background and history permissions, so onboarding and Profile ask
  for them.

## Technical Choices

- **Copy into Room rather than read live** (Decision 3): Home, Profile and Progress already read
  Room; one source means they never disagree and work without Health Connect.
- **`clientRecordId` per day** instead of storing only the returned record ID: it makes the
  write idempotent, and survives Peak's data being cleared or reinstalled.
- **WorkManager for the background sync** (Decision 2, Tomislav): the Jetpack way to run
  periodic work that survives restarts; Health Connect's own guide uses it for background reads.
  Hilt's worker factory replaces WorkManager's default initializer (removed from the merged
  manifest with `tools:node="remove"`). An hour is a balance between "in sync at all times" and
  battery; Android may stretch it in Doze.
- **Window instead of Health Connect's changes API**: a 30-day re-read finds edits and deletions
  with no token to keep or expire; older edits in other apps are rare. The first sync reads all.
- **Chart drawn with Compose `Canvas`**, no chart library (no new dependency).

## Risks

- **Flows and Health Connect's leftovers.** Health Connect keeps records across `clearState`,
  and flows can't seed or clear it. So the flows that check exact averages run with Health
  Connect permissions denied (Peak's own rows only); the sync flow checks the latest weigh-in
  (Profile's header and the sheet's starting value), which the per-day `clientRecordId` keeps
  deterministic, not an average that older runs' records would shift.
- `launchApp` per-permission denial for Health Connect's write permissions
  (`health-connect-write-refused.yaml`): checked on emulator-5554, Maestro denies single Health
  Connect permissions by their full names, so the scenario has a real flow.
- Asking for past data and background access adds Health Connect's second screen, "Allow
  additional access for Peak?", after the data permissions. The shared helper
  `.maestro/_peak/allow-all-health-connect.yaml` answers both.
- Health Connect rate limits reads; one read per screen start and per refresh is well inside
  them.
- Number input: the decimal separator follows the locale (Croatian uses a comma); parsing
  accepts both.
