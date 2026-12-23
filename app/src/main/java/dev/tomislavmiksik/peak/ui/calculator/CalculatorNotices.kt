package dev.tomislavmiksik.peak.ui.calculator

import dev.tomislavmiksik.peak.core.data.local.entity.User
import dev.tomislavmiksik.peak.core.domain.model.TargetsUndo
import dev.tomislavmiksik.peak.core.domain.model.Units
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** The profile before the calculator saved About you or the goal, for Undo. */
data class ProfileBefore(val user: User, val units: Units)

/** What Undo puts back: the blocks, and [profile] when it was changed too. A typed weight stays a weigh-in. */
data class BlocksUndo(val targets: TargetsUndo, val profile: ProfileBefore? = null)

/** Blocks saved from the calculator. [undo] is null when there were none before; [inGrams] words it as targets. */
data class SavedBlocks(val undo: BlocksUndo?, val inGrams: Boolean)

/** A goal saved from Goal and pace, which Profile follows with the offer to update the blocks. */
data class SavedGoal(val before: ProfileBefore)

/**
 * Hands what was saved in the calculator to the screen it returns to (TOM-125): new blocks, which it
 * confirms with Undo, or a new goal, which may no longer fit the blocks.
 */
@Singleton
class CalculatorNotices @Inject constructor() {
    private val mutablePending = MutableStateFlow<SavedBlocks?>(null)
    val pending: StateFlow<SavedBlocks?> = mutablePending.asStateFlow()

    private val mutableGoal = MutableStateFlow<SavedGoal?>(null)
    val goal: StateFlow<SavedGoal?> = mutableGoal.asStateFlow()

    fun post(saved: SavedBlocks) {
        mutablePending.value = saved
    }

    /** Marks [saved] as shown, unless a newer one arrived meanwhile. */
    fun consume(saved: SavedBlocks) {
        mutablePending.compareAndSet(saved, null)
    }

    fun post(saved: SavedGoal) {
        mutableGoal.value = saved
    }

    fun consume(saved: SavedGoal) {
        mutableGoal.compareAndSet(saved, null)
    }
}
