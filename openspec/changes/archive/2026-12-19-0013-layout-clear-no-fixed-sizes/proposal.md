# 0013 Layout: content clear of the bottom bar, and no fixed sizes

Ticket: [ticket.md](ticket.md)
Status: agreed

## Why

The last thing on a scrolling screen must be fully visible and tappable, above the bottom bar
and above Add food, on every screen size and text size. And since 2026-12-18 the UI has no
fixed sizes (AGENTS.md), but 50 sizes on main predate the rule: at large text sizes those boxes
don't grow with what they hold.

## What Changes

- Nutrition today keeps its last line clear of Add food: the room under the list follows where
  Add food actually is (it rises above the Undo snackbar and grows with the text size) instead
  of a guessed 96 dp, and when the snackbar raises Add food over the line just logged, the list
  moves up by the difference.
- Home: the layout already ends above the bottom bar (the bar's height is the app scaffold's
  bottom padding). The `home-card` flow failed because Maestro stopped scrolling as soon as a
  2-pixel sliver of "Log first meal" showed above the bar, then found its text not visible. The
  flow scrolls until the button is fully shown, and a new flow checks that Home's last button
  can be tapped.
- Every fixed width, height and size in `app/src/main` is replaced (inventory in
  [design.md](design.md)): buttons and touch targets use minimums, icon containers and the
  avatar are padding around their icon squared to their content, icons beside text are sized
  from that text, illustrations and the week chart take a share of the width with their aspect
  ratio, skeletons take the height of the text they stand in for. At the default text size the
  screens look as before on a 411 dp wide phone.
- A detekt rule, `FixedLayoutSize`, fails the build on a new fixed size.

## Out of Scope

- Stroke widths, dash lengths and the trail marker drawn inside a `Canvas` (they are line
  weights, not layout sizes) keep their dimens.
- Spacers with a `PeakSpacing` height or width are spacing, not sizes; they stay.
- Material components' own internal sizes (FAB, navigation bar, text fields).
- Tablet or landscape layouts.

## Capabilities

### New Capabilities

### Modified Capabilities

- `shared-ui`: adds "Scrolling content ends clear of the bars" and "Layouts follow the text
  size".

## Impact

- Screens: Home (avatar, climb card, tiles, week chart, weight, recent activity, nutrition
  card), Nutrition today (Add food clearance, pips, chips, skeleton), My regimen (schedule
  circles), onboarding (illustrations, buttons, permission icons, calculator fields and
  steppers), snackbar, tabs, empty state.
- API: none.
- Data on the device: none.
- Permissions, libraries and services: none. A new rule in the project's `detekt-rules` module.

## Decisions

### How is "no fixed sizes" kept?

- Options: a detekt rule `FixedLayoutSize` next to `HardcodedDesignValue` (flags `size`,
  `width`, `height`, `required*` on a Modifier and `sizeIn`/`widthIn`/`heightIn` with a
  maximum; allows minimums, `IntrinsicSize` and `Spacer`); a unit test that greps the sources;
  review only.
- Recommended: the detekt rule, because `./gradlew detekt` already runs before every commit and
  in CI, and it points at the line.
- Means: one rule and its unit tests in `detekt-rules`.
- Decided: detekt rule (Tomislav, 2026-12-18: fix now, agent's recommendation)

### Illustrations (Welcome, onboarding steps, Home's Health Connect prompt, empty state)

- Options: a share of the available width with the drawing's aspect ratio, matched to today's
  size on a 411 dp phone; a maximum width (a fixed size, against the rule); fill the width.
- Recommended: a share of the width, because it looks the same on the phones the app is tested
  on and scales with the screen elsewhere.
- Means: on narrower or wider screens the drawings are smaller or larger than today.
- Decided: share of the width (Tomislav, 2026-12-18: fix now, agent's recommendation)

### Week chart

- Options: the plot keeps its proportions (aspect ratio of today's 347 × 134 dp) and each bar
  is a share of its day's column; height from the text size; keep it fixed.
- Recommended: aspect ratio and shares; the goal label's room is two of its own lines, so it
  grows with the text.
- Means: same look on a 411 dp phone; taller on wider screens.
- Decided: aspect ratio and shares (Tomislav, 2026-12-18: fix now, agent's recommendation)

### Icons beside text, and icon containers

- Options: icons sized from the text next to them (1.3 × its font size, 18 dp at 14 sp) and
  containers as padding around the icon, squared to their content; Material's own size tokens
  (still fixed dp); Material's default 24 dp icons everywhere.
- Recommended: sized from the text and padding, because they look the same at the default text
  size and grow with it.
- Means: the 44 dp weight icon container is 24 dp icon + 10 dp padding (`sm + xxs`), the same.
- Decided: from the text, and padding (Tomislav, 2026-12-18: fix now, agent's recommendation)

### Calculator's − and + buttons (32 dp, below the 48 dp touch target)

- Options: a round tonal surface with 4 dp padding around the icon (looks the same, 32 dp)
  with Material's 48 dp minimum touch area; Material's default icon button (40 dp, larger).
- Recommended: the round surface, so the step looks the same and the touch area is right. (2026-12-19: the 48 dp touch areas take room in the layout; the tile's padding shrinks to 4 dp at the sides and bottom so the circles stay put.)
- Decided: round surface (Tomislav, 2026-12-18: fix now, agent's recommendation)

## Assumptions

- Loading skeletons take the height of the text they stand in for (title, line, rows); the
  Home climb skeleton's big block takes the mountain's own aspect ratio, so it is the
  mountain's height instead of 150 dp (loading state only; listed in the report).
- The calculator's number field is as wide as six digits in its own text style plus its inner
  padding (88 dp today), and the unit column as wide as "kcal" plus 4 dp, so both fields
  line up at any text size.
- Pips and the onboarding progress bar keep their thickness as a minimum from the spacing scale
  (`sm + xxs` = 10 dp, `xs` = 4 dp), like the macros bars of 0011.
- Dimens left unused afterwards are deleted.
