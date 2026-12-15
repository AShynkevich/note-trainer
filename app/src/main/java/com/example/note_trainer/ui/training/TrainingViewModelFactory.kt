package com.example.note_trainer.ui.training

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.note_trainer.audio.MicrophoneController
import com.example.note_trainer.settings.SettingsRepository

/** Builds [TrainingViewModel] with the app's manual dependencies. */
fun trainingViewModelFactory(
    settingsRepository: SettingsRepository,
    microphone: MicrophoneController,
    sampleRate: Int,
): ViewModelProvider.Factory = viewModelFactory {
    initializer {
        TrainingViewModel(
            settingsRepository = settingsRepository,
            microphone = microphone,
            sampleRate = sampleRate,
        )
    }
}
