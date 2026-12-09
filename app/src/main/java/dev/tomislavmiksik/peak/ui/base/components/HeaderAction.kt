package dev.tomislavmiksik.peak.ui.base.components

import androidx.compose.runtime.Immutable

/** What sits at the end of a [ScreenHeader]. */
@Immutable
sealed interface HeaderAction {
    /** The user's initials (or a person icon without a name); opens Profile. */
    data class Avatar(val userName: String?, val onClick: () -> Unit) : HeaderAction

    /** A settings icon, for screens that have their own settings. */
    data class Settings(val onClick: () -> Unit) : HeaderAction
}
