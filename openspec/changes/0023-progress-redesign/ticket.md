# Ticket

Source: asked in chat by Tomislav, 2026-12-20, after using change 0017's Progress on his Pixel.
It refines TOM-104 (no new Linear ticket: "I wouldn't create new tickets. It doesn't make sense
because it's just refinement of the current process.").

> Yeah, I'm not a fan of the progress part. The way how it's displayed and how the graph
> behaves, it's bare bones. It is ugly. I'm not a huge fan. We need to rework that completely.

> Also, I think we need to add a little bit more color into the app. I think it would help
> differentiate the abundance of text that we have.

> Nutrition and progress, both. They both need to be changed. Yeah, muted colors, okay, but we
> can use muted colors, uh, with different, uh, red, green, white, whatever. Those are just
> examples, but we have used them in the onboarding step with the Health Connect part. Like, we
> can use those types of colors. They are not jarring. They are not jumping out. They are not
> high contrast. They are normal. Let's say shade, and let's say the colors like we have in the
> whole Health Connect onboarding part.

> Also, we need an option to add the previous weeks, days, anything, measurements. [...] a date
> that we can switch left, right, and clicking on the date opens up a calendar of all the day of
> the current month. [handled by a later change; this one leaves room for it]

Scope agreed with the main session (2026-12-20): a real chart (a smoothed 7-day-average trend
over faint daily weigh-ins, axes with dates and kg, ranges 1M, 3M, 1Y and All, tap or drag to
read a day, the goal as a dashed line, an empty state), a weight card with the current value,
the change over the range, a trend per week and the distance to goal, a measurements card with
each body part's latest value, change and a small trend line, TalkBack text for the chart, and
PeakTheme tokens for soft tinted data colours that later changes reuse. Screenshot of the
current screen: the chart is dots joined by lines with gaps, no axes, no dates and no values,
and the card is mostly empty space.
