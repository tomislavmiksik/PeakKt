# Ticket

Source: Linear [TOM-155](https://linear.app/tomislav/issue/TOM-155) "Home detail screens: Steps, Sleep,
Heart rate and Energy", first of two changes: the shared layout with Steps. Change 0048 adds Sleep, Heart
rate and Energy.

Replace the four "not built yet" screens that Home's tiles open (`ui/placeholder`, `PlaceholderKind` Steps,
Sleep, HeartRate, Energy) with the detail screens on the canvas. The four share one layout: Day / Week /
Month, a hero number, a chart and three stat tiles. No illustrations. Data: Health Connect only, read with
the permissions Peak already has. Out of scope: Weight (Home's weight card opens Progress), and anything
about workouts (on hold).

Design: canvas "Peak v1", board `DetailSteps`.
