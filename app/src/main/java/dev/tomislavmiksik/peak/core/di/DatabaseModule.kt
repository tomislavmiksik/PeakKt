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
            "phoenix_database"
        ).addMigrations(*ALL_MIGRATIONS)
            // Only for version jumps without a migration above; real migrations win (TOM-97).
            .fallbackToDestructiveMigration(dropAllTables = true)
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
    fun provideUserDao(database: PeakDatabase) = database.userDao()

    @Provides
    @Singleton
    fun provideRegimenDao(database: PeakDatabase) = database.regimenDao()
}
