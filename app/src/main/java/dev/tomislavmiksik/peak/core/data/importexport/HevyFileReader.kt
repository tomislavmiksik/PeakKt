package dev.tomislavmiksik.peak.core.data.importexport

import dev.tomislavmiksik.peak.core.di.IoDispatcher
import dev.tomislavmiksik.peak.core.domain.model.HevyReadResult
import dev.tomislavmiksik.peak.core.domain.model.PeakReadResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/** A picked file, read and parsed as Hevy's measurements export (TOM-150). */
data class HevyRead(val fileName: String?, val result: HevyReadResult)

/** A picked file, read and parsed as one of Peak's own exports (TOM-151). */
data class PeakRead(val fileName: String?, val result: PeakReadResult)

/** Reads the picked file and parses it off the main thread. */
class HevyFileReader @Inject constructor(
    private val documents: DocumentReader,
    private val clock: Clock,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    suspend fun read(uri: String): HevyRead {
        val document = documents.read(uri) ?: return HevyRead(null, HevyReadResult.NotHevy)
        val result = withContext(ioDispatcher) {
            HevyMeasurementsParser.parse(document.name, document.text, LocalDate.now(clock))
        }
        return HevyRead(document.name, result)
    }

    suspend fun readPeak(uri: String): PeakRead {
        val document = documents.read(uri) ?: return PeakRead(null, PeakReadResult.NotPeak)
        val result = withContext(ioDispatcher) {
            PeakExportReader.parse(document.name, document.text, LocalDate.now(clock))
        }
        return PeakRead(document.name, result)
    }
}
