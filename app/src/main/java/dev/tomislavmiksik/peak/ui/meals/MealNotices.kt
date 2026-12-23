package dev.tomislavmiksik.peak.ui.meals

import dev.tomislavmiksik.peak.core.domain.model.MealItem
import dev.tomislavmiksik.peak.core.domain.model.MealLogUndo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * What saved meals hand to the screen under them (TOM-117), as `AddedFoodNotices` does: a food picked
 * on Add food goes to the meal editor, and a logged meal to Nutrition's "Logged: …" with Undo.
 */
@Singleton
class MealNotices @Inject constructor() {
    private val mutablePicked = MutableStateFlow<MealItem?>(null)
    private val mutableLogged = MutableStateFlow<MealLogUndo?>(null)
    val picked: StateFlow<MealItem?> = mutablePicked.asStateFlow()
    val logged: StateFlow<MealLogUndo?> = mutableLogged.asStateFlow()

    fun postPicked(item: MealItem) {
        mutablePicked.value = item
    }

    fun consumePicked(item: MealItem) {
        mutablePicked.compareAndSet(item, null)
    }

    fun postLogged(undo: MealLogUndo) {
        mutableLogged.value = undo
    }

    fun consumeLogged(undo: MealLogUndo) {
        mutableLogged.compareAndSet(undo, null)
    }
}
