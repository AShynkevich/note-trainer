package com.example.note_trainer.ui.training

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.note_trainer.R
import com.example.note_trainer.music.WrittenNote
import com.example.note_trainer.staff.DEFAULT_STEP_RANGE
import com.example.note_trainer.staff.StaffView
import com.example.note_trainer.training.TrainingConfig
import com.example.note_trainer.training.Verdict
import com.example.note_trainer.ui.theme.ErrorRed
import com.example.note_trainer.ui.theme.NotetrainerTheme
import com.example.note_trainer.ui.theme.StaffPaper
import com.example.note_trainer.ui.theme.SuccessGreen
import com.example.note_trainer.ui.theme.WarnAmber
import com.example.note_trainer.ui.isRussianUi
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun TrainingScreen(
    state: TrainingUiState,
    onToggleSession: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismissMessage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val message = state.message
    LaunchedEffect(message) {
        if (message != null) {
            delay(MESSAGE_VISIBLE_MS)
            onDismissMessage()
        }
    }

    BoxWithConstraints(modifier.fillMaxSize()) {
        if (maxWidth > maxHeight) {
            LandscapeLayout(state, onToggleSession, onOpenSettings, message)
        } else {
            PortraitLayout(state, onToggleSession, onOpenSettings, message)
        }
    }
}

@Composable
private fun PortraitLayout(
    state: TrainingUiState,
    onToggleSession: () -> Unit,
    onOpenSettings: () -> Unit,
    message: Int?,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Header(state, onOpenSettings)
        StaffCard(state, Modifier.fillMaxWidth().aspectRatio(1.85f))
        NoteCaption(state)
        TempoCard(state)
        PrimaryButton(state, onToggleSession)
        if (state.config.microphoneEnabled) {
            MicrophoneCard(state)
            StatsRow(state)
        }
        MessageText(message)
    }
}

/** Landscape: the staff takes the left pane at full height, controls live on the right. */
@Composable
private fun LandscapeLayout(
    state: TrainingUiState,
    onToggleSession: () -> Unit,
    onOpenSettings: () -> Unit,
    message: Int?,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Header(state, onOpenSettings)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(1.4f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StaffCard(state, Modifier.fillMaxWidth().weight(1f))
                NoteCaption(state)
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TempoCard(state)
                PrimaryButton(state, onToggleSession)
                if (state.config.microphoneEnabled) {
                    MicrophoneCard(state)
                    StatsRow(state)
                }
                MessageText(message)
            }
        }
    }
}

@Composable
private fun MessageText(message: Int?) {
    if (message != null) {
        Text(
            text = stringResource(message),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Header(state: TrainingUiState, onOpenSettings: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "${state.config.instrument.displayName}  ·  " +
                    "${state.config.timeSignature.label}  ·  ${state.noteRangeLabel()}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TextButton(onClick = onOpenSettings) {
            Text(stringResource(R.string.action_settings))
        }
    }
}

/** The notes the drill can actually draw, e.g. "C4–B5" — makes an accidental octave toggle obvious. */
private fun TrainingUiState.noteRangeLabel(): String {
    val pool = config.notePool
    if (pool.isEmpty()) return "—"
    val sorted = pool.sortedBy { it.writtenMidi }
    return "${sorted.first().label}–${sorted.last().label}"
}

@Composable
private fun StaffCard(state: TrainingUiState, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = StaffPaper),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
    ) {
        StaffView(
            note = state.currentNote,
            stepRange = state.staffStepRange(),
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
        )
    }
}

/**
 * Vertical window for the staff, derived from the notes the drill can produce. Without this the canvas
 * always reserved room for the whole written range, leaving the staff small and the empty space large.
 */
private fun TrainingUiState.staffStepRange(): IntRange {
    val pool = config.notePool
    if (pool.isEmpty()) return DEFAULT_STEP_RANGE
    val lowest = pool.minOf { it.staffStep }
    val highest = pool.maxOf { it.staffStep }
    return (minOf(0, lowest) - STAFF_MARGIN_STEPS)..(maxOf(8, highest) + STAFF_MARGIN_STEPS)
}

/** Two staff spaces of breathing room above and below the outermost note. */
private const val STAFF_MARGIN_STEPS = 4

