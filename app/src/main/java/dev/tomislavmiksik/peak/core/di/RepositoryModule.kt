package dev.tomislavmiksik.peak.core.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.tomislavmiksik.peak.core.data.local.dao.MeasurementDao
import dev.tomislavmiksik.peak.core.data.local.dao.RegimenDao
import dev.tomislavmiksik.peak.core.data.local.dao.UserDao
import dev.tomislavmiksik.peak.core.data.measurement.MeasurementRepositoryImpl
import dev.tomislavmiksik.peak.core.data.regimen.RegimenRepositoryImpl
import dev.tomislavmiksik.peak.core.data.user.UserRepositoryImpl
import dev.tomislavmiksik.peak.core.domain.repository.MeasurementRepository
import dev.tomislavmiksik.peak.core.domain.repository.RegimenRepository
import dev.tomislavmiksik.peak.core.domain.repository.UserRepository
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides
    @Singleton
    fun provideMeasurementRepository(measurementDao: MeasurementDao): MeasurementRepository {
        return MeasurementRepositoryImpl(measurementDao)
    }

    @Provides
    @Singleton
    fun provideUserRepository(userDao: UserDao): UserRepository {
        return UserRepositoryImpl(userDao)
    }

    @Provides
    @Singleton
    fun provideRegimenRepository(regimenDao: RegimenDao, clock: Clock): RegimenRepository {
        return RegimenRepositoryImpl(regimenDao, clock)
    }
}
