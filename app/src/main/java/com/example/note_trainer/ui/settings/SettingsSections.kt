package com.example.note_trainer.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.note_trainer.R
import com.example.note_trainer.music.NoteDuration
import com.example.note_trainer.music.TimeSignature
import com.example.note_trainer.training.TrainingConfig
import kotlin.math.roundToInt

/** Titled group of controls, used by every settings section. */
@Composable
internal fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        content()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChipRow(content: @Composable () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        content()
    }
}

@Composable
internal fun TempoSection(config: TrainingConfig, onBpmChange: (Int) -> Unit) {
    var bpm by remember(config.bpm) { mutableFloatStateOf(config.bpm.toFloat()) }

    Section(stringResource(R.string.label_tempo)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.label_bpm_value, bpm.roundToInt()),
                style = MaterialTheme.typography.titleLarge,
            )
        }
        Slider(
            value = bpm,
            onValueChange = { bpm = it },
            onValueChangeFinished = { onBpmChange(bpm.roundToInt()) },
            valueRange = TrainingConfig.MIN_BPM.toFloat()..TrainingConfig.MAX_BPM.toFloat(),
            steps = TrainingConfig.MAX_BPM - TrainingConfig.MIN_BPM - 1,
        )
    }
}

@Composable
internal fun SessionLengthSection(config: TrainingConfig, onSessionBarsChange: (Int) -> Unit) {
    var bars by remember(config.sessionBars) { mutableFloatStateOf(config.sessionBars.toFloat()) }

    Section(stringResource(R.string.label_session_length)) {
        Text(
            text = pluralStringResource(R.plurals.session_bars, bars.roundToInt(), bars.roundToInt()),
            style = MaterialTheme.typography.titleLarge,
        )
        Slider(
            value = bars,
            onValueChange = { bars = it },
            onValueChangeFinished = { onSessionBarsChange(bars.roundToInt()) },
            valueRange = TrainingConfig.MIN_SESSION_BARS.toFloat()..
                TrainingConfig.MAX_SESSION_BARS.toFloat(),
            steps = TrainingConfig.MAX_SESSION_BARS - TrainingConfig.MIN_SESSION_BARS - 1,
        )
    }
}

@Composable
internal fun TimeSignatureSection(
    config: TrainingConfig,
    onTimeSignatureChange: (TimeSignature) -> Unit,
) {
    Section(stringResource(R.string.label_tact)) {
        ChipRow {
            TimeSignature.PRESETS.forEach { meter ->
                FilterChip(
                    selected = config.timeSignature == meter,
                    onClick = { onTimeSignatureChange(meter) },
                    label = { Text(meter.label) },
                )
            }
        }
    }
}

@Composable
internal fun OctaveSection(config: TrainingConfig, onToggleOctave: (Int) -> Unit) {
    Section(stringResource(R.string.label_octaves)) {
        ChipRow {
            (3..6).forEach { octave ->
                FilterChip(
                    selected = octave in config.octaves,
                    onClick = { onToggleOctave(octave) },
                    label = { Text(octaveLabel(octave)) },
                )
            }
        }
    }
}

@Composable
internal fun DurationSection(config: TrainingConfig, onToggleDuration: (NoteDuration) -> Unit) {
    Section(stringResource(R.string.label_durations)) {
        ChipRow {
            NoteDuration.entries.forEach { duration ->
                FilterChip(
                    selected = duration in config.durations,
                    onClick = { onToggleDuration(duration) },
                    label = { Text(duration.label) },
                )
            }
        }
    }
}

@Composable
internal fun CountInSection(config: TrainingConfig, onCountInChange: (Int) -> Unit) {
    Section(stringResource(R.string.label_count_in)) {
        ChipRow {
            (0..TrainingConfig.MAX_COUNT_IN_BARS).forEach { bars ->
                FilterChip(
                    selected = config.countInBars == bars,
                    onClick = { onCountInChange(bars) },
                    label = {
                        Text(
                            if (bars == 0) {
                                "—"
                            } else {
                                pluralStringResource(R.plurals.count_in_bars, bars, bars)
                            },
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun octaveLabel(octave: Int): String = when (octave) {
    3 -> stringResource(R.string.octave_3)
    4 -> stringResource(R.string.octave_4)
    5 -> stringResource(R.string.octave_5)
    6 -> stringResource(R.string.octave_6)
    else -> octave.toString()
}
