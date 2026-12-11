package dev.tomislavmiksik.peak.core.domain.repository

import dev.tomislavmiksik.peak.core.domain.model.ButtonUndo
import dev.tomislavmiksik.peak.core.domain.model.Macro
import dev.tomislavmiksik.peak.core.domain.model.NutritionDay
import kotlinx.coroutines.flow.Flow

/** Today's blocks on Nutrition today and Home (TOM-100). Logs are kept as grams. */
interface NutritionRepository {

    /**
     * Today, moving to the new date at local midnight. The first read of a date stores its target
     * from the week's plan, so later regimen changes leave it alone.
     */
    val today: Flow<NutritionDay>

    /**
     * Adds [blocks] (negative to take back) of [macro] to the date's button entry, never below
     * zero. Returns what Undo needs, or null when nothing changed.
     */
    suspend fun adjustButtons(date: java.time.LocalDate, macro: Macro, blocks: Double): ButtonUndo?

    /** Puts the button entry back as it was before a change. */
    suspend fun undo(undo: ButtonUndo)

    /** Switches the date's day type, with that type's targets and the current block sizes. */
    suspend fun setDayType(date: java.time.LocalDate, dayTypeId: String)
}
