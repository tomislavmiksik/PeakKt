# Ticket

Source: Linear [TOM-179](https://linear.app/tomislav/issue/TOM-179), "Measurement history starts at the first photo day
when there are only photos"

Decided by Tomislav, 2026-12-28.

With progress photos but no body measurements, Measurement history lists the photo days, but its date bar says "Today":
the "All" period counts from the first body measurement, and there is none.

* With only photos, "All" starts at the first photo day, so the bar reads for example "Dec 10 – Dec 28".
* With neither photos nor measurements, nothing changes.

Flow: add a photo on a past day without measurements, open Measurement history from Progress and check the date bar.

To settle in the spec: what "All" starts at when there are measurements and an older photo day, or when the chosen body
part has no entries but others do.
