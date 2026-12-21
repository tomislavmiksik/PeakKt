# Ticket

Source: [TOM-148](https://linear.app/tomislav/issue/TOM-148/onboarding-soft-health-connect-badges-and-a-calmer-calculator-error)
"Onboarding: soft Health Connect badges and a calmer calculator error", a sub-issue of TOM-143
(the design review of 2026-12-21).

> * **Health Connect step:** this step is the reference for the look, but in dark mode its badges
>   are solid containers. Make them `data.*.soft` circles. Heart rate changes from
>   `errorContainer` (#93000A) to `data.heart` (rose). Body measurements changes from `macroFat`
>   to a data family. `data.measurements` matches sleep's blue, so decide between that and
>   `data.bodyFat` (rose, the same as heart).
> * **Calculator:** an invalid suggestion turns the whole card solid `errorContainer` in dark
>   mode. Use a soft error tint instead (about #332B28 with `error` text), in the spirit of
>   TOM-120.
> * **Goal step:** no change. It already fits.

From TOM-143's second review (2026-12-21), the Onboarding part:

> * Health Connect step: this is the reference, but in dark mode its badges are solid
>   containers, and heart rate uses `errorContainer` (#93000A, bright red). The badges should be
>   `data.*.soft` circles. Heart rate should use `data.heart` (rose). Body measurements should
>   use `data.measurements` or `data.bodyFat`, not `macroFat`.
> * Calculator: an invalid suggestion turns the whole card solid `errorContainer` in dark mode.
>   This one stays an error, but a soft error tint (about #332B28 with `error` text) would match
>   TOM-120's calmer warning.
> * Goal step: the cards use neutral surfaces with a primary outline, which already fits. The
>   trail illustration uses `secondaryContainer`, which can stay.
