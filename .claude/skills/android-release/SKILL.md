---
name: android-release
description: Use when setting up or changing signed release builds, version bumps, release signing secrets or a GitHub Actions workflow that publishes an Android APK.
---

# Android release setup

A signed release build and a repeatable publish path: keystore → local signing → CI secrets → tag →
GitHub Release. Everything below is generic; adapt names to the project.

**The APK file name is part of the release.** Never publish `app-release.apk`: rename the artefact to
`<project>-<version>.apk` — the kebab-case project (repository) name plus the version from the tag
without `v`, for example `note-trainer-1.2.3.apk`. Rename it in a `Collect APK` step before upload; the
GitHub Release asset, the workflow artifact and the verification commands all use that name. A release
whose asset is still called `app-release.apk` is not done.

## When to use

- The project only builds `assembleDebug` and needs a real release.
- A release build must run in CI (GitHub Actions) without committing the key.
- Version bump / new tag / "why is the APK unsigned" questions.

## 1. Create the keystore once, keep it forever

```bash
mkdir -p keystore
keytool -genkeypair -v \
  -keystore keystore/release.jks \
  -alias <alias> -keyalg RSA -keysize 4096 -validity 10000 \
  -storepass "<password>" -keypass "<password>" \
  -dname "CN=<App>, O=<Owner>, C=<Country>"
```

- Losing this file means you can never update an installed app again (users must uninstall first).
- Back it up outside the repository. Never commit `*.jks`.
- Keep the password next to the backup, not in the repository.

## 2. Wire signing through a file, not through the build script

`.gitignore`:

```
keystore.properties
keystore/
```

`keystore.properties` (project root):

```
storeFile=keystore/release.jks
storePassword=...
keyAlias=<alias>
keyPassword=...
```

`app/build.gradle.kts`:

```kotlin
val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) FileInputStream(keystorePropertiesFile).use { load(it) }
}

android {
    signingConfigs {
        if (keystorePropertiesFile.exists()) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }
    buildTypes {
        release {
            if (keystorePropertiesFile.exists()) signingConfig = signingConfigs.getByName("release")
        }
    }
}
```

Without the file the release build still works, just unsigned — which is exactly what CI needs to
regenerate from secrets.

## 3. CI: two secrets, one tag

Repository secrets:

| Secret | Value |
|---|---|
| `KEYSTORE_BASE64` | `base64 -i keystore/release.jks | tr -d '\n'` |
| `KEYSTORE_PASSWORD` | store password |

Workflow outline (`.github/workflows/release.yml`):

```yaml
on:
  push: { tags: ["v*"] }
  workflow_dispatch:
permissions: { contents: write }
jobs:
  test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v7
      - uses: actions/setup-java@v6
        with: { distribution: temurin, java-version: "21" }
      - uses: gradle/actions/setup-gradle@v6
      - run: ./gradlew :app:testDebugUnitTest
  release:
    needs: test
    if: startsWith(github.ref, 'refs/tags/v') || github.event_name == 'workflow_dispatch'
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v7
      - uses: actions/setup-java@v6
        with: { distribution: temurin, java-version: "21" }
      - uses: gradle/actions/setup-gradle@v6
      - run: |
          echo "$KEYSTORE_BASE64" | tr -d '[:space:]' | base64 -d > keystore.jks
          printf 'storeFile=keystore.jks\nstorePassword=%s\nkeyAlias=%s\nkeyPassword=%s\n' \
            "$KEYSTORE_PASSWORD" "$KEY_ALIAS" "$KEYSTORE_PASSWORD" > keystore.properties
        env:
          KEYSTORE_BASE64: ${{ secrets.KEYSTORE_BASE64 }}
          KEYSTORE_PASSWORD: ${{ secrets.KEYSTORE_PASSWORD }}
          KEY_ALIAS: <alias>
      - run: ./gradlew :app:assembleRelease
      - name: Collect APK
        run: |
          version="${GITHUB_REF_NAME#v}"
          if [ -z "$version" ] || [ "$version" = "main" ]; then version="dev"; fi
          mkdir -p out
          cp app/build/outputs/apk/release/app-release.apk "out/<project>-${version}.apk"
          ls -lh out
      - uses: softprops/action-gh-release@v3
        with:
          files: out/<project>-*.apk
          generate_release_notes: true
      - uses: actions/upload-artifact@v7
        with:
          name: <project>-apk
          path: out/<project>-*.apk
          retention-days: 30
```

