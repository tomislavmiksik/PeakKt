package dev.tomislavmiksik.peak.core.domain.repository

import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType

interface MeasurementRepository {
    suspend fun getMeasurementData(type: MeasurementType): List<Measurement>
}
