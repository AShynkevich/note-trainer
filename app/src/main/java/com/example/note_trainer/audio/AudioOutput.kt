package com.example.note_trainer.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlin.math.min

/**
 * Low-latency output stream for the metronome.
 *
 * A metronome cannot use SoundPool or MediaPlayer: per-sound jitter desynchronises the click from the
 * displayed note. Everything is written into one continuous stream instead, so the click position is
 * known to the sample.
 */
class AudioOutput(private val sampleRate: Int = DEFAULT_SAMPLE_RATE) {

    private var track: AudioTrack? = null
    private var started = false

    val sampleRateUsed: Int get() = sampleRate

    fun start() {
        if (started) return
        val minBuffer = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(MIN_BUFFER_BYTES)

        val bufferBytes = maxOf(minBuffer, BUFFER_FRAMES * BYTES_PER_SAMPLE * 2)

        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val format = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(sampleRate)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()

        val newTrack = AudioTrack.Builder()
            .setAudioAttributes(attributes)
            .setAudioFormat(format)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setBufferSizeInBytes(bufferBytes)
            .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
            .build()

        newTrack.play()
        track = newTrack
        started = true
    }

    /** Blocking write; returns the number of frames actually written. */
    fun write(buffer: ShortArray, offset: Int, length: Int): Int {
        val current = track ?: return 0
        return current.write(buffer, offset, length)
    }

    /** Splits long writes so stop() is honoured quickly. */
    fun writeFully(buffer: ShortArray) {
        var written = 0
        while (written < buffer.size && started) {
            val chunk = min(buffer.size - written, MAX_WRITE_FRAMES)
            val result = write(buffer, written, chunk)
            if (result <= 0) break
            written += result
        }
    }

    fun stop() {
        started = false
        track?.let { current ->
            runCatching { current.pause() }
            runCatching { current.flush() }
            runCatching { current.stop() }
            runCatching { current.release() }
        }
        track = null
    }

    companion object {
        val DEFAULT_SAMPLE_RATE: Int = 48_000

        private const val BYTES_PER_SAMPLE = 2
        private const val MIN_BUFFER_BYTES = 1024
        private const val BUFFER_FRAMES = 1024
        private const val MAX_WRITE_FRAMES = 2048

        /** Best-effort native output rate, falling back to 48 kHz. */
        fun preferredSampleRate(audioManager: AudioManager?): Int {
            val reported = audioManager
                ?.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)
                ?.toIntOrNull()
            return if (reported != null && reported > 0) reported else DEFAULT_SAMPLE_RATE
        }
    }
}
