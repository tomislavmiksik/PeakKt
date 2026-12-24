package dev.tomislavmiksik.peak.core.domain.repository

import dev.tomislavmiksik.peak.core.domain.model.DayRange
import dev.tomislavmiksik.peak.core.domain.model.DetailAccess
import dev.tomislavmiksik.peak.core.domain.model.EnergyDayReport
import dev.tomislavmiksik.peak.core.domain.model.EnergyRangeReport
import dev.tomislavmiksik.peak.core.domain.model.HealthMetric
import dev.tomislavmiksik.peak.core.domain.model.HeartDayReport
import dev.tomislavmiksik.peak.core.domain.model.HeartRangeReport
import dev.tomislavmiksik.peak.core.domain.model.SleepDayReport
import dev.tomislavmiksik.peak.core.domain.model.SleepRangeReport
import dev.tomislavmiksik.peak.core.domain.model.StepsDayReport
import dev.tomislavmiksik.peak.core.domain.model.StepsRangeReport
import java.time.LocalDate

/**
 * Days, weeks and months from Health Connect for the detail screens (TOM-155). Totals are Health Connect's
 * own, so what two apps recorded isn't counted twice. Every read throws when it fails.
 */
interface HealthDetailRepository {
    suspend fun access(metric: HealthMetric): DetailAccess

    /** What to ask for when [metric] can't be read, past data included. */
    fun permissions(metric: HealthMetric): Set<String>

    suspend fun stepsOn(day: LocalDate): StepsDayReport

    suspend fun stepsIn(range: DayRange): StepsRangeReport

    suspend fun sleepOn(day: LocalDate): SleepDayReport

    suspend fun sleepIn(range: DayRange): SleepRangeReport

    suspend fun heartRateOn(day: LocalDate): HeartDayReport

    suspend fun heartRateIn(range: DayRange): HeartRangeReport

    suspend fun energyOn(day: LocalDate): EnergyDayReport

    suspend fun energyIn(range: DayRange): EnergyRangeReport

    /**
     * The day of the number Home's tile shows. Sleep and heart rate there are the latest of the last 24
     * hours, so before tonight's data arrives it can be yesterday's.
     */
    suspend fun dayOnHome(metric: HealthMetric): LocalDate
}
