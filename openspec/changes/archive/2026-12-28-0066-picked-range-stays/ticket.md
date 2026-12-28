# Ticket

Source: Linear [TOM-177](https://linear.app/tomislav/issue/TOM-177), "A date range picked by hand stays on its exact
dates"

Decided by Tomislav, 2026-12-27: a range picked by hand that ends today stays on those exact dates.

Today such a range stretches: opened on a later day, it ends on that new day instead of the day that was picked.

* A range picked with Range keeps its first and last day, also after midnight and after Peak is closed and opened again.
* 1M, 3M, 1Y and All still end today and move along with the day.
* The same on every screen that uses the shared period picker.

Unit tests with a clock that moves to the next day; a flow for what can be checked on one day.
