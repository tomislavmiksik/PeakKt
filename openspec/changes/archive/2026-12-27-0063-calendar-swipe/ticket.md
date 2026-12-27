# Ticket

Source: Linear [TOM-175](https://linear.app/tomislav/issue/TOM-175), "Swipe left or right on the calendar".

Tomislav, 2026-12-26: "for the calendar swiping left right on it should change months".

- Today only the arrows change the month in `CalendarDialog`, the one calendar every screen opens.
- Swiping left on the month shows the next one, swiping right the previous one; the month follows the finger.
- It stops at the current month, as the right arrow does.
- The arrows stay, for TalkBack and anyone who doesn't swipe.
- Swiping changes only the month shown: it picks no day and keeps the days already chosen in a custom range.
