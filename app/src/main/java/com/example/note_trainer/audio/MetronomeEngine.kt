package com.example.note_trainer.audio

import android.os.SystemClock
import android.util.Log
import com.example.note_trainer.music.BeatStrength
import com.example.note_trainer.music.NoteStep
import com.example.note_trainer.music.TimeSignature
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlin.math.min
import kotlin.math.roundToInt

/** Everything the UI needs to know about the passage of musical time. */
sealed interface PracticeEvent {

    data class Click(
        val bar: Int,
        val beatInBar: Int,
        val strength: BeatStrength,
        val countIn: Boolean,
    ) : PracticeEvent

    data class NoteStarted(val index: Int, val step: NoteStep) : PracticeEvent

    data object TimelineFinished : PracticeEvent

    data class Failed(val message: String) : PracticeEvent
}

/**
 * Sample-accurate metronome and note clock.
 *
 * One audio thread fills a PCM stream with silence plus click samples at exactly the right frame, and
 * reports beat/note boundaries as events. Nothing here uses `delay()` or a timer: those drift, and a
 * sight-reading trainer whose note drifts off the click trains the wrong skill.
 */
class MetronomeEngine(private val sampleRate: Int = AudioOutput.DEFAULT_SAMPLE_RATE) {

    private val _events = MutableSharedFlow<PracticeEvent>(
        replay = 0,
        extraBufferCapacity = EVENT_BUFFER,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val events: SharedFlow<PracticeEvent> = _events.asSharedFlow()

    @Volatile
    private var running = false

    private var worker: Thread? = null
    private var output: AudioOutput? = null

    val isRunning: Boolean get() = running

    fun start(
        bpm: Int,
        meter: TimeSignature,
        steps: List<NoteStep>,
        countInBars: Int = 0,
        sessionBars: Int = 0,
    ) {
        require(bpm in MIN_BPM..MAX_BPM) { "bpm out of range: $bpm" }
        stop()

        val audioOutput = AudioOutput(sampleRate)
        output = audioOutput
        running = true

        val thread = Thread(
            {
                android.os.Process.setThreadPriority(
                    android.os.Process.THREAD_PRIORITY_URGENT_AUDIO,
                )
                try {
                    audioOutput.start()
                    runLoop(audioOutput, bpm, meter, steps, countInBars, sessionBars)
                } catch (error: Throwable) {
                    _events.tryEmit(PracticeEvent.Failed(error.message ?: "audio failure"))
                } finally {
                    running = false
                    audioOutput.stop()
                }
            },
            "metronome-audio",
        ).apply {
            priority = Thread.MAX_PRIORITY
            isDaemon = true
        }
        worker = thread
        thread.start()
    }

    fun stop() {
        running = false
        worker?.join(STOP_TIMEOUT_MS)
        worker = null
        output?.stop()
        output = null
    }

    private fun runLoop(
        audioOutput: AudioOutput,
        bpm: Int,
        meter: TimeSignature,
        steps: List<NoteStep>,
        countInBars: Int,
        sessionBars: Int,
    ) {
        val framesPerClick = sampleRate * 60.0 / bpm
        val framesPerUnit = framesPerClick / meter.unitsPerClick

        val accentClick = ClickSynth.render(sampleRate, accent = true)
        val normalClick = ClickSynth.render(sampleRate, accent = false)
        val buffer = ShortArray(CHUNK_FRAMES)

        val countInClicks = (countInBars * meter.clicksPerBar).coerceAtLeast(0)
        val sessionEndClick = if (sessionBars > 0) {
            countInClicks + sessionBars * meter.clicksPerBar
        } else {
            Int.MAX_VALUE
        }

        var frameCursor = 0L
        var nextClickFrame = 0.0
        var nextNoteFrame =
            if (steps.isEmpty()) Double.MAX_VALUE else countInClicks * framesPerClick
        var clickIndex = 0
        var nextStepIndex = 0
        var timelineFinished = false

        while (running) {
            buffer.fill(0)
            val chunkEnd = frameCursor + CHUNK_FRAMES
            var guard = 0

            while (running && guard++ < MAX_EVENTS_PER_CHUNK) {
                val next = min(nextClickFrame, nextNoteFrame)
                if (next >= chunkEnd) break

                if (nextNoteFrame <= nextClickFrame && nextStepIndex < steps.size) {
                    val step = steps[nextStepIndex]
                    _events.tryEmit(PracticeEvent.NoteStarted(nextStepIndex, step))
                    nextStepIndex++
                    nextNoteFrame = if (nextStepIndex < steps.size) {
                        nextNoteFrame + step.lengthUnits * framesPerUnit
                    } else {
                        Double.MAX_VALUE
                    }
                } else {
                    if (clickIndex >= sessionEndClick) {
                        _events.tryEmit(PracticeEvent.TimelineFinished)
                        running = false
                        break
                    }
                    val beatInBar = clickIndex % meter.clicksPerBar
                    val bar = clickIndex / meter.clicksPerBar
                    val strength = meter.strengthAt(beatInBar)
                    val countIn = clickIndex < countInClicks

                    _events.tryEmit(PracticeEvent.Click(bar, beatInBar, strength, countIn))

                    if (Log.isLoggable(TAG, Log.DEBUG)) {
                        Log.d(
                            TAG,
                            "click n=$clickIndex bar=$bar beat=$beatInBar " +
                                "frame=${nextClickFrame.toLong()} uptimeMs=${SystemClock.uptimeMillis()}",
                        )
                    }

                    val click = if (strength == BeatStrength.STRONG) accentClick else normalClick
                    val offset = (nextClickFrame - frameCursor).roundToInt().coerceAtLeast(0)
                    mix(buffer, offset, click, 1f)

                    clickIndex++
                    nextClickFrame += framesPerClick

                    if (!timelineFinished && !countIn && nextStepIndex >= steps.size &&
                        steps.isNotEmpty()
                    ) {
                        timelineFinished = true
                        _events.tryEmit(PracticeEvent.TimelineFinished)
                    }
                }
            }

            audioOutput.writeFully(buffer)
            frameCursor = chunkEnd
        }
    }

    private fun mix(buffer: ShortArray, offset: Int, click: ShortArray, gain: Float) {
        var index = 0
        while (index < click.size && offset + index < buffer.size) {
            val target = offset + index
            if (target >= 0) {
                val mixed = buffer[target] + (click[index] * gain).toInt()
                buffer[target] = mixed.coerceIn(-32768, 32767).toShort()
            }
            index++
        }
    }

    companion object {
        const val MIN_BPM: Int = 20
        const val MAX_BPM: Int = 240

        /** Enable with: adb shell setprop log.tag.Metronome DEBUG (then restart the session). */
        const val TAG: String = "Metronome"

        private const val CHUNK_FRAMES = 256
        private const val MAX_EVENTS_PER_CHUNK = 128
        private const val EVENT_BUFFER = 512
        private const val STOP_TIMEOUT_MS = 600L
    }
}
