# Ticket

Source: Linear [TOM-163](https://linear.app/tomislav/issue/TOM-163) "Sex: add Other in onboarding and Edit
profile", as handed over by the lead.

Tomislav, 2026-12-24: "when we select gender we must accommodate other because of other people".

Today: About you (onboarding) and Edit profile offer only Male and Female. `Gender.OTHER` exists in the
stored data, but no screen offers it, and `AboutYouInputs.profile` returns null for it, so a person couldn't
go on.

Wanted: a third choice, Other, in both places, which leads through onboarding, Goal and pace and Recalculate
like the other two.

Calorie estimate: Mifflin-St Jeor only has a constant for men (+5) and women (-161). For Other use the middle,
-78, so the estimate at rest is at most 83 kcal from either one, and say so plainly under "Why this number?".
With body fat filled in, the formula used (Cunningham) doesn't use sex at all, so then the text must not
mention the middle value. The measured maintenance (TOM-157) corrects the number later.

Done when:

- Other can be picked, is saved, and shows as picked when either screen opens again.
- The daily target is worked out for Other, and "Why this number?" explains the middle value.
- English and Croatian texts, unit tests and flows.
