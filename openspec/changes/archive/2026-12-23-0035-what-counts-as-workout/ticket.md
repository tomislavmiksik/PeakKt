# Ticket

Source: https://linear.app/tomislav/issue/TOM-130/activity-decide-what-counts-as-a-workout-ignore-auto-detected-short

**Activity: decide what counts as a workout (ignore auto-detected short walks)**

Health Connect fills up with short walking sessions that phones and watches detect on their own (a few minutes walking to the shop, around the office). Peak counts every `ExerciseSessionRecord` as activity, so these drown out real workouts.

## Where it shows today

* **Home, Active tile:** sums the minutes of every session today, short walks included.
* **Home, Recent activity:** lists every session.
* **Later:** Activity's "Cardio this week" (TOM-112) and automatic training-day detection (TOM-101) would count them too.

Steps and distance aren't affected: the walks still count there, which is right.

## Spike first

On Tomislav's phone, list today's and last week's sessions and note for each: the app that wrote it, `exerciseType`, duration, and `metadata.recordingMethod` (automatically recorded, actively recorded or manual entry). That shows which rule separates the noise from real workouts.

## Options to decide

1. **By how it was recorded:** count sessions that were started on purpose (actively recorded) or entered by hand; ignore automatically recorded ones. Clean if the writing apps set `recordingMethod` correctly.
2. **By duration:** ignore sessions shorter than a minimum, for example 10 minutes, with the minimum as a setting.
3. **By type and source:** ignore walking unless it is long or from a chosen app; always count strength, running, cycling and cardio.
4. **A mix:** count actively recorded and manual sessions always, and automatically recorded ones only from the minimum duration up.

Recommended: 4, after the spike confirms the apps set `recordingMethod`. Otherwise 2 and 3.

Also decide:

* Whether short walks still show somewhere, for example greyed in Recent activity, or are hidden.
* Whether the minimum is a setting in Profile or fixed.

## Done when

* One rule, in one place in the data layer, decides what counts as a workout. Home's Active tile and Recent activity use it, and so do TOM-112 and TOM-101.
* Unit tests cover each kind of session: auto-detected short walk, long walk, strength, manual entry.
* Steps and distance are unchanged.

## Comment, Tomislav, 2026-12-22

**Decided (Tomislav, 2026-12-22):** option 4.

* A session the person logged (actively recorded or entered by hand) always counts, whatever its length.
* An automatically recorded session counts only from 20 minutes.

This unblocks TOM-112 and TOM-101.
