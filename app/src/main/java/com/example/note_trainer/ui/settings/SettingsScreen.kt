package com.example.note_trainer.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.note_trainer.R
import com.example.note_trainer.music.NoteDuration
import com.example.note_trainer.music.TimeSignature
import com.example.note_trainer.training.TrainingConfig
import com.example.note_trainer.ui.theme.NotetrainerTheme
import com.example.note_trainer.ui.training.TrainingUiState

/**
 * Drill configuration: tempo and meter, which notes are drawn, how they are played, and the optional
 * microphone grading. The individual groups live in [SettingsSections] and [SettingsToggles].
 */
@Composable
fun SettingsScreen(
    state: TrainingUiState,
    onBack: () -> Unit,
    onBpmChange: (Int) -> Unit,
    onSessionBarsChange: (Int) -> Unit,
    onTimeSignatureChange: (TimeSignature) -> Unit,
    onToggleOctave: (Int) -> Unit,
    onToggleDuration: (NoteDuration) -> Unit,
    onAccidentalsChange: (Boolean) -> Unit,
    onMicrophoneChange: (Boolean) -> Unit,
    onAnyOctaveChange: (Boolean) -> Unit,
    onCountInChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val config = state.config

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        SettingsHeader(onBack)

        TempoSection(config, onBpmChange)
        SessionLengthSection(config, onSessionBarsChange)

        HorizontalDivider()

        TimeSignatureSection(config, onTimeSignatureChange)
        OctaveSection(config, onToggleOctave)
        DurationSection(config, onToggleDuration)
        CountInSection(config, onCountInChange)

        HorizontalDivider()

        GradingToggles(config, onAccidentalsChange, onMicrophoneChange, onAnyOctaveChange)

        InstrumentSection(config)
        LanguageSection()

        Text(
            text = stringResource(R.string.label_settings_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SettingsHeader(onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onBack) {
            Text("← " + stringResource(R.string.action_back))
        }
        Text(
            text = stringResource(R.string.action_settings),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

@Composable
private fun GradingToggles(
    config: TrainingConfig,
    onAccidentalsChange: (Boolean) -> Unit,
    onMicrophoneChange: (Boolean) -> Unit,
    onAnyOctaveChange: (Boolean) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        ToggleRow(
            title = stringResource(R.string.label_accidentals),
            checked = config.accidentals,
            onCheckedChange = onAccidentalsChange,
        )
        ToggleRow(
            title = stringResource(R.string.label_microphone),
            checked = config.microphoneEnabled,
            onCheckedChange = onMicrophoneChange,
        )
        ToggleRow(
            title = stringResource(R.string.label_any_octave),
            checked = config.anyOctaveMatch,
            enabled = config.microphoneEnabled,
            onCheckedChange = onAnyOctaveChange,
        )
    }
}

@Composable
private fun InstrumentSection(config: TrainingConfig) {
    Section(stringResource(R.string.label_instrument)) {
        Text(
            text = config.instrument.displayName,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@Preview(showBackground = true, heightDp = 1000)
@Composable
private fun SettingsScreenPreview() {
    NotetrainerTheme {
        SettingsScreen(
            state = TrainingUiState(config = TrainingConfig(microphoneEnabled = true)),
            onBack = {},
            onBpmChange = {},
            onSessionBarsChange = {},
            onTimeSignatureChange = {},
            onToggleOctave = {},
            onToggleDuration = {},
            onAccidentalsChange = {},
            onMicrophoneChange = {},
            onAnyOctaveChange = {},
            onCountInChange = {},
        )
    }
}
