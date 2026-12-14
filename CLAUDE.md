# Note Trainer — project context

Android app for **sight-reading drills of melody notes** for a saxophonist: a note appears on a
musical staff, the app clicks the beat with a metronome, the note changes every N beats, and
(optionally) the microphone checks that the played pitch is correct.

Owner is an **alto saxophonist** (Eb transposing instrument) — that fact drives half the design.

Detailed context lives in `docs/` and is imported below. Read the relevant file before touching
music math, audio timing, or rendering.

@docs/DOMAIN.md
@docs/ARCHITECTURE.md
@docs/ROADMAP.md
@docs/DECISIONS.md
@rules/kotlin-conventions.md

---

## Current state

P0–P3 of `docs/ROADMAP.md` are implemented and building; P4 is wired but only smoke-tested on an
emulator (no real horn yet):

- `music/` — pitch math, note model, durations, meters, transposition, staff geometry, note
  generator, `NoteStep` timeline. 49 JVM tests under `app/src/test/java/.../`.
- `audio/` — `MetronomeEngine` (sample-accurate `AudioTrack` clicks + note clock), `ClickSynth`,
  `AudioOutput`, `YinPitchDetector` (YIN), `MicrophoneController`.
- `training/` — `TrainingConfig`, `PracticePlan` (builds a 16 384-note timeline up front),
  `AnswerGrader` (written vs concert pitch).
- `staff/` — `StaffCanvas`: Compose Canvas staff, ledger lines, stems, flags; clef and accidentals
  are Bravura glyphs (`res/font/bravura.otf`).
- `ui/` — training screen, settings screen, `TrainingViewModel`, `AppContainer`, DataStore settings.
- **Verification lives in tests, not in the app.** There are no debug activities any more:
  `YinPitchDetectorTest` (JVM, synthetic tones incl. harmonic-rich sax-like signals),
  `StaffLedgerTest` (instrumented, renders the staff and measures ledger-line pixels),
  `MicrophoneSmokeTest` (instrumented, permission + `AudioRecord` lifecycle).
- UI copy: **English base** in `res/values/strings.xml`, **Russian** in `res/values-ru/strings.xml`.
  The launcher label follows the device language ("Note Trainer" / "Тренажёр нот"). Solfège and
  note-value names are localised in code (`NoteName.solfegeRu/En`, `NoteDuration.displayName(russian)`).
  Russian labels name octaves the Russian way (`рэ 2-й окт.`), never as a scientific number.
  The language can be switched at runtime: Settings → Language (API 33+ `LocaleManager`), and the OS
  per-app language screen is enabled by `res/xml/locales_config.xml` + `android:localeConfig`.
- Layout: portrait is a single column; landscape is two panes (staff left at full height, controls
  right), chosen by `BoxWithConstraints`. The staff scales to the active note range, and the header
  always shows that range (`C4–B5`), so a stray octave toggle is visible.

Known gaps, do not pretend otherwise: audio-focus loss handling, a background/foreground-service
metronome, tablet two-pane layout, session history, ear-training mode, and any verification of the
pitch detector against a real saxophone.

## Requirements (source of truth for "done")

- **REQ-1 Staff rendering** — 5-line staff; notes may sit on/above/below the staff and **must draw
  the correct number of ledger (auxiliary) lines**, including stacked ledger lines.
- **REQ-2 Octave range** — user picks the octave span to train with a slider clamped to the written
  alto-sax range B♭3–F♯6 (octave numbers 3–6); see D8 in `docs/DECISIONS.md`.
- **REQ-3 Note durations** — whole, half, quarter, eighth, sixteenth (1, 1/2, 1/4, 1/8, 1/16),
  each drawn with correct stem/flag/beam glyph.
- **REQ-4 Metronome** — BPM + time signature (*tact*). The displayed note advances **in audio time**,
  every `duration × denominator` clicks. Audible tick on every beat, accented downbeat.
- **REQ-5 Microphone (optional)** — detect played pitch, transpose for Eb alto sax, grade the answer
  (correct / sharp / flat / wrong note) with cents deviation.
- **REQ-6 Labels** — show Latin letters (C D E F G A B) and Russian solfège (до рэ ми фа соль ля си).

Random note selection must avoid trivial repeats (no same note twice in a row when alternatives exist).

## Toolchain — read before editing build files

| Thing | Value |
|---|---|
| Gradle | 9.9.4 (wrapper), config cache + build cache enabled |
| Gradle daemon JVM | pinned to **toolchain 25** via `gradle/gradle-daemon-jvm.properties` |
| AGP | **9.5.3** |
| Kotlin | 2.2.10, `kotlin.code.style=official` |
| Compose BOM | 2026.02.01 |
| compileSdk / targetSdk / minSdk | 37 / 37 / **28** |
| Java bytecode target | 11 (`compileOptions`) |

AGP 9 specifics in this project — preserve these patterns:

- **Kotlin support is built into AGP 9.** The project applies only `com.android.application` and
  `org.jetbrains.kotlin.plugin.compose`. **Do not add `org.jetbrains.kotlin.android`** — it will
  conflict.
