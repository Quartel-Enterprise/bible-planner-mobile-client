# Getting started

## Prerequisites

- JDK 21 or higher
- Android Studio or IntelliJ IDEA
- Android SDK, for Android development
- Xcode (macOS only), for iOS development
- Node.js 18 or higher, for the copied-code check (`./scripts/cpd.sh`); 22.12 or higher for the React web app

## Local configuration

Three files the app needs are kept out of the repository because they carry credentials. Ask a
maintainer for them before the first build:

| File | What it carries |
|---|---|
| `local.properties` | The Android SDK path plus every secret the app reads: Supabase, RevenueCat and the donation keys. |
| `androidApp/google-services.json` | Firebase for Android — Crashlytics, Analytics and Remote Config. |
| `iosApp/iosApp/GoogleService-Info.plist` | The same, for iOS. |
| `iosApp/macosApp/GoogleService-Info.plist` | Firebase for the native Mac app (`com.quare.bibleplanner.macos`): Crashlytics, Analytics and Remote Config. Optional: without it the Mac app runs with the first two off and reads remote config from the Supabase proxy. |

The keys in `local.properties` reach the code through BuildKonfig. A missing one is a warning at
configuration time, not an error: it compiles to an empty string, and the feature that needs it
fails at runtime instead of failing the build.

### Register your debug SHA-1, or Remote Config stays silent (Android)

The Firebase Android API key is restricted to a list of package name + SHA-1 certificate fingerprint
pairs. A debug build signed with a keystore that is not on that list is rejected by Firebase
Installations, and without an installation token **Remote Config never fetches**.

Nothing crashes when that happens, which is what makes it hard to spot. Every key falls back to its
in-app default — `false` for booleans — so the app is merely, quietly wrong: the profile screen
loses the donation card and the Instagram link, and its first section reads "Pro" instead of
"Pro & Support". It reads like intended behaviour rather than a broken setup.

Two warnings in logcat right after launch confirm it:

```text
W/Firebase-Installations       "reason": "API_KEY_ANDROID_APP_BLOCKED"
W/AndroidRemoteConfigService   Failed to fetch the remote config (last fetch status: FAILURE). […]
```

To get unblocked, print your fingerprint and take the `SHA1` line of the `debug` variant:

```shell
./gradlew :androidApp:signingReport
```

Then ask a maintainer to add it, with the app's package name, to the Android restrictions of the
Firebase project's Android API key (Google Cloud console → APIs & Services → Credentials). This
needs access to the Cloud project, so you cannot do it yourself, and it takes up to five minutes to
propagate. Every developer needs their own machine's fingerprint on that list.

To verify afterwards, relaunch the app: both warnings disappear, and the config the device actually
activated lands in `files/frc_<app id>_firebase_activate.json` inside the app's private storage
(`adb shell run-as <package> ls files/`).

## Build and run the Android app

Use the run configuration in your IDE's run widget, or build it from the terminal:

- on macOS/Linux
  ```shell
  ./gradlew :androidApp:assembleDebug
  ```
- on Windows
  ```shell
  .\gradlew.bat :androidApp:assembleDebug
  ```

## Build and run the Compose web app

The Compose web app in [/webApp](../webApp) is the Compose Multiplatform UI compiled to Kotlin/Wasm.
It no longer builds the public website, which the React app below does, and leaves with the Compose UI
(see [native UI migration](architecture/native-ui-migration.md)). Run it from the terminal:

- on macOS/Linux
  ```shell
  ./gradlew :webApp:wasmJsBrowserDevelopmentRun
  ```
- on Windows
  ```shell
  .\gradlew.bat :webApp:wasmJsBrowserDevelopmentRun
  ```

Then open http://localhost:8080. Swap `Development` for `Production` (`wasmJsBrowserProductionRun`)
to run the optimized build, which loads much faster. The local database lives in the browser's
storage for that origin, and only one tab can hold it at a time: keep a single tab open, and clear
it from DevTools → Application → Storage → Clear site data to start over.

## Build and run the React web app

The React app in [/web](../web) is the web UI that replaces the Compose one screen by screen (see
[native UI migration](architecture/native-ui-migration.md#the-react-web-app)). It shows the Plans
and Books tabs for now. It imports the shared Kotlin code as a JS library, so build that first, then
install and start Vite:

```shell
./gradlew :shared:jsBrowserProductionLibraryDistribution   # or: npm run shared, from web/
cd web
npm ci
npm run dev
```

Then open the address Vite prints (http://localhost:5173). Rebuild the library after a Kotlin
change and restart `npm run dev`; `npm install` isn't needed again, since `node_modules` links to
the library's build folder. The other scripts are the checks CI runs: `npm run lint`,
`npm run typecheck`, `npm test` (Vitest) and `npm run build`.

The public website is the React app's production build. `./scripts/build_web_site.sh` builds it
into `web/dist`, with the keys from `local.properties`; the `web-site` workflow builds it
with the production keys a browser may see and uploads it as an artifact (see [CI](ci.md#react-web-app)).

## Build and run the iOS app

Use the run configuration in your IDE's run widget, or open [/iosApp](../iosApp) in Xcode and run it
from there.

## Run the macOS app

The native macOS app (see [the macOS app](architecture/native-ui-migration.md#the-macos-app)) is the
`macosApp` target of `iosApp/iosApp.xcodeproj`, on an Apple silicon Mac with macOS 15 or later. Open the
project in Xcode, pick the `macosApp` scheme and "My Mac", and run: its "Compile Kotlin Framework" phase
builds the `Shared` framework for `macosArm64` first, as the iOS target does for the simulator. Its
`GoogleService-Info.plist` (gitignored, in `iosApp/macosApp`) is optional: without it the app skips Firebase, so
crash reporting and analytics stay off, remote config comes from the Supabase proxy, and the "Upload Crashlytics
dSYMs" phase skips the upload. It signs with the team's
"Apple Development" identity and the Sign in with Apple entitlement, so running it needs an Xcode account
in that team. Without one, override `CODE_SIGN_IDENTITY` to `-` (ad hoc) and clear `CODE_SIGN_ENTITLEMENTS`
locally, without committing it: the app then runs, but signing in to it doesn't work.

An app launched from a command line build keeps running after the command returns. Build it into the
checkout (`xcodebuild -derivedDataPath iosApp/build/DerivedData`, which git ignores), then
`scripts/close-task-apps.sh` quits the ones launched from the checkout it is run in, and `--all` those of
every worktree too; `--dry-run` only lists them. A build in Xcode's default `~/Library/Developer` is not
the checkout's, so the script leaves it running.

The klibs compile on Linux too (`./gradlew :shared:compileKotlinMacosArm64`), which catches a missing
or broken macOS actual without a Mac; only the link and the Swift build need Xcode.

## Next steps

- [Architecture guide](ai_agents.md) — the conventions every module follows, and the checklist a new
  feature goes through.
- [Code quality](code-quality.md) — the ktlint setup, the copied-code check, and how to run exactly what CI runs.
- [Testing](testing/README.md) — what is tested, and how the suites are organised.
- [Performance](performance.md) — the Baseline Profile the Android app ships, and the macrobenchmarks
  that measure the critical journeys on a device.
