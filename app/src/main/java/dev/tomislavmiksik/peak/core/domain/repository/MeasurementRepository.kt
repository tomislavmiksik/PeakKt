package dev.tomislavmiksik.peak.core.domain.repository

import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.model.HevyImportPlan
import dev.tomislavmiksik.peak.core.domain.model.HevyImportResult
import dev.tomislavmiksik.peak.core.domain.model.MeasurementSaveResult
import dev.tomislavmiksik.peak.core.domain.model.MeasurementUndo
import dev.tomislavmiksik.peak.core.domain.model.MeasurementValues
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/**
 * Weigh-ins, body fat and body lengths: Peak's own entries and copies of Health Connect's
 * weight and body fat records, in one table (TOM-104, Decision 3).
 */
interface MeasurementRepository {
    /** Every measurement, newest first. */
    val measurements: Flow<List<Measurement>>

    suspend fun getMeasurementData(type: MeasurementType): List<Measurement>

    /**
     * Saves today's [values], replacing Peak's own entries of today of the same types, and
     * writes weight and body fat to Health Connect when Peak may. Throws when Room fails.
     */
    suspend fun saveToday(values: MeasurementValues): MeasurementSaveResult

    /**
     * Saves [values] for [date] (today or earlier), as [saveToday] does for today. An entry for an
     * earlier day gets the current time of day on that date, so Health Connect files it on that
     * day (TOM-104, change 0023). Throws when Room fails.
     */
    suspend fun saveOn(date: LocalDate, values: MeasurementValues): MeasurementSaveResult

    /**
     * Deletes Peak's entry of the body length [type] on [date] and returns what [undo] needs to put
     * it back. Body lengths are only in Peak, so nothing changes in Health Connect. Throws when Room
     * fails.
     */
    suspend fun deleteLength(date: LocalDate, type: MeasurementType): MeasurementUndo

    /** Puts back what [undo] recorded, in Peak and in Health Connect. */
    suspend fun undo(undo: MeasurementUndo)

    /**
     * Reads weight and body fat from Health Connect into Peak and pushes Peak's entries that
     * aren't there yet. Does nothing without access; throws when Health Connect fails.
     */
    suspend fun sync()

    /** Every measurement on the days [from] to [to], from any source. */
    suspend fun measurementsBetween(from: LocalDate, to: LocalDate): List<Measurement>

    /**
     * Applies [plan] in one transaction (TOM-150), then writes Peak's unlinked weight and body fat
     * to Health Connect when Peak may, best effort. Throws when Room fails; nothing is saved then.
     */
    suspend fun importHevy(plan: HevyImportPlan): HevyImportResult
}
