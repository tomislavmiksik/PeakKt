package dev.tomislavmiksik.peak.core.data.nutrition

import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.WeightTrend
import dev.tomislavmiksik.peak.core.domain.energy.MaintenanceHistory
import dev.tomislavmiksik.peak.core.domain.energy.MaintenanceMeter
import dev.tomislavmiksik.peak.core.domain.repository.MeasurementRepository
import dev.tomislavmiksik.peak.core.domain.repository.NutritionRepository
import dev.tomislavmiksik.peak.core.domain.repository.RegimenRepository
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/** Reads the days maintenance is measured from (TOM-157), up to yesterday. Throws when Room fails. */
class MaintenanceHistoryReader @Inject constructor(
    private val nutritionRepository: NutritionRepository,
    private val measurementRepository: MeasurementRepository,
    private val regimenRepository: RegimenRepository,
    private val clock: Clock,
) {
    suspend fun read(): MaintenanceHistory {
        val today = LocalDate.now(clock)
        val from = today.minusDays(MaintenanceMeter.HISTORY_DAYS)
        val yesterday = today.minusDays(1)
        val measurements = measurementRepository.measurementsBetween(from, yesterday)
        return MaintenanceHistory(
            today = today,
            kcalByDay = nutritionRepository.loggedKcal(from, yesterday),
            weightKgByDay = WeightTrend.dailyValues(measurements, MeasurementType.WEIGHT),
            targetsChangedOn = regimenRepository.targetsChangedOn.first(),
        )
    }
}
