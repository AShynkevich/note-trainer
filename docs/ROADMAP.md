# Roadmap

Ship in **vertical slices** — each phase must be usable/demoable on a device before the next starts.
Every phase ends with: `assembleDebug` green, new music logic covered by unit tests, `CLAUDE.md`
"Current state" updated if the structure changed.

## P0 — Foundation (no UI change)
- `git init` + baseline commit.
- `music/` package: `Pitch`, `NoteName`, `WrittenNote`, `NoteDuration`, `TimeSignature`,
  `Transposition`, `StaffPosition`, `NoteGenerator` — with tests mirroring `docs/DOMAIN.md` tables.
- `Settings` + `SettingsRepository` (DataStore) with defaults.
- `AppContainer` + ViewModel factory wiring; add coroutines/datastore/viewmodel-compose deps.
- **Exit:** staff-step and duration tables are test-verified; app still builds.

## P1 — Staff renderer (visible progress)
- `StaffLayout` (pure) + `StaffCanvas`: 5 lines, treble clef, notehead, stem, flags, ledger lines,
  accidental, bar line.
- Debug playground screen: pick note/duration/octave, see it drawn.
- **Exit:** B♭3 and F♯6 (deepest ledger notes) draw correctly on a phone and a tablet.

## P2 — Metronome (the engine)
- `ClickSynth` + `AudioOutput` + `MetronomeEngine` with sample-accurate `BeatEvent`s, tempo, time
  signature, accent pattern, count-in.
- Beat indicator UI (pulsing dots per bar).
- **Exit:** 120 BPM for 5 minutes with no audible drift; accents correct in 4/4 and 6/8; audio focus
  loss pauses cleanly.

## P3 — Training loop, silent mode (REQ-1,2,3,4,6)
- `TrainingSession` state machine, `TrainingEngine`, note generator with repeat suppression.
- Note advances on the audio clock; note durations selectable; BPM + tact configurable.
- Staff highlight, next-note preview, octave-range and duration filters, solfège labels.
- **Exit:** 2-minute drill with a metronome, notes change exactly on the beat, no skipped/duplicated
  notes, screen stays on.

## P4 — Microphone feedback (REQ-5)
- `RECORD_AUDIO` permission flow; `MicrophoneInput`, `PitchDetector` (YIN), grading for Eb alto.
- Feedback bar: detected note, cents deviation, verdict colours; "any octave" toggle.
- Latency offset setting (+ optional tap calibration).
- **Exit:** playing a scale is graded correctly on a real alto; silence does not trigger false hits;
  attack transients are ignored.

## P5 — Product polish
- Settings screen for everything in `TrainingConfig`; persistence verified across restarts.
- Session summary (accuracy, cents histogram, slowest notes), keep-screen-on, dark theme.
- Foreground service (or `AudioFocus`-aware lifecycle) so the metronome survives screen-off / app
  switch if that is wanted.
- Adaptive layout for tablets/foldables (two-pane: staff + settings).
- **Exit:** release build, one device round-trip without a keyboard.

## P6 — Extras (only after P5 is solid)
- Key signatures and accidentals in context; rests; dotted and tied notes; beaming.
- Ear-training mode (audio prompt only), rhythm-only mode.
- Progression/statistics history, custom exercise presets, export.
- Other clefs / other transposing instruments (tenor sax is the natural second).

## Nice-to-have, parked
- Tuner mode (continuous pitch display).
- Playback of a reference tone for the target note.
- Bluetooth/output latency handling for headsets (latency is too high for metronome honesty — warn).
