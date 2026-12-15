package com.example.note_trainer.ui.training

import com.example.note_trainer.audio.MetronomeEngine
import com.example.note_trainer.audio.PracticeEvent
import com.example.note_trainer.music.NoteStep
import com.example.note_trainer.training.TrainingConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Owns the audio session: one engine, one collector, one lifetime.
 *
 * The collector subscribes before the engine starts ({@code UNDISPATCHED}) so the first click of the
 * count-in is never missed.
 */
internal class PracticeRunner(
    private val sampleRate: Int,
    private val scope: CoroutineScope,
    private val onEvent: (PracticeEvent) -> Unit,
) {

    private var engine: MetronomeEngine? = null
    private var eventsJob: Job? = null

    fun start(config: TrainingConfig, steps: List<NoteStep>) {
        stop()

        val newEngine = MetronomeEngine(sampleRate)
        engine = newEngine
        eventsJob = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            newEngine.events.collect(onEvent)
        }

        newEngine.start(
            bpm = config.bpm,
            meter = config.timeSignature,
            steps = steps,
            countInBars = config.countInBars,
            sessionBars = config.sessionBars,
        )
    }

    fun stop() {
        eventsJob?.cancel()
        eventsJob = null
        engine?.stop()
        engine = null
    }
}