@Composable
private fun NoteCaption(state: TrainingUiState) {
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
                text = if (state.phase == PracticePhase.COUNT_IN) {
                    stringResource(R.string.label_count_in_counter, state.countInRemaining)
                } else {
                    note?.let { "${it.solfegeLabel(russian)}  ·  ${it.duration.displayName(russian)}" }
                        ?: stringResource(R.string.label_hint_press_start)
                },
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
private fun TempoCard(state: TrainingUiState) {
    val meter = state.config.timeSignature
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Metric(
                    label = stringResource(R.string.label_tempo),
                    value = stringResource(R.string.label_bpm_value, state.config.bpm),
                )
                Metric(
                    label = stringResource(R.string.label_tact),
                    value = meter.label,
                    alignEnd = true,
                )
                Metric(
                    label = "#",
                    value = stringResource(R.string.label_bar, state.bar + 1),
                    alignEnd = true,
                )
            }
            BeatRow(
                beats = meter.clicksPerBar,
                activeBeat = state.beatInBar,
                active = state.isActive,
                countIn = state.countIn,
            )
            if (state.phase == PracticePhase.COUNT_IN) {
                Text(
                    text = stringResource(R.string.label_count_in_now),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }        }
    }
}

@Composable
private fun Metric(label: String, value: String, alignEnd: Boolean = false) {
    Column(horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text = value, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun BeatRow(beats: Int, activeBeat: Int, active: Boolean, countIn: Boolean) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(beats) { index ->
            val isActive = active && activeBeat == index
            val color = when {
                isActive && countIn -> MaterialTheme.colorScheme.tertiary
                isActive -> MaterialTheme.colorScheme.primary
                index == 0 -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
            }
            Box(
                modifier = Modifier
                    .size(if (index == 0) 16.dp else 12.dp)
                    .background(color, CircleShape),
            )
        }
    }
}

@Composable
private fun PrimaryButton(state: TrainingUiState, onToggleSession: () -> Unit) {
    Button(
        onClick = onToggleSession,
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp),
        shape = RoundedCornerShape(14.dp),
    ) {
        Text(
            text = stringResource(if (state.isActive) R.string.action_stop else R.string.action_start),
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

@Composable
private fun MicrophoneCard(state: TrainingUiState) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = microphoneStatusText(state.micStatus),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                state.reading?.let { reading ->
                    val cents = reading.cents.roundToInt()
                    Text(
                        text = "${if (cents >= 0) "+" else ""}$cents ¢",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
            state.grade?.let { grade ->
                val (text, color) = when (grade.verdict) {
                    Verdict.CORRECT -> stringResource(R.string.verdict_correct) to SuccessGreen
                    Verdict.SHARP -> stringResource(
                        R.string.verdict_sharp,
                        abs(grade.cents).roundToInt(),
                    ) to WarnAmber
                    Verdict.FLAT -> stringResource(
                        R.string.verdict_flat,
                        abs(grade.cents).roundToInt(),
                    ) to WarnAmber
                    Verdict.WRONG_NOTE -> stringResource(R.string.verdict_wrong) to ErrorRed
                }
                Text(
                    text = "$text  (${grade.detectedLabel})",
                    style = MaterialTheme.typography.titleMedium,
                    color = color,
                )
            }
        }
    }
}

@Composable
private fun microphoneStatusText(status: MicStatus): String = when (status) {
    MicStatus.OFF -> stringResource(R.string.label_mic_off)
    MicStatus.READY -> stringResource(R.string.label_ready)
    MicStatus.LISTENING -> stringResource(R.string.label_listening)
    MicStatus.PERMISSION_DENIED -> stringResource(R.string.label_mic_denied)
    MicStatus.UNAVAILABLE -> stringResource(R.string.label_mic_unavailable)
}

@Composable
private fun StatsRow(state: TrainingUiState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Metric(stringResource(R.string.label_hits), state.stats.hits.toString())
        Spacer(Modifier.width(8.dp))
        Metric(stringResource(R.string.label_misses), state.stats.misses.toString())
        Spacer(Modifier.width(8.dp))
        Metric(
            stringResource(R.string.label_accuracy),
            "${state.stats.accuracyPercent}%",
            alignEnd = true,
        )
    }
}

private const val MESSAGE_VISIBLE_MS = 3500L

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun TrainingScreenPreview() {
    NotetrainerTheme {
        TrainingScreen(
            state = TrainingUiState(
                config = TrainingConfig(bpm = 72, microphoneEnabled = true),
                phase = PracticePhase.RUNNING,
                currentNote = WrittenNote.of(67),
                nextNote = WrittenNote.of(71),
                beatInBar = 1,
                micStatus = MicStatus.LISTENING,
            ),
            onToggleSession = {},
            onOpenSettings = {},
            onDismissMessage = {},
        )
    }
}
