package dev.tomislavmiksik.peak

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import dev.tomislavmiksik.peak.core.data.sync.HealthSyncWorker
import javax.inject.Inject

@HiltAndroidApp
class PeakApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    /** WorkManager builds Peak's workers through Hilt; its default initializer is removed in the manifest. */
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        HealthSyncWorker.schedule(this)
    }
}
