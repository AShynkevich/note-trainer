package com.example.note_trainer.ui.training

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.note_trainer.R
import com.example.note_trainer.audio.PitchReading
import com.example.note_trainer.training.Verdict
import com.example.note_trainer.ui.theme.ErrorRed
import com.example.note_trainer.ui.theme.SuccessGreen
import com.example.note_trainer.ui.theme.WarnAmber
import kotlin.math.abs
import kotlin.math.roundToInt

/** The single primary action: start the drill, or stop it. */
@Composable
internal fun SessionButton(state: TrainingUiState, onToggleSession: () -> Unit) {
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

/** Microphone input: what it hears, how loud, and how it compares to the note on the staff. */
@Composable
internal fun MicrophonePanel(state: TrainingUiState) {
    val listening = state.micStatus == MicStatus.LISTENING
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.label_microphone),
                    style = MaterialTheme.typography.labelLarge,
                )
                Text(
                    text = microphoneStatusText(state.micStatus),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            MicLevelBar(fraction = if (listening) state.micLevel else 0f, active = listening)
            val grade = state.grade
            if (grade != null) {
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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "$text  (${grade.detectedLabel})",
                        style = MaterialTheme.typography.titleMedium,
                        color = color,
                    )
                    state.reading?.let { reading ->
                        Text(
                            text = reading.centsLabel(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = color,
                        )
                    }
                }
            } else if (listening) {
                Text(
                    text = stringResource(R.string.label_mic_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Live input level so a working microphone is visible even before a pitch is recognised. */
@Composable
private fun MicLevelBar(fraction: Float, active: Boolean) {
    val animated by animateFloatAsState(targetValue = fraction.coerceIn(0f, 1f), label = "micLevel")
    val track = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.18f)
    val fill = if (active) MaterialTheme.colorScheme.primary else track
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(track),
    ) {
        if (animated > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animated)
                    .fillMaxHeight()
                    .background(fill),
            )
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
internal fun StatsRow(state: TrainingUiState) {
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

private fun PitchReading.centsLabel(): String {
    val cents = cents.roundToInt()
    return "${if (cents >= 0) "+" else ""}$cents ¢"
}
