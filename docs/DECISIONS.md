# Decisions & open questions

Append-only log. Each entry: what was decided, why, and what would reverse it.
Open questions (Q*) are **blocking for the phase that touches them** — ask the owner, then promote the
answer to a D* entry.

## Decisions

### D1 — No Hilt, no Room, no navigation library (for now)
Manual DI through a single `AppContainer`; screen switching by simple state in `NoteTrainerApp`.

*Why:* one module, two screens, no network, no database. Hilt adds KSP build time and `@InstallIn`
ceremony for zero benefit; Room has no schema worth persisting yet (settings fit in DataStore).

*Reverse if:* ≥6 screens with shared scoping, or a real need for repository mocking across modules.

### D2 — Audio-clock-driven metronome (`AudioTrack`), not `delay()`/`SoundPool`
The beat timeline is a sample count in a streamed `AudioTrack` buffer; the UI reacts to `PracticeEvent`s.

*Why:* coroutine `delay()` drifts by tens of ms over minutes and stalls under GC; `SoundPool`/
`MediaPlayer` have per-sound jitter that is audible and desynchronises the visual note. A sight-reading
trainer whose note drifts off the click trains the wrong skill.

*Reverse if:* never. If a library is adopted later it must still be sample-scheduled.

### D14 — Tempo verified on hardware: sample counting does not drift (answers Q10)
Measured on a Pixel 8 Pro (Android 17) at 60 BPM over 40 s, tracing every click from the audio thread:
steady-state mean interval **999.974 ms** (expected 1000), jitter 998–1002 ms, i.e. ±2 ms, and the
frame-derived schedule stays linear (no accumulating drift; a constant ~40 ms offset is the AudioTrack
start-up buffer). The emulator, by contrast, showed a ~5 % slow click train — that was the virtual audio
device, not the engine. Do not "fix" tempo on emulator observations.

### D3 — Note model = spelling + MIDI, never a string
`WrittenNote(name, accidental, octave, duration)` plus derived `writtenMidi`/`concertMidi`/`staffStep`.

*Why:* staff position depends on the letter (diatonic), frequency and mic matching depend on the MIDI
number, and transposition depends on the octave. Strings (e.g. "Bb3") lose the letter/pitch distinction
and cannot survive accidentals.

*Reverse if:* never.

