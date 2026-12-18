package dev.tomislavmiksik.peak.core.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.tomislavmiksik.peak.BuildConfig
import dev.tomislavmiksik.peak.core.domain.model.AppVersion

/** The build's version, injected so Profile's About card and feedback email can be tested. */
@Module
@InstallIn(SingletonComponent::class)
object AppInfoModule {
    @Provides
    fun provideAppVersion(): AppVersion = AppVersion(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE)
}
