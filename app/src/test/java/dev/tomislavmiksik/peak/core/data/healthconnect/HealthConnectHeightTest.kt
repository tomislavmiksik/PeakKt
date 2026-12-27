package dev.tomislavmiksik.peak.core.data.healthconnect

import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.HeightRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.units.Length
import dev.tomislavmiksik.peak.core.domain.model.HealthConnectStatus
import dev.tomislavmiksik.peak.testing.FakeHealthTotals
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset

/** Height is read, never written, and optional: it doesn't decide whether Peak is connected (TOM-140). */
class HealthConnectHeightTest {
    private val health = FakeHealthTotals(ZoneOffset.UTC).apply { granted = HealthConnectClientWrapper.PERMISSIONS }
    private val repository = HealthConnectRepositoryImpl(health.wrapper)
    private val withoutHeight = HealthConnectClientWrapper.PERMISSIONS - READ_HEIGHT

    private fun height(meters: Double, at: String) {
        health.heights += HeightRecord(Instant.parse(at), null, Length.meters(meters), Metadata.manualEntry())
    }

    @Test
    fun `someone who connected before height was asked for stays connected`() = runTest {
        health.granted = withoutHeight

        assertEquals(HealthConnectStatus.Connected, repository.getStatus())
        assertTrue(repository.isConnected(withoutHeight))
    }

    @Test
    fun `height alone doesn't connect Peak`() = runTest {
        health.granted = setOf(READ_HEIGHT)

        assertEquals(HealthConnectStatus.NoPermission, repository.getStatus())
    }

    @Test
    fun `Connect asks to read height, and never to write it`() {
        val asked = repository.getRequiredPermissions()

        assertTrue(READ_HEIGHT in asked)
        assertFalse(HealthPermission.getWritePermission(HeightRecord::class) in asked)
    }

    @Test
    fun `the newest height counts, in cm`() = runTest {
        height(1.86, "2026-12-20T08:00:00Z")
        height(1.83, "2026-12-26T08:00:00Z")
        height(1.90, "2020-01-01T08:00:00Z")

        assertEquals(183.0, repository.latestHeightCm()!!, 1e-9)
    }

    @Test
    fun `no record, no permission, no Health Connect and a failed read all leave height empty`() = runTest {
        assertNull(repository.latestHeightCm())

        height(1.83, "2026-12-26T08:00:00Z")
        health.failReads = true
        assertNull(repository.latestHeightCm())
        health.failReads = false
        health.granted = withoutHeight
        assertNull(repository.latestHeightCm())
        health.granted = HealthConnectClientWrapper.PERMISSIONS
        health.sdkStatus = HealthConnectClient.SDK_UNAVAILABLE
        assertNull(repository.latestHeightCm())
    }

    private companion object {
        val READ_HEIGHT = HealthPermission.getReadPermission(HeightRecord::class)
    }
}
