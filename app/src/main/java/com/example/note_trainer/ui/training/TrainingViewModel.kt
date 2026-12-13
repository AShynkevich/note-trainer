package com.example.note_trainer.ui.training

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.note_trainer.R
import com.example.note_trainer.audio.MetronomeEngine
import com.example.note_trainer.audio.MicrophoneController
import com.example.note_trainer.audio.PitchReading
import com.example.note_trainer.audio.PracticeEvent
import com.example.note_trainer.music.NoteDuration
import com.example.note_trainer.music.NoteStep
import com.example.note_trainer.music.TimeSignature
import com.example.note_trainer.settings.SettingsRepository
import com.example.note_trainer.training.AnswerGrader
import com.example.note_trainer.training.PracticePlan
import com.example.note_trainer.training.TrainingConfig
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Owns the drill: builds the note timeline, runs the metronome, grades microphone readings and
 * persists settings. The audio engine drives musical time; this class never uses a timer to advance
 * notes.
 */
class TrainingViewModel(
    private val settingsRepository: SettingsRepository,
    private val microphone: MicrophoneController,
    private val sampleRate: Int,
) : ViewModel() {

    private val _uiState = MutableStateFlow(TrainingUiState())
    val uiState: StateFlow<TrainingUiState> = _uiState.asStateFlow()

    private var engine: MetronomeEngine? = null
    private var eventsJob: Job? = null
    private var grader: AnswerGrader? = null
    private var timeline: List<NoteStep> = emptyList()
    private var activeStep: NoteStep? = null
    private var scoredCurrentStep = false

    init {
        viewModelScope.launch {
            val stored = settingsRepository.load()
            _uiState.update {
                it.copy(
                    config = stored,
                    micStatus = if (stored.microphoneEnabled) MicStatus.READY else MicStatus.OFF,
                )
            }
        }
    }

    fun toggleSession() {
        if (_uiState.value.isActive) stopSession() else startSession()
    }

    fun startSession() {
        val config = _uiState.value.config.sanitized()
        val steps = PracticePlan(config).buildTimeline()
        if (steps.isEmpty()) {
            _uiState.update { it.copy(message = R.string.label_no_notes) }
            return
        }

        stopAudio()
        timeline = steps
        activeStep = null
        scoredCurrentStep = false
        grader = AnswerGrader(config.instrument, config.anyOctaveMatch)

        val newEngine = MetronomeEngine(sampleRate)
        engine = newEngine

        eventsJob = viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            newEngine.events.collect(::onPracticeEvent)
        }

        _uiState.update {
            it.copy(
                phase = if (config.countInBars > 0) PracticePhase.COUNT_IN else PracticePhase.RUNNING,
                currentNote = steps.first().note,
                nextNote = steps.getOrNull(1)?.note,
                bar = 0,
                beatInBar = -1,
                countIn = config.countInBars > 0,
                countInRemaining = if (config.countInBars > 0) {
                    config.countInBars * config.timeSignature.clicksPerBar
                } else {
                    0
                },
                stats = PracticeStats(),
                reading = null,
                grade = null,
                message = null,
            )
        }

        newEngine.start(
            bpm = config.bpm,
            meter = config.timeSignature,
            steps = steps,
            countInBars = config.countInBars,
        )

        if (config.microphoneEnabled) startMicrophone()
    }

    fun stopSession() {
        stopAudio()
        _uiState.update {
            it.copy(
                phase = PracticePhase.IDLE,
                // Keep the note the player stopped on: the staff must not go blank under their hands.
                beatInBar = -1,
                countIn = false,
                countInRemaining = 0,
                reading = null,
                grade = null,
                micStatus = if (it.config.microphoneEnabled) MicStatus.READY else MicStatus.OFF,
            )
        }
    }

    fun setBpm(bpm: Int) = updateConfig { it.copy(bpm = bpm) }

    fun setTimeSignature(meter: TimeSignature) = updateConfig { it.copy(timeSignature = meter) }

    fun toggleOctave(octave: Int) = updateConfig { current ->
        val next = current.octaves.toMutableSet().apply {
            if (!add(octave)) remove(octave)
        }
        current.copy(octaves = next.ifEmpty { current.octaves })
    }

    fun toggleDuration(duration: NoteDuration) = updateConfig { current ->
        val next = current.durations.toMutableSet().apply {
            if (!add(duration)) remove(duration)
        }
        current.copy(durations = next.ifEmpty { current.durations })
    }

    fun setAccidentals(enabled: Boolean) = updateConfig { it.copy(accidentals = enabled) }

    fun setAnyOctaveMatch(enabled: Boolean) = updateConfig { it.copy(anyOctaveMatch = enabled) }

    fun setCountInBars(bars: Int) = updateConfig { it.copy(countInBars = bars) }

    fun setMicrophoneEnabled(enabled: Boolean) = updateConfig {
        it.copy(microphoneEnabled = enabled)
    }.also {
        val status = when {
            !enabled -> MicStatus.OFF
            _uiState.value.isActive -> MicStatus.LISTENING
            else -> MicStatus.READY
        }
        _uiState.update { it.copy(micStatus = status) }
        if (enabled && _uiState.value.isActive) startMicrophone() else microphone.stop()
    }

    fun onMicrophonePermissionResult(granted: Boolean) {
        if (!granted) {
            setMicrophoneEnabled(false)
            _uiState.update { it.copy(micStatus = MicStatus.PERMISSION_DENIED) }
            return
        }
        if (_uiState.value.isActive && _uiState.value.config.microphoneEnabled) {
            startMicrophone()
        } else {
            _uiState.update { it.copy(micStatus = MicStatus.READY) }
        }
    }

    fun dismissMessage() {
        _uiState.update { it.copy(message = null) }
    }

    override fun onCleared() {
        stopAudio()
        super.onCleared()
    }

    private fun updateConfig(transform: (TrainingConfig) -> TrainingConfig) {
        val updated = transform(_uiState.value.config).sanitized()
        _uiState.update { it.copy(config = updated) }
        viewModelScope.launch { settingsRepository.save(updated) }
    }

    private fun onPracticeEvent(event: PracticeEvent) {
        when (event) {
            is PracticeEvent.Click -> {
                _uiState.update { state ->
                    val meter = state.config.timeSignature
                    val countInClicks = state.config.countInBars * meter.clicksPerBar
                    val elapsed = event.bar * meter.clicksPerBar + event.beatInBar
                    state.copy(
                        bar = event.bar,
                        beatInBar = event.beatInBar,
                        countIn = event.countIn,
                        countInRemaining = if (event.countIn) {
                            (countInClicks - elapsed).coerceAtLeast(0)
                        } else {
                            0
                        },
                        phase = if (event.countIn) PracticePhase.COUNT_IN else PracticePhase.RUNNING,
                    )
                }
            }

            is PracticeEvent.NoteStarted -> {
                countMissIfNeeded()
                activeStep = event.step
                scoredCurrentStep = false
                _uiState.update {
                    it.copy(
                        currentNote = event.step.note,
                        nextNote = timeline.getOrNull(event.index + 1)?.note,
                        phase = PracticePhase.RUNNING,
                        grade = null,
                        countIn = false,
                        countInRemaining = 0,
                    )
                }
            }

            PracticeEvent.TimelineFinished -> {
                stopSession()
                _uiState.update { it.copy(message = R.string.label_finished) }
            }

            is PracticeEvent.Failed -> {
                stopSession()
                _uiState.update { it.copy(message = R.string.label_audio_failed) }
            }
        }
    }

    private fun countMissIfNeeded() {
        if (activeStep == null || scoredCurrentStep) return
        if (_uiState.value.config.microphoneEnabled) {
            _uiState.update { it.copy(stats = it.stats.copy(misses = it.stats.misses + 1)) }
        }
        scoredCurrentStep = true
    }

    private fun onReading(reading: PitchReading) {
        val step = activeStep ?: return
        val currentGrader = grader ?: return

        val grade = currentGrader.grade(reading, step.note)
        _uiState.update { it.copy(reading = reading, grade = grade) }

        if (grade.isCorrect && !scoredCurrentStep) {
            scoredCurrentStep = true
            _uiState.update { it.copy(stats = it.stats.copy(hits = it.stats.hits + 1)) }
        }
    }

    private fun startMicrophone() {
        if (!microphone.hasPermission()) {
            _uiState.update {
                it.copy(micStatus = MicStatus.PERMISSION_DENIED, config = it.config.copy(microphoneEnabled = true))
            }
            return
        }
        _uiState.update { it.copy(micStatus = MicStatus.LISTENING) }
        microphone.start(
            onReading = { reading -> viewModelScope.launch { onReading(reading) } },
            onError = {
                viewModelScope.launch {
                    _uiState.update { state -> state.copy(micStatus = MicStatus.UNAVAILABLE) }
                }
            },
        )
    }

    private fun stopAudio() {
        eventsJob?.cancel()
        eventsJob = null
        engine?.stop()
        engine = null
        microphone.stop()
        activeStep = null
        grader = null
    }

    companion object {
        fun factory(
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
    }
}
