# Ticket

Source: https://linear.app/tomislav/issue/TOM-121/calorie-engine-energy-needs-and-goal-calories-mifflin-st-jeor-ten-haaf
(TOM-121, read 2026-12-19). With Decision 1's recommendation, this change also carries the
three onboarding tickets that feed the engine: TOM-122, TOM-123 and TOM-124, quoted below
it. Related, not carried: TOM-125 (reusable calculator in Profile and My regimen) and TOM-102
(weekly average and calorie recommendation).

**Calorie engine: energy needs and goal calories (Mifflin–St Jeor / Ten Haaf / Cunningham, activity, pace)**

One pure, tested Kotlin module that turns "About you" and "Your goal" into a daily calorie target. Onboarding, Profile and My regimen all call it. No numbers hardcoded in UI code.

Design: canvas page "Onboarding · flows", rows "Step 2 of 4 · About you" and "Step 3 of 4 · Your goal" (the "Why this number?" sheet shows the same steps).

## Formulas

1. **Energy at rest (RMR)**: pick the equation by who the person is.
   * Default (Mostly sitting, On my feet): **Mifflin–St Jeor (1990)**. Men: 10 × kg + 6.25 × cm − 5 × age + 5. Women: same, − 161.
   * Training 3–5× a week or Very active: **Ten Haaf & Weijs (2014), weight-based**. REE (kJ) = 49.940 × kg + 2459.053 × height (m) − 34.014 × age + 799.257 × (male = 1) + 122.502; divide by 4.184 for kcal. Most accurate in the 2023 Sports Medicine meta-analysis of athletes. Mifflin underestimates trained people.
   * With body fat %: **Cunningham (1980)**, 500 + 22 × fat-free mass (kg), the best-validated lean-mass equation for active people. (Replaces Katch–McArdle, which is nearly the same formula.)
   * Measured RMR (lab test, indirect calorimetry): optional override. If entered, use it instead of any equation.
   * Why Mifflin–St Jeor: the ADA systematic review (Frankenfield 2005) found it the most reliable of the common equations for healthy non-obese and obese adults. It is still an estimate, roughly ±10% for most people.
2. **Activity multiplier** (conventional PAL factors)
   * Mostly sitting 1.2 · On my feet 1.375 · Training 3–5× a week 1.55 · Very active 1.725.
3. **Goal**
   * Maintain: 0.
   * Lose: Gentle −275, Standard −550 kcal a day.
   * Gain: Gentle +275, Standard +550 kcal a day.
   * Round the result to 10 kcal.
4. **Safety floor**
   * Never suggest less than the estimated RMR. If the goal would go below it, cap at RMR and show the neutral notice (TOM-120 style). Never use red for this.

## The "0.5 kg a week" copy is a first estimate

The 7,700 kcal per kg rule ("3,500 kcal per pound") overestimates loss over time, because energy use drops as weight drops (Hall et al., Lancet 2011). So the copy says "about", and the target is re-checked against the weekly weight trend after 2–3 weeks (TOM-102).

## Done when

- [ ] `EnergyCalculator` (pure Kotlin, no Android) with unit tests for every equation, all 4 activity levels and all 5 goal/pace combinations.
- [ ] Equation choice tested: sitting/on feet → Mifflin; training/very active → Ten Haaf; body fat given → Cunningham; measured RMR → used as is. The explanation rows name the equation used.
- [ ] Sample case from the design passes: male, 25, 186 cm, 94.1 kg, On my feet → RMR 1,984 (shown as 1,980), maintain 2,730, lose Standard 2,180, gain Gentle 3,000.
- [ ] Floor case tested (goal below RMR → capped, flag set).
- [ ] Explanation data (rows for the "Why this number?" sheet) comes from the same function, so the sheet can never disagree with the target.

>>> Agent notes

Inputs: sex, age, heightCm, weightKg, bodyFatPct?, activity, goal, pace. Output: rmr, maintenance, target, formulaUsed, flags (cappedAtRmr), explanationRows. Keep the deltas and factors in one config object so they can move to settings later.

>>>

---

Source: https://linear.app/tomislav/issue/TOM-122 (TOM-122, read 2026-12-19)

**UI: Onboarding step "About you" (sex, age, height, weight, activity, optional body fat)**

New step 2 of 4, between Health Connect and Your goal. Design: canvas page "Onboarding · flows", row "Step 2 of 4 · About you" (5 boards).

## Fields

* **Sex:** two segments, Male / Female. Required.
* **Age:** years. Required. Always typed: Health Connect doesn't store it.
* **Height** (cm) and **Weight** (kg): required. Pre-filled from Health Connect when it has them, with a small "From Health Connect" note under the field.
* **Activity level:** 4 choices, required. Mostly sitting · On my feet · Training 3–5× a week · Very active.
* **Body fat %:** optional, under the "Have a body composition reading?" expander. Pre-filled from Health Connect if present.

