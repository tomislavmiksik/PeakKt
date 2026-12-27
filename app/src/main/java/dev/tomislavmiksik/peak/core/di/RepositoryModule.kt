package dev.tomislavmiksik.peak.core.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.tomislavmiksik.peak.core.data.datastore.PeakPreferencesDataSource
import dev.tomislavmiksik.peak.core.data.licenses.OpenSourceLibraryRepositoryImpl
import dev.tomislavmiksik.peak.core.data.local.PeakDatabase
import dev.tomislavmiksik.peak.core.data.local.RoomTransactor
import dev.tomislavmiksik.peak.core.data.local.Transactor
import dev.tomislavmiksik.peak.core.data.local.dao.RegimenDao
import dev.tomislavmiksik.peak.core.data.local.dao.UserDao
import dev.tomislavmiksik.peak.core.data.local.dao.WeekScheduleDao
import dev.tomislavmiksik.peak.core.data.meals.SavedMealRepositoryImpl
import dev.tomislavmiksik.peak.core.data.measurement.MeasurementRepositoryImpl
import dev.tomislavmiksik.peak.core.data.nutrition.NutritionRepositoryImpl
import dev.tomislavmiksik.peak.core.data.photos.PhotoFiles
import dev.tomislavmiksik.peak.core.data.photos.PrivatePhotoFiles
import dev.tomislavmiksik.peak.core.data.photos.ProgressPhotoRepositoryImpl
import dev.tomislavmiksik.peak.core.data.regimen.RegimenRepositoryImpl
import dev.tomislavmiksik.peak.core.data.user.UserRepositoryImpl
import dev.tomislavmiksik.peak.core.domain.repository.MeasurementRepository
import dev.tomislavmiksik.peak.core.domain.repository.NutritionRepository
import dev.tomislavmiksik.peak.core.domain.repository.OpenSourceLibraryRepository
import dev.tomislavmiksik.peak.core.domain.repository.ProgressPhotoRepository
import dev.tomislavmiksik.peak.core.domain.repository.RegimenRepository
import dev.tomislavmiksik.peak.core.domain.repository.SavedMealRepository
import dev.tomislavmiksik.peak.core.domain.repository.UserRepository
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides
    @Singleton
    fun provideMeasurementRepository(impl: MeasurementRepositoryImpl): MeasurementRepository = impl

    @Provides
    @Singleton
    fun provideUserRepository(
        userDao: UserDao,
        preferences: PeakPreferencesDataSource,
    ): UserRepository {
        return UserRepositoryImpl(userDao, preferences)
    }

    @Provides
    @Singleton
    fun provideRegimenRepository(
        regimenDao: RegimenDao,
        weekScheduleDao: WeekScheduleDao,
        clock: Clock,
    ): RegimenRepository {
        return RegimenRepositoryImpl(regimenDao, weekScheduleDao, clock)
    }

    @Provides
    fun provideTransactor(database: PeakDatabase): Transactor = RoomTransactor(database)

    @Provides
    @Singleton
    fun provideNutritionRepository(impl: NutritionRepositoryImpl): NutritionRepository = impl

    @Provides
    @Singleton
    fun provideSavedMealRepository(impl: SavedMealRepositoryImpl): SavedMealRepository = impl

    @Provides
    @Singleton
    fun provideProgressPhotoRepository(impl: ProgressPhotoRepositoryImpl): ProgressPhotoRepository = impl

    @Provides
    fun provideOpenSourceLibraryRepository(impl: OpenSourceLibraryRepositoryImpl): OpenSourceLibraryRepository = impl

    @Provides
    fun providePhotoFiles(impl: PrivatePhotoFiles): PhotoFiles = impl
}
