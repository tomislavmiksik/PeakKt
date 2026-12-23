package dev.tomislavmiksik.peak.core.domain.repository

import dev.tomislavmiksik.peak.core.domain.model.ButtonUndo
import dev.tomislavmiksik.peak.core.domain.model.FoodItem
import dev.tomislavmiksik.peak.core.domain.model.FoodLogUndo
import dev.tomislavmiksik.peak.core.domain.model.Macro
import dev.tomislavmiksik.peak.core.domain.model.Meal
import dev.tomislavmiksik.peak.core.domain.model.MealLogUndo
import dev.tomislavmiksik.peak.core.domain.model.NutritionDay
import kotlinx.coroutines.flow.Flow

/** Today's blocks on Nutrition today and Home (TOM-100). Logs are kept as grams. */
interface NutritionRepository {

    /**
     * Today, moving to the new date at local midnight. The first read of a date stores its target
     * from the week's plan, so later regimen changes leave it alone.
     */
    val today: Flow<NutritionDay>

    /**
     * The [date]'s day (TOM-152). Today stores its target on the first read, as [today] does; a past
     * date without a stored target shows the week's plan's target and stores nothing until
     * something is logged on it or its day type is switched.
     */
    fun day(date: java.time.LocalDate): Flow<NutritionDay>

    /** The dates with anything logged (foods or the buttons' blocks), for Nutrition's calendar. */
    val loggedDates: Flow<Set<java.time.LocalDate>>

    /** The kcal logged on each date from [from] to [to]; dates without an entry are left out (TOM-157). */
    suspend fun loggedKcal(from: java.time.LocalDate, to: java.time.LocalDate): Map<java.time.LocalDate, Double>

    /**
     * Adds [blocks] (negative to take back) of [macro] to the date's button entry, never below
     * zero. Returns what Undo needs, or null when nothing changed. A date without a stored target
     * first stores the plan's.
     */
    suspend fun adjustButtons(date: java.time.LocalDate, macro: Macro, blocks: Double): ButtonUndo?

    /** Puts the button entry back as it was before a change. */
    suspend fun undo(undo: ButtonUndo)

    /** Switches the date's day type, with that type's targets and the current block sizes. */
    suspend fun setDayType(date: java.time.LocalDate, dayTypeId: String)

    /**
     * Logs [grams] of [food] on [date] with its kcal and macro grams (TOM-116). A catalogue food is
     * first copied into Peak's own database, so the log keeps it whatever the catalogue does. A date
     * without a stored target first stores the plan's.
     */
    suspend fun addFood(date: java.time.LocalDate, food: FoodItem, grams: Double): FoodLogUndo

    /** Removes a logged food; returns what Undo needs, or null when it was already gone. */
    suspend fun removeFood(entryId: Long): FoodLogUndo?

    /** Takes back an added food. */
    suspend fun undoAddFood(undo: FoodLogUndo)

    /** Brings back a removed food with the same values. */
    suspend fun restoreFood(undo: FoodLogUndo)

    /**
     * Logs each of [meal]'s foods on [date] with the grams, kcal and macros the meal keeps (TOM-117),
     * all or none. Returns what Undo needs, or null for a meal without foods. A date without a stored
     * target first stores the plan's.
     */
    suspend fun logMeal(date: java.time.LocalDate, meal: Meal): MealLogUndo?

    /** Takes back exactly the entries [undo]'s log added; one removed since is skipped. */
    suspend fun undoLogMeal(undo: MealLogUndo)

    /**
     * Saves a Peak food log import (TOM-151) in one transaction: per day, first deletes the day's
     * entries when [plan] replaces them, then logs each row whose food is in [foodIds] (Peak's food
     * ID by name) with the row's grams, kcal and macros, and adds the other rows up into the day's
     * one quick add. A date without a stored target first stores the plan's. Throws when Room fails.
     */
    suspend fun importFoodLog(
        plan: dev.tomislavmiksik.peak.core.domain.model.FoodLogImportPlan,
        foodIds: Map<String, Long>,
    )
}
