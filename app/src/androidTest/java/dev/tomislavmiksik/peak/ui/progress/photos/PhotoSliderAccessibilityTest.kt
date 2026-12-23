package dev.tomislavmiksik.peak.ui.progress.photos

import android.content.Intent
import android.os.Bundle
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.tomislavmiksik.peak.core.domain.model.PhotoAngle
import dev.tomislavmiksik.peak.core.domain.model.StoredPhoto
import dev.tomislavmiksik.peak.ui.theme.PeakTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate

/**
 * The slider without a drag (TOM-113, progress-photos spec "Moving the slider with TalkBack or a
 * keyboard"): what Android hands TalkBack and Voice Access, and that their actions move it. Maestro has
 * no TalkBack.
 */
@RunWith(AndroidJUnit4::class)
class PhotoSliderAccessibilityTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private lateinit var activity: ComponentActivity
    private var share by mutableFloatStateOf(0.5f)

    private fun photo(id: Long, day: Int) =
        StoredPhoto(id, LocalDate.of(2026, 12, day), PhotoAngle.Front, File("missing.jpg"))

    @Before
    fun showSlider() {
        val intent = Intent(instrumentation.targetContext, ComponentActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        activity = instrumentation.startActivitySync(intent) as ComponentActivity
        instrumentation.runOnMainSync {
            activity.setContent {
                PeakTheme { PhotoSlider(photo(1, 1), photo(2, 20), share, onShareChange = { share = it }) }
            }
        }
    }

    @After
    fun close() = instrumentation.runOnMainSync { activity.finish() }

    private fun slider(): AccessibilityNodeInfo {
        repeat(ATTEMPTS) {
            instrumentation.waitForIdleSync()
            instrumentation.uiAutomation.rootInActiveWindow?.let(::find)?.let { return it }
            Thread.sleep(WAIT_MILLIS)
        }
        error("No slider in the accessibility tree")
    }

    private fun find(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (node.rangeInfo != null) return node
        return (0 until node.childCount).firstNotNullOfOrNull { index -> node.getChild(index)?.let(::find) }
    }

    /** Until the element itself says so: it is drawn again a moment after [share] changes. */
    private fun waitForShare(expected: Float) {
        repeat(ATTEMPTS) {
            if (kotlin.math.abs(slider().rangeInfo.current - expected) < TOLERANCE) return
            Thread.sleep(WAIT_MILLIS)
        }
        assertEquals(expected, slider().rangeInfo.current, TOLERANCE)
        assertEquals(expected, share, TOLERANCE)
    }

    @Test
    fun itIsOneSliderElementThatReadsBothDaysAndTheShare() {
        val node = slider()
        assertEquals("android.widget.SeekBar", node.className)
        assertEquals(0.5f, node.rangeInfo.current, TOLERANCE)
        assertTrue("${node.contentDescription}", node.contentDescription.contains("50"))
        assertNotNull(node.stateDescription)
        assertTrue(node.isFocusable)
    }

    @Test
    fun adjustingItMovesTheHandle() {
        assertTrue(slider().performAction(AccessibilityAction.ACTION_SCROLL_FORWARD.id))
        waitForShare(0.55f)
        assertTrue(slider().performAction(AccessibilityAction.ACTION_SCROLL_BACKWARD.id))
        waitForShare(0.5f)
        val target = Bundle().apply { putFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE, 0.8f) }
        assertTrue(slider().performAction(AccessibilityAction.ACTION_SET_PROGRESS.id, target))
        waitForShare(0.8f)
        assertTrue("${slider().contentDescription}", slider().contentDescription.contains("80"))
    }

    private companion object {
        const val ATTEMPTS = 40
        const val WAIT_MILLIS = 100L
        const val TOLERANCE = 0.001f
    }
}
