# Ticket

Source: Linear [TOM-178](https://linear.app/tomislav/issue/TOM-178), "Show the Measurement history button when there are
only photos"

Decided by Tomislav, 2026-12-27: the Measurement history button also shows when there are progress photos but no body
measurements.

Since TOM-174, Measurement history lists days that have only photos, but the button that opens it is hidden until there
is a body measurement, so those days can't be reached.

* With at least one photo and no body measurement, the button shows and opens the history with the photo days.
* With neither, it stays hidden, as now.

Flow: add a photo without measurements, open Measurement history from Progress and see that day.
