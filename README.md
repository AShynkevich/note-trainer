# Note Trainer

Sight-reading drill for the alto saxophone: a note appears on a treble staff, a metronome clicks the
beat, and the note changes every N beats. With the microphone enabled the app also grades what you
actually played, taking the E♭ transposition of the instrument into account.

## What it does

- **Treble staff rendering** with correct ledger lines across the written range B♭3–F♯6, and note
  values from whole down to sixteenth.
- **Metronome with a sample-accurate clock** — clicks and note changes are scheduled by counting
  `AudioTrack` frames, not by timers, so the note never drifts off the beat. Meters 2/4…6/8, count-in,
  accented downbeat, 40–208 BPM.
- **Random drills** that avoid immediate repeats, optional sharps, octave toggles 3–6, BPM and note
  values chosen per session.
- **Optional pitch grading** — YIN detection on the microphone, ±25 cents tolerance, "correct / sharp /
  flat / wrong note" with hit, miss and accuracy counters.
- **English and Russian UI**, switchable in Settings; the launcher label follows the selected language.

## Build

```bash
./gradlew :app:assembleDebug          # APK
./gradlew :app:testDebugUnitTest      # music theory, generator, grader, YIN (JVM)
./gradlew :app:connectedDebugAndroidTest  # staff pixels + microphone smoke test (device)
```

Gradle 9.6, AGP 9.5, Kotlin 2.2, Compose, `minSdk` 28, `compileSdk`/`targetSdk` 37.

## How it is put together

```
music/     pure Kotlin: pitch, transposition, staff geometry, meters, generator (no android.*)
audio/     AudioTrack metronome, click synthesis, YIN detector, AudioRecord
training/  session config, note timeline, answer grading
staff/     Compose Canvas staff rendering
ui/        training screen, settings screen, ViewModel
```

The timing model is the important part: `MetronomeEngine` mixes clicks into one PCM stream and emits
beat/note events from the audio thread, so the visual note and the click share a single clock.

## Documentation

- [`docs/DOMAIN.md`](docs/DOMAIN.md) — music theory the code relies on (E♭ transposition, staff steps,
  durations, grading thresholds)
- [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) — packages, timing model, audio and DSP design
- [`docs/DECISIONS.md`](docs/DECISIONS.md) — decision log and open questions
- [`docs/ROADMAP.md`](docs/ROADMAP.md) — phases, what is verified on hardware

## Diagnostics

Debug logging is off by default and can be enabled per tag:

```bash
adb shell setprop log.tag.Metronome DEBUG   # click schedule: frame, uptime, bar/beat
adb shell setprop log.tag.Mic DEBUG         # RMS and pitch readings
adb logcat -s Metronome:D Mic:D
```

## License

The application code is released under the [MIT License](LICENSE).

The staff glyphs (treble clef, accidentals) are drawn with the **Bravura** font by Steinberg Media
Technologies GmbH, which is licensed under the SIL Open Font License 1.1. The full license text ships
with the app in [`app/src/main/assets/licenses/Bravura-OFL.txt`](app/src/main/assets/licenses/Bravura-OFL.txt).

