---
name: android-release
description: Use when setting up or changing signed release builds, version bumps, release signing secrets or a GitHub Actions workflow that publishes an Android APK.
---

# Android release setup

A signed release build and a repeatable publish path: keystore → local signing → CI secrets → tag →
GitHub Release. Everything below is generic; adapt names to the project.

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
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with: { distribution: temurin, java-version: "21" }
      - run: ./gradlew :app:testDebugUnitTest
  release:
    needs: test
    if: startsWith(github.ref, 'refs/tags/v') || github.event_name == 'workflow_dispatch'
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with: { distribution: temurin, java-version: "21" }
      - run: |
          echo "$KEYSTORE_BASE64" | tr -d '[:space:]' | base64 -d > keystore.jks
          printf 'storeFile=keystore.jks\nstorePassword=%s\nkeyAlias=%s\nkeyPassword=%s\n' \
            "$KEYSTORE_PASSWORD" "$KEY_ALIAS" "$KEYSTORE_PASSWORD" > keystore.properties
        env:
          KEYSTORE_BASE64: ${{ secrets.KEYSTORE_BASE64 }}
          KEYSTORE_PASSWORD: ${{ secrets.KEYSTORE_PASSWORD }}
          KEY_ALIAS: <alias>
      - run: ./gradlew :app:assembleRelease
      - uses: softprops/action-gh-release@v3
        with: { files: app/build/outputs/apk/release/app-release.apk }
```

Notes that save hours:

- Trim whitespace from secrets — a trailing newline makes `keytool` reject the store.
- Read the alias from the store instead of a third secret when possible
  (`keytool -list -keystore … -storepass … | awk -F, '/PrivateKeyEntry/{print $1}'`).
- `sdkmanager` is already on GitHub runners; the Android SDK is preinstalled, `android-actions/setup-android@v3`
  is not required (and has failed on recent images).
- Instrumented tests need an emulator: separate reusable workflow with KVM enabled, run on tags/manual.

## 4. Release flow

1. Bump `versionCode` (must increase monotonically) and `versionName`.
2. Merge the change to the main branch through a PR.
3. Tag on main and push: `git tag -a v1.2.3 -m "…" && git push origin v1.2.3`.
4. The workflow builds, signs and attaches the APK to the GitHub Release.

## 5. Verify the artefact, not the log

```bash
apksigner verify --print-certs app-release.apk | head -3   # same DN as your keystore
aapt2 dump badging app-release.apk | head -1               # versionCode / versionName
adb install -r app-release.apk
```

If the certificate differs from the previous release, Android will refuse the update — that means the
keystore or the password changed, not that the build is broken.