- SDK level uses the new block DSL: `compileSdk { version = release(37) }`.
- Release shrinking uses the new DSL: `buildTypes.release.optimization { enable = true; packageScope = ... }`.
- R8 keep rules live in `app/src/main/keepRules/rules.keep` (not `proguard-rules.pro`).
- All dependencies go through `gradle/libs.versions.toml` — never hardcode a version in
  `app/build.gradle.kts`.

The catalog pins `core-ktx` 1.10.1 / `activity-compose` 1.8.0 / `lifecycle-runtime-ktx` 2.6.1, which
are much older than the Compose BOM. Bump them deliberately and as a separate change, not as a
side effect of a feature.

## Architecture at a glance

Single-activity Compose app (`:app` only for now), MVVM with unidirectional data flow, **manual DI**
via one `AppContainer` (no Hilt — see D1). The music/audio core must stay free of Compose and,
wherever possible, free of `android.*` so it is unit-testable on the JVM.

```
com.example.note_trainer
├── music/     pure Kotlin: pitch, notes, durations, transposition, staff geometry, generator
├── audio/     AudioTrack metronome + click synth, AudioRecord + YIN pitch detector
├── training/  session state machine, scoring, config
├── staff/     StaffLayout (pure math) + StaffCanvas (Compose)
├── settings/  DataStore-backed SettingsRepository
└── ui/        screens, ViewModels, theme
```

Hard rules:

1. `music/` imports nothing but Kotlin stdlib. It is the most-tested package.
2. **Timing never comes from `delay()`.** The metronome is a sample-counted `AudioTrack` stream; the
   UI observes beat events from it. Coroutine `delay()` drifts and will be rejected in review.
3. Compose screens are stateless: `Screen(uiState: ...UiState, onEvent: (UiEvent) -> Unit)`.
   ViewModel owns all mutable state and exposes `StateFlow`.
4. Keep the screen on while training (`WindowManager`/`KEEP_SCREEN_ON` flag) — a metronome app that
   sleeps is broken.
5. Microphone is opt-in at runtime (`RECORD_AUDIO` denied ⇒ app still fully works, ear/eye mode).
6. **Diagnostics belong in tests, not in the app.** Pitch detection is verified on synthetic signals
   (`YinPitchDetectorTest`), staff geometry on rendered pixels (`StaffLedgerTest`). Do not add debug
   screens or hidden menus to the main source set — the previous `src/debug` playground activities were
   removed at the owner's request.

## Conventions

The Kotlin rules in `rules/kotlin-conventions.md` are non-negotiable: idiomatic Kotlin only, a 250-line
target with a hard limit of 300 per file, no dead code in the code you touch, and every screen verified
in both orientations in both rotation directions. Run `rules/check-file-length.sh` before finishing a
change that touched a large file.

- Kotlin official style, 4-space indent, trailing commas, no wildcard imports.
- Compose: `Modifier` as the first optional parameter, `@Preview` for every screen, Material 3 tokens
  only (no raw hex in composables; colors belong in `ui/theme/Color.kt`).
- Public API gets explicit types; no `!!`; no `GlobalScope`.
- New user-facing text goes to **both** `res/values/strings.xml` (English base) and
  `res/values-ru/strings.xml` (Russian). Use `<plurals>` where a count is involved.
- Music identifiers use domain names (`WrittenNote`, `ConcertPitch`, `TimeSignature`), not UI names.

## Commands

```bash
./gradlew :app:testDebugUnitTest     # JVM tests (music core) — must pass before "done"
./gradlew :app:assembleDebug         # build
./gradlew :app:assembleRelease       # R8 release; signed when keystore.properties exists
./gradlew :app:lintDebug             # lint
./gradlew :app:connectedDebugAndroidTest  # device tests (mic/metronome only)
```

Releasing: `.github/workflows/release.yml` runs the JVM tests, builds a signed APK and publishes a
GitHub Release on `v*` tags. Signing material lives in `keystore.properties` + `keystore/` locally and
in repository secrets on CI — never in git. Current version: 1.0.0 (versionCode 1).

Before reporting a feature as finished: build + unit tests green, and music-math changes covered by
tests in `app/src/test/java/...`.

## Git workflow

- **Commit only to the branch that is checked out.** Never move or push `main` from an agent session —
  `main` changes only through a merged pull request.
- Push the working branch (`git push -u origin <branch>`) so the work is backed up, then open a PR.
- Tags (`v*`) are created on `main` after the merge; the release workflow signs and publishes the APK.
- `main` is protected on GitHub: PR required, status checks required, force pushes blocked.

## Working style for this repo

- **Small vertical slices.** Land "staff renders one note with ledger lines" before adding the
  metronome; land the metronome before the microphone. Phases are in `docs/ROADMAP.md`.
- **Ask before inventing musical behaviour.** Accidentals, key signatures, clef choice and octave
  numbering change the whole data model — check `docs/DECISIONS.md` first, and add a new entry there
  when a decision is made.
- **Never fake audio.** If a metronome/recording feature is not implemented, say so; the user is a
  musician and will hear the difference immediately.
- Update `docs/DECISIONS.md` when a decision is made, and `docs/ROADMAP.md` when a phase completes.
