# Ticket

Source: https://linear.app/tomislav/issue/TOM-136 (written by the agent from Tomislav's request in chat, 2026-12-18: "We're gonna have to create the converters now because I think it's a good place to start with both KG to LB and any metric to imperial and vice versa. Converter should be done now.")

## Units: metric and imperial converters, and the stored Units setting

Peak stores and shows everything in metric (kg, cm, km). Profile's Units dialog (canvas page "Profile", Units dialog) offers Metric (kg, cm, km) and Imperial (lb, in, mi). Build the converters and the setting first, so Profile (TOM-114) only adds the dialog.

### Scope

- [ ] Converters both ways: kg ↔ lb, cm ↔ in (and feet + inches for height), km ↔ mi. Data stays stored in metric; only what's shown and typed changes.
- [ ] Rounding rules per value (weight to 0.1, height to whole cm or in, distance to 0.1), with unit tests, including round trips that don't drift (94.1 kg → lb → kg is still 94.1).
- [ ] One stored Units choice, Metric by default, readable as a flow.
- [ ] Everywhere the app shows a weight, height or distance today uses it: Home's weight card, the climb card's distance, Stats.
- [ ] Number input that takes the chosen unit and saves metric, ready for the edit sheets.

### Not in scope

- The Units dialog itself (TOM-114).
- Energy (kcal vs kJ) and food grams vs ounces.
