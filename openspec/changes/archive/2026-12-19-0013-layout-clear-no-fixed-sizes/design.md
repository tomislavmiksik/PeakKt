# Design: 0013 Layout: content clear of the bottom bar, and no fixed sizes

## Screens and States

No new screens or test IDs beyond what the flows need. Every changed composable keeps its
previews and gets `@PreviewFontScale` where it shows text.

## Navigation

Unchanged.

## Data and API

None.

## Technical Choices

### Content under the bottom bar: what was found

- **The app scaffold already clears the bar.** `MainScreen` pads the `NavHost` by the bottom
  bar's height (`innerPadding.calculateBottomPadding()`), so every tab's content ends at the
  bar's top edge, whatever the screen size. Profile and My regimen scroll inside the same
  padded `NavHost`; onboarding pads by `WindowInsets.safeDrawing`.
- **Home (`home-card` on `peak_tom138_api36`).** The failing run's hierarchy
  (`PeakKt-tom138/.agents/runs/20261218-tom138-english-suite/main-home-card/`) shows Home
  unscrolled, with `home-nutrition-log-first` at `[84,2125][489,2127]`: a 2 px sliver right
  above the bar (`nav-home` starts at y 2127). Compose reports a clipped node's visible bounds,
  so Maestro's `scrollUntilVisible` judged it fully visible and never swiped; the next
  `assertVisible … containsDescendants "Log first meal"` then failed because the text was
  still below the edge. Whether it happens depends on where the card's top lands, which is why
  it fails on one AVD and passes on another. Fix: the flow scrolls with `centerElement: true`;
  a new flow taps the button after scrolling to the end.
- **Nutrition today.** Its own `Scaffold` places Add food and the Undo snackbar; the list
  reserved a guessed `xxxl + xxxl` (96 dp) under the last card. Add food sits 16 dp above the
  bottom and is 56 dp tall at the default text size, so the guess cleared it only at that size;
  and Material 3 puts the snackbar above Add food, over the list. Logging from the end of the
  list therefore put the "Logged today" line just added under the snackbar for its 10 seconds
  (before/after in the report). Fix: measure the tops of Add food and of the snackbar against
  the list's bottom (`onGloballyPositioned`), pad the list by the higher one plus `lg`, and when
  that room grows over a last card that was clear, scroll the list by the overlap
  (`ui/base/FabClearance.kt`, pure functions with unit tests). While the list is at its top,
  cards further down still pass under Add food until the person scrolls, as with any floating
  button.

### Inventory of fixed sizes on main (f28ca27)

`grep -rnE '\.(size|width|height|requiredSize|requiredWidth|requiredHeight|widthIn|heightIn|sizeIn)\(' app/src/main`,
plus the dimens they read. 45 fixed sizes in 20 files.

| Kind | Count | Where |
|---|---|---|
| `size()` of an icon beside text | 12 | `home_tile_icon` 18 dp: NutritionCard ×2, ClimbCard (button spinner), TodayTilesGrid; `AssistChipDefaults.IconSize`: NutritionComponents ×2; `onboarding_permission_glyph` 20 dp: HealthConnectStep ×3, CalculatorStep; `snackbar_icon_size` 18 dp; ClimbCard syncing spinner `md` |
| `size()` of a container or avatar | 7 | ScreenHeader avatar 48; WeightCard 44; RecentActivityCard 40; HealthConnectStep permission icon 40; MyRegimen schedule circle 48; CalculatorStep − and + 32 ×2 |
| `size()` / `width()` / `height()` / `widthIn(max)` of an illustration | 5 | Welcome 300 × 300; step header 200 × 140 (2 calls); ClimbCard prompt mountain 220; EmptyState max 200 |
| Week chart | 5 | plot `home_chart_height` 134; bar `width` 28 and `height`; `home_chart_goal_label_space` 32; `chart_bar_min_height` 4 |
| `height()` of a skeleton | 5 | ClimbCard title 36, line 12, block 150; Nutrition title 36, row 72 |
| `height()` of a thin bar | 2 | Pips 10; onboarding progress 4 |
| Exact button height | 2 | ClimbCard `height(touchTarget)` ×2 |
| Minimum from a fixed-size dimen | 6 | NutritionCard button 40; onboarding buttons 52 ×3; PeakTabs pill 40; calculator unit `widthIn(min = xxl × fontScale)` |
| `width()` of a text field | 1 | calculator number field 88 × growth |

