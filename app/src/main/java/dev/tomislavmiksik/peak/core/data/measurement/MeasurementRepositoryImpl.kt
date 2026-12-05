package dev.tomislavmiksik.peak.core.data.measurement

import dev.tomislavmiksik.peak.core.data.local.dao.MeasurementDao
import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.repository.MeasurementRepository
import javax.inject.Inject

class MeasurementRepositoryImpl @Inject constructor(
    private val measurementDao: MeasurementDao,
) : MeasurementRepository {
    override suspend fun getMeasurementData(type: MeasurementType): List<Measurement> {
        return measurementDao.getByTypeSync(type)
    }
}
