package dev.tomislavmiksik.peak.ui.progress.photos

import androidx.lifecycle.SavedStateHandle
import dev.tomislavmiksik.peak.core.domain.model.PhotoAngle
import dev.tomislavmiksik.peak.core.domain.model.UnreadablePhotoException
import dev.tomislavmiksik.peak.testing.FakeProgressPhotoRepository
import dev.tomislavmiksik.peak.testing.MutableClock
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class ProgressPhotosViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val photos = FakeProgressPhotoRepository()
    private val clock = MutableClock(Instant.parse("2026-12-19T08:00:00Z"))
    private val events = mutableListOf<ProgressPhotosEvent>()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.createViewModel(saved: SavedStateHandle = SavedStateHandle()): ProgressPhotosViewModel {
        val viewModel = ProgressPhotosViewModel(saved, photos, clock)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.eventFlow.collect { events += it } }
        advanceUntilIdle()
        return viewModel
    }

    private fun TestScope.send(viewModel: ProgressPhotosViewModel, vararg actions: ProgressPhotosAction) {
        actions.forEach(viewModel::trySendAction)
        advanceUntilIdle()
    }

    @Test
    fun `a failed read is an error with Retry, not an empty tab`() = runTest(dispatcher) {
        photos.failLoad = true
        val viewModel = createViewModel()
        assertEquals(PhotosContent.Error, viewModel.stateFlow.value.content)
        assertFalse(viewModel.stateFlow.value.isEmpty)

        photos.failLoad = false
        send(viewModel, ProgressPhotosAction.Retry)
        assertTrue(viewModel.stateFlow.value.isEmpty)
    }

    @Test
    fun `a gallery photo goes to the chosen angle, and Undo removes it`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        send(
            viewModel,
            ProgressPhotosAction.SelectAngle(PhotoAngle.Back),
            ProgressPhotosAction.GalleryClosed("content://a"),
        )
        assertEquals(listOf("content://a" to PhotoAngle.Back), photos.added)
        assertEquals(1, viewModel.stateFlow.value.shown.size)
        assertEquals(ProgressPhotosEvent.ShowAdded(1), events.last())

        send(viewModel, ProgressPhotosAction.UndoAdd(1))
        assertTrue(viewModel.stateFlow.value.isEmpty)
    }

    @Test
    fun `closing the picker or the camera without a photo adds nothing`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        send(viewModel, ProgressPhotosAction.GalleryClosed(null))
        send(viewModel, ProgressPhotosAction.TakePhoto)
        val before = photos.clears
        send(viewModel, ProgressPhotosAction.CameraClosed(hasPhoto = false))

        assertTrue(photos.added.isEmpty())
        assertEquals(before + 1, photos.clears)
    }

    @Test
    fun `the camera's photo is saved after Android ended the app, under its angle`() = runTest(dispatcher) {
        val saved = SavedStateHandle()
        val before = createViewModel(saved)
        send(before, ProgressPhotosAction.SelectAngle(PhotoAngle.Side), ProgressPhotosAction.TakePhoto)
        assertEquals(ProgressPhotosEvent.OpenCamera("content://capture"), events.last())
        val clears = photos.clears

        // A new process gets a new ViewModel with what was saved, and then the camera's result.
        val restored = SavedStateHandle(saved.keys().associateWith { saved.get<Any?>(it) })
        val after = createViewModel(restored)
        assertEquals("the open camera's file is kept", clears, photos.clears)
        assertEquals(PhotoAngle.Side, after.stateFlow.value.angle)

        send(after, ProgressPhotosAction.CameraClosed(hasPhoto = true))
        assertEquals(listOf("content://capture" to PhotoAngle.Side), photos.added)
        assertEquals("then it is cleared", clears + 1, photos.clears)
    }

    @Test
    fun `a photo that can't be saved can be retried, and its file is kept until then`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        photos.addError = IOException("disk full")
        send(viewModel, ProgressPhotosAction.TakePhoto)
        val clears = photos.clears
        send(viewModel, ProgressPhotosAction.CameraClosed(hasPhoto = true))
        assertEquals(ProgressPhotosEvent.ShowAddFailed, events.last())
        assertFalse(viewModel.stateFlow.value.isSaving)
        assertEquals(clears, photos.clears)

        photos.addError = null
        send(viewModel, ProgressPhotosAction.RetryAdd)
        assertEquals(1, viewModel.stateFlow.value.shown.size)
        assertEquals(clears + 1, photos.clears)
    }

    @Test
    fun `letting a failed photo go deletes the camera's file`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        photos.addError = IOException("disk full")
        send(viewModel, ProgressPhotosAction.TakePhoto)
        send(viewModel, ProgressPhotosAction.CameraClosed(hasPhoto = true))
        val clears = photos.clears
        send(viewModel, ProgressPhotosAction.GiveUpAdd)
        assertEquals(clears + 1, photos.clears)

        send(viewModel, ProgressPhotosAction.RetryAdd)
        assertEquals("nothing left to retry", 1, photos.added.size)
    }

    @Test
    fun `a picture that can't be read says so without Retry`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        photos.addError = UnreadablePhotoException(IOException())
        send(viewModel, ProgressPhotosAction.GalleryClosed("content://a"))
        assertEquals(ProgressPhotosEvent.ShowUnreadable, events.last())
        assertTrue(viewModel.stateFlow.value.isEmpty)
    }

    @Test
    fun `while saving, the grid shows instead of the empty tab and a second photo waits`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        photos.addGate = CompletableDeferred()
        send(viewModel, ProgressPhotosAction.GalleryClosed("content://a"))
        assertTrue(viewModel.stateFlow.value.isSaving)
        assertFalse(viewModel.stateFlow.value.isEmpty)
        send(viewModel, ProgressPhotosAction.AddClick)
        assertFalse(viewModel.stateFlow.value.isChoosingSource)

        photos.addGate?.complete(Unit)
        advanceUntilIdle()
        assertFalse(viewModel.stateFlow.value.isSaving)
    }

    @Test
    fun `deleting closes the photo`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        send(viewModel, ProgressPhotosAction.GalleryClosed("content://a"), ProgressPhotosAction.Open(1))
        assertEquals(1L, viewModel.stateFlow.value.open?.id)
        send(viewModel, ProgressPhotosAction.Delete(1))
        assertEquals(null, viewModel.stateFlow.value.open)
        assertEquals(listOf(1L), photos.deleted)
    }
}
