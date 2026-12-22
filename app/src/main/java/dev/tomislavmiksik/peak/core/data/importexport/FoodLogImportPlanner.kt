package dev.tomislavmiksik.peak.core.data.importexport

import dev.tomislavmiksik.peak.core.domain.model.ExistingChoice
import dev.tomislavmiksik.peak.core.domain.model.FoodLogFile
import dev.tomislavmiksik.peak.core.domain.model.FoodLogImportPlan
import java.time.LocalDate

/**
 * What importing a Peak food log does (TOM-151): a day Peak has any entry on is skipped whole with
 * Keep Peak's, or has its entries replaced with Overwrite with the file's; other days are saved.
 */
object FoodLogImportPlanner {

    fun plan(file: FoodLogFile, loggedDates: Set<LocalDate>, choice: ExistingChoice): FoodLogImportPlan {
        val existing = file.days.keys.filter { it in loggedDates }
        val keep = choice == ExistingChoice.KEEP_PEAK
        val days = file.days.filterKeys { !keep || it !in loggedDates }.toSortedMap()
        return FoodLogImportPlan(
            days = days,
            replace = !keep,
            existingDays = existing.size,
            skippedDays = if (keep) existing.size else 0,
        )
    }
}
