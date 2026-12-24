# 0051 Progress: Measurements and Photos as real tabs

Ticket: [ticket.md](ticket.md) (TOM-164)
Status: agreed (tabs and swipe asked for by Tomislav, 2026-12-24; the rest by the agent under his standing
instruction (2026-12-22))

## Why

Measurements and Photos are two pages of Progress, but they look like a setting with two values.

## What Changes

- Progress has a tab row under its title, with a line under the open tab.
- Swiping left or right moves between Measurements and Photos.
- The date bar belongs to Measurements and moves with it. The round button at the bottom stays in place and
  changes with the tab.

## Out of Scope

- The date bar and the range chips themselves (TOM-165).
- Every other `PeakTabs`: they pick a value or a mode.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `progress`: the tabs, the swipe, and what each tab remembers.

## Impact

- `ProgressScreen.kt`, and one line in `PhotosTab.kt` so a quick flick on Front, Side and Back turns the page. Material 3's tab row and Compose's pager are already in the app's libraries; no
  permissions, strings or stored data.

## Decisions

Decided by the agent under Tomislav's standing instruction (2026-12-22):

### Which of Material's two tab rows?

- Options: 1) primary, a short rounded line under the label, for a screen's main pages; 2) secondary, a thin line
  as wide as the tab, for tabs inside a page's content.
- Decided: 1. These are the screen's main pages, right under its title. Green line and label from the theme, on
  the screen's own background.

### Does a drag on the weight chart change the tab?

- Decided: no. It reads the days, as before; a swipe anywhere else on the page changes the tab.

### Does the round button slide with the page?

- Options: 1) it slides with its page; 2) it stays and changes when the other page takes over half the screen.
- Decided: 2, Material's rule for this button. It also keeps messages at the bottom above it.

## Assumptions

- The tab's name and line change once the other page covers more than half the screen, by swipe or by tap.
- Progress keeps its last tab from the bottom bar, as before; Home's weight card opens Measurements.
