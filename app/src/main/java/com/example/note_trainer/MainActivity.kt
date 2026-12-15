package com.example.note_trainer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.note_trainer.ui.NoteTrainerApp
import com.example.note_trainer.ui.theme.NotetrainerTheme
import com.example.note_trainer.ui.training.TrainingViewModel
import com.example.note_trainer.ui.training.trainingViewModelFactory

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = AppContainer(applicationContext)

        setContent {
            NotetrainerTheme {
                val viewModel: TrainingViewModel = viewModel(
                    factory = trainingViewModelFactory(
                        settingsRepository = container.settingsRepository,
                        microphone = container.microphone,
                        sampleRate = container.sampleRate,
                    ),
                )
                NoteTrainerApp(viewModel)
            }
        }
    }
}
