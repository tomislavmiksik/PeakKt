package dev.tomislavmiksik.peak.ui.placeholder

import androidx.annotation.StringRes
import dev.tomislavmiksik.peak.R

/** Screens Home links to that aren't designed yet (TOM-119). */
enum class PlaceholderKind(@StringRes val title: Int) {
    Steps(R.string.placeholder_steps),
    Sleep(R.string.placeholder_sleep),
    HeartRate(R.string.placeholder_heart_rate),
    Energy(R.string.placeholder_energy),
    Weight(R.string.placeholder_weight),
    Nutrition(R.string.placeholder_nutrition),
    AddFood(R.string.placeholder_add_food),
}
