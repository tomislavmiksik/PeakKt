package dev.tomislavmiksik.peak.core.domain.repository

import dev.tomislavmiksik.peak.core.domain.model.DayRange
import dev.tomislavmiksik.peak.core.domain.model.DetailAccess
import dev.tomislavmiksik.peak.core.domain.model.HealthMetric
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
}
