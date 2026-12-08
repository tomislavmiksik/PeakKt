package dev.tomislavmiksik.peak.ui.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.ui.theme.PeakTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Date, greeting and the avatar that opens Profile. Becomes ScreenHeader in TOM-109. */
@Composable
fun HomeHeader(
    today: LocalDate,
    userName: String?,
    onAvatarClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = dimensionResource(R.dimen.spacing_xl),
                end = dimensionResource(R.dimen.padding_screen),
                top = dimensionResource(R.dimen.spacing_lg),
                bottom = dimensionResource(R.dimen.spacing_sm),
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Weighted so a long name or a large font wraps the text instead of squeezing the avatar.
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = dimensionResource(R.dimen.spacing_sm)),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_xxs)),
        ) {
            Text(
                text = today.format(DateTimeFormatter.ofPattern(DATE_PATTERN, Locale.getDefault())),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = userName?.takeIf { it.isNotBlank() }
                    ?.let { stringResource(R.string.home_greeting, it.substringBefore(' ')) }
                    ?: stringResource(R.string.home_greeting_no_name),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
                modifier = Modifier.semantics { heading() },
            )
        }
        val avatarDescription = stringResource(R.string.home_avatar_description)
        Surface(
            onClick = onAvatarClick,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier
                .size(dimensionResource(R.dimen.home_avatar_size))
                .semantics {
                    contentDescription = avatarDescription
                    role = Role.Button
                },
        ) {
            Box(contentAlignment = Alignment.Center) {
                val initials = userName?.initials()
                if (initials.isNullOrEmpty()) {
                    Icon(Icons.Default.Person, contentDescription = null)
                } else {
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
            }
        }
    }
}

private fun String.initials(): String =
    split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }

private const val DATE_PATTERN = "EEEE, MMMM d"

//region Previews
@Preview(widthDp = 390, showBackground = true)
@Composable
private fun HomeHeader_preview() {
    PeakTheme {
        HomeHeader(today = LocalDate.of(2026, 12, 1), userName = "Tomislav Mikšik", onAvatarClick = {})
    }
}

@Preview(widthDp = 390, showBackground = true)
@Composable
private fun HomeHeader_noName_preview() {
    PeakTheme {
        HomeHeader(today = LocalDate.of(2026, 12, 1), userName = null, onAvatarClick = {})
    }
}
//endregion
