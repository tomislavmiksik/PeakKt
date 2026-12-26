# Ticket

Source: Linear [TOM-171](https://linear.app/tomislav/issue/TOM-171), "Progress periods: say 'in this period' when it
has no weigh-ins, and remember the period"

- A period that ends before the first weigh-in says "No weigh-ins yet", which isn't true when there are later ones. It
  needs its own text, on Progress and in Weight history (and the same for measurements if it happens there: check the
  Measurements card and Measurement history).
- Progress forgets its period when Android ends the app in the background; the history screens remember theirs.
  Progress should too, the same way they do. Decide sensibly what happens to a remembered period that ended "today"
  when the app comes back on a later day, following what the histories do.
- Croatian for the new text, a unit test and a flow.

"No weigh-ins yet" stays when there really are none.
