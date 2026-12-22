package dev.tomislavmiksik.peak.core.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.tomislavmiksik.peak.core.data.importexport.ContentDocumentReader
import dev.tomislavmiksik.peak.core.data.importexport.CsvExporter
import dev.tomislavmiksik.peak.core.data.importexport.FileCsvExporter
import dev.tomislavmiksik.peak.core.data.importexport.DocumentReader

/** Reading picked files for the Hevy import (TOM-150). */
@Module
@InstallIn(SingletonComponent::class)
abstract class ImportExportModule {
    @Binds
    abstract fun bindDocumentReader(impl: ContentDocumentReader): DocumentReader

    @Binds
    abstract fun bindCsvExporter(impl: FileCsvExporter): CsvExporter
}
