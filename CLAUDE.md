# Note Trainer — project context

Android app for **sight-reading drills** for an alto saxophonist: a note appears on a treble staff, a
metronome clicks the beat, the note changes every N beats, and (optionally) the microphone grades what
was played. The owner's instrument is an E♭ transposing alto sax — that fact drives half the design.

@rules/kotlin-conventions.md

The rules above are imported and therefore always active. Everything else is reference: open the file
that matches the task instead of guessing.

| Read | Before |
|---|---|
| `docs/DOMAIN.md` | touching music math: transposition, staff geometry, durations, meters, grading |
| `docs/ARCHITECTURE.md` | changing packages, the audio timing model or the DSP |
| `docs/TOOLCHAIN.md` | editing `build.gradle.kts`, the version catalog, the wrapper or signing |
| `docs/DECISIONS.md` | changing musical behaviour or UX; append a decision when one is made |
| `docs/ROADMAP.md` | checking what is built, verified, or still missing |

## Hard rules

1. `music/` imports nothing but the Kotlin stdlib — it is the most-tested package and must stay
   JVM-testable.
2. **Timing never comes from `delay()`.** The metronome is a sample-counted `AudioTrack` stream and the
   UI reacts to its beat events. Coroutine `delay()` drifts and will be rejected in review.
3. Compose screens are stateless: `Screen(uiState, onEvent)`; the ViewModel owns state as `StateFlow`.
4. Keep the screen on while a drill runs — a metronome app that sleeps is broken.
5. The microphone is opt-in at runtime; with `RECORD_AUDIO` denied the app still works fully.
6. Diagnostics belong in tests, not in the app: no debug screens, hidden menus or dev activities in the
   main source set.

## Requirements (source of truth for "done")

- **REQ-1** Staff rendering: five lines, correct ledger lines above and below the staff, including
  stacked ones.
- **REQ-2** Octave range: a slider clamped to the written alto range B♭3–F♯6 (octaves 3–6, decision D8).
- **REQ-3** Durations: whole, half, quarter, eighth, sixteenth, with correct stems and flags.
- **REQ-4** Metronome: BPM and time signature; the note advances in audio time every
  `duration × denominator` clicks; audible tick, accented downbeat.
- **REQ-5** Microphone, optional: detect the played pitch, transpose for the alto, grade
  correct / sharp / flat / wrong note with cents deviation.
- **REQ-6** Labels: Latin letters and Russian solfège.

Random selection must avoid trivial repeats while alternatives exist.

## Commands

```bash
./gradlew :app:testDebugUnitTest     # JVM tests — must pass before "done"
./gradlew :app:assembleDebug         # debug APK
./gradlew :app:assembleRelease       # R8 release; signed when keystore.properties exists
./gradlew :app:lintDebug             # lint
./gradlew :app:connectedDebugAndroidTest  # device tests: staff pixels, microphone lifecycle
```

Releasing is automated: push a `v*` tag to `main` and `.github/workflows/release.yml` runs the tests,
builds a signed APK and publishes a GitHub Release. Instrumented tests run on an emulator in a separate
reusable workflow (`.github/workflows/instrumented-tests.yml`), referenced by one block in `release.yml`.

## Git workflow

- **Commit only to the branch that is checked out.** Never move or push `main` from an agent session —
  `main` changes only through a merged pull request.
- **Never commit or push on your own initiative.** Make the change, show what changed, and wait for an
  explicit instruction ("commit", "push"). A green build is not a reason to commit.
- Push the working branch (`git push -u origin <branch>`) so the work is backed up, then open a PR.
- Tags (`v*`) are created on `main` after the merge.
- `main` is protected on GitHub: PR required, status checks required, force pushes blocked.

## Working style

- **Small vertical slices.** Land one demoable step at a time; phases live in `docs/ROADMAP.md`.
- **Ask before inventing musical behaviour.** Accidentals, key signatures, clef choice and octave
  numbering change the data model — check `docs/DECISIONS.md` first.
- **Never fake audio.** If a metronome or recording feature is not implemented, say so; the owner is a
  musician and will hear the difference immediately.
- Update `docs/DECISIONS.md` when a decision is made and the status section of `docs/ROADMAP.md` when a
  phase completes.
