package dev.tomislavmiksik.peak

import android.app.Application
import android.database.sqlite.SQLiteException
import android.util.Log
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import dev.tomislavmiksik.peak.core.data.food.catalog.FoodCatalogSeeder
import dev.tomislavmiksik.peak.core.data.food.catalog.FoodCatalogUpdater
import dev.tomislavmiksik.peak.core.data.sync.HealthSyncWorker
import dev.tomislavmiksik.peak.core.di.ApplicationScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import java.io.IOException
import javax.inject.Inject

@HiltAndroidApp
class PeakApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject lateinit var foodCatalogSeeder: FoodCatalogSeeder

    @Inject lateinit var foodCatalogUpdater: FoodCatalogUpdater

    @Inject @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    /** WorkManager builds Peak's workers through Hilt; its default initializer is removed in the manifest. */
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        HealthSyncWorker.schedule(this)
        // The food catalogue (TOM-116): filled on the first start or when it is missing or older,
        // then checked against the food list server when the build has one. Add food waits for it.
        applicationScope.launch {
            try {
                foodCatalogSeeder.ensureSeeded()
                foodCatalogUpdater.update()
            } catch (e: IOException) {
                Log.w(TAG, "Couldn't read the food list", e)
            } catch (e: SerializationException) {
                Log.w(TAG, "Couldn't parse the food list", e)
            } catch (e: SQLiteException) {
                Log.w(TAG, "Couldn't fill the food catalogue", e)
            }
        }
    }

    private companion object {
        const val TAG = "PeakApplication"
    }
}
