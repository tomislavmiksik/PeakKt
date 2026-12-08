package dev.tomislavmiksik.peak.core.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.tomislavmiksik.peak.core.data.local.dao.MeasurementDao
import dev.tomislavmiksik.peak.core.data.measurement.MeasurementRepositoryImpl
import dev.tomislavmiksik.peak.core.domain.repository.MeasurementRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides
    @Singleton
    fun provideMeasurementRepository(measurementDao: MeasurementDao): MeasurementRepository {
        return MeasurementRepositoryImpl(measurementDao)
    }
}
