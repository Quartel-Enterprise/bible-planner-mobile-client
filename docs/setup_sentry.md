# Sentry Setup Guide (Desktop and macOS Crash Reporting)

The desktop (JVM) target reports crashes to [Sentry](https://sentry.io) instead of Firebase Crashlytics,
because Crashlytics has no JVM SDK and no public ingestion API — it only ships SDKs for Android, Apple,
Flutter, Unity and C++, and its REST API is read-only (`list`/`batchGet`).

Android and iOS keep using Crashlytics. The desktop app and the native Mac app share one `CrashReporter`,
`SentryCrashReporter` (`commonMain`), over a `SentryClient` per platform: `JvmSentryClient` (the Java SDK, `jvmMain`)
and `MacosSentryClient` (sentry-kotlin-multiplatform, `macosMain`). Both use the same `SENTRY_DSN`; the Mac's
events carry the release `com.quare.bibleplanner.macos@<version>`, so they can be told apart from the JVM app's.

## 1. Create a Sentry project

1. Log in to [Sentry](https://sentry.io) (the free tier covers 5k errors/month).
2. Create a new project and pick **Java** as the platform.
3. Copy the **DSN** — it looks like `https://<publicKey>@<org>.ingest.sentry.io/<projectId>`.

## 2. Configure local.properties

`local.properties` holds sensitive configuration and is not checked into version control.

1. Open `local.properties` in the root of the project.
2. Add the following line:

```properties
SENTRY_DSN=your_dsn_here
```

3. Save the file.

Leaving the key out (or blank) is supported: crash reporting is simply disabled and the build prints
`⚠️ SENTRY_DSN not found in local.properties. Desktop and macOS crash reporting will be disabled.`

## 3. Sync Project

After updating `local.properties`, sync Gradle to regenerate `CrashlyticsBuildKonfig`.

- **Android Studio / IntelliJ**: Click "Sync Project with Gradle Files" (Elephant icon).
- **Command Line**: Run `./gradlew clean build`.

## 4. Configure CI

`SENTRY_DSN` is its **own** secret on the `Production` environment, alongside the other build secrets — it
does not live inside the `LOCAL_PROPERTIES` blob. The `desktop-build` job of the release workflow appends
it to `local.properties` right after writing that blob. Only that job needs it: the generated
`CrashlyticsBuildKonfig` lives in `commonMain`, so handing the DSN to the Android and iOS jobs would bake
it into the AAB and the IPA, where nothing reads it.

```bash
gh secret set SENTRY_DSN --env Production --repo Quartel-Enterprise/bible-planner-mobile-client
```

Keeping it separate is what makes rotation cheap. GitHub secrets are write-only — the current value cannot
be read back — so folding the DSN into `LOCAL_PROPERTIES` would mean reconstructing every key in that blob
from scratch on every change, with no way to diff against what is already there.

If the secret is unset, the workflow appends a blank value, which disables reporting instead of failing the
build.

The Mac app has no release job yet. Its `CrashlyticsBuildKonfig` comes from the `local.properties` of the
checkout that runs the Xcode build (the macosApp target's "Compile Kotlin Framework" phase), so a Mac build
reports only when `SENTRY_DSN` is in that file. A Mac release job will need to append the secret the way
`desktop-build` does.

### Mac symbols (dSYMs)

The macosApp target's "Upload Sentry dSYMs" build phase uploads the Release build's dSYMs, which also hold
the Kotlin code (the Shared framework is static), so Mac stack traces are symbolicated. It runs only in the
Release configuration, and only when `sentry-cli` is installed and `SENTRY_AUTH_TOKEN`, `SENTRY_ORG` and
`SENTRY_PROJECT` are set; otherwise it prints a note and skips, so Debug, CI and local builds never need a
token.

## Debug vs production

Collection is enabled only when the app runs from a packaged distribution. `Main.kt` treats the presence
of the `jpackage.app-path` system property as the signal: the jpackage launcher inside the
`.dmg`/`.msi`/`.deb` sets it to its own executable path, and nothing else does.

So the packaged app (and `runDistributable`, which launches it) reports, while **every** development entry
point stays silent — `./gradlew run`, `hotRun`, the IDE's Run button, and test tasks alike. Keying off the
artifact rather than off specific Gradle tasks is what makes the IDE case work: a run started from the IDE
never goes through the Gradle `run` task, so a task-based flag would have left it reporting to production.

This property is not mentioned in the jpackage documentation, so it was verified empirically against a real
`createDistributable` build: the packaged launcher reports the path, `./gradlew run` reports `null`.

The Mac app follows its Kotlin build type instead (`Platform.isDebugBinary`, handed to
`initializeInProcessKoin`): the Xcode Debug configuration builds a debug framework and stays silent; Release
reports.

## What gets reported

- Uncaught exceptions, via Sentry's default `UncaughtExceptionHandler` integration (`handled: false`).
- Every `Logger.e(throwable)` call site, via the existing kermit `CrashReporterLogWriter` bridge — the same
  mechanism that feeds non-fatals to Crashlytics on mobile.
- Events are tagged with `release = com.quare.bibleplanner@<versionName>`, which drives Sentry's release
  health and crash-free metrics. The Mac app's are tagged `com.quare.bibleplanner.macos@<versionName>`.

On the JVM, `isAttachServerName` is disabled so the user's machine hostname is never sent.

On the Mac (`MacosSentryClient`):

- Unhandled Kotlin exceptions, through the hook `Sentry.init` installs, and crashes Sentry Cocoa catches
  (signals, Mach exceptions). `NSApplicationCrashOnExceptions` in the macosApp's `Info.plist` makes an
  uncaught `NSException` crash the app, and so reach Sentry, where AppKit would otherwise log it and carry on.
- `Logger.e(throwable)` call sites, as on the JVM, and a failure of the one-time desktop data import
  (`importDesktopAppDataOnce` runs before Sentry starts, so `initializeKoinForMacos` reports it after).
- A `beforeSend` clears `serverName`, matching the JVM's hostname opt-out. Sentry Cocoa 9.35.0 doesn't put
  the computer's name in its device context, and `sendDefaultPii` stays off.
- App Hang tracking is off, so main-thread stalls don't send "App Hanging" events to the project the JVM app
  shares.

The macOS test executables link the Sentry Cocoa framework Xcode resolved into DerivedData
(`linkSentryCocoaIntoTests` in build-logic), so build the macosApp scheme once before running macOS tests.

## Switching backends

Sentry's SDK protocol is also spoken by [GlitchTip](https://glitchtip.com/), an open-source,
Sentry-API-compatible backend. Moving to it (self-hosted or their cloud) only requires pointing
`SENTRY_DSN` at the other server — no code changes.

## Troubleshooting

- **Nothing arrives in Sentry**: confirm the DSN is set, that you are not running via `run`/`hotRun`, and
  re-sync Gradle so `CrashlyticsBuildKonfig` picks the value up.
- **Verifying without a Sentry account**: a DSN is just `http://<anyKey>@<host>:<port>/<projectId>`, so you
  can point it at a local HTTP server and inspect the posted envelopes.
