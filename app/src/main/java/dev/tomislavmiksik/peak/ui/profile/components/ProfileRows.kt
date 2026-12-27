package dev.tomislavmiksik.peak.ui.profile.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.domain.model.DistanceUnit
import dev.tomislavmiksik.peak.core.domain.model.HealthConnectStatus
import dev.tomislavmiksik.peak.core.domain.model.LengthUnit
import dev.tomislavmiksik.peak.core.domain.model.Units
import dev.tomislavmiksik.peak.core.domain.model.WeightUnit
import dev.tomislavmiksik.peak.ui.base.components.PeakPreview
import dev.tomislavmiksik.peak.ui.base.components.RowIcon
import dev.tomislavmiksik.peak.ui.base.components.SettingsRowFrame
import dev.tomislavmiksik.peak.ui.profile.ProfileAction
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing
import dev.tomislavmiksik.peak.ui.theme.PeakTheme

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
    SettingsRowFrame(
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
    SettingsRowFrame(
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

//region Previews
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
