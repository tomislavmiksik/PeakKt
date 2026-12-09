package dev.tomislavmiksik.peak.detekt

import io.gitlab.arturbosch.detekt.test.lint
import org.junit.Assert.assertEquals
import org.junit.Test

class HardcodedDesignValueTest {

    private val rule = HardcodedDesignValue()

    @Test
    fun `flags dp and sp literals`() {
        val code = """
            fun sizes() {
                val padding = 16.dp
                val half = 0.5.dp
                val offset = (-2).dp
                val text = 14.sp
            }
        """.trimIndent()

        assertEquals(4, rule.lint(code).size)
    }

    @Test
    fun `flags colour literals`() {
        val code = """
            val brand = Color(0xFF116B56)
            val tint = Color(red = 0.1f, green = 0.2f, blue = 0.3f)
        """.trimIndent()

        assertEquals(2, rule.lint(code).size)
    }

    @Test
    fun `allows tokens and values computed at runtime`() {
        val code = """
            fun ok(width: Int, color: Long) {
                val padding = PeakSpacing.lg
                val measured = width.dp
                val fromData = Color(color)
                val transparent = Color.Transparent
            }
        """.trimIndent()

        assertEquals(0, rule.lint(code).size)
    }
}
