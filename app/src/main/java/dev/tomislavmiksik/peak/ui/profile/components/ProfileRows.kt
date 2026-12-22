package dev.tomislavmiksik.peak.ui.profile.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.model.DistanceUnit
import dev.tomislavmiksik.peak.core.domain.model.HealthConnectStatus
import dev.tomislavmiksik.peak.core.domain.model.LengthUnit
import dev.tomislavmiksik.peak.core.domain.model.Units
import dev.tomislavmiksik.peak.core.domain.model.WeightUnit
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Straighten
import dev.tomislavmiksik.peak.ui.theme.PeakTheme
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.components.TintedIcon
import dev.tomislavmiksik.peak.ui.profile.ProfileAction
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing

/**
 * A row in a Profile card: title and optional subtitle, a value on the right, and the whole row
 * tappable when [onClick] is set. Test IDs: [tag] on the row, `<tag>-value` on the value.
 */
@Composable
fun SettingsRow(
    title: String,
    tag: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    value: String? = null,
    icon: RowIcon? = null,
    onClick: (() -> Unit)? = null,
) {
    RowFrame(title, subtitle, tag, modifier, icon = icon, onClick = onClick) {
        value?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.End,
                modifier = Modifier.testTag("$tag-value"),
            )
        }
    }
}

/**
 * A row for a feature a later ticket builds: muted, "Coming soon" on the right (or under the
 * title, next to a switch that stays off), and no action when tapped (Decision 1).
 */
@Composable
fun ComingSoonRow(
    title: String,
    tag: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    withSwitch: Boolean = false,
    icon: RowIcon? = null,
) {
    val comingSoon = stringResource(R.string.common_coming_soon)
    RowFrame(
        title = title,
        subtitle = if (withSwitch) comingSoon else subtitle,
        tag = tag,
        modifier = modifier,
        muted = true,
        icon = icon,
        subtitleTag = if (withSwitch) "$tag-coming-soon" else null,
    ) {
        if (withSwitch) {
            // Disabled, but still a switch to TalkBack and tests: "off, disabled".
            Switch(checked = false, onCheckedChange = {}, enabled = false, modifier = Modifier.testTag("$tag-switch"))
        } else {
            Text(
                text = comingSoon,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("$tag-coming-soon"),
            )
        }
    }
}

/** Health Connect's status, with Connect when Peak has no access and Get when it isn't installed. */
@Composable
fun HealthConnectRow(
    status: HealthConnectStatus?,
    onAction: (ProfileAction) -> Unit,
    modifier: Modifier = Modifier,
    icon: RowIcon? = null,
) {
    val tag = "profile-health-connect"
    val statusText = stringResource(
        when (status) {
            HealthConnectStatus.Connected -> R.string.profile_health_connect_connected
            HealthConnectStatus.NoPermission -> R.string.profile_health_connect_not_connected
            HealthConnectStatus.NotInstalled -> R.string.profile_health_connect_not_installed
            null -> R.string.profile_health_connect_checking
        },
    )
    RowFrame(
        title = stringResource(R.string.profile_health_connect),
        subtitle = statusText,
        tag = tag,
        modifier = modifier,
        subtitleTag = "$tag-status",
        icon = icon,
        onClick = { onAction(ProfileAction.HealthConnectClick) }.takeIf { status == HealthConnectStatus.Connected },
        clickLabel = stringResource(R.string.profile_health_connect_open),
    ) {
        when (status) {
            HealthConnectStatus.NoPermission -> FilledTonalButton(
                onClick = { onAction(ProfileAction.ConnectClick) },
                modifier = Modifier.testTag("$tag-connect"),
            ) { Text(stringResource(R.string.profile_health_connect_connect)) }

            HealthConnectStatus.NotInstalled -> FilledTonalButton(
                onClick = { onAction(ProfileAction.GetHealthConnectClick) },
                modifier = Modifier.testTag("$tag-get"),
            ) { Text(stringResource(R.string.profile_health_connect_get)) }

            HealthConnectStatus.Connected, null -> Unit
        }
    }
}

/** The Units row's value: "kg · cm · km". */
@Composable
fun unitsSummary(units: Units): String = stringResource(
    R.string.units_summary,
    stringResource(if (units.weight == WeightUnit.KG) R.string.units_kg else R.string.units_lb),
    stringResource(if (units.length == LengthUnit.CM) R.string.units_cm else R.string.units_summary_ft_in),
    stringResource(if (units.distance == DistanceUnit.KM) R.string.units_km else R.string.units_mi),
)

@Composable
private fun RowFrame(
    title: String,
    subtitle: String?,
    tag: String,
    modifier: Modifier = Modifier,
    muted: Boolean = false,
    subtitleTag: String? = null,
    icon: RowIcon? = null,
    onClick: (() -> Unit)? = null,
    clickLabel: String? = null,
    trailing: @Composable RowScope.() -> Unit,
) {
    val titleColor = if (muted) MaterialTheme.colorScheme.onSurfaceVariant else Color.Unspecified
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PeakSpacing.md),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = PeakSpacing.touchTarget)
            .clip(MaterialTheme.shapes.medium)
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClickLabel = clickLabel, role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                },
            )
            .testTag(tag)
            .padding(vertical = PeakSpacing.sm),
    ) {
        icon?.let { TintedIcon(it.icon, it.family) }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = titleColor)
            subtitle?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = subtitleTag?.let { t -> Modifier.testTag(t) } ?: Modifier,
                )
            }
        }
        trailing()
    }
}

//region Previews
@PreviewLightDark
@PreviewFontScale
@Composable
private fun SettingsRowPreview() = PeakPreview {
    Column(modifier = Modifier.padding(PeakSpacing.lg)) {
        SettingsRow(title = "Steps", subtitle = "daily goal for the climb", value = "10,000", tag = "p", onClick = {})
        SettingsRow(title = "Version", value = "1.0.0 (build 42)", tag = "v")
        val units = unitsSummary(Units(WeightUnit.LBS, LengthUnit.IN))
        SettingsRow(title = "Units", value = units, tag = "u", onClick = {})
        SettingsRow(
            title = "Units",
            value = units,
            tag = "ui",
            icon = RowIcon(Icons.Outlined.Straighten, PeakTheme.extendedColors.data.weight),
            onClick = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun ComingSoonRowPreview() = PeakPreview {
    Column(modifier = Modifier.padding(PeakSpacing.lg)) {
        ComingSoonRow(title = "Tracking", subtitle = "blocks or kcal and macros", tag = "t")
        ComingSoonRow(title = "Back up to Google Drive", subtitle = "meals", tag = "b", withSwitch = true)
        ComingSoonRow(
            title = "Back up to Google Drive",
            tag = "bi",
            withSwitch = true,
            icon = RowIcon(Icons.Outlined.CloudUpload, PeakTheme.extendedColors.data.goal),
        )
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun HealthConnectRowPreview() = PeakPreview {
    Column(modifier = Modifier.padding(PeakSpacing.lg)) {
        HealthConnectRow(HealthConnectStatus.Connected, onAction = {})
        HealthConnectRow(HealthConnectStatus.NoPermission, onAction = {})
        HealthConnectRow(HealthConnectStatus.NotInstalled, onAction = {})
        HealthConnectRow(null, onAction = {})
        val heart = RowIcon(Icons.Outlined.FavoriteBorder, PeakTheme.extendedColors.data.heart)
        HealthConnectRow(HealthConnectStatus.Connected, onAction = {}, icon = heart)
        HealthConnectRow(HealthConnectStatus.NoPermission, onAction = {}, icon = heart)
    }
}
//endregion
