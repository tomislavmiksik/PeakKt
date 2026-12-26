package dev.tomislavmiksik.peak.ui.progress.photos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.model.PhotoAngle
import dev.tomislavmiksik.peak.core.domain.model.StoredPhoto
import dev.tomislavmiksik.peak.core.domain.model.Units
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.components.StatTile
import dev.tomislavmiksik.peak.ui.base.localizedDate
import dev.tomislavmiksik.peak.ui.progress.lengthName
import dev.tomislavmiksik.peak.ui.progress.lengthText
import dev.tomislavmiksik.peak.ui.progress.percentText
import dev.tomislavmiksik.peak.ui.progress.weightText
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme
import java.time.LocalDate

/** What else is on an opened photo's day (TOM-166): what was measured, and its [others], which open on a tap. */
@Composable
fun PhotoDay(
    /** In kg, % and cm. */
    values: Map<MeasurementType, Double>,
    /** Another day's weight in kg, shown as approximate; null when the day has its own or none is near. */
    nearestWeight: Map.Entry<LocalDate, Double>?,
    units: Units,
    others: List<StoredPhoto>,
    onOpen: (Long) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(PeakSpacing.sm)) {
        Text(
            text = stringResource(R.string.photos_day),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() },
        )
        if (values.isEmpty() && nearestWeight == null) {
            Text(
                text = stringResource(R.string.photos_day_nothing),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("photo-day-nothing"),
            )
        }
        // Across the width: the note has no room in a third.
        nearestWeight?.let { (day, kg) ->
            Row(Modifier.height(IntrinsicSize.Min)) {
                StatTile(
                    label = stringResource(R.string.measurement_weight),
                    value = stringResource(R.string.photos_approximate, weightText(kg, units.weight)),
                    tint = PeakTheme.extendedColors.data.weight,
                    tag = "photo-day-weight",
                    modifier = Modifier.weight(1f),
                    note = stringResource(R.string.photos_day_nearest, localizedDate(day, "MMMd")),
                )
            }
        }
        Thirds(values.entries.toList()) { (type, value), modifier -> ValueTile(type, value, units, modifier) }
        Thirds(others) { photo, modifier ->
            Column(modifier, verticalArrangement = Arrangement.spacedBy(PeakSpacing.xs)) {
                PhotoTile(photo, "photo-day-${photo.id}") { onOpen(photo.id) }
                AngleLabel(photo.angle)
            }
        }
    }
}

/** [items] three to a row, each a third wide. */
@Composable
private fun <T> Thirds(items: List<T>, content: @Composable (T, Modifier) -> Unit) {
    items.chunked(COLUMNS).forEach { row ->
        Row(
            horizontalArrangement = Arrangement.spacedBy(PeakSpacing.sm),
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
        ) {
            row.forEach { content(it, Modifier.weight(1f)) }
            repeat(COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun ValueTile(type: MeasurementType, value: Double, units: Units, modifier: Modifier) {
    val data = PeakTheme.extendedColors.data
    val tag = "photo-day-${type.name.lowercase().replace('_', '-')}"
    when (type) {
        MeasurementType.WEIGHT -> StatTile(
            stringResource(R.string.measurement_weight), weightText(value, units.weight), data.weight, tag, modifier,
        )
        MeasurementType.BODY_FAT -> StatTile(
            stringResource(R.string.measurement_body_fat), percentText(value), data.bodyFat, tag, modifier,
        )
        else -> StatTile(lengthName(type), lengthText(value, units.length), data.measurements, tag, modifier)
    }
}

private const val COLUMNS = 3

//region Previews
@Composable
internal fun PhotoDayPreviewContent() = PhotoDay(
    values = mapOf(
        MeasurementType.WEIGHT to 94.6,
        MeasurementType.BODY_FAT to 21.8,
        MeasurementType.WAIST to 98.5,
        MeasurementType.CHEST to 108.0,
    ),
    nearestWeight = null,
    units = Units(),
    others = listOf(PhotoAngle.Side, PhotoAngle.Back).mapIndexed { i, angle ->
        previewPhoto(i + 2L, 13).copy(angle = angle)
    },
    onOpen = {},
)

@PreviewLightDark
@PreviewFontScale
@Preview(locale = "hr", fontScale = 2f)
@Composable
private fun PhotoDayPreview() = PeakPreview { PhotoDayPreviewContent() }

@PreviewLightDark
@Composable
private fun PhotoDayNothingPreview() = PeakPreview { PhotoDay(emptyMap(), null, Units(), emptyList(), onOpen = {}) }

@PreviewLightDark
@PreviewFontScale
@Preview(locale = "hr", fontScale = 2f)
@Composable
private fun PhotoDayNearestWeightPreview() = PeakPreview {
    PhotoDay(
        values = mapOf(MeasurementType.WAIST to 98.5),
        nearestWeight = mapOf(LocalDate.of(2026, 12, 22) to 94.6).entries.first(),
        units = Units(),
        others = emptyList(),
        onOpen = {},
    )
}
//endregion
