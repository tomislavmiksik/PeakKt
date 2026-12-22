package dev.tomislavmiksik.peak.ui.progress

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * A one-shot request for the range Progress shows when it opens next (TOM-150: See it on Progress
 * opens the All range). Progress takes it and clears it; the tab keeps its own state otherwise.
 */
@Singleton
class ProgressRangeRequests @Inject constructor() {
    private val pending = MutableStateFlow<ChartRange?>(null)
    val range: StateFlow<ChartRange?> = pending.asStateFlow()

    fun request(range: ChartRange) {
        pending.value = range
    }

    fun clear() {
        pending.value = null
    }
}
