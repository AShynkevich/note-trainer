package com.example.note_trainer.ui.training

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

/** What the microphone hears and how it compares to the note on the staff. */
@Composable
internal fun MicrophonePanel(state: TrainingUiState) {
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
                    Text(
                        text = reading.centsLabel(),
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
