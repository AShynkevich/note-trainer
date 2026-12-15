package com.example.note_trainer.ui.training

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.note_trainer.R
import com.example.note_trainer.staff.DEFAULT_STEP_RANGE
import com.example.note_trainer.staff.StaffView
import com.example.note_trainer.ui.isRussianUi
import com.example.note_trainer.ui.theme.StaffInk
import com.example.note_trainer.ui.theme.StaffPaper
import com.example.note_trainer.ui.theme.SuccessGreen

/** Paper-coloured card holding the staff; the caller decides how it fills the available space. */
@Composable
internal fun StaffPanel(state: TrainingUiState, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = StaffPaper),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
    ) {
        val inkColor by animateColorAsState(
            targetValue = if (state.noteHit) SuccessGreen else StaffInk,
            label = "staffInk",
        )
        StaffView(
            note = state.currentNote,
            stepRange = state.staffStepRange(),
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            inkColor = inkColor,
        )
    }
}

/**
 * Vertical window for the staff, derived from the notes the drill can produce. Without this the canvas
 * always reserved room for the whole written range, leaving the staff small and the empty space large.
 */
internal fun TrainingUiState.staffStepRange(): IntRange {
    val pool = config.notePool
    if (pool.isEmpty()) return DEFAULT_STEP_RANGE
    val lowest = pool.minOf { it.staffStep }
    val highest = pool.maxOf { it.staffStep }
    return (minOf(0, lowest) - STAFF_MARGIN_STEPS)..(maxOf(8, highest) + STAFF_MARGIN_STEPS)
}

/** Two staff spaces of breathing room above and below the outermost note. */
private const val STAFF_MARGIN_STEPS = 4

/** Current note centred on the screen, the upcoming note on the right, count-in in the same slot. */
@Composable
internal fun NoteCaption(state: TrainingUiState) {
    val note = state.currentNote
    val russian = isRussianUi()
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
    ) {
        // Equal weights on both sides keep the current note exactly centred on the screen.
        Spacer(Modifier.weight(1f))

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = note?.label ?: "—",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = countInOrNoteCaption(state, russian),
                style = MaterialTheme.typography.bodySmall,
                color = if (state.phase == PracticePhase.COUNT_IN) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.End,
        ) {
            Text(
                text = stringResource(R.string.label_next),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = state.nextNote?.label ?: "—",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun countInOrNoteCaption(state: TrainingUiState, russian: Boolean): String {
    if (state.phase == PracticePhase.COUNT_IN) {
        return stringResource(R.string.label_count_in_counter, state.countInRemaining)
    }
    val note = state.currentNote
        ?: return stringResource(R.string.label_hint_press_start)
    return "${note.solfegeLabel(russian)}  ·  ${note.duration.displayName(russian)}"
}
