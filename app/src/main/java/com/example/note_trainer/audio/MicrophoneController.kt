package com.example.note_trainer.audio

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import androidx.core.content.ContextCompat
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Microphone capture for pitch verification.
 *
 * The audio is never stored or uploaded: each 43 ms window is analysed for its fundamental and
 * discarded. The recording source prefers UNPROCESSED so aggressive AGC/noise suppression does not
 * mangle the tone of the saxophone.
 */
class MicrophoneController(
    private val context: Context,
    private val sampleRate: Int = AudioOutput.DEFAULT_SAMPLE_RATE,
    private val rmsGate: Double = DEFAULT_RMS_GATE,
) {

    private var thread: Thread? = null
    private var record: AudioRecord? = null

    @Volatile
    private var running = false

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    fun start(
        onReading: (PitchReading) -> Unit,
        onError: (String) -> Unit,
        onLevel: (Double) -> Unit = {},
    ) {
        if (running) return
        if (!hasPermission()) {
            onError("missing RECORD_AUDIO permission")
            return
        }
        running = true
        val worker = Thread({ loop(onReading, onError, onLevel) }, "mic-input")
        worker.isDaemon = true
        thread = worker
        worker.start()
    }

    fun stop() {
        running = false
        runCatching { record?.stop() }
        thread?.join(500)
        thread = null
        runCatching { record?.release() }
        record = null
    }

    private fun loop(
        onReading: (PitchReading) -> Unit,
        onError: (String) -> Unit,
        onLevel: (Double) -> Unit,
    ) {
        val minBufferSize = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        if (minBufferSize <= 0) {
            onError("microphone unavailable")
            running = false
            return
        }

        val audioRecord = createRecord(max(minBufferSize, sampleRate))
        if (audioRecord == null || audioRecord.state != AudioRecord.STATE_INITIALIZED) {
            audioRecord?.release()
            onError("microphone unavailable")
            running = false
            return
        }

        record = audioRecord
        val detector = YinPitchDetector(sampleRate)
        val filter = StablePitchFilter()
        val settleHops = ((ATTACK_HOLDOFF_SECONDS * sampleRate) / HOP_FRAMES).roundToInt()
            .coerceAtLeast(1)
        val window = ShortArray(YinPitchDetector.ANALYSIS_SAMPLES)
        var silent = true
        var holdoffHops = 0

        try {
            audioRecord.startRecording()
            while (running) {
                // Shift the analysis window forward by one hop, then fill the new tail.
                System.arraycopy(window, HOP_FRAMES, window, 0, window.size - HOP_FRAMES)
                val read = audioRecord.read(window, window.size - HOP_FRAMES, HOP_FRAMES)
                if (read <= 0) continue

                val level = YinPitchDetector.rms(window)
                onLevel(level)
                if (Log.isLoggable(TAG, Log.DEBUG)) {
                    Log.d(TAG, "rms=%.4f".format(level))
                }
                if (level < rmsGate) {
                    silent = true
                    filter.reset()
                    continue
                }
                if (silent) {
                    silent = false
                    holdoffHops = settleHops
                    filter.reset()
                }
                if (holdoffHops > 0) {
                    holdoffHops--
                    continue
                }
                val reading = filter.accept(detector.detect(window))
                if (Log.isLoggable(TAG, Log.DEBUG)) {
                    Log.d(TAG, "level=%.4f reading=$reading".format(level))
                }
                reading?.let(onReading)
            }
        } catch (error: Throwable) {
            onError(error.message ?: "microphone failure")
        } finally {
            runCatching { audioRecord.stop() }
            runCatching { audioRecord.release() }
            if (record === audioRecord) record = null
            running = false
        }
    }

    /**
     * Permission is verified by [start] before the capture thread is spawned; a revocation between
     * that check and this call is caught by the `runCatching` below and reported as "unavailable".
     */
    @SuppressLint("MissingPermission")
    private fun createRecord(bufferSizeBytes: Int): AudioRecord? {
        if (!hasPermission()) return null
        val sources = intArrayOf(
            MediaRecorder.AudioSource.UNPROCESSED,
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            MediaRecorder.AudioSource.MIC,
        )
        for (source in sources) {
            val created = runCatching {
                AudioRecord.Builder()
                    .setAudioSource(source)
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
                            .build(),
                    )
                    .setBufferSizeInBytes(bufferSizeBytes)
                    .build()
            }.getOrNull()
            if (created != null && created.state == AudioRecord.STATE_INITIALIZED) return created
            created?.release()
        }
        return null
    }

    private companion object {
        const val HOP_FRAMES = 512

        /** The first ~50 ms of a sax note is attack noise, not the played pitch (see docs/DOMAIN.md). */
        const val ATTACK_HOLDOFF_SECONDS = 0.05

        /** Enable with: adb shell setprop log.tag.Mic DEBUG */
        const val TAG = "Mic"

        /**
         * Below this RMS the window is breath, room noise or silence (-38 dBFS). A saxophone at arm's
         * length is far above it; quieter sources can pass a lower gate explicitly.
         */
        const val DEFAULT_RMS_GATE = 0.012
    }
}
