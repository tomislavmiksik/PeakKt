# Ticket

Source: https://linear.app/tomislav/issue/TOM-157 (TOM-157, copied 2026-12-23)

# Adaptive maintenance estimate from logged food and trend weight

Peak's maintenance calories come from a formula. Once there is logged food and weigh-ins, measure
maintenance from them:

- Maintenance ≈ average logged kcal − (change in trend weight × 7,700) ÷ days, using the smoothed
  trend weight, not single weigh-ins.
- Ignore the first 1–2 weeks of a new target (water and glycogen swings).
- Only count windows with at least 80% of days logged. Show the estimate after 14 days; it gets
  reliable around 28 days.
- Blend it with the formula: mostly formula at first, mostly measured after 4 weeks. "Why this
  number?" says which one is in use.
- The suggested change goes through the calculator (TOM-125). Nothing changes without Save.
- Burned calories from Health Connect are NOT used for targets.
- Unit tests: stable weight, losing, gaps in logging.

Design (from the lead): no board. A line of text in "Why this number?" saying whether the number
comes from the formula or is measured. No new card or screen.
