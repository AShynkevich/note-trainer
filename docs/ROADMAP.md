# Roadmap

Ship in **vertical slices** — each phase must be usable/demoable on a device before the next starts.
Every phase ends with: `assembleDebug` green, new music logic covered by unit tests, and the status
section below updated if the structure changed.

## Status (2026-12-14)

Built and verified:

- `music/` — pitch, notes, durations, meters, transposition, staff geometry, generator, timeline.
- `audio/` — `MetronomeEngine` (sample-accurate clock), `ClickSynth`, `AudioOutput`, `YinPitchDetector`,
  `MicrophoneController`.
- `training/` — `TrainingConfig`, `PracticePlan`, `AnswerGrader`, `SessionScorer`.
- `staff/` — `StaffCanvas` (Compose Canvas; clef and accidentals are Bravura glyphs).
- `ui/` — training and settings screens (portrait and landscape), `TrainingViewModel`, `AppContainer`,
  DataStore settings, in-app language switch.
- On hardware: click spacing at 60 BPM (999.97 ms mean, no drift), note advance, count-in, settings
  persistence, microphone capture (`AudioRecord`, `source=UNPROCESSED`), YIN on a synthetic 440 Hz tone
  (±0.16 cent).
- Covered by tests: scoring and reducers on the JVM, staff geometry on rendered pixels, capture
  lifecycle on a device.

Known gaps — do not pretend otherwise:

- Grading is **not** verified against a real saxophone (attack transient, quiet playing, intonation).
- No audio-focus loss handling and no background/foreground-service metronome.
- No input/output latency compensation, no session history, no ear-training mode.
- Tablet two-pane layout is not designed; landscape on a phone works.

## P0 — Foundation ✅ done
- `git init` + baseline commit.
- `music/` package: `Pitch`, `NoteName`, `WrittenNote`, `NoteDuration`, `TimeSignature`,
  `Transposition`, `StaffPosition`, `NoteGenerator` — with tests mirroring `docs/DOMAIN.md` tables.
- `Settings` + `SettingsRepository` (DataStore) with defaults.
- `AppContainer` + ViewModel factory wiring; add coroutines/datastore/viewmodel-compose deps.
- **Exit:** staff-step and duration tables are test-verified; app still builds.

## P1 — Staff renderer ✅ done
- `StaffLayout` (pure) + `StaffCanvas`: 5 lines, treble clef, notehead, stem, flags, ledger lines,
  accidental, bar line.
- Debug playground screen: pick note/duration/octave, see it drawn.
- **Exit:** B♭3 and F♯6 (deepest ledger notes) draw correctly on a phone and a tablet.

## P2 — Metronome ✅ done (tempo accuracy to be confirmed on hardware)
- `ClickSynth` + `AudioOutput` + `MetronomeEngine` with sample-accurate `BeatEvent`s, tempo, time
  signature, accent pattern, count-in.
- Beat indicator UI (pulsing dots per bar).
- **Exit:** 120 BPM for 5 minutes with no audible drift; accents correct in 4/4 and 6/8; audio focus
  loss pauses cleanly.

## P3 — Training loop, silent mode ✅ done (REQ-1,2,3,4,6)
- `TrainingSession` state machine, `TrainingEngine`, note generator with repeat suppression.
- Note advances on the audio clock; note durations selectable; BPM + tact configurable.
- Staff highlight, next-note preview, octave-range and duration filters, solfège labels.
- **Exit:** 2-minute drill with a metronome, notes change exactly on the beat, no skipped/duplicated
  notes, screen stays on.

## P4 — Microphone feedback 🟡 wired, not verified on a sax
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

---

## Verification log

**2026-12-13 — emulator (Medium_Phone, API 36.1), debug build**

- `:app:testDebugUnitTest` — 28 tests green (music core 23, grader 5).
- Staff: B♭3 … F♯6 render with the expected ledger counts; clef is Bravura `gClef` with the
  em-square tuned to 4 staff spaces (measured: 6.89 spaces tall, 1.31 above the top line,
  1.58 below the bottom line — matches the SMuFL glyph box).
- Metronome: notes advance with the click; count-in runs a full bar; bar counter and beat dots
  follow `clickIndex`; eighth notes advance twice per beat in 4/4.
- Settings persist across a process restart (octaves, durations, micro, meter).
- Microphone: permission flow works, status reaches "Слушаю…", no crash — the emulator's virtual
  mic produces no usable pitch, so **grading is still unverified**.

Open verification items: tempo drift over 5+ minutes on real hardware; pitch detection against a real
alto (attack transient rejection, octave errors); output/input latency offsets.

Verification moved into tests (debug playground activities removed): `YinPitchDetectorTest` covers the
detector on synthetic tones, `StaffLedgerTest` asserts ledger-line positions from rendered pixels,
`MicrophoneSmokeTest` checks permission + `AudioRecord` lifecycle on a device.

**2026-12-13 — Pixel 8 Pro (Android 17, 1008×2244 @ 360 dpi)**

- Installs and launches; dark/dynamic colour theme renders the paper staff correctly.
- Metronome at 60 BPM over 40 s: mean click interval 999.974 ms, jitter ±2 ms, no drift (D14).
  Enable the trace with `adb shell setprop log.tag.Metronome DEBUG` and read `adb logcat -s Metronome:D`.
- Settings, count-in, note advance and bar counter behave as on the emulator.
- Microphone: `AudioRecord` opens with `source=UNPROCESSED`, 48 kHz mono (confirmed in the audio HAL
  log); permission flow works.
- Speaker → mic coupling on a desk is only ≈ −54 dBFS RMS, below the production gate (0.012). That is
  why the synthetic speaker→mic check was inconclusive; the detector is covered by
  `YinPitchDetectorTest` instead. The gate itself must be validated against a real sax: if quiet
  playing is missed, lower `DEFAULT_RMS_GATE`.
