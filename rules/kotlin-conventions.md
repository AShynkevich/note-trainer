# Kotlin conventions (portable)

Rules for any Kotlin mobile project. Copy the `rules/` folder into another repository and import this
file from its `CLAUDE.md` / `AGENTS.md`:

```
@rules/kotlin-conventions.md
```

Nothing here depends on a specific app, module or toolchain; the enforcement table at the bottom names
generic tools only. Where a rule is mechanical, prefer the machine check — text is advisory.

---

## R1 — Kotlin, not Java written with Kotlin syntax

Write what a Kotlin developer would write, not a translation of Java.

**Required**

- Properties, not getter/setter pairs. A custom `set` goes on the property, not in `setName()`.
- `val` by default; `var` only where reassignment is the point of the code.
- Nullability lives in the type system: `String?`, `?.`, `?:`, `requireNotNull` at the boundary.
  No `Optional`, no sentinels (`""`, `-1`) standing in for "absent".
- `data class` for value carriers, `value class` for single-field wrappers, `sealed interface` / `enum`
  instead of string or int constants, type-safe units instead of bare numbers with a comment.
- Top-level functions instead of `Utils`/`Helper` classes full of statics. `companion object` only for
  factories and constants that genuinely belong to the type — never as a service locator or mutable
  global state.
- Expression bodies for single-expression functions, block bodies once there is more than one step.
- `when` exhaustive over sealed hierarchies and enums; no `else` branch that silently swallows a new
  case.
- Scope functions (`let`, `run`, `apply`, `also`, `with`) only when they remove a temporary variable or
  a null check — not as decoration.
- Collections API over index loops: `map`, `filter`, `fold`, `any`, `firstOrNull`, `buildList`,
  `buildString`; `Sequence` for long chains over large collections.
- `use { }` for `Closeable`; `runCatching` only where a failure is genuinely optional.
- Extension functions when the operation belongs to the receiver's domain.
- Named arguments for boolean and `null` parameters; default parameters instead of overload chains.
- Trailing commas, no wildcard imports, imports sorted.

**Forbidden — review blocker**

- `!!`, `GlobalScope`, `Thread.sleep` in app code, `catch (e: Exception) {}`, `printStackTrace()`.
- `if (x != null) { x.foo() } else { null }` — that is `x?.foo()`.
- Getters that only return a field; setters that only assign it.
- Java-style enum helpers `getValue()` / `fromValue()`; use `entries` and `valueOf`.
- Stringly-typed APIs where an enum, `value class` or sealed type exists.
- Comments that restate the code; missing comments where the "why" is non-obvious.

**Verify:** read the diff; `rules/check-kotlin-rules.sh` covers the mechanical part (wildcard imports,
`!!`, `GlobalScope`, `printStackTrace`, `System.out`, `Thread.sleep` in app code); detekt's `style` and
`potential-bugs` rule sets cover the rest.

---

## R2 — File budget: target 250 lines, hard limit 300

- 250 physical lines is the target for a `.kt` file (`wc -l`, generated code excluded).
- **Above 300 is a hard limit**: split the file before adding anything else to it.
- Split by responsibility, never by "Part1/Part2" or by line count alone. A 300-line file usually
  hides two or three concerns: screen layout vs. section composables, state machine vs. state holder,
  platform glue vs. domain logic.
- A file that crosses ~220 while you are editing it should be split in the same change, not "later".
- Enforced by `rules/check-kotlin-rules.sh` (warn > 250, fail > 300) in CI, and — in Claude Code — by
  the `PostToolUse` hook in `.claude/settings.json`, which checks the edited file right after a write and
  exits with code 2 so the error goes straight back to the agent.

---

## R3 — No dead code in the code you touch

Scope: the code you just wrote, changed, or were explicitly asked to analyse. Do not sweep unrelated
files — that turns a small change into an unreviewable one.

- Delete unused private/internal declarations, parameters, properties, imports, resources (strings,
  drawables) and Gradle dependencies you stopped using.
- Delete commented-out code. A `TODO` must name the reason or the owner, otherwise it is dead weight.
- If a symbol is used only by tests, keep it `internal` and say so, rather than making it public.
- Prefer deleting to `@Suppress("unused")`; when suppression is unavoidable, add the reason.

**Verify:** unused imports are mechanical (`rules/check-kotlin-rules.sh`); unused declarations need
`detekt UnusedPrivateMember/UnusedPrivateProperty/UnusedParameter`; resources need Android lint
`UnusedResources`.

---

## R4 — Every mobile screen works in both orientations

A screen is not done when it looks right in the orientation it was written in.

**Build for adaptivity**

- Lay out from constraints (`BoxWithConstraints`, window size classes, `weight`), not from an assumed
  orientation.
- Reflow or scroll when height is short; the primary action must never be clipped.
- Respect insets in both orientations: status bar, navigation bar, display cut-out, IME.
- Preserve state across rotation: `rememberSaveable`, ViewModel, no data reload on configuration change.

**Test both directions, not one**

1. Start in portrait → rotate to landscape → verify → rotate back to portrait.
2. Start in landscape → rotate to portrait → verify → rotate back to landscape.

A layout that survives only one direction is half-tested; the reverse direction is where fixed-size
containers and missing `weight` usually break.

**Verify with**

- Instrumented: `UiDevice.setOrientationLeft()` / `setOrientationNatural()`, or a manual run with
  `adb shell settings put system user_rotation 1` (remember to restore `accelerometer_rotation 1`).
- Robolectric/JVM screenshot tests with qualifiers: `@Config(qualifiers = "w411dp-h891dp")` for
  portrait and `"w891dp-h411dp"` for landscape.
- Check: nothing clipped, primary action reachable, insets respected, scroll position and input kept,
  no crash or blank frame during rotation.

---

## Enforcement

| Rule | Text | Machine |
|---|---|---|
| R1 | this file + review | `rules/check-kotlin-rules.sh` (mechanical subset); detekt `style`/`potential-bugs`; Android lint |
| R2 | this file | `rules/check-kotlin-rules.sh` (CI) and the `PostToolUse` hook in `.claude/settings.json` |
| R3 | this file + review | `rules/check-kotlin-rules.sh` (unused imports); detekt `UnusedPrivateMember`/`Property`/`Parameter`; lint `UnusedResources` |
| R4 | this file | orientation-qualified screenshot tests; instrumented rotation test |

Text rules are advisory; anything a tool can check should be checked by the tool, in CI, on the merge
path.
