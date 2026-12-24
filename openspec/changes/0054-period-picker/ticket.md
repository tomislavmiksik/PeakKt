# Ticket

Source: Linear [TOM-165](https://linear.app/tomislav/issue/TOM-165), "One shared date and period picker, with the
ranges inside its dialog"

Tomislav, 2026-12-24, in three steps:

- "in measurements tab tapping 3m/1y feels disconnected from the date above"
- "I think chips should be in the date picking modal"
- On the Home detail screens: "we have the same issue here with the dates pull the composable and make it universal
  for everywhere that needs it and then fix it as we said with merging everything in the modal"

**Today:** each screen has its own mix. Progress has a date bar and range chips in the weight card; the detail
screens have a Day/Week/Month switch above a separate date bar; the history screens have range chips in their card.

**Decided by Tomislav:** one shared composable for picking a date or a period, used everywhere that needs it, with
all the choices inside the dialog that opens from the date.

**How it works (agent's proposal, shown to Tomislav):**

- On the page there is only the date bar: arrow back, the period in words ("Sep 24 – Dec 24", "Week 51 · Dec 14 –
  Dec 20", "Today"), arrow forward. The arrows move by one whole period.
- Tapping it opens the dialog: the screen's period chips on top, the calendar below. The calendar picks the day or
  the period's end, or a custom range where the screen supports one.
- Each screen says which chips it has:
  - Progress and Weight history: 1M, 3M, 1Y, All
  - Measurement history: 3M, 6M, All
  - Steps, Sleep, Heart rate, Energy: Day, Week, Month
  - Nutrition, a photo's date and other single days: no chips, day only
- On Progress, the weight card and the measurements card both follow the period. The day a new entry is saved for is
  picked in the New measurement sheet, today by default.

**Split:** first the shared component with Progress, then the detail and history screens. There is no design for
this on the canvas.

On doing it together with TOM-167 (merging duplicate composables), Tomislav, 2026-12-24: "shouldnt it be with the
cleanup ?" So both are one piece of work with one run of the whole flow suite, in two stacked pull requests.
