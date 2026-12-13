# Domain: music theory rules for this app

All of this is **testable pure logic** and belongs in `music/`. Every formula here should have a
unit test; these are the facts that, if wrong, make the app useless to a musician.

## 1. Note identity model

Do not model notes as strings. Model them as numbers plus spelling:

- **Pitch class** `0..11` = C, C♯/D♭, D, D♯/E♭, E, F, F♯/G♭, G, G♯/A♭, A, A♯/B♭, B.
- **MIDI number** `m` = `(octave + 1) * 12 + pitchClass` (scientific pitch: C4 = 60 = middle C).
- **Frequency** (equal temperament, A4 = 440 Hz): `f = 440 * 2^((m - 69) / 12)` and
  `m = 69 + 12 * log2(f / 440)`. Use `kotlin.math.log2`.
- **Cents** between two frequencies: `1200 * log2(f / fRef)`.

A note needs both a *spelling* (letter + accidental) and a *pitch*. They are not interchangeable:
the same pitch can be written as C♯ or D♭, and staff position depends on the **letter**, not the pitch.

### Names

| Letter | Pitch class | Russian solfège |
|---|---|---|
| C | 0 | до |
| D | 2 | рэ |
| E | 4 | ми |
| F | 5 | фа |
| G | 7 | соль |
| A | 9 | ля |
| B | 11 | си |

Accidentals the user is likely to need: ♯ (sharp, +1), ♭ (flat, −1), ♮ (natural).
Alto-sax written key signatures are usually sharp keys, but the tone model must not assume that.

## 2. Transposing instrument (the critical part)

The alto saxophone is an **E♭ instrument**: it sounds a **major sixth lower** than written.

```
concertMidi = writtenMidi - 9
writtenMidi = concertMidi + 9
```

Verified: written C5 (72) → sounding E♭4 (63); written B♭3 (58) → sounding D♭3 (49).

Full saxophone table, in case the app later supports other instruments:

| Instrument | Key | Shift (concert = written − N) | Written → concert |
|---|---|---|---|
| Soprano | B♭ | 2 | major 2nd down |
| Alto | E♭ | 9 | major 6th down |
| Tenor | B♭ | 14 | major 9th down |
| Baritone | E♭ | 21 | major 13th down |

Consequences for the app:

1. **The staff always shows the written note** — that is what the player reads and fingers.
2. **The microphone hears the concert pitch** — so compare `detectedMidi` against
   `concertMidi = writtenMidi - 9`, never against the written number.
3. The same written note can be produced in different octaves with alternate fingerings, so the mic
   matcher should offer a **pitch-class match** mode (`±0` or `±12` semitones) on top of exact-octave
   mode. Default: exact octave, with a "any octave" toggle.

### Range

Written range of the alto sax: **B♭3 (58) … F♯6 (90)**. Concert: **D♭3 (49) … A5 (81)**.

That written range spans scientific octave numbers **3, 4, 5, 6** — so REQ-2's "0 to 3 octaves" is
implemented as an octave slider clamped to this range, labelled with scientific numbers plus Russian
names (D8). Never render or train a note outside B♭3–F♯6.

## 3. Octave numbering (two conventions — do not mix them)

| Scientific | Russian name | Note |
|---|---|---|
| 0 | субконтроктава | C0 |
| 1 | контроктава | C1 |
| 2 | большая октава | C2 |
| 3 | малая октава | C3 |
| 4 | первая октава | C4 = middle C |
| 5 | вторая октава | C5 |
| 6 | третья октава | C6 |
| 7 | четвёртая октава | C7 |

Internal storage is **always scientific MIDI**. Any Russian/relative numbering is a display concern
only — keep the mapping in one place (`NoteName`/`OctaveLabel`) and never in the renderer.

## 4. Staff geometry (treble clef)

The alto sax reads **treble clef** (G clef). MVP: treble only; alto clef is out of scope.

Lines bottom→top: **E4, G4, B4, D5, F5**. Spaces: **F4, A4, C5, E5**.

### The one formula to rule the renderer

Diatonic index (letter-based, ignores accidentals):

```
letterIndex: C=0, D=1, E=2, F=3, G=4, A=5, B=6
diatonicIndex(note)   = octave * 7 + letterIndex
staffStep             = diatonicIndex - 30        // 30 == E4, the bottom line
y                     = bottomLineY - staffStep * (lineSpacing / 2)
```

