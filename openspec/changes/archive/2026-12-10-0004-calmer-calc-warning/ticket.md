# Ticket

Source: https://linear.app/tomislav/issue/TOM-120/ui-calmer-colours-for-the-calculators-unusual-numbers-warning

**UI: calmer colours for the calculator's "unusual numbers" warning**

The block calculator's warning ("These numbers are unusual. Check them before you save; you can still go on.") uses Material's error colours: a pink box with red text. That is louder than the rest of the app, and the numbers aren't an error: the person can still save.

Show it as a neutral notice instead: a grey box (`surfaceVariant`), the normal text colour, and a small info icon. It should match the suggestion card around it.

- [ ] Warning uses neutral colours from the theme, light and dark
- [ ] Previews for the calculator with the warning, light and dark
- [ ] `calculator-warning` flow still passes

Wider rule: keep Peak's colours muted. Use the `error` colours only for real errors.
