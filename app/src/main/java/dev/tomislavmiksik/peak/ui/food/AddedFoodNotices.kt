package dev.tomislavmiksik.peak.ui.food

import dev.tomislavmiksik.peak.core.domain.model.FoodLogUndo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Hands a food added on Add food to Nutrition today, which shows "Added: …" with Undo once it is
 * back on screen (TOM-116). Only set when Add food was opened from Nutrition today.
 */
@Singleton
class AddedFoodNotices @Inject constructor() {
    private val mutablePending = MutableStateFlow<FoodLogUndo?>(null)
    val pending: StateFlow<FoodLogUndo?> = mutablePending.asStateFlow()

    fun post(undo: FoodLogUndo) {
        mutablePending.value = undo
    }

    /** Marks [undo] as shown, unless a newer one arrived meanwhile. */
    fun consume(undo: FoodLogUndo) {
        mutablePending.compareAndSet(undo, null)
    }
}
