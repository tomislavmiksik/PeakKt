package dev.tomislavmiksik.peak.ui.base.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.tomislavmiksik.peak.R
import dev.tomislavmiksik.peak.ui.theme.PeakSpacing

/**
 * The one layout for full-screen empty and error moments: an optional [illustration], a
 * [title], a [body], and optional [primaryAction] (filled button) and [secondaryAction] (text
 * button). It fills and centres in the space it's given and scrolls when the text is large.
 */
@Composable
fun EmptyState(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    illustration: Painter? = null,
    primaryAction: EmptyStateAction? = null,
    secondaryAction: EmptyStateAction? = null,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = PeakSpacing.xl, vertical = PeakSpacing.xxxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (illustration != null) {
            Illustration(painter = illustration)
            Spacer(Modifier.height(PeakSpacing.xl))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .testTag("empty-state-title")
                .semantics { heading() },
        )
        Spacer(Modifier.height(PeakSpacing.sm))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("empty-state-body"),
        )
        if (primaryAction != null || secondaryAction != null) {
            Spacer(Modifier.height(PeakSpacing.xl))
        }
        if (primaryAction != null) {
            Button(
                onClick = primaryAction.onClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = PeakSpacing.touchTarget)
                    .testTag("empty-state-primary"),
            ) {
                Text(primaryAction.label)
            }
        }
        if (secondaryAction != null) {
            TextButton(
                onClick = secondaryAction.onClick,
                modifier = Modifier
                    .heightIn(min = PeakSpacing.touchTarget)
                    .testTag("empty-state-secondary"),
            ) {
                Text(secondaryAction.label)
            }
        }
    }
}

/**
 * The slot for an unDraw illustration (accent #116B56, set in the vector drawable itself). Only
 * for full-screen moments, through [EmptyState]; never inside data cards. Decorative, so TalkBack
 * skips it: the title and body say what it shows.
 */
@Composable
fun Illustration(
    painter: Painter,
    modifier: Modifier = Modifier,
) {
    Image(
        painter = painter,
        contentDescription = null,
        contentScale = ContentScale.Fit,
        // A share of the width: 200 dp on a 411 dp phone, scaling with the screen.
        modifier = modifier.fillMaxWidth(ILLUSTRATION_WIDTH_FRACTION),
    )
}

// 200 dp of the 363 dp a 411 dp phone leaves inside the 24 dp margins.
private const val ILLUSTRATION_WIDTH_FRACTION = 200f / 363f

//region Previews
@PreviewLightDark
@PreviewFontScale
@Composable
private fun EmptyStateTextOnlyPreview() = PeakPreview {
    EmptyState(title = "Nutrition", body = "Coming soon")
}

/** Uses the app's climber illustration; which screen gets which picture is in change 0001, Decisions. */
@PreviewLightDark
@PreviewFontScale
@Composable
private fun EmptyStateFullPreview() = PeakPreview {
    EmptyState(
        title = "No workouts yet",
        body = "Workouts you record in Health Connect apps show up here.",
        illustration = painterResource(R.drawable.illustration_climber_rope),
        primaryAction = EmptyStateAction("Open Health Connect") {},
        secondaryAction = EmptyStateAction("Not now") {},
    )
}

@PreviewLightDark
@Composable
private fun EmptyStateErrorPreview() = PeakPreview {
    EmptyState(
        title = "Couldn’t load your data",
        body = "Health Connect didn’t answer. Check that it’s installed and try again.",
        illustration = painterResource(R.drawable.illustration_hiker_summit),
        primaryAction = EmptyStateAction("Retry") {},
    )
}

@PreviewLightDark
@Composable
private fun IllustrationPreview() = PeakPreview {
    Illustration(
        painter = painterResource(R.drawable.illustration_hiker_start),
        modifier = Modifier.padding(PeakSpacing.lg),
    )
}
//endregion
