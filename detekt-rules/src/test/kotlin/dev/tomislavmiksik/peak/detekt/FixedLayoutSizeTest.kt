package dev.tomislavmiksik.peak.detekt

import io.gitlab.arturbosch.detekt.test.lint
import org.junit.Assert.assertEquals
import org.junit.Test

class FixedLayoutSizeTest {

    private val rule = FixedLayoutSize()

    @Test
    fun `flags exact sizes on a modifier chain`() {
        val code = """
            fun sizes(modifier: Modifier, iconModifier: Modifier) {
                Box(Modifier.size(48.dp))
                Box(Modifier.fillMaxWidth().height(dimensionResource(R.dimen.header)))
                Box(modifier.width(PeakSpacing.xxl))
                Box(iconModifier.requiredSize(PeakSpacing.lg))
            }
        """.trimIndent()

        assertEquals(4, rule.lint(code).size)
    }

    @Test
    fun `flags ranges with a maximum`() {
        val code = """
            fun ranges() {
                Box(Modifier.widthIn(max = 200.dp))
                Box(Modifier.heightIn(min = 4.dp, max = 8.dp))
                Box(Modifier.sizeIn(0.dp, 0.dp, 40.dp, 40.dp))
            }
        """.trimIndent()

        assertEquals(3, rule.lint(code).size)
    }

    @Test
    fun `allows minimums, intrinsic sizes, spacers and other receivers`() {
        val code = """
            fun ok(modifier: Modifier) {
                Box(Modifier.heightIn(min = PeakSpacing.touchTarget))
                Box(modifier.widthIn(PeakSpacing.xxl))
                Box(Modifier.height(IntrinsicSize.Min))
                Box(Modifier.defaultMinSize(minHeight = PeakSpacing.touchTarget))
                Spacer(Modifier.height(PeakSpacing.lg))
                val text = UnitFormat.height(height, units.length)
                val weight = Modifier.weight(1f).fillMaxWidth(0.5f).aspectRatio(2f)
            }
        """.trimIndent()

        assertEquals(0, rule.lint(code).size)
    }
}