`staffStep` is even on lines, odd on spaces. Ledger lines exist at **every even** `staffStep`
outside `0..8` (i.e. `< 0` or `> 8`), one per even step.

Worked examples (lineSpacing = S, y measured downward from the bottom line):

| Written note | diatonicIndex | staffStep | Position |
|---|---|---|---|
| A3 | 26 | −4 | 2nd ledger line below |
| B♭3 | 27 | −3 | space below 1st ledger line (+♭) |
| C4 | 28 | −2 | 1st ledger line below |
| D4 | 29 | −1 | space just below staff |
| E4 | 30 | 0 | bottom line |
| G4 | 32 | 2 | 2nd line |
| B4 | 34 | 4 | middle line |
| D5 | 36 | 6 | 4th line |
| F5 | 38 | 8 | top line |
| G5 | 39 | 9 | space above staff |
| A5 | 40 | 10 | 1st ledger line above |
| C6 | 42 | 12 | 2nd ledger line above |
| E6 | 44 | 14 | 3rd ledger line above |
| F♯6 | 45 | 15 | space above 3rd ledger line (+♯) |

Accidentals do **not** shift vertical position — a B♭3 sits exactly where B3 sits; the ♭ glyph goes
to the left of the notehead. (Only the pitch changes.)

Stem direction: **down** when `staffStep >= 4` (middle line and above), **up** otherwise. Stems are
attached on the right for stem-up, left for stem-down; flags/beams follow the stem and curve toward
the notehead.

## 5. Durations (REQ-3)

Internal representation: a fraction **of a whole note**, stored as numerator/denominator (or a
sealed class with an exact `wholeFraction`), never as a float.

| Fraction | Russian | Glyph |
|---|---|---|
| 1 | целая | hollow notehead, no stem |
| 1/2 | половинная | hollow notehead + stem |
| 1/4 | четвертная | filled notehead + stem |
| 1/8 | восьмая | filled + stem + 1 flag (or beam) |
| 1/16 | шестнадцатая | filled + stem + 2 flags (or beam) |

Beaming across consecutive short notes is cosmetic and can be deferred to P6.

### Duration → metronome clicks (the rule that makes REQ-4 work)

```
clicks = wholeFraction * timeSignature.denominator
```

Check: quarter note in 4/4 → 1/4 × 4 = **1** click ✔. Whole note in 4/4 → 4 ✔. Quarter note in 6/8 →
1/4 × 8 = **2** clicks ✔ (an eighth-note pulse). Dotted values (`×3/2`) are a nice later addition.

`clicks` may be **fractional** — an eighth note in 4/4 lasts 0.5 clicks, so the note changes between
ticks. Do not round it. Implementation: keep the timeline on an integer grid of **1/16 of a whole note**
(`units = wholeFraction * 16`), where one click is `16 / denominator` units (4 for 4/4, 2 for 6/8,
1 for 16ths). All scheduling math then stays in `Int` and the metronome subdivides the beat.


BPM always means **clicks per minute of the denominator unit** (in 6/8, BPM 120 = 120 eighths/min).

## 6. Time signatures ("tact")

Supported set for MVP: **2/4, 3/4, 4/4, 6/8, 3/8**. Structure: `numerator` (beats per measure) and
`denominator` (beat unit). Downbeat accent on beat 1; in 6/8 also a secondary accent on the 4th eighth
(compound meter grouping **3+3**), so the click pattern is `STRONG weak weak medium weak weak`.

The measure boundary matters for training: a note sequence should not straddle a bar line in a
confusing way — either fill bars exactly or restart the sequence each bar (default: continue, but
mark the bar line visually).

## 7. Pitch detection targets

For a written note W, the expected concert frequency is

```
fExpected = 440 * 2^((W - 9 - 69) / 12)
```

Grading (defaults, all configurable):

| Verdict | Condition |
|---|---|
| Correct | \|cents\| ≤ 25 (after onset settling) |
| Slightly sharp / flat | 25 < \|cents\| ≤ 50 |
| Wrong pitch | nearest pitch class ≠ expected pitch class |
| No signal | RMS below gate, or unstable frames |

Reject the **attack transient**: the first ~40–80 ms of a sax note is noisy and pitch-unstable — gate
on RMS and require the pitch to be stable for ~3 consecutive frames before grading.
