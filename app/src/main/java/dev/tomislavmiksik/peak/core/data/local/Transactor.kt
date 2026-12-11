package dev.tomislavmiksik.peak.core.data.local

import androidx.room.withTransaction
import javax.inject.Inject

/** Runs several DAO calls as one database transaction; tests run them directly. */
interface Transactor {
    suspend fun <T> transaction(block: suspend () -> T): T
}

class RoomTransactor @Inject constructor(private val database: PeakDatabase) : Transactor {
    override suspend fun <T> transaction(block: suspend () -> T): T = database.withTransaction { block() }
}
