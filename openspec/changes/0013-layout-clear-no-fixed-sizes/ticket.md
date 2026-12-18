# Ticket

Source: Linear TOM-141, https://linear.app/tomislav/issue/TOM-141/layout-content-clear-of-the-bottom-bar-and-no-fixed-sizes

**Layout: content clear of the bottom bar, and no fixed sizes**

Two layout problems on main, fixed together.

**Content under the bottom bar**

* On some screen sizes, Home's Nutrition card ("Log first meal") sits under the bottom navigation bar and can't be scrolled clear of it (the `home-card` flow fails on a Pixel 7-sized emulator).
* On Nutrition today, the Add food button covers the end of the last "Logged today" line.
* Scrolling content must end above the bottom bar and the floating button, on every screen size and font scale.

**No fixed sizes**

* Decided 2026-12-18 (AGENTS.md): no width, height or size in dp and no fixed-size dimens in UI. Layouts use weights, fill, wrap content and intrinsic sizes; touch targets use minimums.
* About 47 fixed sizes on main predate the rule (for example the header avatar, Blocks mode's pips, icon containers). Replace each with a layout that doesn't need one.
* Screens should look the same as now at default settings, and better at large font scales.
