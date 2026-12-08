package dev.tomislavmiksik.peak.detekt

import io.gitlab.arturbosch.detekt.api.CodeSmell
import io.gitlab.arturbosch.detekt.api.Config
import io.gitlab.arturbosch.detekt.api.Debt
import io.gitlab.arturbosch.detekt.api.Entity
import io.gitlab.arturbosch.detekt.api.Issue
import io.gitlab.arturbosch.detekt.api.Rule
import io.gitlab.arturbosch.detekt.api.Severity
import org.jetbrains.kotlin.KtNodeTypes
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtConstantExpression
import org.jetbrains.kotlin.psi.KtDotQualifiedExpression
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtNameReferenceExpression
import org.jetbrains.kotlin.psi.KtParenthesizedExpression
import org.jetbrains.kotlin.psi.KtPrefixExpression

/**
 * Flags design values written as literals: `16.dp`, `14.sp` and `Color(0xFF116B56)`. Spacing comes
 * from `PeakSpacing`, radii from `MaterialTheme.shapes`, type from `MaterialTheme.typography` and
 * colours from `MaterialTheme.colorScheme` or `PeakTheme.extendedColors`.
 *
 * Exclude `ui/theme`, where the tokens themselves are defined. Values computed at runtime, such as
 * `width.dp`, are not flagged.
 */
class HardcodedDesignValue(config: Config = Config.empty) : Rule(config) {

    override val issue = Issue(
        id = "HardcodedDesignValue",
        severity = Severity.Style,
        description = "Colours, dp and sp come from the Peak theme, not literals.",
        debt = Debt.FIVE_MINS,
    )

    override fun visitDotQualifiedExpression(expression: KtDotQualifiedExpression) {
        super.visitDotQualifiedExpression(expression)
        val unit = (expression.selectorExpression as? KtNameReferenceExpression)?.getReferencedName()
        if (unit !in UNITS || !expression.receiverExpression.isNumberLiteral()) return
        report(
            CodeSmell(
                issue,
                Entity.from(expression),
                "`${expression.text}` is hardcoded. Use PeakSpacing, MaterialTheme.shapes or " +
                    "MaterialTheme.typography, or a dimen for a one-off component size.",
            ),
        )
    }

    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)
        val callee = (expression.calleeExpression as? KtNameReferenceExpression)?.getReferencedName()
        val arguments = expression.valueArguments
        if (callee != "Color" || arguments.isEmpty()) return
        if (!arguments.all { it.getArgumentExpression()?.isNumberLiteral() == true }) return
        report(
            CodeSmell(
                issue,
                Entity.from(expression),
                "`${expression.text}` is hardcoded. Use MaterialTheme.colorScheme or PeakTheme.extendedColors.",
            ),
        )
    }

    private fun KtExpression.isNumberLiteral(): Boolean = when (this) {
        is KtConstantExpression ->
            node.elementType == KtNodeTypes.INTEGER_CONSTANT || node.elementType == KtNodeTypes.FLOAT_CONSTANT
        is KtPrefixExpression -> baseExpression?.isNumberLiteral() == true
        is KtParenthesizedExpression -> expression?.isNumberLiteral() == true
        else -> false
    }

    private companion object {
        val UNITS = setOf("dp", "sp", "em")
    }
}
