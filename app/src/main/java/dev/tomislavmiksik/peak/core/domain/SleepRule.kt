package dev.tomislavmiksik.peak.core.domain

import dev.tomislavmiksik.peak.core.domain.model.Sleep
import dev.tomislavmiksik.peak.core.domain.model.SleepDayReport
import dev.tomislavmiksik.peak.core.domain.model.SleepStage
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime

/**
 * The one rule for which sleep is a day's main one and which are naps (TOM-168). Home and the Sleep screen
 * both use it, so they show the same sleep. The reasons for its limits are in change 0050's `design.md`.
 */
object SleepRule {
    /** A shorter sleep in the daytime is a nap, even when it is the day's only one. */
    val SHORTEST_DAYTIME_MAIN: Duration = Duration.ofHours(3)

    /** Sleeps with less than this between them are one, with a short time awake. */
    val LONGEST_AWAKE: Duration = Duration.ofHours(1)

    private val DAY_FROM = LocalTime.of(6, 0)
    private val DAY_TO = LocalTime.of(22, 0)

    /** The main sleep and the naps that ended on each day. Days without sleep are missing. */
    fun days(recorded: List<Sleep>): Map<LocalDate, SleepDayReport> {
        // Each app's own first: one may split a night that another recorded whole.
        val sleeps = recorded.groupBy { it.source }.values.flatMap { whole(it) }.let(::whole)
        return sleeps.groupBy { it.end.toLocalDate() }.mapValues { (_, ended) ->
            val main = ended.filter(::canBeMain).maxByOrNull { it.asleep }
            SleepDayReport(main, naps = ended.filter { it !== main })
        }
    }

    private fun whole(sleeps: List<Sleep>): List<Sleep> =
        chains(sleeps.filter { it.asleep >= Duration.ofMinutes(1) }) { end, next -> next.start < end.end }
            .map(::fullest)
            .let { once -> chains(once) { end, next -> Duration.between(end.end, next.start) < LONGEST_AWAKE } }
            .map { it.reduce(::join) }

    /** [sleeps] by start, split where the next one doesn't belong to the latest end so far. */
    private fun chains(sleeps: List<Sleep>, belongs: (latest: Sleep, next: Sleep) -> Boolean): List<List<Sleep>> {
        val chains = mutableListOf<MutableList<Sleep>>()
        sleeps.sortedBy { it.start }.forEach { next ->
            val last = chains.lastOrNull()
            if (last != null && belongs(last.maxBy { it.end }, next)) last += next else chains += mutableListOf(next)
        }
        return chains
    }

    /** Of recordings of the same sleep, one with stages unless it misses more than half of the longest. */
    private fun fullest(same: List<Sleep>): Sleep {
        val longest = same.maxBy { it.length }
        return same.filter { it.stages.isNotEmpty() && it.length.multipliedBy(2) >= longest.length }
            .maxByOrNull { it.asleep } ?: longest
    }

    private fun join(first: Sleep, second: Sleep): Sleep {
        val gap = Duration.between(first.end, second.start)
        val stages = (first.stages.keys + second.stages.keys).associateWith {
            (first.stages[it] ?: Duration.ZERO) + (second.stages[it] ?: Duration.ZERO)
        }
        return Sleep(
            start = first.start,
            end = second.end,
            awake = first.awake + gap + second.awake,
            stages = if (stages.isEmpty()) stages else stages + (SleepStage.Awake to first.awake + gap + second.awake),
            source = first.source,
        )
    }

    private fun canBeMain(sleep: Sleep): Boolean {
        val isInDaytime = sleep.start.toLocalDate() == sleep.end.toLocalDate() &&
            sleep.start.toLocalTime() >= DAY_FROM && sleep.end.toLocalTime() <= DAY_TO
        return !isInDaytime || sleep.asleep >= SHORTEST_DAYTIME_MAIN
    }
}
