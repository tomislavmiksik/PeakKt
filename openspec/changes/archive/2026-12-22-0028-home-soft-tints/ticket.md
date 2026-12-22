# Ticket

Source: https://linear.app/tomislav/issue/TOM-146/home-soft-tinted-icon-badges-chips-and-week-bars
(TOM-146; it comes from the second review in TOM-143's description, 2026-12-21)

Bring Home in line with Progress: muted soft tints, circle badges and pill chips.

* **Today tiles** (`TodayTilesGrid`): put each icon in a soft circle badge. Sleep uses `data.sleep`, heart rate `data.heart` (rose, not `colorScheme.error`), and Burned and Active `data.activity`.
* **Weight card:** change the badge from a 12 dp `primaryContainer` square to a `data.weight.soft` circle.
* **Recent activity:** change the category badges from 12 dp solid containers to `data.*.soft` circles. Strength, walking, running and cycling use activity, cardio uses heart, and Other stays neutral.
* **Climb card:** change the change chip from an 8 dp `primaryContainer` to a `data.activity.soft` pill.
* **Week chart:** bars under the goal use `data.activity.soft` instead of `primaryContainer`. Days that reached the goal keep `color`.

Mock-up: the dark before/after board from 2026-12-21 (thread "Align other screens with soft colour direction"). Use Material icons, not emojis.
