package com.example.note_trainer.audio

import android.Manifest
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Device-side smoke test of the capture chain: permission, AudioRecord configuration and the loop
 * starting/stopping cleanly. Pitch correctness is covered deterministically by
 * `YinPitchDetectorTest` on the JVM, so nothing here depends on what the microphone happens to hear.
 */
@RunWith(AndroidJUnit4::class)
class MicrophoneSmokeTest {

    @get:Rule
    val permission: GrantPermissionRule = GrantPermissionRule.grant(Manifest.permission.RECORD_AUDIO)

    @Test
    fun recorderRunsWithoutErrors() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val errors = mutableListOf<String>()

        val controller = MicrophoneController(
            context = context,
            sampleRate = 48_000,
            rmsGate = 0.0,
        )
        assertTrue("RECORD_AUDIO should be granted by the rule", controller.hasPermission())

        controller.start(
            onReading = { /* any acoustic input is allowed, including silence */ },
            onError = { errors += it },
        )
        Thread.sleep(CAPTURE_MILLIS)
        controller.stop()

        assertTrue("capture errors: $errors", errors.isEmpty())
    }

    private companion object {
        const val CAPTURE_MILLIS = 400L
    }
}
