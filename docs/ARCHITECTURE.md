# Architecture

Single-module Android app (`:app`), single-activity Compose, MVVM + unidirectional data flow, manual
dependency injection. Optimised for **deterministic audio timing** and **JVM-testable music logic**.

## Package map

```
com.example.note_trainer
├── MainActivity.kt              // edge-to-edge, creates AppContainer, hosts NoteTrainerApp
├── AppContainer.kt              // manual DI: settings repo, microphone, audio sample rate
├── music/                       // PURE KOTLIN — no android.* imports, 100% unit tested
│   ├── Pitch.kt                 // midi <-> frequency <-> cents, pitch class
│   ├── NoteName.kt              // letters, Russian solfège, accidental spellings
│   ├── WrittenNote.kt           // letter + accidental + octave + duration
│   ├── NoteDuration.kt          // 1, 1/2, 1/4, 1/8, 1/16 on a 1/16 grid
│   ├── TimeSignature.kt         // meter, click unit, accent pattern
│   ├── Transposition.kt         // Saxophone enum, written <-> concert
│   ├── StaffPosition.kt         // diatonic index -> staffStep -> ledger lines, stem side
│   ├── NoteStep.kt              // a note placed on the timeline (startUnits)
│   └── NoteGenerator.kt         // random next note, repeat suppression, optional sharps
├── audio/
│   ├── MetronomeEngine.kt       // AudioTrack stream + sample-accurate PracticeEvent stream
│   ├── ClickSynth.kt            // accent/normal tick PCM rendered once
│   ├── AudioOutput.kt           // AudioTrack wrapper (low latency, stream mode)
│   ├── PitchDetector.kt         // YIN + PitchReading (decimated to ~24 kHz)
│   └── MicrophoneController.kt  // AudioRecord loop, RMS gate, UNPROCESSED source first
├── training/
│   ├── TrainingConfig.kt        // immutable config + note pool for the selected octaves
│   ├── PracticePlan.kt          // expands config into a 16 384-note timeline
│   └── AnswerGrader.kt          // concert reading vs written note -> Verdict
├── staff/
│   └── StaffCanvas.kt           // Compose Canvas: staff, clef, ledger, notehead, stem, flags
├── settings/
│   └── SettingsRepository.kt    // DataStore preferences
└── ui/
    ├── NoteTrainerApp.kt        // screen switch, permission launcher, keep-screen-on
    ├── training/{TrainingScreen, TrainingViewModel, TrainingUiState}
    ├── settings/SettingsScreen.kt
    └── theme/                   // Color.kt (incl. StaffPaper/StaffInk), Theme.kt, Type.kt
```

`app/src/debug/` no longer exists — the former gallery/tone-probe activities were replaced by tests
(`StaffLedgerTest` for rendering, `YinPitchDetectorTest` for the mic chain).

## Timing model (most important design decision)

Two clocks exist, and only one may drive the UI:

1. **Audio clock** — `AudioTrack` in stream mode, fed with a pre-rendered click bed.
   `framesWritten / sampleRate` is the master time base. Sample-accurate, immune to GC and
   coroutine scheduling.
2. **Mic clock** — `AudioRecord` frames, used only to timestamp detected pitches.

Sequence: the session expands the training plan into an immutable timeline

```
data class NoteStep(val startUnits: Int, val note: WrittenNote, val lengthUnits: Int) // units = 1/16 whole note
data class BeatEvent(val clickIndex: Int, val inBarBeat: Int, val isAccent: Boolean, val uptimeNanos: Long)
```

The metronome emits `BeatEvent`s as its write pointer crosses click boundaries; a session clock derived
from the same sample counter advances in 1/16-whole-note units, and the ViewModel maps `currentUnits` →
active `NoteStep`. **The note must change on the tick (or exact subdivision), never between them.**

Rules:
- No `delay()` for musical timing; no `Timer`; no `MediaPlayer`; no `SoundPool` for the beat.
- Audio thread: `Process.setThreadPriority(THREAD_PRIORITY_URGENT_AUDIO)`; no allocation in the loop.
- Pre-allocate and reuse `ShortArray`/`FloatArray` buffers; the click bed is generated once.
- Handle audio focus loss and route changes: pause the session when focus is lost.
- Latency compensation: `outputLatencyMs` and `inputLatencyMs` are settings (auto-filled from
  `AudioManager` properties, manual override + tap-calibration later).

**Why not `SoundPool`/`MediaPlayer`:** they add tens of ms of jitter per sound, which makes a
metronome unusable and desyncs the visual note. This is a hard requirement, not a preference.

## Metronome engine sketch

```kotlin
class MetronomeEngine(private val output: AudioOutput) {
    // setTempo(bpm, timeSignature, accentPattern)
    // start() -> CoroutineScope(Dispatchers.Default).launch { runLoop() }
    // stop(), pause(), resume()
    // val beats: SharedFlow<BeatEvent>
}
```

Loop: compute `framesPerClick = sampleRate * 60 / bpm` as `Double`, keep a fractional accumulator so
odd tempos don't drift; for each click boundary mix the accent or normal tick over N ms of silence;
write to `AudioTrack` in `write(buffer)` blocking calls.

