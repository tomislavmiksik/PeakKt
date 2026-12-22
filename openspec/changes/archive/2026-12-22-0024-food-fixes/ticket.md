# Ticket

Source: https://linear.app/tomislav/issue/TOM-153 (TOM-153, "Food fixes: focus, chip padding, keyboard gap, instant search, Open Food Facts thumbnail")

Fixes from Tomislav's feedback on Add food and the food sheet (2026-12-20, Pixel 10).

* **Focus:** tapping outside a text field clears its focus and hides the keyboard, through one shared component used by every screen with fields, not per screen.
* **Chip padding:** Add food's chips have too little padding. Use the theme's spacing.
* **Keyboard gap:** Add food leaves a gap between its content and the keyboard. Content should sit right on the keyboard (insets handled once).
* **Search:** search runs on every keystroke, with no debounce. A stale result must never replace a newer one.
* **Open Food Facts thumbnail:** the food sheet shows the product's thumbnail for Open Food Facts foods. When there is none, or offline, the sheet looks as it does now.

OpenSpec change 0024. TOM-149 (radii in shared components and Add food) follows right after as change 0031, since both touch Add food.
