package com.example.note_trainer.ui.training

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.example.note_trainer.R

/** App title, the active instrument/meter/range line, and the settings entry point. */
@Composable
internal fun TrainingHeader(state: TrainingUiState, onOpenSettings: () -> Unit) {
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
internal fun TrainingUiState.noteRangeLabel(): String {
    val pool = config.notePool
    if (pool.isEmpty()) return "—"
    val sorted = pool.sortedBy { it.writtenMidi }
    return "${sorted.first().label}–${sorted.last().label}"
}
