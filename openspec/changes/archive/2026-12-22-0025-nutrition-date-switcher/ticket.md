# Ticket

[TOM-152](https://linear.app/tomislav/issue/TOM-152/nutrition-date-switcher-and-month-calendar-for-past-days)
"Nutrition: date switcher and month calendar for past days", from Linear, word for word.

> Nutrition shows only today. Add the date switcher Progress got in change 0023, so the person
> can look back and log for another day.
>
> * Reuse `DateSwitcher` and `MonthCalendarDialog` from `ui/base/components` (built for Progress
>   in 0023, TOM-104).
> * In the calendar, days with food logged get a filled circle, and past days without food an
>   empty one.
> * Nutrition shows the chosen day's blocks, totals and logged list. Quick log and Add food log to
>   the chosen day.
> * Future days can't be chosen, as on Progress.
>
> OpenSpec change 0025. Comes from Tomislav's Pixel feedback of 2026-12-20. TOM-147 (soft macro
> buttons) builds on it, because both change the Nutrition screen.
