package dev.tomislavmiksik.peak.core.domain.repository

import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.DayTargets
import dev.tomislavmiksik.peak.core.domain.model.TargetsUndo
import kotlinx.coroutines.flow.Flow
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/** The person's regimen, kept on the device: block sizes, day types, week schedule, last meal. */
interface RegimenRepository {

    /** The stored block sizes, or [BlockSizes.DEFAULT] until some are saved. */
    val blockSizes: Flow<BlockSizes>

    /** Day types in display order; empty until onboarding or My regimen saves some. */
    val dayTargets: Flow<List<DayTargets>>

    /** Each scheduled weekday's day type id; empty when no schedule is saved. */
    val schedule: Flow<Map<DayOfWeek, String>>

    /** The last meal time, or null until one is set. */
    val lastMealTime: Flow<LocalTime?>

    /**
     * The day the targets of Training or Rest last changed (blocks, calories or block sizes), or null
     * while they are the first ones saved (TOM-125).
     */
    val targetsChangedOn: Flow<LocalDate?>

    /** Saves the block sizes and replaces the given day types' targets, together. */
    suspend fun save(blockSizes: BlockSizes, targets: List<DayTargets>)

    /** Saves the block sizes; today's target takes them, past days keep theirs. */
    suspend fun saveBlockSizes(blockSizes: BlockSizes)

    /**
     * Saves one day type's targets and name, from today. A new one (an id not stored yet) is listed
     * after the others.
     */
    suspend fun saveDayType(targets: DayTargets)

    /**
     * Saves day types' targets together, from today; past days keep theirs. Returns what Undo needs,
     * or null when one of them had no targets before (TOM-125).
     */
    suspend fun saveTargets(targets: List<DayTargets>): TargetsUndo?

    /** Puts back the targets and the date from before [saveTargets]. */
    suspend fun undoTargets(undo: TargetsUndo)

    /** Deletes a custom day type: its weekdays and today, if it uses it, move to Rest. */
    suspend fun deleteDayType(dayTypeId: String)

    /** Stores the weekdays' day types. */
    suspend fun saveSchedule(schedule: Map<DayOfWeek, String>)

    suspend fun setLastMealTime(time: LocalTime?)
}