### D4 — Glyphs: Bravura for clef/accidentals, paths for noteheads/stems/flags
*(superseded D4's original "draw everything with paths")*

*Why:* a hand-drawn clef is instantly wrong to a musician, while notehead geometry must stay exact
because ledger-line placement depends on it. `StaffCanvas` therefore draws the staff, ledger lines,
noteheads, stems and flags as paths, and renders only the clef and accidentals from
`res/font/bravura.otf` (SIL OFL).

*Reverse if:* path-drawn noteheads look unacceptable — then switch noteheads to SMuFL codepoints too,
keeping the same `staffStep` math.

### D5 — Own YIN pitch detector in Kotlin; TarsosDSP as fallback
`YinPitchDetector` (~100 lines) decimated to ~24 kHz, with RMS + confidence + range guards.

*Why:* no extra repository (JitPack), no native build, unit-testable, and tuned for a monophonic sax
rather than generic speech. TarsosDSP is fine but old and adds a dependency for one function.

*Reverse if:* detection proves unreliable on real sax recordings — then evaluate TarsosDSP MPM or aubio.

### D6 — Default trained range = written B♭3–F♯6 (alto sax), treble clef only
*Why:* matches the instrument; anything outside the written range is unplayable and demotivating.

*Reverse if:* the app gains an instrument-independent mode with a free range.

### D7 — Time signature beats are the denominator unit; accents = downbeat, plus 3+3 in 6/8
`clicks = wholeFraction * denominator`; the timeline lives on a 1/16-whole-note integer grid.

*Why:* keeps "the note lasts exactly N clicks" unambiguous in every meter and needs no separate
tempo-unit concept. Integer units avoid rounding for eighth notes in 4/4 (0.5 clicks).

### D8 — Octave selection is a set of octave blocks, clamped to the playable written range (answers Q1)
Range bounds: B♭3 (58) … F♯6 (90). The settings screen exposes octaves 3–6 as toggles, labelled with
the scientific number and the Russian name (`6 · третья`); the note pool is filtered to the horn's range,
so octave 3 yields only B♭3–B3 and octave 6 only C6–F♯6.

*Why:* chosen by the owner 2026-12-13. Any note outside the written range cannot be played on the alto,
and a relative 0–3 numbering would hide which octave is actually being practised.

*Reverse if:* a non-sax view (ear training, piano) needs an unclamped range.

### D9 — UI copy: English base + Russian localisation (superseded by D15)
Originally Russian-only in `values/`. Kept here for history; see D15 for what actually ships.

### D15 — English is the base locale, Russian is a full translation (answers Q7, supersedes D9)
`values/strings.xml` = English, `values-ru/strings.xml` = Russian, both complete (43 strings).
The launcher label follows the device language: "Note Trainer" / "Тренажёр нот". Per-app language
(Android 13+) works out of the box; verified both ways on the emulator.

Solfège and note-value names live in the music layer (`NoteName.solfegeRu/solfegeEn`,
`NoteDuration.russianName/englishName`) and the UI picks by resolved locale (`isRussianUi()`), so no
Android types leak into `music/`. Counts use `<plurals>` — Russian needs one/few/many.

Switching language at runtime has two entry points:
- in-app: Settings → Language (framework `LocaleManager`, API 33+; persists the choice);
- system: enabled by declaring `res/xml/locales_config.xml` via `android:localeConfig`, which is what
  makes Settings → System → Languages → App languages list the app at all.

*Why:* chosen by the owner 2026-12-13: the launcher and system dialogs should read correctly on any
device, while Russian remains the language the app is actually used in.

*Consequence:* new strings must be added to both files or lint's `MissingTranslation` will flag it.
`NoteName.spellingOf()` maps pitch class 10 to **B♭** and every other altered pitch class to a sharp
(C♯, D♯, F♯, G♯).

*Why:* saxophone repertoire is written in sharp keys, but the horn's lowest note is universally called
B♭, and the staff must show the note the player reads.

*Reverse if:* key signatures arrive (P6) — then spelling follows the key and this table is the fallback.

### D11 — Bravura placement follows SMuFL metrics
em = 4 staff spaces, clef origin on the G line, accidental origin treated as the ink centre (the flat is
nudged down 0.53 spaces because its ink sits above its baseline).

*Why:* measured from the font itself: `gClef` bbox = 7.02 spaces tall, centre 0.88 spaces above the
baseline; `accidentalFlat` ink spans −0.70…+1.76 spaces.

### D12 — Metronome events are emitted from the audio thread, not a UI timer
`MetronomeEngine` mixes clicks into the PCM stream and emits `PracticeEvent`s as its frame counter
crosses boundaries; the ViewModel only reduces those events.

*Why:* the display must stay glued to the click. Events are emitted ~one 256-frame chunk (~5 ms) ahead
of the audio, below the perceptual threshold for a visual change.

### D13 — Microphone grading is optional; the drill is play-on-click (answers Q4, Q5)
The metronome drill works with the mic off. With it on, the mic listens for the whole note and grades
the first stable reading: correct within ±25 cents, otherwise sharp/flat; a note left unplayed counts as
a miss when the next note starts.

*Why:* the trainer must be usable with headphones at any hour, and requiring a microphone before the
first exercise is a permission wall for no benefit. Play-on-click matches how the owner practises.

*Reverse if:* a read-ahead or ear-training mode is added — then the listening window becomes a
configurable parameter rather than "the whole note".

### D16 — Tempo floor 20 BPM; a correct note turns the staff green
The BPM range is 20–208. When the microphone grades the current note as correct (within ±25 cents,
D13), the whole staff — lines, clef, notehead, stem and flags — is drawn in green until the next note.

*Why:* 40 BPM is already too fast for a beginner counting on an alto sax; 20 BPM gives real thinking
time per note. Green feedback on the music itself is readable at a glance without looking away from the
staff.

*Reverse if:* a faster floor is needed for a different instrument mode, or colour-only feedback proves
insufficient for colour-blind users (then add a non-colour cue).

### D17 — Session length in bars (10–50) with automatic finish
The drill runs for a configurable number of bars (`sessionBars`, default 20) counted after the
count-in and stops itself at the end of the last bar. The bar metric shows `bar / total`.

*Why:* an endless drill gives no sense of progress or finish line; a counted session makes practice
bounded and measurable.

*Reverse if:* an endless "free play" mode is wanted alongside timed sessions.

---

## Open questions

### Q2 — Octave label language ✅ answered → **D8/D9**
Scientific number plus Russian name in the chip label; no separate setting.

### Q3 — Accidentals (partly open)
Implemented: a toggle that sprinkles random ♯ on natural notes, with B♭ as the only flat (D10).
Still open: key signatures (G/D/A) and flats beyond B♭. Recommendation remains: no key signatures until
P6, but ask the owner whether he wants ♭s at all once he is past the first weeks.

### Q6 — Should the metronome keep running when the phone is locked / app is backgrounded?
Needs a foreground service (`mediaPlayback`/`specialUse`) and battery-optimisation caveats.
Recommendation: no for MVP; screen stays on instead. Revisit in P5.

### Q8 — Distribution
Personal APK only, or Play Store? Play Store means a real privacy policy (`RECORD_AUDIO`), a
`data_safety` declaration, and `targetSdk` upkeep. Recommendation: personal/sideloaded for now; keep the
mic local-only (no upload, ever) so the policy stays trivial.

### Q9 — Repo hygiene ✅ answered
`git init` + baseline commit done on 2026-12-13; docs live in `docs/` in the same repo.

### Q10 — Tempo accuracy on hardware ✅ answered → **D14**
No drift on the Pixel 8 Pro; the emulator's slow-sounding click train was the virtual audio device.

### Q11 — Latency offsets for the microphone
`inputLatencyMs`/`outputLatencyMs` are not implemented. On a real device the feedback bar may lag the
click by 30–80 ms. Decide whether a manual offset setting is enough or a tap-calibration wizard is
needed (P4 follow-up).
