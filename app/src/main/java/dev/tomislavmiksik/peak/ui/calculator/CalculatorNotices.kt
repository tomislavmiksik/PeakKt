package dev.tomislavmiksik.peak.ui.calculator

import dev.tomislavmiksik.peak.core.domain.model.TargetsUndo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Blocks saved from the calculator. [undo] is null when there were none before; [inGrams] words it as targets. */
data class SavedBlocks(val undo: TargetsUndo?, val inGrams: Boolean)

/**
 * Hands the blocks saved in the calculator to the screen it returns to, which says so and offers
 * Undo (TOM-125).
 */
@Singleton
class CalculatorNotices @Inject constructor() {
    private val mutablePending = MutableStateFlow<SavedBlocks?>(null)
    val pending: StateFlow<SavedBlocks?> = mutablePending.asStateFlow()

    fun post(saved: SavedBlocks) {
        mutablePending.value = saved
    }

    /** Marks [saved] as shown, unless a newer one arrived meanwhile. */
    fun consume(saved: SavedBlocks) {
        mutablePending.compareAndSet(saved, null)
    }
}
