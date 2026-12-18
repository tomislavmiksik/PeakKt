package dev.tomislavmiksik.peak.detekt

import io.gitlab.arturbosch.detekt.api.CodeSmell
import io.gitlab.arturbosch.detekt.api.Config
import io.gitlab.arturbosch.detekt.api.Debt
import io.gitlab.arturbosch.detekt.api.Entity
import io.gitlab.arturbosch.detekt.api.Issue
import io.gitlab.arturbosch.detekt.api.Rule
import io.gitlab.arturbosch.detekt.api.Severity
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtDotQualifiedExpression
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtNameReferenceExpression
import org.jetbrains.kotlin.psi.KtParenthesizedExpression

/**
 * Flags fixed layout sizes (AGENTS.md, 2026-12-18): `Modifier.size(…)`, `.width(…)`, `.height(…)`
 * and their `required…` forms, and `sizeIn`, `widthIn`, `heightIn` or `requiredSizeIn` with a
 * maximum. Layouts use weights, fill, wrap content, aspect ratios and intrinsic sizes instead, and
 * touch targets use minimums.
 *
 * Allowed: minimums (`heightIn(min = …)`, `defaultMinSize`), `IntrinsicSize.*`, and anything inside
 * a `Spacer(…)`, which is spacing. Only chains that start at `Modifier` or a modifier value
 * (`modifier`, `iconModifier`) are checked, so `UnitFormat.height(…)` isn't a size.
 */
class FixedLayoutSize(config: Config = Config.empty) : Rule(config) {

    override val issue = Issue(
        id = "FixedLayoutSize",
        severity = Severity.Style,
        description = "No fixed width, height or size in UI: use weights, fill, wrap content, " +
            "aspect ratios, intrinsic sizes or minimums.",
        debt = Debt.TWENTY_MINS,
    )

    override fun visitDotQualifiedExpression(expression: KtDotQualifiedExpression) {
        super.visitDotQualifiedExpression(expression)
        val call = expression.selectorExpression as? KtCallExpression ?: return
        val name = (call.calleeExpression as? KtNameReferenceExpression)?.getReferencedName() ?: return
        val fixed = when (name) {
            in EXACT -> call.valueArguments.none { it.getArgumentExpression()?.text?.startsWith("IntrinsicSize.") == true }
            in RANGES -> call.valueArguments.any { it.getArgumentName()?.asName?.asString()?.startsWith("max") == true } ||
                call.valueArguments.size > 1 && call.valueArguments.none { it.getArgumentName() != null }
            else -> false
        }
        if (!fixed || !expression.receiverExpression.isModifierChain() || expression.isInsideSpacer()) return
        report(
            CodeSmell(
                issue,
                Entity.from(expression.selectorExpression ?: expression),
                "`$name(…)` fixes a size. Use weight, fill, wrap content, aspectRatio, IntrinsicSize " +
                    "or a minimum (heightIn(min = …)).",
            ),
        )
    }

    private fun KtExpression.isModifierChain(): Boolean {
        var root: KtExpression = this
        while (true) {
            root = when (root) {
                is KtDotQualifiedExpression -> root.receiverExpression
                is KtParenthesizedExpression -> root.expression ?: return false
                else -> break
            }
        }
        val rootName = (root as? KtNameReferenceExpression)?.getReferencedName() ?: return false
        return rootName == "Modifier" || rootName.endsWith("modifier") || rootName.endsWith("Modifier")
    }

    private fun KtExpression.isInsideSpacer(): Boolean {
        var parent = parent
        while (parent != null) {
            if (parent is KtCallExpression &&
                (parent.calleeExpression as? KtNameReferenceExpression)?.getReferencedName() == "Spacer"
            ) {
                return true
            }
            parent = parent.parent
        }
        return false
    }

    private companion object {
        val EXACT = setOf("size", "width", "height", "requiredSize", "requiredWidth", "requiredHeight")
        val RANGES = setOf("sizeIn", "widthIn", "heightIn", "requiredSizeIn", "requiredWidthIn", "requiredHeightIn")
    }
}
