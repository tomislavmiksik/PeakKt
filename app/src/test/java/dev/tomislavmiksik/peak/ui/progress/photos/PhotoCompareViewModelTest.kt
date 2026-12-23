package dev.tomislavmiksik.peak.ui.progress.photos

import androidx.lifecycle.SavedStateHandle
import dev.tomislavmiksik.peak.core.domain.model.PhotoAngle
import dev.tomislavmiksik.peak.core.domain.model.StoredPhoto
import dev.tomislavmiksik.peak.testing.FakeMeasurementRepository
import dev.tomislavmiksik.peak.testing.FakeProgressPhotoRepository
import dev.tomislavmiksik.peak.testing.FakeUserRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class PhotoCompareViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val photos = FakeProgressPhotoRepository()
    private val today = LocalDate.of(2026, 12, 19)

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        photos.stored.value = listOf(front(3, 0), front(2, 20), front(1, 56), front(9, 90).copy(file = null))
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun front(id: Long, daysAgo: Long) =
        StoredPhoto(id, today.minusDays(daysAgo), PhotoAngle.Front, File("$id.jpg"))

    private fun TestScope.createViewModel(saved: SavedStateHandle = SavedStateHandle(mapOf("angle" to "Front"))) =
        PhotoCompareViewModel(saved, photos, FakeMeasurementRepository(), FakeUserRepository())
            .also { advanceUntilIdle() }

    private fun TestScope.send(viewModel: PhotoCompareViewModel, vararg actions: PhotoCompareAction) {
        actions.forEach(viewModel::trySendAction)
        advanceUntilIdle()
    }

    private val PhotoCompareViewModel.pair
        get() = stateFlow.value.comparison?.let { it.left.id to it.right.id }

    @Test
    fun `it opens on the first and the latest photo on this phone`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        assertEquals(1L to 3L, viewModel.pair)
        assertEquals(CompareMode.SideBySide, viewModel.stateFlow.value.mode)
    }

    @Test
    fun `choosing one side keeps the other, and swap changes them over`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        send(viewModel, PhotoCompareAction.PickClick(CompareSide.Right), PhotoCompareAction.Pick(2))
        assertEquals(1L to 2L, viewModel.pair)
        assertNull(viewModel.stateFlow.value.picking)
        send(viewModel, PhotoCompareAction.Swap)
        assertEquals(2L to 1L, viewModel.pair)
    }

    @Test
    fun `another angle starts from its own first and latest`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        send(viewModel, PhotoCompareAction.Swap, PhotoCompareAction.SelectAngle(PhotoAngle.Side))
        assertNull(viewModel.pair)
        send(viewModel, PhotoCompareAction.SelectAngle(PhotoAngle.Front))
        assertEquals(1L to 3L, viewModel.pair)
    }

    @Test
    fun `the choices survive Android ending the app`() = runTest(dispatcher) {
        val saved = SavedStateHandle(mapOf("angle" to "Front"))
        val before = createViewModel(saved)
        send(before, PhotoCompareAction.SelectMode(CompareMode.Slider), PhotoCompareAction.Swap)

        val after = createViewModel(SavedStateHandle(saved.keys().associateWith { saved.get<Any?>(it) }))
        assertEquals(3L to 1L, after.pair)
        assertEquals(CompareMode.Slider, after.stateFlow.value.mode)
    }

    @Test
    fun `a failed read is an error with Retry`() = runTest(dispatcher) {
        photos.failLoad = true
        val viewModel = createViewModel()
        assertTrue(viewModel.stateFlow.value.isError)
        photos.failLoad = false
        send(viewModel, PhotoCompareAction.Retry)
        assertFalse(viewModel.stateFlow.value.isError)
        assertEquals(1L to 3L, viewModel.pair)
    }
}
