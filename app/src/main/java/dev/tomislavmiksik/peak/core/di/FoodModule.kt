package dev.tomislavmiksik.peak.core.di

import android.content.Context
import androidx.room.Room
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.tomislavmiksik.peak.BuildConfig
import dev.tomislavmiksik.peak.core.data.food.FoodRepositoryImpl
import dev.tomislavmiksik.peak.core.data.food.catalog.AndroidFoodCatalogStore
import dev.tomislavmiksik.peak.core.data.food.catalog.CatalogFoodDao
import dev.tomislavmiksik.peak.core.data.food.catalog.FoodCatalogDatabase
import dev.tomislavmiksik.peak.core.data.food.catalog.FoodCatalogStore
import dev.tomislavmiksik.peak.core.data.food.catalog.FoodCatalogUpdater
import dev.tomislavmiksik.peak.core.data.food.catalog.FoodListRemote
import dev.tomislavmiksik.peak.core.data.food.catalog.OkHttpFoodListRemote
import dev.tomislavmiksik.peak.core.domain.repository.FoodRepository
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class FoodModule {

    @Binds
    abstract fun bindFoodCatalogStore(store: AndroidFoodCatalogStore): FoodCatalogStore

    @Binds
    @Singleton
    abstract fun bindFoodRepository(impl: FoodRepositoryImpl): FoodRepository

    companion object {

        @Provides
        @Singleton
        fun provideFoodCatalogDatabase(@ApplicationContext context: Context): FoodCatalogDatabase =
            Room.databaseBuilder(context, FoodCatalogDatabase::class.java, FoodCatalogDatabase.FILE_NAME)
                // Nothing in it is the person's: a new schema is filled again from the food list.
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()

        @Provides
        fun provideCatalogFoodDao(database: FoodCatalogDatabase): CatalogFoodDao = database.catalogFoodDao()

        @Provides
        @Named(FoodCatalogUpdater.FOOD_CATALOG_URL)
        fun provideFoodCatalogUrl(): String = BuildConfig.FOOD_CATALOG_URL

        @Provides
        fun provideFoodListRemote(@Named(FoodCatalogUpdater.FOOD_CATALOG_URL) url: String): FoodListRemote =
            OkHttpFoodListRemote(baseUrl = url, userAgent = "Peak/${BuildConfig.VERSION_NAME} (Android)")
    }
}
