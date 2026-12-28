package dev.tomislavmiksik.peak.ui.progress.photos

import android.database.sqlite.SQLiteException
import androidx.lifecycle.SavedStateHandle
import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.model.PhotoAngle
import dev.tomislavmiksik.peak.core.domain.model.StoredPhoto
import dev.tomislavmiksik.peak.core.domain.model.UnreadablePhotoException
import dev.tomislavmiksik.peak.testing.FakeMeasurementRepository
import dev.tomislavmiksik.peak.testing.FakeProgressPhotoRepository
import dev.tomislavmiksik.peak.testing.FakeUserRepository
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.io.IOException
import java.time.Instant
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class ProgressPhotosViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val photos = FakeProgressPhotoRepository()
    private val measurements = FakeMeasurementRepository()
    private val clock = MutableClock(Instant.parse("2026-12-19T08:00:00Z"))
    private val events = mutableListOf<ProgressPhotosEvent>()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.createViewModel(saved: SavedStateHandle = SavedStateHandle()): ProgressPhotosViewModel {
        val viewModel = ProgressPhotosViewModel(saved, photos, measurements, FakeUserRepository(), clock)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.eventFlow.collect { events += it } }
        advanceUntilIdle()
        return viewModel
    }

    private fun TestScope.send(viewModel: ProgressPhotosViewModel, vararg actions: ProgressPhotosAction) {
        actions.forEach(viewModel::trySendAction)
        advanceUntilIdle()
    }

    /** What a new process gets back. */
    private fun SavedStateHandle.restored() = SavedStateHandle(keys().associateWith { get<Any?>(it) })

    private fun photo(id: Long, date: String) =
        StoredPhoto(id, LocalDate.parse(date), PhotoAngle.Front, File("p$id.jpg"))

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
    fun `a gallery photo goes to the side picked in Add photo, and Undo removes it`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        send(
            viewModel,
            ProgressPhotosAction.AddClick,
            ProgressPhotosAction.SelectNewAngle(PhotoAngle.Back),
            ProgressPhotosAction.ChooseFromGallery,
        )
        assertEquals("not before there is a photo", PhotoAngle.Front, viewModel.stateFlow.value.angle)
        send(viewModel, ProgressPhotosAction.GalleryClosed("content://a"))
        assertEquals(listOf("content://a" to PhotoAngle.Back), photos.added)
        assertEquals(PhotoAngle.Back, viewModel.stateFlow.value.angle)
        assertEquals(1, viewModel.stateFlow.value.shown.size)
        assertEquals(ProgressPhotosEvent.ShowAdded(1), events.last())

        send(viewModel, ProgressPhotosAction.UndoAdd(1))
        assertTrue(viewModel.stateFlow.value.isEmpty)
    }

    @Test
    fun `Add photo starts on the tab's side, whatever was picked and let go before`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        send(
            viewModel,
            ProgressPhotosAction.SelectAngle(PhotoAngle.Side),
            ProgressPhotosAction.AddClick,
        )
        assertEquals(PhotoAngle.Side, viewModel.stateFlow.value.newAngle)
        send(viewModel, ProgressPhotosAction.SelectNewAngle(PhotoAngle.Back), ProgressPhotosAction.AddDismiss)
        assertEquals(PhotoAngle.Side, viewModel.stateFlow.value.angle)
        send(viewModel, ProgressPhotosAction.AddClick)
        assertEquals(PhotoAngle.Side, viewModel.stateFlow.value.newAngle)
    }

    @Test
    fun `a picked day goes with the photo, also after Android ended the app, and only with that one`() =
        runTest(dispatcher) {
            val saved = SavedStateHandle()
            send(
                createViewModel(saved),
                ProgressPhotosAction.AddClick,
                ProgressPhotosAction.SelectNewDate(LocalDate.parse("2026-12-01")),
                ProgressPhotosAction.ChooseFromGallery,
            )
            val after = createViewModel(saved.restored())
            send(after, ProgressPhotosAction.GalleryClosed("content://a"), ProgressPhotosAction.AddClick)
            assertEquals("the next one starts over", null, after.stateFlow.value.newDate)
            send(after, ProgressPhotosAction.ChooseFromGallery, ProgressPhotosAction.GalleryClosed("content://b"))
            assertEquals(listOf(LocalDate.parse("2026-12-01"), null), photos.addedOn)

            send(after, ProgressPhotosAction.SelectNewDate(LocalDate.parse("2026-12-20")))
            assertEquals("no day still to come", LocalDate.parse("2026-12-19"), after.stateFlow.value.newDate)
        }

    @Test
    fun `New measurement gets a copy, also after Android ended the app, and the tab gets no photo`() =
        runTest(dispatcher) {
            val saved = SavedStateHandle()
            send(createViewModel(saved), ProgressPhotosAction.AddToSheet(PhotoAngle.Side, fromCamera = true))
            assertEquals(ProgressPhotosEvent.OpenCamera("content://capture"), events.last())
            val clears = photos.clears

            val after = createViewModel(saved.restored())
            photos.addGate = CompletableDeferred()
            send(after, ProgressPhotosAction.CameraClosed(hasPhoto = true))
            assertEquals(PhotoAngle.Side, after.stateFlow.value.draftingAngle)
            photos.addGate?.complete(Unit)
            advanceUntilIdle()

            assertEquals(ProgressPhotosEvent.DraftReady(PhotoAngle.Side, photos.drafts.single()), events.last())
            assertEquals(null, after.stateFlow.value.draftingAngle)
            assertTrue(photos.added.isEmpty())
            assertEquals("the tab stays on its side", PhotoAngle.Front, after.stateFlow.value.angle)
            assertEquals(clears + 1, photos.clears)
        }

    @Test
    fun `what goes wrong with New measurement's photo is told to the sheet`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        photos.addError = UnreadablePhotoException(IOException())
        send(
            viewModel,
            ProgressPhotosAction.AddToSheet(PhotoAngle.Front, fromCamera = false),
            ProgressPhotosAction.GalleryClosed("content://a"),
        )
        assertEquals(ProgressPhotosEvent.DraftFailed(PhotoProblem.Unreadable), events.last())
        send(viewModel, ProgressPhotosAction.AddToSheet(PhotoAngle.Front, fromCamera = true))
        send(viewModel, ProgressPhotosAction.NoCamera)
        assertEquals(ProgressPhotosEvent.DraftFailed(PhotoProblem.NoCamera), events.last())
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
    fun `the camera's photo is saved after Android ended the app, under its side`() = runTest(dispatcher) {
        val saved = SavedStateHandle()
        val before = createViewModel(saved)
        send(
            before,
            ProgressPhotosAction.AddClick,
            ProgressPhotosAction.SelectNewAngle(PhotoAngle.Side),
            ProgressPhotosAction.TakePhoto,
        )
        assertEquals(ProgressPhotosEvent.OpenCamera("content://capture"), events.last())
        val clears = photos.clears

        // A new process gets a new ViewModel with what was saved, and then the camera's result.
        val after = createViewModel(saved.restored())
        assertEquals("the open camera's file is kept", clears, photos.clears)

        send(after, ProgressPhotosAction.CameraClosed(hasPhoto = true))
        assertEquals(listOf("content://capture" to PhotoAngle.Side), photos.added)
        assertEquals(PhotoAngle.Side, after.stateFlow.value.angle)
        assertEquals("then it is cleared", clears + 1, photos.clears)
    }

    @Test
    fun `the gallery's photo is saved after Android ended the app, under its side`() = runTest(dispatcher) {
        val saved = SavedStateHandle()
        send(
            createViewModel(saved),
            ProgressPhotosAction.AddClick,
            ProgressPhotosAction.SelectNewAngle(PhotoAngle.Back),
            ProgressPhotosAction.ChooseFromGallery,
        )
        val after = createViewModel(saved.restored())
        send(after, ProgressPhotosAction.GalleryClosed("content://a"))
        assertEquals(listOf("content://a" to PhotoAngle.Back), photos.added)
        assertEquals(PhotoAngle.Back, after.stateFlow.value.angle)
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
    fun `the tab follows a photo to its new side and marks it, and Compare counts it there`() = runTest(dispatcher) {
        photos.stored.value = listOf(photo(3, "2026-12-18"), photo(2, "2026-12-01"), photo(1, "2026-10-24"))
        val viewModel = createViewModel()
        send(viewModel, ProgressPhotosAction.Open(1), ProgressPhotosAction.SetAngle(1, PhotoAngle.Side))

        val moved = viewModel.stateFlow.value
        assertEquals(PhotoAngle.Side, moved.angle)
        assertEquals("still open, on its new side", PhotoAngle.Side, moved.open?.angle)
        assertEquals(listOf(1L), moved.shown.map { it.id })
        assertEquals("under its month", 1, moved.markedItem)
        assertFalse(moved.canCompare)

        send(viewModel, ProgressPhotosAction.SetAngle(1, PhotoAngle.Front))
        assertEquals("after two months' headers and two photos", 4, viewModel.stateFlow.value.markedItem)
        assertTrue(viewModel.stateFlow.value.canCompare)
    }

    @Test
    fun `a photo that can't be moved stays where it is and says so`() = runTest(dispatcher) {
        photos.stored.value = listOf(photo(1, "2026-12-18"))
        photos.angleError = SQLiteException("disk full")
        val viewModel = createViewModel()
        send(viewModel, ProgressPhotosAction.Open(1), ProgressPhotosAction.SetAngle(1, PhotoAngle.Side))
        assertEquals(ProgressPhotosEvent.ShowSaveFailed, events.last())
        assertEquals(PhotoAngle.Front, viewModel.stateFlow.value.angle)
        assertEquals(PhotoAngle.Front, viewModel.stateFlow.value.open?.angle)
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

    @Test
    fun `an opened photo has what was measured on its day and the day's other photos`() = runTest(dispatcher) {
        fun entry(type: MeasurementType, value: Float, date: String) = Measurement(
            date = LocalDate.parse(date), timestamp = Instant.parse("${date}T08:00:00Z"), type = type, value = value,
        )
        measurements.weights = listOf(
            entry(MeasurementType.WAIST, 98.5f, "2026-12-18"),
            entry(MeasurementType.WEIGHT, 94.5f, "2026-12-18"),
            entry(MeasurementType.WEIGHT, 96.0f, "2026-12-01"),
        )
        photos.stored.value = listOf(
            photo(4, "2026-12-18").copy(angle = PhotoAngle.Back),
            photo(3, "2026-12-18"),
            photo(2, "2026-12-18").copy(angle = PhotoAngle.Side),
            photo(1, "2026-11-01"),
        )
        val viewModel = createViewModel()
        val days = setOf(LocalDate.parse("2026-12-18"), LocalDate.parse("2026-11-01"))
        assertEquals(days, viewModel.stateFlow.value.photoDays)

        send(viewModel, ProgressPhotosAction.OpenDay(LocalDate.parse("2026-12-18")))
        val open = viewModel.stateFlow.value
        assertEquals("Front first", 3L, open.open?.id)
        assertEquals(mapOf(MeasurementType.WEIGHT to 94.5, MeasurementType.WAIST to 98.5), open.openDayValues)
        assertNull("the day has its own weight", open.openNearestWeight)
        assertEquals(listOf(2L, 4L), open.openDayOthers.map { it.id })

        send(viewModel, ProgressPhotosAction.Open(2))
        assertEquals(listOf(3L, 4L), viewModel.stateFlow.value.openDayOthers.map { it.id })
        assertEquals("the tab stays on its side", PhotoAngle.Front, viewModel.stateFlow.value.angle)

        // A new date takes the photo to the other day.
        send(viewModel, ProgressPhotosAction.SetDate(2, LocalDate.parse("2026-11-01")))
        val moved = viewModel.stateFlow.value
        assertTrue(moved.openDayValues.isEmpty())
        assertEquals(listOf(1L), moved.openDayOthers.map { it.id })
        assertNull("no weigh-in within 7 days", moved.openNearestWeight)

        // December 1 is 7 days away.
        send(viewModel, ProgressPhotosAction.SetDate(2, LocalDate.parse("2026-12-08")))
        val near = viewModel.stateFlow.value.openNearestWeight!!
        assertEquals(LocalDate.parse("2026-12-01") to 96.0, near.key to near.value)
    }

    @Test
    fun `there are photos until the last one is deleted, whatever its side (TOM-178)`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        assertFalse(viewModel.stateFlow.value.hasPhotos)

        photos.stored.value = listOf(photo(2, "2026-12-18").copy(angle = PhotoAngle.Back), photo(1, "2026-01-01"))
        advanceUntilIdle()
        assertTrue(viewModel.stateFlow.value.hasPhotos)

        photos.delete(1)
        advanceUntilIdle()
        assertTrue(viewModel.stateFlow.value.hasPhotos)

        photos.delete(2)
        advanceUntilIdle()
        assertFalse(viewModel.stateFlow.value.hasPhotos)
    }
}
