package dev.tomislavmiksik.peak.ui.licenses

import dev.tomislavmiksik.peak.core.domain.model.AppVersion
import dev.tomislavmiksik.peak.core.domain.model.OpenSourceLibrary
import dev.tomislavmiksik.peak.core.domain.repository.OpenSourceLibraryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class LicensesViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val version = AppVersion("1.0.0", 42)
    private val okio = OpenSourceLibrary("com.squareup.okio:okio", "okio", "3.9.0", emptyList())

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `the version shows at once, and the libraries when they are read`() = runTest(dispatcher) {
        val viewModel = LicensesViewModel({ listOf(okio) }, version)
        assertEquals(LicensesState(version), viewModel.stateFlow.value)

        advanceUntilIdle()
        assertEquals(LicensesState(version, listOf(okio)), viewModel.stateFlow.value)
    }

    @Test
    fun `a list that can't be read is an error, and Retry reads it again`() = runTest(dispatcher) {
        var fails = true
        val viewModel = LicensesViewModel({ if (fails) throw IOException() else listOf(okio) }, version)
        advanceUntilIdle()
        assertEquals(LicensesState(version, isError = true), viewModel.stateFlow.value)

        fails = false
        viewModel.trySendAction(LicensesAction.Retry)
        advanceUntilIdle()
        assertEquals(LicensesState(version, listOf(okio)), viewModel.stateFlow.value)
    }
}
