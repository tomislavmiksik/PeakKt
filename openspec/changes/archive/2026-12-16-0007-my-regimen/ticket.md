# Ticket

Source: two Linear tickets, built together in one change (decided by Tomislav in chat,
2026-12-14): https://linear.app/tomislav/issue/TOM-118 and https://linear.app/tomislav/issue/TOM-105

## TOM-118 UI: My regimen (block size, day types, schedule, eating window)

UI for TOM-105. Design: canvas pages "Nutrition" (My regimen), "Nutrition · features" (the four
My regimen boards) and "States and dialogs" (Delete day type dialog).

## Sections

* **Block size:** grams per protein, carb and fat block, with the "changes apply from today" note.
* **Day types:** Training, Rest, Refeed with kcal and block chips; + New day type.
* **Weekly schedule:** Mon–Sun cycling T/R, plus "Confirm from Health Connect" switch (TOM-101).
* **Eating window:** last meal time and reminder switch.
* **Calculate blocks from calories** → block calculator.

## Dialog

Delete day type: days using it switch to Rest, past days keep their goal, can't be undone. Cancel / Delete.

Edit day type sheet is a design gap; stub it.

## TOM-105 Regimen settings: custom blocks, day types and calculator

> [!IMPORTANT]
> **Nothing hardcoded, not even in the MVP.** Block size, targets, day types, weekly schedule and eating window are configurable from day one and stored in the database. The values 7/5/2, 6/4/3, Mon/Tue/Thu/Fri and 17:30 are only the onboarding seed. States and dialogs: the *States and dialogs* section of the Peak design system.

Not everyone is on the same regimen, so everything hardcoded in the MVP has to be configurable.

**1. Block size**

* Grams per block for P / C / F. Default is 25 / 30 / 10.
* Example: someone working with 20 g protein portions sets P = 20.

**2. Day types**

* The user adds their own types (Training, Rest, Refeed, Low carb…) and gives each a block target.
* Weekly schedule: day of week → day type. Default is Mon/Tue/Thu/Fri = Training, the rest Rest.
* Manual override for a single day.

**3. Calculator (onboarding or settings)**

> Calorie target now comes from TOM-121 (Mifflin–St Jeor / Katch–McArdle × activity ± pace). The calculator is reused from Profile and My regimen in TOM-125.

* Input: target kcal per day type, protein (g/kg or %), body weight (latest from Health Connect).
* Output: suggested blocks per day type, rounded to 0.5, showing how many kcal that actually comes to.
* The user can edit the suggestion by hand.

**4. History**

- Changing the regimen must not rewrite past days. Logs are in grams (TOM-98), and the target is stored per day: a snapshot of the `DayType` target on that date.
- [ ] Settings screen: block size
- [ ] CRUD for day types and weekly schedule
- [ ] kcal/macros → blocks calculator, with unit tests
- [ ] Per-day target snapshot
