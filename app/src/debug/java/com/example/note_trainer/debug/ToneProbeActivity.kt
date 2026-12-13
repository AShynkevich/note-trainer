package com.example.note_trainer.debug

import android.Manifest
import android.app.Activity
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.note_trainer.audio.MicrophoneController
import com.example.note_trainer.audio.PitchReading
import com.example.note_trainer.music.Pitch
import com.example.note_trainer.music.Saxophone
import com.example.note_trainer.music.WrittenNote
import com.example.note_trainer.ui.theme.NotetrainerTheme
import kotlin.math.PI
import kotlin.math.sin

/**
 * Debug-only end-to-end check of the microphone path without an instrument: plays a pure tone through
 * the speaker and shows what `YinPitchDetector` hears. Acoustic coupling speaker → mic is crude, but it
 * proves AudioRecord config, YIN and the transposition math on real hardware.
 *
 * adb shell am start -n com.example.note_trainer/.debug.ToneProbeActivity
 */
class ToneProbeActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NotetrainerTheme {
                Surface(Modifier.fillMaxSize()) {
                    ToneProbe()
                }
            }
        }
    }
}

@Composable
private fun ToneProbe() {
    val context = LocalContext.current
    val mic = remember { MicrophoneController(context, SAMPLE_RATE, rmsGate = 0.0015) }
    val player = remember { TonePlayer(SAMPLE_RATE) }

    var targetHz by remember { mutableStateOf(0.0) }
    var reading by remember { mutableStateOf<PitchReading?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var listening by remember { mutableStateOf(false) }

    fun stopEverything() {
        player.stop()
        mic.stop()
        listening = false
        reading = null
        targetHz = 0.0
    }

    val permission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            listening = true
            mic.start(
                onReading = { reading = it },
                onError = { error = it },
            )
        } else {
            error = "нет разрешения"
        }
    }

    DisposableEffect(Unit) {
        onDispose { stopEverything() }
    }

    // Leaving the screen (home, recents) must not leave the tone playing or the mic open.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        stopEverything()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = {
                stopEverything()
                (context as? Activity)?.finish()
            }) {
                Text("← Закрыть")
            }
            Text(
                "Проверка микрофона",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        Text(
            "Тон идёт из динамика. Держите телефон в тишине, громкость ~50 %.",
            style = MaterialTheme.typography.bodySmall,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                targetHz = A4_HZ
                player.start(A4_HZ)
                if (!listening) permission.launch(Manifest.permission.RECORD_AUDIO) else listening = true
            }) { Text("A4 440") }

            Button(onClick = {
                targetHz = BB4_HZ
                player.start(BB4_HZ)
                if (!listening) permission.launch(Manifest.permission.RECORD_AUDIO) else listening = true
            }) { Text("B♭4 466.2") }

            Button(onClick = {
                targetHz = EB5_HZ
                player.start(EB5_HZ)
                if (!listening) permission.launch(Manifest.permission.RECORD_AUDIO) else listening = true
            }) { Text("E♭5 622") }
        }

        TextButton(onClick = {
            player.stop()
            targetHz = 0.0
        }) { Text("Стоп тон") }

        val current = reading
        if (current != null) {
            val written = WrittenNote.of(Saxophone.ALTO.writtenMidi(current.midi))
            Text(
                "Слышу: ${"%.2f".format(current.frequencyHz)} Гц  ·  ${written.label} " +
                    "(${written.solfegeLabel})  ·  ${"%+.1f".format(current.cents)} ¢",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                "confidence ${"%.2f".format(current.confidence)}",
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                "цель ${"%.2f".format(targetHz)} Гц → отклонение " +
                    "${"%+.1f".format(Pitch.centsBetween(current.frequencyHz, targetHz))} ¢",
                style = MaterialTheme.typography.bodySmall,
            )
        } else {
            Text(
                if (listening) "Слушаю, пока нет уверенного тона…" else "Нажмите кнопку тона",
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        error?.let { Text("Ошибка: $it", color = MaterialTheme.colorScheme.error) }

        Text(
            "Громкость динамика и эхо-подавление влияют на результат; " +
                "для реальной проверки нужен саксофон.",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

private class TonePlayer(private val sampleRate: Int) {

    private var track: AudioTrack? = null
    private var worker: Thread? = null

    @Volatile
    private var running = false

    @Volatile
    private var frequency = 440.0

    fun start(hz: Double) {
        if (running) {
            frequency = hz
            return
        }
        frequency = hz
        running = true
        val thread = Thread({
            val frames = 2048
            val buffer = ShortArray(frames)
            val audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setBufferSizeInBytes(frames * 2 * 4)
                .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
                .build()
            track = audioTrack
            audioTrack.play()

            var phase = 0.0
            while (running) {
                val step = 2.0 * PI * frequency / sampleRate
                for (i in 0 until frames) {
                    buffer[i] = (sin(phase) * Short.MAX_VALUE * AMPLITUDE).toInt().toShort()
                    phase += step
                }
                if (phase > 2.0 * PI) phase -= 2.0 * PI
                audioTrack.write(buffer, 0, frames)
            }
            runCatching { audioTrack.stop() }
            runCatching { audioTrack.release() }
        }, "tone-player")
        thread.isDaemon = true
        worker = thread
        thread.start()
    }

    fun stop() {
        running = false
        worker?.join(500)
        worker = null
        track?.let { runCatching { it.pause() } }
        track = null
    }

    private companion object {
        const val AMPLITUDE = 0.5
    }
}

private const val SAMPLE_RATE = 48_000
private const val A4_HZ = 440.0
private const val BB4_HZ = 466.1638
private const val EB5_HZ = 622.254
