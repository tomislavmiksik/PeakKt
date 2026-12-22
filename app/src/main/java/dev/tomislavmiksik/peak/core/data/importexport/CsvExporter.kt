package dev.tomislavmiksik.peak.core.data.importexport

import android.content.Context
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.tomislavmiksik.peak.core.data.local.dao.BlockLogDao
import dev.tomislavmiksik.peak.core.data.local.dao.MeasurementDao
import dev.tomislavmiksik.peak.core.di.IoDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/** Writes Peak's export files and hands back what the share menu needs (TOM-151). */
interface CsvExporter {
    /**
     * Writes one file per kind in [kinds], named for today, and returns their `content://` URIs
     * in [PeakExportKind] order. Throws when a file can't be written.
     */
    suspend fun export(kinds: Set<PeakExportKind>): List<String>
}

/**
 * Writes to `cacheDir/export/`, emptied first so only this export's files are there, and shares
 * them through the app's FileProvider (`${applicationId}.export`, `res/xml/export_paths.xml`).
 */
class FileCsvExporter @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val measurementDao: MeasurementDao,
    private val blockLogDao: BlockLogDao,
    private val clock: Clock,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : CsvExporter {

    override suspend fun export(kinds: Set<PeakExportKind>): List<String> = withContext(ioDispatcher) {
        val folder = File(context.cacheDir, FOLDER)
        folder.deleteRecursively()
        check(folder.mkdirs()) { "Couldn't make $folder" }
        val today = LocalDate.now(clock)
        PeakExportKind.entries.filter { it in kinds }.map { kind ->
            val text = when (kind) {
                PeakExportKind.MEASUREMENTS -> PeakCsvWriter.measurements(measurementDao.getAllSync())
                PeakExportKind.FOOD_LOG -> PeakCsvWriter.foodLog(blockLogDao.getAllWithFood(), clock.zone)
            }
            val file = File(folder, kind.fileName(today))
            file.writeText(text, Charsets.UTF_8)
            FileProvider.getUriForFile(context, "${context.packageName}$AUTHORITY_SUFFIX", file).toString()
        }
    }

    private companion object {
        const val FOLDER = "export"
        const val AUTHORITY_SUFFIX = ".export"
    }
}
