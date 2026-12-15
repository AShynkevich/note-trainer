# Toolchain

Read this before editing `build.gradle.kts`, `gradle/libs.versions.toml`, `settings.gradle.kts` or the
wrapper. Nothing here should be changed casually: the versions below are known to work together.

## Versions

| Thing | Value |
|---|---|
| Gradle | 9.9.4 (wrapper), config cache + build cache enabled |
| Gradle daemon JVM | pinned to **toolchain 25** via `gradle/gradle-daemon-jvm.properties` (foojay resolver) |
| AGP | **9.5.3** |
| Kotlin | 2.2.10, `kotlin.code.style=official` |
| Compose BOM | 2026.02.01 |
| compileSdk / targetSdk / minSdk | 37 / 37 / **28** |
| Java bytecode target | 11 (`compileOptions`) |

The wrapper carries a `distributionSha256Sum`; when bumping Gradle, replace the URL **and** the checksum
from `https://services.gradle.org/versions/current`, otherwise the wrapper refuses to start.

## AGP 9 specifics — preserve these patterns

- **Kotlin support is built into AGP 9.** The project applies only `com.android.application` and
  `org.jetbrains.kotlin.plugin.compose`. **Do not add `org.jetbrains.kotlin.android`** — it conflicts.
- SDK level uses the block DSL: `compileSdk { version = release(37) }`.
- Release shrinking uses the new DSL:
  `buildTypes.release.optimization { enable = true; packageScope = setOf(...) }`.
- R8 keep rules live in `app/src/main/keepRules/rules.keep` (not `proguard-rules.pro`).
- Release signing is read from `keystore.properties` at the project root; the file is gitignored and
  CI writes it from secrets. Without it, `assembleRelease` still builds, just unsigned.
- All dependencies go through `gradle/libs.versions.toml` — never hardcode a version in
  `app/build.gradle.kts`.

## Version catalog notes

The catalog pins `core-ktx` 1.10.1 / `activity-compose` 1.8.0 / `lifecycle-runtime-ktx` 2.6.1, which are
much older than the Compose BOM. Bump them deliberately and as a separate change, not as a side effect
of a feature.

## Known toolchain debt

Gradle 9.9 reports `Configuration.setVisible(boolean)` as deprecated (scheduled for Gradle 11). The call
comes from AGP 9.5.3, not from this build script, so it is fixed by an AGP upgrade, not locally.
