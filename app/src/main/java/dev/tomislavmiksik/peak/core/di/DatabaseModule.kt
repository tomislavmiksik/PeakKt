package dev.tomislavmiksik.peak.core.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.tomislavmiksik.peak.core.data.local.ALL_MIGRATIONS
import dev.tomislavmiksik.peak.core.data.local.PeakDatabase
import dev.tomislavmiksik.peak.core.data.local.dao.BarcodeLinkDao
import dev.tomislavmiksik.peak.core.data.local.dao.BlockLogDao
import dev.tomislavmiksik.peak.core.data.local.dao.DailyTargetDao
import dev.tomislavmiksik.peak.core.data.local.dao.FoodDao
import dev.tomislavmiksik.peak.core.data.local.dao.ProgressPhotoDao
import dev.tomislavmiksik.peak.core.data.local.dao.SavedMealDao
import dev.tomislavmiksik.peak.core.data.local.dao.WeekScheduleDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): PeakDatabase {
        return Room.databaseBuilder(
            context,
            PeakDatabase::class.java,
            // Renamed from "phoenix_database" in TOM-97; the old file is no longer read.
            "peak_database"
        ).addMigrations(*ALL_MIGRATIONS)
            .build()
    }

    @Provides
    @Singleton
    fun provideHealthSnapshotDao(database: PeakDatabase) = database.healthSnapshotDao()


    @Provides
    @Singleton
    fun provideMeasurementDao(database: PeakDatabase) = database.measurementDao()

    @Provides
    @Singleton
    fun provideProgressPhotoDao(database: PeakDatabase): ProgressPhotoDao = database.progressPhotoDao()

    @Provides
    @Singleton
    fun provideUserDao(database: PeakDatabase) = database.userDao()

    @Provides
    @Singleton
    fun provideRegimenDao(database: PeakDatabase) = database.regimenDao()

    @Provides
    @Singleton
    fun provideFoodDao(database: PeakDatabase): FoodDao = database.foodDao()

    @Provides
    @Singleton
    fun provideBlockLogDao(database: PeakDatabase): BlockLogDao = database.blockLogDao()

    @Provides
    @Singleton
    fun provideSavedMealDao(database: PeakDatabase): SavedMealDao = database.savedMealDao()

    @Provides
    @Singleton
    fun provideWeekScheduleDao(database: PeakDatabase): WeekScheduleDao = database.weekScheduleDao()

    @Provides
    @Singleton
    fun provideDailyTargetDao(database: PeakDatabase): DailyTargetDao = database.dailyTargetDao()

    @Provides
    fun provideBarcodeLinkDao(database: PeakDatabase): BarcodeLinkDao = database.barcodeLinkDao()
}
