package com.example.note_trainer.ui.settings

import android.app.LocaleManager
import android.os.Build
import android.os.LocaleList
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.note_trainer.R
import com.example.note_trainer.music.NoteDuration
import com.example.note_trainer.music.TimeSignature
import com.example.note_trainer.training.TrainingConfig
import com.example.note_trainer.ui.theme.NotetrainerTheme
import com.example.note_trainer.ui.training.TrainingUiState
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: TrainingUiState,
    onBack: () -> Unit,
    onBpmChange: (Int) -> Unit,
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

        TempoSection(config, onBpmChange)

        HorizontalDivider()

        Section(stringResource(R.string.label_tact)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TimeSignature.PRESETS.forEach { meter ->
                    FilterChip(
                        selected = config.timeSignature == meter,
                        onClick = { onTimeSignatureChange(meter) },
                        label = { Text(meter.label) },
                    )
                }
            }
        }

        Section(stringResource(R.string.label_octaves)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (3..6).forEach { octave ->
                    FilterChip(
                        selected = octave in config.octaves,
                        onClick = { onToggleOctave(octave) },
                        label = { Text(octaveLabel(octave)) },
                    )
                }
            }
        }

        Section(stringResource(R.string.label_durations)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NoteDuration.entries.forEach { duration ->
                    FilterChip(
                        selected = duration in config.durations,
                        onClick = { onToggleDuration(duration) },
                        label = { Text(duration.label) },
                    )
                }
            }
        }

        Section(stringResource(R.string.label_count_in)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (0..TrainingConfig.MAX_COUNT_IN_BARS).forEach { bars ->
                    FilterChip(
                        selected = config.countInBars == bars,
                        onClick = { onCountInChange(bars) },
                        label = {
                            Text(
                                if (bars == 0) "—" else pluralStringResource(
                                    R.plurals.count_in_bars,
                                    bars,
                                    bars,
                                ),
                            )
                        },
                    )
                }
            }
        }

        HorizontalDivider()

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

        Section(stringResource(R.string.label_instrument)) {
            Text(
                text = config.instrument.displayName,
                style = MaterialTheme.typography.bodyLarge,
            )
        }

        LanguageSection()

        Text(
            text = stringResource(R.string.label_settings_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Per-app language switch. Uses the framework `LocaleManager` (API 33+), which persists the choice
 * and recreates the activity with the new configuration.
 */
@Composable
private fun LanguageSection() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        LanguageSectionApi33()
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun LanguageSectionApi33() {
    val context = LocalContext.current
    val localeManager = remember(context) { context.getSystemService(LocaleManager::class.java) }
    val current = localeManager.applicationLocales

    val followsSystem = current.isEmpty
    val language = if (followsSystem) null else current[0].language

    Section(stringResource(R.string.label_language)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = followsSystem,
                onClick = { localeManager.applicationLocales = LocaleList.getEmptyLocaleList() },
                label = { Text(stringResource(R.string.language_system)) },
            )
            FilterChip(
                selected = language == "en",
                onClick = { localeManager.applicationLocales = LocaleList(Locale.ENGLISH) },
                label = { Text(stringResource(R.string.language_english)) },
            )
            FilterChip(
                selected = language == "ru",
                onClick = {
                    localeManager.applicationLocales = LocaleList(Locale.forLanguageTag("ru"))
                },
                label = { Text(stringResource(R.string.language_russian)) },
            )
        }
    }
}

@Composable
private fun TempoSection(config: TrainingConfig, onBpmChange: (Int) -> Unit) {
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
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        content()
    }
}

@Composable
private fun ToggleRow(
    title: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = title, style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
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

@Preview(showBackground = true, heightDp = 1000)
@Composable
private fun SettingsScreenPreview() {
    NotetrainerTheme {
        SettingsScreen(
            state = TrainingUiState(config = TrainingConfig(microphoneEnabled = true)),
            onBack = {},
            onBpmChange = {},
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
