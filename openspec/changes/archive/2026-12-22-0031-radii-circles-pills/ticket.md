# Ticket

Source: https://linear.app/tomislav/issue/TOM-149 (TOM-149, "Radii: circles and pills for badges and chips, across shared components and Add food")

Small elements use a mix of 8, 12 and 16 dp radii today. The direction from TOM-104 is fewer radii: circles for icon badges, pills for chips and small buttons, and `large`/`extraLarge` for containers.

* Update the radius list in `Shape.kt`'s doc comment to match.
* **Add food:** meal cards change from 12 dp (`medium`) to `large` or `extraLarge`, as on Home.
* **Snackbar** (12 dp): decide whether it stays or becomes `large`.
* `ScreenHeader` **avatar:** `secondaryContainer` circle. Make it a `data.weight.soft` / `onSoft` circle, to match the Profile avatar in TOM-150.
* Skeleton blocks (8 dp) can stay.

Profile is out of scope here. TOM-144 is reworking it.
