package com.example.note_trainer.staff

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.note_trainer.R
import com.example.note_trainer.music.Accidental
import com.example.note_trainer.music.NoteDuration
import com.example.note_trainer.music.StaffPosition
import com.example.note_trainer.music.WrittenNote
import com.example.note_trainer.ui.theme.StaffInk
import com.example.note_trainer.ui.theme.StaffPaper

/**
 * Treble staff with one note, drawn from the geometry in `music.StaffPosition`.
 *
 * The canvas is 14 line-spacings tall: 7 above the top line (room for ledger lines up to F#6) and 3
 * below the bottom line (room for B♭3). Glyphs for the clef and accidentals come from Bravura
 * (SMuFL, SIL OFL); noteheads, stems and flags are drawn as paths so their geometry stays exact.
 */
@Composable
fun StaffView(
    note: WrittenNote?,
    modifier: Modifier = Modifier,
    /** Vertical window in staff steps (half-spaces) from the bottom line; 0 is E4, 8 is F5. */
    stepRange: IntRange = DEFAULT_STEP_RANGE,
    inkColor: Color = StaffInk,
) {
    val textMeasurer = rememberTextMeasurer()
    val bravura = remember { FontFamily(Font(R.font.bravura)) }
    val fontScale = LocalDensity.current.fontScale

    Canvas(modifier) {
        val minStep = stepRange.first
        val maxStep = stepRange.last
        val spans = ((maxStep - minStep) / 2f).coerceAtLeast(MINIMUM_SPANS)
        val s = size.height / spans
        val bottomLineY = maxStep * s / 2f

        fun yOf(step: Int): Float = bottomLineY - step * s / 2f

        drawStaff(s, bottomLineY, inkColor)

        val glyphSizeSp = (GLYPH_EM_SPANS * s / (density * fontScale)).sp
        val clefStyle = TextStyle(fontFamily = bravura, fontSize = glyphSizeSp, color = inkColor)
        val clefLayout = textMeasurer.measure(AnnotatedString(CLEF_GLYPH), style = clefStyle)
        drawText(
            textLayoutResult = clefLayout,
            topLeft = Offset(CLEF_X_SPANS * s, yOf(2) - clefLayout.firstBaseline),
        )

        if (note != null) {
            drawNote(
                note = note,
                centerX = size.width * NOTE_X_FRACTION,
                centerY = yOf(note.staffStep),
                s = s,
                inkColor = inkColor,
                noteY = ::yOf,
                accidentalLayout = note.accidental
                    .takeIf { it != Accidental.NATURAL }
                    ?.let { accidental ->
                        textMeasurer.measure(
                            AnnotatedString(accidental.smufl.toString()),
                            style = clefStyle,
                        )
                    },
            )
        }
    }
}

private fun DrawScope.drawStaff(s: Float, bottomLineY: Float, inkColor: Color) {
    val strokeWidth = (0.09f * s).coerceAtLeast(1f)
    val left = 0.4f * s
    val right = size.width - 0.4f * s

    repeat(StaffPosition.LINE_COUNT) { index ->
        val y = bottomLineY - index * s
        drawLine(inkColor, Offset(left, y), Offset(right, y), strokeWidth)
    }

    // Final bar line.
    drawLine(
        color = inkColor,
        start = Offset(right - s, bottomLineY - 4 * s),
        end = Offset(right - s, bottomLineY),
        strokeWidth = strokeWidth * 2.2f,
    )
}

