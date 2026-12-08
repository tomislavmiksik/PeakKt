package dev.tomislavmiksik.peak.core.domain.repository

import dev.tomislavmiksik.peak.core.data.local.entity.User
import kotlinx.coroutines.flow.Flow

interface UserRepository {
    /** The user's profile and goals; defaults until the user saves their own. */
    val user: Flow<User>
}
