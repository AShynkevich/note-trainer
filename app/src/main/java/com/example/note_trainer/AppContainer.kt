package com.example.note_trainer

import android.content.Context
import android.media.AudioManager
import com.example.note_trainer.audio.AudioOutput
import com.example.note_trainer.audio.MicrophoneController
import com.example.note_trainer.settings.SettingsRepository

/**
 * Manual dependency container. One module, three objects — Hilt would only add build time here.
 */
class AppContainer(context: Context) {

    private val appContext: Context = context.applicationContext

    val sampleRate: Int = AudioOutput.preferredSampleRate(
        appContext.getSystemService(AudioManager::class.java),
    )

    val settingsRepository: SettingsRepository = SettingsRepository(appContext)

    val microphone: MicrophoneController = MicrophoneController(appContext, sampleRate)
}