private fun DrawScope.drawNote(
    note: WrittenNote,
    centerX: Float,
    centerY: Float,
    s: Float,
    inkColor: Color,
    noteY: (Int) -> Float,
    accidentalLayout: TextLayoutResult?,
) {
    // Ledger lines first, so the notehead sits on top of them.
    val ledgerHalfWidth = 1.05f * s
    note.ledgerSteps.forEach { step ->
        val y = noteY(step)
        drawLine(
            color = inkColor,
            start = Offset(centerX - ledgerHalfWidth, y),
            end = Offset(centerX + ledgerHalfWidth, y),
            strokeWidth = (0.09f * s).coerceAtLeast(1f),
        )
    }

    accidentalLayout?.let { layout ->
        // SMuFL accidental origins are their own reference point, not necessarily the ink centre:
        // the flat hangs mostly above the baseline, so it needs a half-space nudge down.
        val verticalNudge = if (note.accidental == Accidental.FLAT) FLAT_CENTER_NUDGE_SPACES * s else 0f
        drawText(
            textLayoutResult = layout,
            topLeft = Offset(
                centerX - ACCIDENTAL_GAP_SPANS * s - layout.size.width,
                centerY + verticalNudge - layout.firstBaseline,
            ),
        )
    }

    val radiusX = 0.62f * s
    val radiusY = 0.45f * s
    val headTopLeft = Offset(centerX - radiusX, centerY - radiusY)
    val headSize = Size(radiusX * 2f, radiusY * 2f)

    rotate(degrees = -18f, pivot = Offset(centerX, centerY)) {
        if (note.duration.isHollow) {
            drawOval(color = StaffPaper, topLeft = headTopLeft, size = headSize)
            drawOval(
                color = inkColor,
                topLeft = headTopLeft,
                size = headSize,
                style = Stroke(width = 0.13f * s),
            )
        } else {
            drawOval(color = inkColor, topLeft = headTopLeft, size = headSize)
        }
    }

    if (note.duration == NoteDuration.WHOLE) return

    val stemDown = StaffPosition.stemPointsDown(note.staffStep)
    val stemX = if (stemDown) centerX - 0.56f * s else centerX + 0.56f * s
    val stemLength = 3.4f * s
    val stemEndY = if (stemDown) centerY + stemLength else centerY - stemLength

    drawLine(
        color = inkColor,
        start = Offset(stemX, centerY),
        end = Offset(stemX, stemEndY),
        strokeWidth = (0.1f * s).coerceAtLeast(1f),
        cap = StrokeCap.Butt,
    )

    if (note.duration.flags > 0) {
        drawFlags(
            x = stemX,
            startY = stemEndY,
            stemDown = stemDown,
            count = note.duration.flags, s = s, inkColor = inkColor)
    }
}

private fun DrawScope.drawFlags(
    x: Float, startY: Float, stemDown: Boolean, count: Int, s: Float, inkColor: Color,
) {
    val stroke = (0.14f * s).coerceAtLeast(1.2f)
    val verticalSign = if (stemDown) -1f else 1f
    val horizontalSign = if (stemDown) -1f else 1f

    repeat(count) { index ->
        val y = startY + verticalSign * index * 0.8f * s
        val path = Path().apply {
            moveTo(x, y)
            cubicTo(
                x + horizontalSign * 1.25f * s,
                y + verticalSign * 0.05f * s,
                x + horizontalSign * 1.15f * s,
                y + verticalSign * 1.15f * s,
                x + horizontalSign * 0.18f * s,
                y + verticalSign * 1.62f * s,
            )
        }
        drawPath(path, color = inkColor, style = Stroke(width = stroke, cap = StrokeCap.Round))
    }
}

private const val VERTICAL_SPANS = 14f
private const val BOTTOM_LINE_SPANS = 11f

/** Enough room for the five lines plus two spaces above and below, for the clef and one ledger line. */
const val MINIMUM_SPANS = 8f

/**
 * Default window: two spaces below the bottom line (B♭3) to two spaces above the top line (F♯6),
 * i.e. the full written sax range. Callers can tighten it so the staff fills the card.
 */
val DEFAULT_STEP_RANGE: IntRange = -6..22
private const val CLEF_X_SPANS = 0.45f
private const val NOTE_X_FRACTION = 0.58f
private const val GLYPH_EM_SPANS = 4f
private const val CLEF_GLYPH = "\uE050" // SMuFL gClef
private const val FLAT_CENTER_NUDGE_SPACES = 0.53f
private const val ACCIDENTAL_GAP_SPANS = 1.15f

/** Dev aid: the awkward notes of the written range, to eyeball ledger-line counts and stem sides. */
@Preview(widthDp = 420, heightDp = 1240)
@Composable
private fun StaffRangeGalleryPreview() {
    Column(Modifier.background(StaffPaper)) {
        listOf(57, 58, 60, 64, 71, 77, 81, 84, 88, 90).forEach { midi ->
            StaffView(
                note = WrittenNote.of(midi),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(116.dp),
            )
        }
    }
}
