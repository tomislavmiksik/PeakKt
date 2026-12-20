# Ticket

Source: Tomislav's feedback after trying change 0018 (TOM-121) on his phone, 2026-12-20,
relayed by the main session. No new Linear ticket: Tomislav treats it as a refinement of
TOM-121 ("I wouldn't create new tickets. It doesn't make sense because it's just refinement
of the current process").

> Also, these numbers seem absurdly high for me. 2,800 calories a day for my weight to lose
> weight seems too much. I've been used to 1,800 normally. I lived with 1,800 with no issue.
> 2,800 is far too much, and to, like, gain and maintain weight is also far too much.

> My main gripe with the calorie targets is, um, how you've calculated, like, uh... Yeah,
> that's fucking too much. I think, oh, it's rough. I think with the calories, that
> multiplication is kind of weird. I think we shouldn't add any, uh, training calories to the
> total. I'm not sure, honestly.

His case: male, 186 cm, about 94 kg. (Corrected by Tomislav on 2026-12-20: he is 178 cm; 186 cm is the design's sample person.)

The main session's findings and Tomislav's answers, as relayed (he isn't sure about the
details, so the lane takes sensible recommendations):

Causes:
(a) The activity factor counts training: TRAINING ×1.55 and VERY_ACTIVE ×1.725, and athlete
levels also switch to Ten Haaf.
(b) The floor is max(energy at rest, 1200), so his target can never go below about 1,950.
He decided earlier on a plain 1,200 floor.
(c) The fastest loss pace is −550 kcal.

Answers:
1. Activity describes the daily life outside training only, with no training multiplier. For
   example: Mostly sitting ×1.2, On my feet a lot ×1.375, Physical work ×1.5 (the lane's call
   on the exact set and wording; keep it short). Ten Haaf is no longer chosen by "athlete"
   activity. Resting energy: Cunningham when body fat is given, else Mifflin-St Jeor (keep the
   measured option if it exists). Map the stored old values to the new levels; the app isn't
   released, so a simple mapping is enough.
2. The floor is a plain 1,200 kcal.
3. Paces: lose and gain at 0.25, 0.5, 0.75 and 1 kg a week (±275, ±550, ±825, ±1,100 kcal).
   Defaults: lose 0.5, gain 0.25.
4. The person can type their own daily target, which overrides the calculation (still floored
   at 1,200, with the muted note style if lower). Show where it lives: Your goal and/or the
   calculator's "From your goal" row. Keep it simple.
5. With these, his case (sitting, 0.5 kg a week) should land near 1,800. Put that example in a
   unit test.
