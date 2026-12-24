# Ticket

Source: Linear [TOM-164](https://linear.app/tomislav/issue/TOM-164) "Progress: Measurements and Photos as real
tabs".

Tomislav, 2026-12-24: "I'd like measurements/photos to be real tabs from tabbar not faux tabs with slide
selector".

**Today:** Progress switches between Measurements and Photos with `PeakTabs`, a pill that slides between two
segments (`ui/progress/ProgressScreen.kt`).

**Wanted:** Material 3 tabs (a tab row with an underline under the selected tab, across the full width under the
title), and swiping left and right between the two pages. Muted colours from the theme.

Only Progress changes. `PeakTabs` stays where it picks a value or a mode: sex, units, Day/Week/Month on the
detail screens, Side by side/Slider in Compare.

**Watch out for:**

- The photo slider and any sideways gesture in the charts must not fight with the swipe.
- Opening Progress from Home's weight card still lands on Measurements at the weight card's top (TOM-154, change
  0032). Home's "See progress" and every other route that lands on a tab keep working.
- Each page keeps its own scroll position when you switch; the selected tab survives rotation and coming back
  from a history or photo screen; Back behaves as before.
- The date bar, the range chips and any floating or add button: keep each where it belongs per tab, and don't
  let content jump during a swipe. Don't redesign the date bar or the chips: TOM-165 replaces them next.
- TalkBack: tabs have the tab role and selected state; test IDs stay the same where flows use them.
