# Ticket

Source: https://linear.app/tomislav/issue/TOM-154 (TOM-154, under TOM-107; found while verifying
TOM-153 on 2026-12-22)

The flows `progress/log-weight` and `progress/measurement-chart` fail on main. Saving works: the
new weight, the tiles and the chart all update. The failures are about scroll position.

* **Home's weight card → Progress:** Progress comes back at its earlier scroll position (the tab's
  state is restored), so the 7-day average at the top of the weight card is off screen. Tapping
  the weight card should open Progress at the top. Switching tabs through the bottom bar keeps
  its scroll position, as now.
* **measurement-chart:** the Waist row stops 12 px above the bottom bar. Maestro counts the row
  as visible, but its value isn't on screen. The flow should centre the row before checking its
  value (flow fix, no app change).
