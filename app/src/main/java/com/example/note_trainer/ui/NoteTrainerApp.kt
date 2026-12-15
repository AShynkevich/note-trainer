package com.example.note_trainer.ui

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.note_trainer.ui.settings.SettingsScreen
import com.example.note_trainer.ui.training.TrainingScreen
import com.example.note_trainer.ui.training.TrainingViewModel

@Composable
fun NoteTrainerApp(viewModel: TrainingViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showSettings by rememberSaveable { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted -> viewModel.onMicrophonePermissionResult(granted) }

    KeepScreenOn(state.isActive)

    BackHandler(enabled = showSettings) { showSettings = false }

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Box(Modifier.fillMaxSize().padding(innerPadding)) {
            if (showSettings) {
                SettingsScreen(
                    state = state,
                    onBack = { showSettings = false },
                    onBpmChange = viewModel::setBpm,
                    onSessionBarsChange = viewModel::setSessionBars,
                    onTimeSignatureChange = viewModel::setTimeSignature,
                    onToggleOctave = viewModel::toggleOctave,
                    onToggleDuration = viewModel::toggleDuration,
                    onAccidentalsChange = viewModel::setAccidentals,
                    onMicrophoneChange = { enabled ->
                        viewModel.setMicrophoneEnabled(enabled)
                        if (enabled) permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    onAnyOctaveChange = viewModel::setAnyOctaveMatch,
                    onCountInChange = viewModel::setCountInBars,
                )
            } else {
                TrainingScreen(
                    state = state,
                    onToggleSession = viewModel::toggleSession,
                    onOpenSettings = {
                        viewModel.stopSession()
                        showSettings = true
                    },
                    onDismissMessage = viewModel::dismissMessage,
                )
            }
        }
    }
}

@Composable
private fun KeepScreenOn(enabled: Boolean) {
    val view = LocalView.current
    DisposableEffect(enabled) {
        view.keepScreenOn = enabled
        onDispose { view.keepScreenOn = false }
    }
}
