package dev.tomislavmiksik.peak.core.domain.model

/** Whether Peak can read from Health Connect right now. */
enum class HealthConnectStatus {
    /** Health Connect isn't installed, or the installed provider needs an update. */
    NotInstalled,

    /** Health Connect is there, but Peak can't read steps. */
    NoPermission,

    /** Peak can read steps. Other data types may still be missing. */
    Connected,
}
