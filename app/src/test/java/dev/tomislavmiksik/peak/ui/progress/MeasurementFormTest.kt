package dev.tomislavmiksik.peak.ui.progress

import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.model.LengthUnit
import dev.tomislavmiksik.peak.core.domain.model.Units
import dev.tomislavmiksik.peak.core.domain.model.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class MeasurementFormTest {

    private val metric = MeasurementDraft(units = Units())
    private val imperial = MeasurementDraft(units = Units(weight = WeightUnit.LBS, length = LengthUnit.IN))

    @Test
    fun `out of range or not a number is an error, empty is not`() {
        val draft = metric.copy(
            texts = mapOf(
                MeasurementField.Weight to "12",
                MeasurementField.BodyFat to "80",
                MeasurementField.Waist to "abc",
                MeasurementField.Chest to "",
            ),
        )

        assertEquals(setOf(MeasurementField.Weight, MeasurementField.BodyFat, MeasurementField.Waist), draft.errors)
        assertFalse(draft.canSave)
    }

    @Test
    fun `save needs a valid value`() {
        assertFalse(metric.canSave)
        assertTrue(metric.copy(texts = mapOf(MeasurementField.Weight to "94,2")).canSave)
    }

    @Test
    fun `values are stored in kg and cm`() {
        val values = MeasurementForm.values(
            imperial.copy(texts = mapOf(MeasurementField.Weight to "207.5", MeasurementField.Waist to "38.5")),
        )

        assertEquals(94.12, values.getValue(MeasurementType.WEIGHT), 0.01)
        assertEquals(97.79, values.getValue(MeasurementType.WAIST), 0.01)
    }

    @Test
    fun `the first tap fills the last weigh-in, then steps`() {
        val english = Locale.US
        assertEquals("70.0", MeasurementForm.adjustWeight(metric, +1, english))
        assertEquals("94.2", MeasurementForm.adjustWeight(metric.copy(lastWeightKg = 94.2), -1, english))
        assertEquals(
            "94.3",
            MeasurementForm.adjustWeight(metric.copy(texts = mapOf(MeasurementField.Weight to "94.2")), +1, english),
        )
        assertEquals(
            "207.3",
            MeasurementForm.adjustWeight(imperial.copy(texts = mapOf(MeasurementField.Weight to "207.5")), -1, english),
        )
    }

    @Test
    fun `lb ranges in lb`() {
        assertTrue(imperial.copy(texts = mapOf(MeasurementField.Weight to "207.5")).errors.isEmpty())
        val tooLight = imperial.copy(texts = mapOf(MeasurementField.Weight to "40"))
        assertEquals(setOf(MeasurementField.Weight), tooLight.errors)
    }
}
