# Note Trainer

Sight-reading drill for the alto saxophone: a note appears on a treble staff, a metronome clicks the
beat, and the note changes every N beats. With the microphone enabled the app also grades what you
actually played, taking the E♭ transposition of the instrument into account.

## What it does

- **Treble staff rendering** with correct ledger lines across the written range B♭3–F♯6, and note
  values from whole down to sixteenth.
- **Metronome with a sample-accurate clock** — clicks and note changes are scheduled by counting
  `AudioTrack` frames, not by timers, so the note never drifts off the beat. Meters 2/4…6/8, count-in,
  accented downbeat, 20–208 BPM, session length 10–50 bars.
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

Gradle 9.9.4, AGP 9.5, Kotlin 2.2, Compose, `minSdk` 28, `compileSdk`/`targetSdk` 37.

### Releases

Tagged builds are produced by GitHub Actions (`.github/workflows/release.yml`):

```bash
git tag -a v1.0.0 -m "Note Trainer 1.0.0"
git push origin v1.0.0
```

The workflow runs the JVM tests, builds a signed release APK (`R8` shrinks it to ~3 MB) and attaches
`note-trainer-1.0.0.apk` to a GitHub Release. Manual runs (`workflow_dispatch`) build the APK and keep
it as a workflow artifact without creating a release.

Instrumented tests (staff pixels, microphone smoke) run on a headless emulator in a separate reusable
workflow, `.github/workflows/instrumented-tests.yml`. In `release.yml` it is a single block:

```yaml
  instrumented:
    name: Instrumented tests
    needs: test
    uses: ./.github/workflows/instrumented-tests.yml
```

Comment that block out to skip the emulator entirely; the release job deliberately does not depend on
it. The same workflow can be started on its own from Actions → *Instrumented tests* → Run workflow.

Signing is read from `keystore.properties` (never committed). Two repository secrets are enough:

| Secret | Value |
|---|---|
| `KEYSTORE_BASE64` | `base64 -i keystore/note-trainer-release.jks` |
| `KEYSTORE_PASSWORD` | the store password (`grep storePassword keystore.properties`) |

The workflow reads the key alias from the keystore itself and uses the same password for the key.

A local release build works the same way: create `keystore.properties` next to `settings.gradle.kts`.

### Requirements

Nothing here depends on a particular IDE, and no IDE settings are committed (`.idea/` is ignored).

- **Android SDK** — point `ANDROID_HOME` at it, or create `local.properties` with `sdk.dir=/path/to/sdk`
  (Android Studio writes this file itself; it is intentionally not in the repository).
- **JDK** — no manual install needed: the build pins a toolchain
  (`gradle/gradle-daemon-jvm.properties`) and downloads it through the foojay resolver.
- A clean clone builds and tests green with `./gradlew :app:testDebugUnitTest :app:assembleDebug`.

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