## States (all on the canvas)

* Filled from Health Connect.
* Empty: Health Connect not connected. A neutral note says to type values in.
* Invalid value: red outline and a message on that field only. Next is disabled.
* Body fat expanded.
* 130% text: everything still fits and scrolls.

## Rules

* Muted colours. A selected activity card uses `surfaceContainerHigh` plus a 2 dp `primary` outline. No accent fills.
* Error colours only for invalid input.
* Touch targets at least 48 dp. Text in `sp`, so it follows the font size setting.
* Next stays disabled until sex, age, height, weight and activity are valid.
* Validation ranges: age 16–100, height 120–230 cm, weight 35–300 kg, body fat 3–60 %.
* Values are saved to the user profile. ~~Weight entered here is **not** written back to Health Connect (the "New measurement" sheet does that).~~ Changed by Decision 7: a weight typed here is a weigh-in, saved the way the New measurement sheet saves one, so it is written to Health Connect when Peak may write there.

## Done when

- [ ] Screen, ViewModel and validation with unit tests.
- [ ] Health Connect pre-fill reads the latest height, weight and body fat.
- [ ] Compose previews for all 5 states, light and dark.

---

Source: https://linear.app/tomislav/issue/TOM-123 (TOM-123, read 2026-12-19)

**UI: Onboarding step "Your goal" (Lose / Maintain / Gain cards, pace, "Why this number?")**

New step 3 of 4. Design: canvas page "Onboarding · flows", rows "Step 3 of 4 · Your goal · light" and "· dark".

## Layout

* Three large cards stacked vertically: **Lose weight**, **Maintain**, **Gain weight**.
* Tapping a card selects it and expands it with an animation (about 300 ms, standard easing). The other two collapse to one line each, showing their kcal.
* Expanded card shows:
  * the goal's illustration (downhill path, level ridge, uphill climb),
  * the daily target from TOM-121 ("\~2,180 kcal a day"),
  * one line on what it means ("About 0.5 kg a week"),
  * a Gentle / Standard pace choice for Lose and Gain only,
  * a "Why this number?" button.
* **"Why this number?" sheet:** 2–3 sentences on the formula, plus the steps: at rest → × activity → ± pace = target. The rows come from TOM-121's explanation data.
* Continue is disabled until a goal is picked.

## States (all on the canvas, light and dark)

Nothing selected · Lose · Maintain · Gain · "Why this number?" sheet.

## Rules

* Selection uses `surfaceContainerHigh` plus a 2 dp `primary` outline, never an accent fill. Pace chips: outlined, selected = `primary` outline.
* Touch targets at least 48 dp. Text in `sp`; the cards grow with the font size and never clip.
* The illustrations on the canvas are placeholders. Storyset versions come in a separate ticket.
* Saves goal and pace to the user profile.

## Done when

- [ ] Screen and ViewModel; the selected goal survives rotation and process death.
- [ ] Expand and collapse animated with `animateContentSize`. Respects reduce motion.
- [ ] Compose previews for all 5 states in light and dark.

---

Source: https://linear.app/tomislav/issue/TOM-124 (TOM-124, read 2026-12-19)

**Onboarding rework: 4 steps, block calculator pre-filled from the goal**

Rework of the onboarding shipped in TOM-111. Design: canvas page "Onboarding · flows" (the CTA flows board is updated).

## New flow

Welcome → **Health Connect (1 of 4)** → **About you (2 of 4)** → **Your goal (3 of 4)** → **Block calculator (4 of 4)** → Home.

* Allow on the system sheet → About you, pre-filled.
* Don't allow, Later or Health Connect not installed → About you, empty. Home still shows the no-access states.

## Changes to existing screens

* **Health Connect:** progress bar and counter become 4 steps. Connect and Later go to About you.
* **Block calculator:**
  * "Step 4 of 4".
  * New "From your goal" row with the goal, pace and target kcal, plus a **Change** link back to Your goal.
  * Calories field starts at the goal's kcal; blocks are calculated from it. The field then follows the blocks (total × 1.15, rounded to 10). Example: 2,180 → 6 / 6 / 6 = 2,140.
  * Unusual-numbers and error states stay as in TOM-120.
* Back from About you / Your goal goes to the previous step and keeps what was entered.

## Open decision: default block split

Today's default is 30 / 40 / 30 (P / C / F) after the 15% hidden share. At 2,180 kcal that's 150 g protein, at 1,700 kcal only 100 g. A protein-first default would fix it: P blocks = about 2 g per kg body weight ÷ block size, then split the rest between carbs and fat. Decide here, then implement in the shared calculator (see the reusable calculator ticket).

## Done when

- [ ] Navigation graph updated; progress shows 4 steps everywhere.
- [ ] Calculator receives the goal kcal and pre-fills; Change returns to Your goal.
- [ ] Maestro flow: Health Connect → About you → Your goal → calculator → Home, with Allow and with Later.
