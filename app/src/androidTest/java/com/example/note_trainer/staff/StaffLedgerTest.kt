package com.example.note_trainer.staff

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.example.note_trainer.music.WrittenNote
import com.example.note_trainer.ui.theme.NotetrainerTheme
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * Renders the staff and measures the pixels, instead of eyeballing a debug gallery.
 *
 * Ledger lines are the easiest thing to get subtly wrong (missing line, extra line, wrong side), so
 * the test recovers their positions in staff steps from the bitmap and compares with the domain table.
 */
class StaffLedgerTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun ledgerLinesAppearAtExpectedStaffSteps() {        var noteMidi by mutableIntStateOf(57)

        composeRule.setContent {
            NotetrainerTheme {
                StaffView(
                    note = WrittenNote.of(noteMidi),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                        .testTag(STAFF_TAG),
                )
            }
        }

        // written midi -> expected ledger steps (even steps outside 0..8, from the domain table)
        val cases = listOf(
            57 to listOf(-4, -2), // A3
            58 to listOf(-2), // Bb3
            60 to listOf(-2), // C4
            64 to emptyList(), // E4, bottom line
            77 to emptyList(), // F5, top line
            81 to listOf(10), // A5
            84 to listOf(10, 12), // C6
            90 to listOf(10, 12, 14), // F#6
        )

        cases.forEach { (midi, expected) ->
            noteMidi = midi
            composeRule.waitForIdle()

            val bitmap = composeRule.onNodeWithTag(STAFF_TAG).captureToImage()
            val detected = ledgerSteps(bitmap)

            assertEquals(
                "ledger lines for written midi $midi",
                expected.sorted(),
                detected,
            )
        }
    }

    /**
     * Recovers the notehead's vertical position in staff steps and compares it with the domain table.
     * This is what catches a one-step shift: the ledger lines can look right while the head is drawn
     * in the neighbouring space (e.g. B3 rendered where C4 belongs).
     */
    @Test
    fun noteheadsSitAtTheExpectedStaffStep() {
        var noteMidi by mutableIntStateOf(59)

        composeRule.setContent {
            NotetrainerTheme {
                StaffView(
                    note = WrittenNote.of(noteMidi),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                        .testTag(STAFF_TAG),
                )
            }
        }

        val cases = mapOf(
            58 to -3.0, // Bb3, space below the first ledger
            59 to -3.0, // B3
            60 to -2.0, // C4, first ledger line
            62 to -1.0, // D4
            64 to 0.0, // E4, bottom line
            65 to 1.0, // F4
            67 to 2.0, // G4, second line
            71 to 4.0, // B4, middle line
            74 to 6.0, // D5, fourth line
            77 to 8.0, // F5, top line
            79 to 9.0, // G5, space above
            81 to 10.0, // A5, first ledger above
            84 to 12.0, // C6
            90 to 15.0, // F#6
        )

        cases.forEach { (midi, expectedStep) ->
            noteMidi = midi
            composeRule.waitForIdle()

            val bitmap = composeRule.onNodeWithTag(STAFF_TAG).captureToImage()
            val actual = noteheadStep(bitmap)

            assertEquals(
                "notehead step for written midi $midi",
                expectedStep,
                actual ?: Double.NaN,
                0.25,
            )
        }
    }

    /**
     * Finds the notehead near the note column: a run at least 0.85 staff-spaces wide that spans at
     * least half a space vertically. Ledger lines are wide but only 2-3 pixels thick, stems are thin,
     * and the accidental sits outside the column, so they are all excluded.
     */
    private fun noteheadStep(bitmap: ImageBitmap): Double? {
        val pixels = bitmap.toPixelMap()
        val width = bitmap.width
        val height = bitmap.height
        val lineSpacing = height / 14f
        val bottomLineY = 11f * lineSpacing
        val centerX = width * 0.58f
        val xFrom = (centerX - 0.7f * lineSpacing).roundToInt()
        val xTo = (centerX + 0.7f * lineSpacing).roundToInt()
        val minRun = (0.85f * lineSpacing).roundToInt()

        val rows = mutableListOf<Int>()
        for (y in 0 until height) {
            var run = 0
            var longest = 0
            for (x in xFrom until xTo) {
                val color = pixels[x, y]
                val dark = color.red < 0.4f && color.green < 0.4f && color.blue < 0.4f
                if (dark) {
                    run++
                    if (run > longest) longest = run
                } else {
                    run = 0
                }
            }
            if (longest >= minRun) rows += y
        }
        if (rows.isEmpty()) return null

        val clusters = mutableListOf<MutableList<Int>>()
        for (y in rows) {
            if (clusters.isNotEmpty() && y - clusters.last().last() <= 4) {
                clusters.last() += y
            } else {
                clusters += mutableListOf(y)
            }
        }
        val head = clusters.filter { it.size >= (0.5f * lineSpacing).roundToInt() }
            .maxByOrNull { it.size }
            ?: return null

        val center = head.average().toFloat()
        return ((bottomLineY - center) / (lineSpacing / 2f)).toDouble()
    }

    /**
     * Recovers ledger-line positions in staff steps: wide dark horizontal runs outside the five staff
     * lines. Noteheads (1.24 spaces) and stems are narrower than the [minRun] threshold, so they are
     * not mistaken for ledger lines.
     */
    private fun ledgerSteps(bitmap: ImageBitmap): List<Int> {
        val pixels = bitmap.toPixelMap()
        val width = bitmap.width
        val height = bitmap.height
        val lineSpacing = height / 14f
        val bottomLineY = 11f * lineSpacing
        val halfSpace = lineSpacing / 2f
        val minRun = (1.7f * lineSpacing).roundToInt()

        val xFrom = (width * 0.42f).roundToInt()
        val xTo = (width * 0.95f).roundToInt()

        val rowCenters = mutableListOf<Float>()
        var group = mutableListOf<Int>()

        for (y in 0 until height) {
            val step = (bottomLineY - y) / halfSpace
            val outsideStaff = step <= -1.2f || step >= 9.2f
            if (!outsideStaff) continue

            var run = 0
            var longest = 0
            for (x in xFrom until xTo) {
                val color = pixels[x, y]
                val dark = color.red < 0.4f && color.green < 0.4f && color.blue < 0.4f
                if (dark) {
                    run++
                    if (run > longest) longest = run
                } else {
                    run = 0
                }
            }
            if (longest < minRun) continue

            if (group.isEmpty() || y - group.last() <= 2) {
                group.add(y)
            } else {
                rowCenters.add(group.average().toFloat())
                group = mutableListOf(y)
            }
        }
        if (group.isNotEmpty()) rowCenters.add(group.average().toFloat())

        return rowCenters
            .map { ((bottomLineY - it) / halfSpace).roundToInt() }
            .sorted()
    }

    private companion object {
        const val STAFF_TAG = "staff"
    }
}
