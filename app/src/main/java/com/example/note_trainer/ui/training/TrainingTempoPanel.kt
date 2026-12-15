package com.example.note_trainer.ui.training

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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

/** Tempo, meter, bar number and the beat indicator for the current bar. */
@Composable
internal fun TempoPanel(state: TrainingUiState) {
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
                    value = stringResource(
                        R.string.label_bar,
                        state.sessionBar.coerceAtMost(state.config.sessionBars),
                        state.config.sessionBars,
                    ),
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
            }
        }
    }
}

@Composable
internal fun Metric(label: String, value: String, alignEnd: Boolean = false) {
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
internal fun BeatRow(beats: Int, activeBeat: Int, active: Boolean, countIn: Boolean) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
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
