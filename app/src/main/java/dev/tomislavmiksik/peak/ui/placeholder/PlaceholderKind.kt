package dev.tomislavmiksik.peak.ui.placeholder

import androidx.annotation.StringRes
import dev.tomislavmiksik.peak.R

/** Screens that aren't built yet (TOM-119, TOM-118). */
enum class PlaceholderKind(@StringRes val title: Int) {
    Steps(R.string.placeholder_steps),
    Sleep(R.string.placeholder_sleep),
    HeartRate(R.string.placeholder_heart_rate),
    Energy(R.string.placeholder_energy),
    Weight(R.string.placeholder_weight),
    AddFood(R.string.placeholder_add_food),

    /** After onboarding's Manual, until TOM-118 builds it. */
    MyRegimen(R.string.placeholder_my_regimen),
}
