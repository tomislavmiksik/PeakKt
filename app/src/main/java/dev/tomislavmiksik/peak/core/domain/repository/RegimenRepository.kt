package dev.tomislavmiksik.peak.core.domain.repository

import dev.tomislavmiksik.peak.core.domain.model.BlockSizes
import dev.tomislavmiksik.peak.core.domain.model.DayTargets
import kotlinx.coroutines.flow.Flow

/** Block sizes and each day type's block targets, kept on the device. */
interface RegimenRepository {

    /** The stored block sizes, or [BlockSizes.DEFAULT] until some are saved. */
    val blockSizes: Flow<BlockSizes>

    /** Day types in display order; empty until onboarding or My regimen saves some. */
    val dayTargets: Flow<List<DayTargets>>

    /** Saves the block sizes and replaces the given day types' targets, together. */
    suspend fun save(blockSizes: BlockSizes, targets: List<DayTargets>)
}
