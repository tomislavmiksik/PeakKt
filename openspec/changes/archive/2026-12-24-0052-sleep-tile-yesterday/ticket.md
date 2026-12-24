# Ticket

Source: Linear [TOM-169](https://linear.app/tomislav/issue/TOM-169), "Home's sleep tile says Yesterday when it
isn't last night's sleep" (text as handed over by the lead).

Since TOM-168 (archived change 0050-sleep-naps), Home shows today's main sleep, or else yesterday's, and doesn't
say which. If last night wasn't recorded, the tile shows the night before as if it were last night's. Tomislav,
2026-12-24, asked whether the tile should say when it isn't last night's sleep, answered that it should say so.

Wanted: when the sleep on the tile ended yesterday, the tile says "Yesterday" (Croatian "Jučer") along with its
times. When it ended today, nothing changes. Tapping still opens the same sleep.

Done when: a unit test and a flow with seeded data show the label for yesterday's sleep and none for today's;
TalkBack's text for the tile includes it; it fits in Croatian at a large font on the narrow half-width tile.
Reuse the existing "Yesterday" string and the way other tiles or screens decide "yesterday" (respect the time
zone; the day must roll over at midnight while the app is open just as Home's other values do).
