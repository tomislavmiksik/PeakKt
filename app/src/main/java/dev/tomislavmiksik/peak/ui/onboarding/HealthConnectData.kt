package dev.tomislavmiksik.peak.ui.onboarding

import dev.tomislavmiksik.peak.ui.theme.ColorFamily
import dev.tomislavmiksik.peak.ui.theme.DataColors

/** The kinds of data step 1 lists, each drawn in its data colour (TOM-148). */
internal enum class HealthConnectData { Steps, Sleep, HeartRate, Workouts, Body }

/**
 * The badge's colour family: activity for steps and workouts, sleep, heart, and body fat for
 * weight and body fat, and height (`WeightRecord`, `BodyFatRecord` and `HeightRecord`). Never the
 * scheme's error colours: a normal heart rate isn't an error.
 */
internal fun HealthConnectData.family(data: DataColors): ColorFamily = when (this) {
    HealthConnectData.Steps, HealthConnectData.Workouts -> data.activity
    HealthConnectData.Sleep -> data.sleep
    HealthConnectData.HeartRate -> data.heart
    HealthConnectData.Body -> data.bodyFat
}