Click sound: short sine/noise burst with exponential decay, ~30–40 ms, generated at engine start
(`ClickSynth.render(accent = true/false)`), 5–6 ms attack ramp to avoid clicks/pops. Accent = higher
pitch and +3 dB (e.g. 1400 Hz vs 900 Hz).

## Pitch detection sketch

- `AudioRecord`: 48 kHz (or native rate), mono, `PCM_16BIT`, `SOURCE_UNPROCESSED` when available
  (avoids AGC/NS mangling the tone), read 2048-sample frames with 1024 hop.
- Algorithm: **YIN** (difference function + cumulative mean normalised difference + absolute
  threshold 0.1–0.15 + parabolic interpolation) — robust for monophonic sax, ~100 lines of Kotlin,
  no dependency. MPM/autocorrelation is an acceptable alternative. Do **not** rely on FFT peak
  picking: sax harmonics make it octave-error-prone.
- Guards: RMS gate (ignore silence/breath), confidence gate, octave-error check against the expected
  note (if detected ≈ 2× expected, treat as harmonic artifact unless "any octave" mode).
- Emit `PitchReading(freqHz, midi, cents, confidence, timestampNanos)`; grade in `training/`, not in
  `audio/`.

Library options if a dependency is preferred: **TarsosDSP** (`be.tarsos.dsp`, YIN/MPM, JVM, via
JitPack — adds a repo to `settings.gradle.kts`) or **aubio** via NDK (heavy, native). Default plan:
own YIN (D5).

## Rendering

`StaffCanvas` draws with `Canvas`/`drawLine`/`drawPath`/`drawText`:

- staff lines, bar lines, optional clef glyph
- notehead (filled or hollow ellipse), stem, flags (curved paths), ledger lines
- accidental glyph, optional note name / solfège label under the note
- highlight the active note; dim previous/next

Glyph strategy: start with hand-drawn shapes (fast, no license issues, enough for MVP); when quality
matters, bundle **Bravura** (SMuFL, SIL OFL) and map codepoints — real engraved shapes for clef,
accidentals, flags. Do not fake a clef with a text "G".

Layout must be measured, not hardcoded: `lineSpacing = height * 0.06f` style constants in
`StaffLayout`, converted to a value class `StaffGeometry(lineSpacing, bottomLineY, ...)`.

## State

```kotlin
data class TrainingUiState(
    val phase: Phase,                // Idle, CountIn, Running, Paused, Summary
    val currentStep: NoteStep?,
    val nextStep: NoteStep?,
    val click: BeatInfo?,            // beat index, accent, progress 0..1 within the note
    val bpm: Int,
    val timeSignature: TimeSignature,
    val micState: MicState,          // Disabled, PermissionNeeded, Listening, Unavailable
    val lastReading: PitchReading?,  // for the tuner-lite feedback bar
    val feedback: AnswerFeedback?,   // Correct / Sharp(12) / Flat(9) / Wrong(G4)
    val stats: SessionStats,
)
```

Single `StateFlow<TrainingUiState>` from the ViewModel; events from engines are funneled through a
single `Channel`/`SharedFlow` into `viewModelScope` and reduced into state.

## Screens and adaptivity

- `NoteTrainerApp` switches between the training screen and settings; there is no navigation library.
  Both screens are stateless and receive `TrainingUiState`.
- Portrait is a single scrolling column. Landscape (`BoxWithConstraints`, width > height) is two panes:
  the staff on the left at full height, the controls on the right. The same building blocks feed both
  layouts, so a change to the tempo panel or the note caption lands in both orientations.
- The staff canvas scales to the active note range, so it fills its card instead of sitting in empty
  space; the header shows that range (`C4–B5`) to make a stray octave toggle visible.
- Language: English base in `values/`, Russian in `values-ru/`; the in-app switch uses `LocaleManager`
  (API 33+) and the OS per-app screen is enabled by `res/xml/locales_config.xml`.
- `NoteTrainerApp` keeps the screen awake while a drill runs.

## Testing

- `music/` — pure JUnit tests, the bulk of coverage: pitch↔midi↔cents round-trips, quarter-tone
  boundaries, `staffStep` table from `docs/DOMAIN.md`, ledger-line counts, `clicks = fraction ×
  denominator`, transposition for all four saxes, generator never repeats and respects filters.
- `training/` — fake `MetronomeEngine`/`PitchDetector` interfaces, test the state machine and grading.
- Compose UI tests — staff renders a note and the expected ledger count for edge notes (B♭3, F♯6).
- Device/instrumented — real audio timing (measure tick jitter), mic on a real sax.

## Dependencies to add (each as its own change, via version catalog)

| Purpose | Artifact |
|---|---|
| Settings persistence | `androidx.datastore:datastore-preferences` |
| ViewModel in Compose | `androidx.lifecycle:lifecycle-viewmodel-compose` (and bump `lifecycle-runtime-ktx`) |
| Coroutines | `org.jetbrains.kotlinx:kotlinx-coroutines-android` |
| Screen switching (only if >2 screens) | `androidx.navigation:navigation-compose` |
| (optional) Pitch DSP | `TarsosDSP` via JitPack |

Deliberately **not** added: Hilt, Room, Retrofit. The app is local-only, single-module, and the
memory/startup cost is not justified (D1).
