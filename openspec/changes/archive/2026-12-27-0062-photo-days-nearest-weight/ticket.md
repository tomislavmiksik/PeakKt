# Ticket

Source: Linear [TOM-174](https://linear.app/tomislav/issue/TOM-174), agreed with Tomislav on 2026-12-26.

1. Days with only photos
   - A day with only photos has its own row in Measurement history, with the photo mark and no value. Tapping it opens
     the day's photos.
   - When measurements are added for that day afterwards, the day stays one row, now with value and photo mark. Never two
     rows for a day.
   - Deleting the measurements leaves the photo row; deleting the photos as well removes it.
   - The row shows whichever measurement is selected (Waist, Chest, Arms, Thighs); a day with only another measurement's
     value has no value for the selected one. These rows don't count as entries: chart, "first entry" and change over the
     period stay as they are. Weight history keeps listing weigh-ins only.
2. The nearest weight on an opened photo
   - When the photo's day has no weight, "On this day" shows the nearest weigh-in with its date, for example "≈ 94.6 kg"
     with "Approximate, from Dec 22" under it. Tomislav: "make sure to say that it's approx": the word is shown, not only
     the sign, and TalkBack reads it.
   - At most 7 days before or after; none that near: no weight. Equally near: the earlier one. Any weigh-in counts
     (typed, imported, Health Connect). Display only, nothing saved. A day with its own weight is unchanged. Weight stays
     optional with photos.
3. Compare shows the weight change too (Tomislav's screenshot: photos of Apr 25 and Aug 4, Weight and Waist both "–"; his
   weigh-ins were around Apr 24, Apr 27, Jun 8, Jun 10 and Jul 18)
   - Keep the average of the 7 days ending on the photo's day where there is one; otherwise the nearest weigh-in at most 7
     days before or after, and say in words that the change is approximate. Tomislav decided 7 days either way.
   - The same weigh-in behind both photos gives no change.
   - With no weight near a photo, say which photo's day lacks one instead of only "–"; the same for waist, which keeps its
     14 days either way. His case then reads that Aug 4 has no weight near it. If all three tiles make this cramped, the
     text goes below the tiles; check at font size 2.0 and in Croatian.
   - One shared lookup for the nearest entry, used by Compare (weight and waist) and the opened photo.
   - Check weights older than 30 days: without Health Connect's past data permission the sync gets only the last 30 days.
     Only report; no new permission.

The link is the date (AGENTS.md, 2026-12-24): nothing new is stored.
