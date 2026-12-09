package dev.tomislavmiksik.peak.ui.base.components

import androidx.compose.runtime.Immutable

/** A button in an [EmptyState]. */
@Immutable
data class EmptyStateAction(val label: String, val onClick: () -> Unit)
