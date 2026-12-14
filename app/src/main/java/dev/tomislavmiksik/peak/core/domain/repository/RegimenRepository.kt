package dev.tomislavmiksik.peak.core.domain.repository

import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.DayTargets
import kotlinx.coroutines.flow.Flow
import java.time.DayOfWeek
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

    /** Saves the block sizes and replaces the given day types' targets, together. */
    suspend fun save(blockSizes: BlockSizes, targets: List<DayTargets>)

    /** Saves the block sizes; today's target takes them, past days keep theirs. */
    suspend fun saveBlockSizes(blockSizes: BlockSizes)

    /**
     * Saves one day type's targets and name, from today. A new one (an id not stored yet) is listed
     * after the others.
     */
    suspend fun saveDayType(targets: DayTargets)

    /** Deletes a custom day type: its weekdays and today, if it uses it, move to Rest. */
    suspend fun deleteDayType(dayTypeId: String)

    /** Stores the weekdays' day types. */
    suspend fun saveSchedule(schedule: Map<DayOfWeek, String>)

    suspend fun setLastMealTime(time: LocalTime?)
}
