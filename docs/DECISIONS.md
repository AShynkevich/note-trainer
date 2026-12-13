# Decisions & open questions

Append-only log. Each entry: what was decided, why, and what would reverse it.
Open questions (Q*) are **blocking for the phase that touches them** — ask the owner, then promote the
answer to a D* entry.

## Decisions

### D1 — No Hilt, no Room, no navigation library (for now)
Manual DI through a single `AppContainer`; screen switching by simple state in `App.kt`.

*Why:* one module, a handful of screens, no network, no database. Hilt adds KSP/kapt build time and
`@InstallIn` ceremony for zero benefit; Room has no schema worth persisting yet (settings fit in
DataStore). Hilt is an older-generation choice that fights AGP 9/Kotlin 2.x build setups.

*Reverse if:* ≥6 screens with shared scoping, or a real need for repository mocking across modules.

### D2 — Audio-clock-driven metronome (`AudioTrack`), not `delay()`/`SoundPool`
The beat timeline is a sample count in a streamed `AudioTrack` buffer; the UI reacts to `BeatEvent`s.

*Why:* coroutine `delay()` drifts by tens of ms over minutes and stalls under GC; `SoundPool`/
`MediaPlayer` have per-sound jitter that is audible and desynchronises the visual note. A sight-reading
trainer whose note drifts off the click trains the wrong skill.

*Reverse if:* never. If a library is adopted later it must still be sample-scheduled.

### D3 — Note model = spelling + MIDI, never a string
`WrittenNote(letter, accidental, octave, duration)` plus derived `writtenMidi`/`concertMidi`.

*Why:* staff position depends on the letter (diatonic), frequency and mic matching depend on the MIDI
number, and the instrument transposition depends on the octave. Strings (e.g. "Bb3") lose the
letter/pitch distinction and cannot survive accidentals.

*Reverse if:* never.

### D4 — MVP draws glyphs with Canvas paths; Bravura (SMuFL) is the quality upgrade
Start with hand-drawn notehead/stem/flag/accidental/clef; bundle `Bravura.otf` (SIL OFL) later if
engraving quality matters.

*Why:* no font asset plumbing or license review needed for the first vertical slice; a wrong-looking
clef is a cosmetic bug, a wrong ledger line is a correctness bug.

*Reverse if:* the user finds the drawn clef/accidentals unacceptable — then switch to Bravura codepoints.

### D5 — Own YIN pitch detector in Kotlin; TarsosDSP as fallback
Pure-Kotlin YIN (~100 lines) with RMS + confidence + octave-error guards.

*Why:* no extra repository (JitPack), no native build, fully unit-testable against synthetic sine
waves, and tuned for a monophonic sax rather than generic speech. TarsosDSP is fine but old and adds a
dependency for one function.

*Reverse if:* detection proves unreliable on real sax recordings — then evaluate TarsosDSP MPM or aubio.

### D6 — Default trained range = written B♭3–F♯6 (alto sax), treble clef only
*Why:* matches the instrument; anything outside the written range is unplayable and demotivating.

*Reverse if:* the app gains an instrument-independent mode (ear training / piano) with a free range.

### D7 — Time signature beats are the denominator unit; accents = downbeat, plus 3+3 in 6/8
`clicks = wholeFraction * denominator`.

*Why:* keeps "the note lasts exactly N clicks" unambiguous in every meter and needs no separate
tempo-unit concept.

### D8 — Octave selection is a slider over the *playable written* range (answers Q1)
Range bounds: B♭3 (58) … F♯6 (90). The slider is expressed in octaves and clamped to that range, so
"lower octaves off" / "upper octaves off" selects which octave blocks of the horn are trained
(e.g. 4 = C4–B4 only). Labels: scientific number prominent, Russian name as subtitle
(`4 · первая октава`).

*Why:* chosen by the owner 2026-12-13. Any note outside the written range cannot be played on the
alto, and a relative 0–3 numbering would hide which octave is actually being practised.

*Reverse if:* the app gains a non-sax view (e.g. ear training or a piano mode) where the range is not
instrument-bound — then the range becomes free-form and the slider is unclamped.

---

## Open questions (need the owner's answer)

### Q1 — What does "0 to 3 octaves" mean? ✅ answered → **D8**
Three plausible readings were:
1. Scientific octaves 0–3 (C0–B3) — mostly unplayable on alto sax and below the staff.
2. Russian "малая … третья" octaves — i.e. scientific 3–6, which **is** the alto-sax written range.
3. His own numbering where octave 0 = lowest trained note (a relative octave, like a slider).

Recommendation (accepted): implement (3) as the UI model — an octave slider over the written range — and
label octaves per (2). Locked as **D8**; do not build an octave selector that allows notes outside
B♭3–F♯6.

### Q2 — Octave label language
Show "3 / 4 / 5 / 6" (scientific) or "малая / первая / вторая / третья" (Russian)? Recommendation:
scientific numbers, Russian names in the settings subtitle, as most tutors use both.

### Q3 — Accidentals
Does the trainer ever show ♯/♭, or only naturals? If sharps: fixed sharp keys (G, D, A) or random
accidentals per note? Recommendation: MVP = naturals + optional random ♯/♭ on a toggle, no key
signatures until P6.

### Q4 — Is the microphone required for grading, or purely indicative?
If required, the drill blocks on mic permission and on the app hearing a stable pitch. Recommendation:
optional — the metronome drill works standalone, mic adds the verdict overlay.

### Q5 — Is the note supposed to be *played* on the beat, or *read ahead*?
Two different exercises: (a) play-on-click (rhythm + pitch), (b) read-then-play in the gap. This
affects whether the mic listens during the whole note or only during a window. Recommendation: (a) by
default, with the listening window centred on the note start.

### Q6 — Should the metronome keep running when the phone is locked / app is backgrounded?
Needs a foreground service (`mediaPlayback`/`specialUse`) and battery-optimisation caveats.
Recommendation: no for MVP; screen stays on instead. Revisit in P5.

### Q7 — UI language
English UI with Russian solfège labels, or fully Russian? Recommendation: `values/` English,
`values-ru/` Russian, both complete, since the user is Russian-speaking.

### Q8 — Distribution
Personal APK only, or Play Store? Play Store means a real privacy policy (`RECORD_AUDIO`), a
`data_safety` declaration, and `targetSdk` upkeep. Recommendation: assume personal/sideloaded for now;
keep the mic local-only (no upload, ever) so the policy stays trivial.

### Q9 — Repo hygiene
Not a git repository yet. Recommendation: `git init`, `.gitignore` already covers Android artifacts,
commit the template as "baseline" before any doc/feature work. Also decide whether the docs live in
the same repo (recommended: yes, `docs/`).