Notes that save hours:

- Trim whitespace from secrets — a trailing newline makes `keytool` reject the store.
- Read the alias from the store instead of a third secret when possible
  (`keytool -list -keystore … -storepass … | awk -F, '/PrivateKeyEntry/{print $1}'`).
- `sdkmanager` is already on GitHub runners; the Android SDK is preinstalled, `android-actions/setup-android@v3`
  is not required (and has failed on recent images).
- Instrumented tests need an emulator: separate reusable workflow with KVM enabled, run on tags/manual.
- Gradle always writes `app-release.apk`; the project-specific name exists only in the `out/` copy, so
  upload and attach `out/<project>-*.apk`, never the Gradle output.
- Keep every action on a Node 24 runtime — see the next section; a run with deprecation annotations is
  not finished.

### Keep actions on a current Node runtime

GitHub annotates every run that uses an action targeting a deprecated runtime, for example:

> Node.js 20 is deprecated. The following actions target Node.js 20 but are being forced to run on
> Node.js 24: actions/checkout@v4, actions/setup-java@v4, gradle/actions/setup-gradle@v4.
>
> setup-java v4 is deprecated and will no longer receive updates. Please migrate to actions/setup-java@v5.

Rule: every `uses:` line points to a major whose `action.yml` declares `runs.using: node24` (or
`composite`, provided its sub-actions are current). Known-good majors as of December 2026:

| Action | Use | Deprecated (Node 20) |
|---|---|---|
| `actions/checkout` | `v7` | `v4` |
| `actions/setup-java` | `v6` | `v4` (also flagged) |
| `actions/upload-artifact` | `v7` | `v4` |
| `gradle/actions/setup-gradle` | `v6` | `v4` |
| `softprops/action-gh-release` | `v3` | `v2` |
| `ReactiveCircus/android-emulator-runner` | `v2` (latest 2.38+) | — |

Check before pinning — latest tag, then the runtime it declares:

```bash
curl -s https://api.github.com/repos/<owner>/<repo>/releases/latest | grep tag_name
curl -s https://raw.githubusercontent.com/<owner>/<repo>/<tag>/action.yml | grep 'using:'
```

Find the warnings and prove the run is clean:

- In the UI: the run page → **Annotations** lists them per job.
- Via the API (public repositories): each job's check run exposes its annotations, and an empty list
  means no warnings:

```bash
curl -s "https://api.github.com/repos/<owner>/<repo>/actions/runs/<run-id>/jobs" \
  | python3 -c 'import json,sys; [print(j["name"], j["check_run_url"]) for j in json.load(sys.stdin)["jobs"]]'
curl -s "https://api.github.com/repos/<owner>/<repo>/check-runs/<check-run-id>/annotations"   # expect []
```

Bump all actions in one change, re-run the workflow and confirm zero annotations. Do not leave the
warnings in place: a deprecated major receives no security updates.

## 4. Release flow

Merging, tagging and pushing belong to the owner (or happen only on an explicit instruction) — see
`rules/agent-workflow.md`. The agent prepares the version bump and prints the commands; it does not
merge, tag or push on its own.

1. Bump `versionCode` (must increase monotonically) and `versionName`.
2. The owner merges the change to the main branch through a PR.
3. The owner tags on main and pushes: `git tag -a v1.2.3 -m "…" && git push origin v1.2.3`.
4. The workflow builds, signs, renames the APK to `<project>-<version>.apk` and attaches it to the
   GitHub Release.

## 5. Verify the artefact, not the log

```bash
APK=<project>-<version>.apk                                 # the release asset, e.g. note-trainer-1.2.3.apk
apksigner verify --print-certs "$APK" | head -3            # same DN as your keystore
aapt2 dump badging "$APK" | head -1                        # versionCode / versionName
adb install -r "$APK"
```

If the certificate differs from the previous release, Android will refuse the update — that means the
keystore or the password changed, not that the build is broken.

## Checklist

- [ ] The release asset is named `<project>-<version>.apk`, not `app-release.apk`.
- [ ] `apksigner` reports the expected certificate and `aapt2` the expected `versionName`.
- [ ] The APK installs over the previous release.
- [ ] The latest workflow run has no Node runtime / action deprecation annotations.
