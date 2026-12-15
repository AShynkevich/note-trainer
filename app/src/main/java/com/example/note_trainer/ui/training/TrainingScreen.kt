package com.example.note_trainer.ui.training

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.note_trainer.music.WrittenNote
import com.example.note_trainer.training.TrainingConfig
import com.example.note_trainer.ui.theme.NotetrainerTheme
import kotlinx.coroutines.delay

/**
 * The drill screen. Portrait stacks everything in one column; landscape puts the staff on the left and
 * the controls on the right. Both layouts share the same building blocks, so a change to the tempo
 * panel or the note caption lands in both orientations.
 */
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
        TrainingHeader(state, onOpenSettings)
        StaffPanel(state, Modifier.fillMaxWidth().aspectRatio(1.85f))
        NoteCaption(state)
        TempoPanel(state)
        SessionButton(state, onToggleSession)
        if (state.config.microphoneEnabled) {
            MicrophonePanel(state)
            StatsRow(state)
        }
        MessageText(message)
    }
}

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
        TrainingHeader(state, onOpenSettings)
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
                StaffPanel(state, Modifier.fillMaxWidth().weight(1f))
                NoteCaption(state)
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TempoPanel(state)
                SessionButton(state, onToggleSession)
                if (state.config.microphoneEnabled) {
                    MicrophonePanel(state)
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
