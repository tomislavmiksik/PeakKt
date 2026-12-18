package dev.tomislavmiksik.peak.core.domain.model

import dev.tomislavmiksik.peak.core.data.local.entity.Gender

/** What the Edit profile sheet saves (TOM-114). Height in cm, unrounded; a null field is cleared. */
data class ProfileDetails(
    val name: String?,
    val heightCm: Double?,
    val birthYear: Int?,
    val sex: Gender?,
)
