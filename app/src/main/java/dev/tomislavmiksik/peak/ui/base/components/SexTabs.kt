package dev.tomislavmiksik.peak.ui.base.components

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.core.data.local.entity.Gender
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing

/**
 * Male, Female or Other, in About you and Edit profile (TOM-163). No segment is selected while
 * [selected] is null. Test IDs as in [PeakTabs]: 0 is Male, 1 Female, 2 Other.
 */
@Composable
fun SexTabs(selected: Gender?, onSelect: (Gender) -> Unit, testTagPrefix: String, modifier: Modifier = Modifier) {
    val choices = listOf(
        Gender.MALE to R.string.sex_male,
        Gender.FEMALE to R.string.sex_female,
        Gender.OTHER to R.string.sex_other,
    )
    PeakTabs(
        labels = choices.map { (_, label) -> stringResource(label) },
        selectedIndex = choices.indexOfFirst { (sex, _) -> sex == selected },
        onSelect = { onSelect(choices[it].first) },
        modifier = modifier,
        testTagPrefix = testTagPrefix,
    )
}

//region Previews
@PreviewLightDark
@PreviewFontScale
@Composable
private fun SexTabsOtherPreview() = PeakPreview {
    SexTabs(selected = Gender.OTHER, onSelect = {}, testTagPrefix = "sex", modifier = Modifier.padding(PeakSpacing.lg))
}

@PreviewLightDark
@Composable
private fun SexTabsNonePreview() = PeakPreview {
    SexTabs(selected = null, onSelect = {}, testTagPrefix = "sex", modifier = Modifier.padding(PeakSpacing.lg))
}
//endregion
