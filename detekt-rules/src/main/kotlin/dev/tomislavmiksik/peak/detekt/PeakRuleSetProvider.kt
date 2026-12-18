package dev.tomislavmiksik.peak.detekt

import io.gitlab.arturbosch.detekt.api.Config
import io.gitlab.arturbosch.detekt.api.RuleSet
import io.gitlab.arturbosch.detekt.api.RuleSetProvider

/** Peak's rule set, configured under `peak:` in detekt.yml. */
class PeakRuleSetProvider : RuleSetProvider {
    override val ruleSetId: String = "peak"

    override fun instance(config: Config): RuleSet = RuleSet(
        ruleSetId,
        listOf(HardcodedDesignValue(config), FixedLayoutSize(config)),
    )
}
