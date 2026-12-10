# Ticket

Source: https://linear.app/tomislav/issue/TOM-111 (TOM-111, part of TOM-107; design: Peak v1 design canvas)

## UI: Onboarding (welcome, Health Connect, block calculator)

First-launch flow. Design: canvas pages "Core" (Onboarding · Welcome, Onboarding · Health Connect), "Nutrition" (Onboarding · block calculator) and "Onboarding · flows".

## Screens

* **Welcome:** hiker illustration, title, body, page dots, Next and Skip.
* **Health Connect (step 1 of 2):** illustration slot ("connected"), the five permissions with read/write labels, info note, Connect and Later.
* **Block calculator (step 2 of 2):** illustration slot ("healthy options"), training/rest tabs, calories and protein inputs, carbs/fat split slider, suggested blocks per macro, Manual and Save and start.

## Flow

Welcome → Health Connect → system sheet (allow or deny) → Block calculator → Home first day. Later or deny still continue; Home then shows the no-access states. Manual goes to My regimen.

## Done when

* Calculator writes block counts per day type to user settings (no hardcoded targets).
* Denying Health Connect never blocks onboarding.
