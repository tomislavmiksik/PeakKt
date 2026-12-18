package dev.tomislavmiksik.peak.core.domain.model

/** The version people see ("1.0.0") and the build number CI gives it. */
data class AppVersion(val name: String, val code: Int)