Already fine, kept: 19 `heightIn(min = touchTarget)`, `heightIn(min = AssistChipDefaults.Height)`,
the macros bar (`heightIn(min = sm)` + `IntrinsicSize.Min`), TrailMountain's `aspectRatio`,
10 spacers with `PeakSpacing`, and the stroke dimens drawn inside canvases
(`border_width_*`, `home_chart_dash`, `home_trail_*`).

### Replacements

| What | Becomes | At default text size |
|---|---|---|
| Icons beside text | `Modifier.iconSizedTo(style)`: 1.3 × the text's font size (`ui/base/components/TextSized.kt`) | 18 dp at 14 sp, 20.8 at 16 sp: same |
| Spinner beside 12 sp text | `Modifier.squareOfText(style)`: the font size | 12 dp: same |
| Avatar | padding `md` around the 24 dp icon, `Modifier.squareToContent()`, minimum 48 | 48: same; grows with initials |
| Weight, activity, permission containers | padding around the icon (`sm + xxs`, `sm`, `sm + xxs` around 20.8), squared | 44, 40, 40.8: same |
| Schedule circle | `widthIn/heightIn(min = touchTarget)`, squared | 48: same |
| − and + | `Surface(CircleShape)` with `xs` padding around the icon; Surface's `minimumInteractiveComponentSize` keeps the 48 dp touch area in the layout, and the tile's padding is 4 dp at the sides and bottom (text keeps 12 dp) so the circles stay where they were | 32 dp circle, 48 × 48 dp touch area (uiautomator) |
| Welcome illustration | `fillMaxWidth(0.83f).aspectRatio(1f)` | 300 dp on 411 dp |
| Step illustration | `fillMaxWidth(0.55f).aspectRatio(200 / 140)` | 200 × 140 |
| Prompt mountain | `fillMaxWidth(0.65f)` (aspect ratio is TrailMountain's) | 220 |
| Empty state illustration | `fillMaxWidth(0.55f)` | 200 |
| Week chart plot | `aspectRatio(347 / 134)`, `BoxWithConstraints` for the goal line | 134 tall |
| Bars | `fillMaxWidth(0.56f)` of the day column, `fillMaxHeight(share)`, `heightIn(min = xs)` | 28 wide |
| Goal label room | two `labelSmall` lines | 32: same |
| Skeletons | `Modifier.heightOfText(style, lines)`: headlineMedium (36), bodySmall × 0.75 (12), bodyLarge × 3 (72); climb block: mountain aspect ratio | same, except the climb block (mountain height) |
| Pips, progress | `heightIn(min = sm + xxs)`, `heightIn(min = xs)` | 10, 4: same |
| Climb buttons | `heightIn(min = touchTarget)` | same |
| NutritionCard button | no minimum (Material's 40 dp) | same |
| Onboarding buttons | content padding `xl` × `lg` | 52: same |
| Tabs pill | the 48 dp track minus its inset (`propagateMinConstraints`) | 40: same |
| Number field | six digits measured in its style + its 2 × 16 dp inner padding | ≈ 88 |
| Unit column | "kcal" measured + `xs` | ≈ 32 |

### The rule

`FixedLayoutSize` (detekt-rules): reports `size`, `width`, `height`, `requiredSize`,
`requiredWidth`, `requiredHeight` called on a modifier chain that starts at `Modifier` or a
modifier value, unless the argument is `IntrinsicSize.*`; and `sizeIn`, `widthIn`, `heightIn`,
`requiredSizeIn` with a `max*` argument. Calls inside `Spacer(…)` are spacing and allowed.

## Risks

- Illustrations and the chart scale with the screen's width: smaller on a 360 dp phone, larger
  on a tablet. The app ships for phones only today.
- Measuring the FAB adds one recomposition when it moves; the clearance animates with the
  snackbar.
