package dev.tomislavmiksik.peak.core.data.importexport

import dev.tomislavmiksik.peak.core.di.IoDispatcher
import dev.tomislavmiksik.peak.core.domain.model.HevyReadResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/** A picked file, read and parsed as Hevy's measurements export (TOM-150). */
data class HevyRead(val fileName: String?, val result: HevyReadResult)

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
}
