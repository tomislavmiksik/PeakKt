package dev.tomislavmiksik.peak.ui.calculator

import androidx.lifecycle.SavedStateHandle
import dev.tomislavmiksik.peak.core.domain.BlockCalculator
import dev.tomislavmiksik.peak.core.domain.BlockChange
import dev.tomislavmiksik.peak.core.domain.model.BuiltInDayType
import dev.tomislavmiksik.peak.ui.onboarding.BlockCounts
import dev.tomislavmiksik.peak.ui.onboarding.DayInputs
import dev.tomislavmiksik.peak.ui.onboarding.OnboardingState
import kotlinx.serialization.Serializable

/**
 * The block calculator, opened again after onboarding (TOM-125); it returns to the screen under it.
 * From the weight advice it carries the suggested blocks themselves: [trendDay] is a
 * `BuiltInDayType` id and [trendKcal] the new blocks' calories. From My regimen it carries nothing.
 */
@Serializable
data class CalculatorRoute(
    val trendDay: String? = null,
    val trendProtein: Int = 0,
    val trendCarbs: Int = 0,
    val trendFat: Int = 0,
    val trendKcal: Int = 0,
) {
    companion object {
        fun fromTrend(change: BlockChange) = CalculatorRoute(
            trendDay = change.dayType.id,
            trendProtein = change.result.proteinBlocks,
            trendCarbs = change.result.carbBlocks,
            trendFat = change.result.fatBlocks,
            trendKcal = with(change.result) {
                BlockCalculator.totalKcal(proteinBlocks, carbBlocks, fatBlocks, change.blockSizes)
            },
        )

        /** How the calculator starts for the route in [handle], which navigation fills by field name. */
        internal fun startOf(handle: SavedStateHandle): CalculatorStart {
            val day = trendDayOf(handle) ?: return CalculatorStart()
            val counts = BlockCounts(
                protein = handle["trendProtein"] ?: 0,
                carbs = handle["trendCarbs"] ?: 0,
                fat = handle["trendFat"] ?: 0,
            )
            return CalculatorStart(
                selectedDay = day,
                edited = mapOf(day to DayInputs(kcal = (handle["trendKcal"] ?: 0).toString(), counts = counts)),
                trendDay = day,
            )
        }

        internal fun trendDayOf(handle: SavedStateHandle): BuiltInDayType? =
            BuiltInDayType.entries.firstOrNull { it.id == handle.get<String>("trendDay") }
    }
}

/** The day type shown first and the inputs that aren't the saved blocks. */
internal data class CalculatorStart(
    val selectedDay: BuiltInDayType = BuiltInDayType.Training,
    val edited: Map<BuiltInDayType, DayInputs> = emptyMap(),
    val trendDay: BuiltInDayType? = null,
)

/**
 * What the person typed, kept in the [SavedStateHandle] so it survives Android stopping the app in
 * the background. Day types nobody changed are read from the regimen again.
 */
internal object CalculatorSavedState {
    private const val SELECTED_DAY = "calculator.selectedDay"
    private const val KCAL = "calculator.kcal."
    private const val COUNTS = "calculator.counts."

    fun save(steps: OnboardingState, handle: SavedStateHandle) {
        handle[SELECTED_DAY] = steps.selectedDay.name
        steps.inputs.forEach { (day, inputs) ->
            val edited = inputs.takeUnless { it.isCurrent }
            handle[KCAL + day.id] = edited?.kcal
            handle[COUNTS + day.id] = edited?.counts?.let { intArrayOf(it.protein, it.carbs, it.fat) }
        }
    }

    /** What was kept, or null when the calculator was just opened. */
    fun restore(handle: SavedStateHandle): CalculatorStart? {
        val selectedDay = handle.get<String>(SELECTED_DAY)?.let(BuiltInDayType::valueOf) ?: return null
        val edited = BuiltInDayType.entries.mapNotNull { day ->
            val kcal = handle.get<String>(KCAL + day.id) ?: return@mapNotNull null
            val counts = handle.get<IntArray>(COUNTS + day.id)?.let { (protein, carbs, fat) ->
                BlockCounts(protein, carbs, fat)
            }
            day to DayInputs(kcal, counts)
        }
        return CalculatorStart(selectedDay, edited.toMap(), CalculatorRoute.trendDayOf(handle))
    }
}
