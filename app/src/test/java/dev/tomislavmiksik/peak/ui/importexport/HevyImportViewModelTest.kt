package dev.tomislavmiksik.peak.ui.importexport

import androidx.lifecycle.SavedStateHandle
import dev.tomislavmiksik.peak.core.data.importexport.DocumentReader
import dev.tomislavmiksik.peak.core.data.importexport.HevyFileReader
import dev.tomislavmiksik.peak.core.data.importexport.HevyMeasurementsParser
import dev.tomislavmiksik.peak.core.data.importexport.PickedDocument
import dev.tomislavmiksik.peak.core.data.local.entity.Measurement
import dev.tomislavmiksik.peak.core.data.local.entity.MeasurementType
import dev.tomislavmiksik.peak.core.domain.model.BodyAccess
import dev.tomislavmiksik.peak.core.domain.model.ExistingChoice
import dev.tomislavmiksik.peak.core.domain.model.HealthConnectWrite
import dev.tomislavmiksik.peak.core.domain.model.LimbPick
import dev.tomislavmiksik.peak.testing.FakeHealthConnectRepository
import dev.tomislavmiksik.peak.core.domain.model.HEVY_SOURCE
import dev.tomislavmiksik.peak.core.domain.model.PEAK_FILE_SOURCE
import dev.tomislavmiksik.peak.core.domain.repository.FoodRepository
import dev.tomislavmiksik.peak.testing.FakeMeasurementRepository
import dev.tomislavmiksik.peak.testing.FakeNutritionRepository
import dev.tomislavmiksik.peak.testing.MutableClock
import dev.tomislavmiksik.peak.ui.progress.ChartRange
import dev.tomislavmiksik.peak.ui.progress.ProgressRangeRequests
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class HevyImportViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val measurements = FakeMeasurementRepository()
    private val healthConnect = FakeHealthConnectRepository().apply { access = BodyAccess.NONE }
    private val ranges = ProgressRangeRequests()
    private val clock = MutableClock(Instant.parse("2026-12-21T18:00:00Z"))
    private val today = LocalDate.of(2026, 12, 21)
    private val files = mutableMapOf<String, PickedDocument>()

    private val documents = object : DocumentReader {
        override suspend fun read(uri: String) = files[uri]
    }

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun hevy(vararg rows: String) =
        (listOf(HevyMeasurementsParser.HEVY_COLUMNS.joinToString(",")) + rows).joinToString("\n")

    /** A Hevy row for [daysAgo] with weight and, optionally, body fat and biceps. */
    private fun row(
        daysAgo: Long,
        kg: String,
        fat: String = "",
        leftBicep: String = "",
        rightBicep: String = "",
    ): String {
        val date = today.minusDays(daysAgo)
        val month = date.month.name.lowercase().replaceFirstChar { it.uppercase() }.take(3)
        val cells = HevyMeasurementsParser.HEVY_COLUMNS.associateWith { "" }.toMutableMap()
        cells["date"] = "\"${date.dayOfMonth} $month ${date.year}, 00:00\""
        cells["weight_kg"] = kg
        cells["fat_percent"] = fat
        cells["left_bicep_cm"] = leftBicep
        cells["right_bicep_cm"] = rightBicep
        return HevyMeasurementsParser.HEVY_COLUMNS.joinToString(",") { cells.getValue(it) }
    }

    private val nutrition = FakeNutritionRepository()
    private val foodIds = mutableMapOf<String, Long>()
    private val foods = object : FoodRepository by unusedFoods() {
        override suspend fun localFoodIdsByName(names: Set<String>) = foodIds.filterKeys { it in names }
    }

    private fun TestScope.viewModel(uri: String = "file", source: String = "HEVY"): HevyImportViewModel {
        val viewModel = HevyImportViewModel(
            SavedStateHandle(mapOf("uri" to uri, "source" to source)),
            HevyFileReader(documents, clock, dispatcher),
            measurements,
            healthConnect,
            ranges,
            clock,
            nutrition,
            foods,
        )
        advanceUntilIdle()
        return viewModel
    }

    private val HevyImportViewModel.preview get() = stateFlow.value as HevyImportState.Preview

    @Test
    fun `the preview counts the file's kinds and the days to import`() = runTest {
        val text = hevy(row(2, "91", fat = "18"), row(1, "90.5"), row(0, "90"), "bad,row")
        files["file"] = PickedDocument("hevy.csv", text)

        val preview = viewModel().preview

        assertEquals("hevy.csv", preview.fileName)
        assertEquals(3, preview.days)
        assertEquals(mapOf(MeasurementType.WEIGHT to 3, MeasurementType.BODY_FAT to 1), preview.kindCounts)
        assertEquals(1, preview.unreadableRows)
        assertFalse(preview.hasLengths)
        assertFalse(preview.canWriteHealthConnect)
        assertEquals(3, preview.daysToImport)
        assertEquals(0, preview.plan.existingDays)
    }

    @Test
    fun `Keep and Overwrite change the days to import`() = runTest {
        files["file"] = PickedDocument("hevy.csv", hevy(row(1, "90.5"), row(0, "90")))
        measurements.stored.value = listOf(
            Measurement(id = 1, date = today, timestamp = clock.now, type = MeasurementType.WEIGHT, value = 92f),
        )
        val viewModel = viewModel()
        assertEquals(1, viewModel.preview.plan.existingDays)
        assertEquals(1, viewModel.preview.daysToImport)

        viewModel.trySendAction(HevyImportAction.PickChoice(ExistingChoice.OVERWRITE))
        advanceUntilIdle()

        assertEquals(2, viewModel.preview.daysToImport)
    }

    @Test
    fun `arms follow the pick`() = runTest {
        files["file"] = PickedDocument("hevy.csv", hevy(row(0, "90", leftBicep = "36", rightBicep = "38")))
        val viewModel = viewModel()
        assertTrue(viewModel.preview.hasArms)
        assertEquals(LimbPick.AVERAGE, viewModel.preview.arms)

        viewModel.trySendAction(HevyImportAction.PickArms(LimbPick.LEFT))
        advanceUntilIdle()
        viewModel.trySendAction(HevyImportAction.Import)
        advanceUntilIdle()

        val arms = measurements.imported.single().actions.single { it.measurement.type == MeasurementType.ARMS }
        assertEquals(36f, arms.measurement.value)
    }

    @Test
    fun `a workout export can't be read, and another file can be picked`() = runTest {
        files["file"] = PickedDocument("workout_data.csv", "title,start_time,exercise_title,weight_kg\nPush,x,Bench,80")
        val viewModel = viewModel()
        assertEquals(HevyImportState.CantRead("workout_data.csv", CantReadReason.WORKOUTS), viewModel.stateFlow.value)

        files["other"] = PickedDocument("hevy.csv", hevy(row(0, "90")))
        viewModel.trySendAction(HevyImportAction.FilePicked("other"))
        advanceUntilIdle()

        assertEquals("hevy.csv", viewModel.preview.fileName)
    }

    @Test
    fun `importing shows Done, and the Health Connect line follows the write`() = runTest {
        healthConnect.access = BodyAccess(read = setOf(MeasurementType.WEIGHT), write = setOf(MeasurementType.WEIGHT))
        measurements.importResult = HealthConnectWrite.Written
        files["file"] = PickedDocument("hevy.csv", hevy(row(1, "90.5"), row(0, "90")))
        val viewModel = viewModel()
        assertTrue(viewModel.preview.canWriteHealthConnect)

        viewModel.trySendAction(HevyImportAction.Import)
        advanceUntilIdle()

        val done = viewModel.stateFlow.value as HevyImportState.Done
        assertEquals(2, done.plan.changedDays.size)
        assertEquals(DoneHealthConnect.SAVED, done.healthConnect)
        assertTrue(measurements.imported.single().actions.all { it.measurement.sourceApp == null })
    }

    @Test
    fun `with the switch off nothing says Health Connect`() = runTest {
        healthConnect.access = BodyAccess(read = setOf(MeasurementType.WEIGHT), write = setOf(MeasurementType.WEIGHT))
        files["file"] = PickedDocument("hevy.csv", hevy(row(0, "90")))
        val viewModel = viewModel()

        viewModel.trySendAction(HevyImportAction.HealthConnectSwitch(false))
        advanceUntilIdle()
        viewModel.trySendAction(HevyImportAction.Import)
        advanceUntilIdle()

        assertEquals(DoneHealthConnect.NONE, (viewModel.stateFlow.value as HevyImportState.Done).healthConnect)
        assertEquals("com.hevy", measurements.imported.single().actions.single().measurement.sourceApp)
    }

    @Test
    fun `a failed save keeps the preview with its error, and nothing is imported`() = runTest {
        measurements.failImport = true
        files["file"] = PickedDocument("hevy.csv", hevy(row(0, "90")))
        val viewModel = viewModel()

        viewModel.trySendAction(HevyImportAction.Import)
        advanceUntilIdle()

        assertTrue(viewModel.preview.saveFailed)
        assertFalse(viewModel.preview.importing)
    }

    @Test
    fun `See it on Progress asks Progress for the All range`() = runTest {
        files["file"] = PickedDocument("hevy.csv", hevy(row(0, "90")))
        val viewModel = viewModel()

        viewModel.trySendAction(HevyImportAction.SeeOnProgress)
        advanceUntilIdle()

        assertEquals(ChartRange.ALL, ranges.range.value)
    }

    // From a Peak export (TOM-151)

    @Test
    fun `a Peak measurements file previews like Hevy's and keeps its own source`() = runTest {
        files["file"] = PickedDocument(
            "peak-measurements.csv",
            "date,weight_kg,arms_cm\n2026-12-20,91.0,36\n2026-12-21,90.0,\n",
        )

        val viewModel = viewModel(source = "PEAK")
        val preview = viewModel.preview

        assertTrue(viewModel.isPeak)
        assertEquals(2, preview.days)
        assertEquals(mapOf(MeasurementType.WEIGHT to 2, MeasurementType.ARMS to 1), preview.kindCounts)
        assertFalse(preview.hasArms)
        val inserted = preview.plan.actions.map { it.measurement }
        assertTrue(inserted.all { it.sourceApp == PEAK_FILE_SOURCE })
        assertEquals(36f, inserted.single { it.type == MeasurementType.ARMS }.value)
    }

    @Test
    fun `a Hevy file picked from a Peak export can't be read`() = runTest {
        files["file"] = PickedDocument("hevy.csv", hevy(row(1, "90")))

        assertEquals(
            HevyImportState.CantRead("hevy.csv", CantReadReason.NOT_PEAK),
            viewModel(source = "PEAK").stateFlow.value,
        )
    }

    @Test
    fun `a Peak food log previews its days and imports with the matched foods`() = runTest {
        files["file"] = PickedDocument(
            "peak-food-log.csv",
            "date,time,food,grams,kcal,protein_g,carbs_g,fat_g\n" +
                "2026-12-20,08:00,Chicken,200,240,45,0,5\n" +
                "2026-12-21,08:00,Chicken,250,300,56,0,7\n" +
                "2026-12-21,19:00,,,450,30,50,14\n",
        )
        nutrition.loggedDates.value = setOf(today)
        foodIds["Chicken"] = 9L

        val viewModel = viewModel(source = "PEAK")
        val preview = viewModel.stateFlow.value as HevyImportState.FoodPreview
        assertEquals(2, preview.days)
        assertEquals(2, preview.foods)
        assertEquals(1, preview.quickAdds)
        assertEquals(1, preview.plan.existingDays)
        assertEquals(1, preview.daysToImport)

        viewModel.trySendAction(HevyImportAction.PickChoice(ExistingChoice.OVERWRITE))
        advanceUntilIdle()
        assertEquals(2, (viewModel.stateFlow.value as HevyImportState.FoodPreview).daysToImport)

        viewModel.trySendAction(HevyImportAction.Import)
        advanceUntilIdle()

        val done = viewModel.stateFlow.value as HevyImportState.FoodDone
        assertEquals(2, done.plan.changedDays.size)
        val (plan, ids) = nutrition.foodImports.single()
        assertTrue(plan.replace)
        assertEquals(mapOf("Chicken" to 9L), ids)
    }

    @Test
    fun `Hevy's imports still keep Hevy's source`() = runTest {
        files["file"] = PickedDocument("hevy.csv", hevy(row(1, "90")))

        assertEquals(HEVY_SOURCE, viewModel().preview.plan.actions.single().measurement.sourceApp)
    }

    private fun unusedFoods(): FoodRepository = java.lang.reflect.Proxy.newProxyInstance(
        FoodRepository::class.java.classLoader,
        arrayOf(FoodRepository::class.java),
    ) { _, method, _ -> error("${method.name} isn't used by these tests") } as FoodRepository
}
