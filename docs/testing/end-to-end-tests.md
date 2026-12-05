# End-to-end flows

The end-to-end flows drive the whole app from launch, the way a user would: the real navigation,
ViewModels, use cases, Room and DataStore, with only the outside world replaced. They are Compose UI
tests too, written with `runComposeUiTest` (JetBrains has no separate end-to-end tool for Compose
Multiplatform). The flows on the shared root live in
`shared/src/commonTest/kotlin/com/quare/bibleplanner/e2e` and run on the JVM; Android draws its
native root, so its copies of them live in `:androidApp` (see
[On the native Android root](#on-the-native-android-root)).

The harness they run on (`E2eApp`, `e2eKoinModule`, `FakeSupabaseServer`, the helpers in
`E2eInteractions.kt`) is in the test-only module `:shared:testing`, so the Android app's device tests
drive the native root with it too (see [On the native Android root](#on-the-native-android-root)).
Each target hands `E2eApp` its `E2ePlatform`: the JVM, iOS and macOS ones sit in `:shared`'s test
source sets, and the Android one, `AndroidE2ePlatform`, is in `:shared:testing`'s `androidMain`. It
starts the graph `MainApplication` starts, from `:shared`'s `androidPlatformModules`, plus the
modules it is handed: `:androidApp`'s flows hand it `androidAppModule`, so `MainActivity` draws the
native root.

| Flow | Test |
| --- | --- |
| Plan → day → reading: read the first day's chapters, then see the day complete and the plan progress move | `PlanReadingFlowUiTest` |
| Books → chapter: open a book, read a chapter, see it counted in the book's progress | `BookChapterFlowUiTest` |
| Verse note: save a note on a verse, reopen the chapter, see it again; the free-notes limit offers Pro | `VerseNoteFlowUiTest` |
| Preferences: the theme darkens the screen, the language translates it, a Bible version is downloaded and shown | `PreferencesFlowUiTest` |
| Annotations: marked verses show up under Profile → Annotations, opening one lands the reader on that verse, the search narrows the list and removing an item updates the Profile summary | `AnnotationsFlowUiTest` |

Each flow runs in portrait and in a wide window: 400×720 and 1000×720 dp on the JVM, the phone in
portrait and in landscape on Android. The wide window is past the 700 dp at which the app switches to
its two-pane layouts.

## What is real and what is fake

`E2eApp` starts Koin with `initializeKoin`, the app's own entry point, plus `e2eKoinModule`, which
overrides what reaches outside the process:

| Real | Fake |
| --- | --- |
| Room, in memory, a new database per test | the Supabase client: a `MockEngine` (`FakeSupabaseServer`) that serves two Bible versions from Storage and answers every other call as it would a signed-out user |
| DataStore, on a file in a new temporary directory per test | billing: a free user, no store (`Purchases` is an expect class, so the domain interfaces are faked) |
| the bundled books and reading plans | remote config (every key at its default), analytics and crash reporting (no-ops) |
| every use case, repository and ViewModel, and the Bible download pipeline | the clock, fixed on 2 March 2026, so the plan starts that day and day 1 is today |
| | connectivity (always online) and the download notifier (silent) |

The Bible text is not bundled: the app downloads it from Supabase Storage. `FakeSupabaseServer`
serves every chapter of two English versions, `WEB` and `KJV`, with verses that read like
`WEB Gn 1:3`, so a test can tell which version and chapter is on screen.

Before the app is shown, `E2eApp` does what a first launch does: it seeds the books, lists the Bible
versions, sets the language to English and downloads `WEB`. A test adds its own state in the
`arrange` block of `launch`, through the app's use cases, such as the day notes that put a free user
at the notes limit.

## A clean state for every flow

Each test gets a new Koin graph, a new in-memory database and a new DataStore file, and `stop()`
clears the ViewModels, cancels the app's own scopes and stops Koin. The database is left open on
purpose: a ViewModel that is still being cancelled may be halfway through a query, and closing the
database under it fails the next test with an uncaught exception.

What outlives a test is put back by the platform:

- **JVM**: the app applies its language with `Locale.setDefault`, so every test starts in
  English and restores the machine's locale at the end.
- **Android**: the flows launch the app's own `MainActivity`, because only that activity reads the language back
  after a change recreates it. It reads it from `app_prefs`, which the test sets to English and
  clears at the end.

That is why no test orchestrator with `clearPackageData` is needed: nothing a flow writes is left on
disk for the next one.

## Writing a flow

- Name the class `*FlowUiTest`. The `UiTest` suffix is what keeps it off the Android host and what
  `-PuiTests` selects, like any other [Compose UI test](compose-ui-tests.md).
- Given / When / Then as usual. The **Given** calls `prepareScenario`, which launches the app.
- The app reads Room and DataStore off the main thread, which `waitForIdle` doesn't wait for. Find
  every node through the helpers in `E2eInteractions.kt` (`:shared:testing`): `awaitText`, `awaitNode`, `clickText`,
  `clickDescription` and `click` wait for the node, and the click helpers scroll it into view first,
  since a phone in landscape leaves most lists below the fold. A lazy list doesn't even compose the
  items below the fold, so when a node is still missing after the screen has had 2 seconds to settle,
  every helper looks for it in the lazy lists on screen. With a dialog open, only the dialog's lists
  are scrolled: scrolling the screen behind it would hide the bottom bar. A bar that hides while the
  content scrolls down, like the read screen's top bar, keeps its nodes with no size. Before clicking
  a node outside a list that isn't displayed, the click helpers swipe the lists of its own screen
  down to bring the bar back, as the user would, but never inside a sheet or a dialog, which a swipe
  down can dismiss. A node that still has no size fails the flow right there instead of taking a
  click that lands nowhere. When a node doesn't show up, the error lists every text on screen.
  To check where a screen opened, such as the verse the reader lands on, use `awaitDisplayed`: it
  waits for the node on screen and never scrolls to it.
- Assert what the user sees. A matcher that waits for a state (`isOn()`, a text that only appears
  afterwards) is better than asserting right after a click.
- The screens' strings live in each feature module's `Res`, which is internal, so the flows use the
  English text. The app is always in English when a flow starts.
- Colours are checked through the screen's average luminance (`awaitLightScreen`,
  `awaitDarkScreen`), which holds on any screen and in both windows.

## On the native Android root

The Android app draws its native screens (see
[the native UI migration](../architecture/native-ui-migration.md)), so its flows run in `:androidApp`'s
`src/androidTest`, on the same harness, with the `androidAppModule` `MainApplication` binds: `MainActivity`
then draws the native root. `E2eTestRunner` starts the app with `E2eTestApplication`, which starts no
Koin, since `E2eApp` starts a graph per flow. The native screens' layout differs from the shared ones
(the day lists a chapter as one "Genesis 1" headline, for instance), so each flow there is a copy
of `:shared`'s, `Native*FlowUiTest`, with its own matchers: `NativePlanReadingFlowUiTest`,
`NativeBookChapterFlowUiTest`, `NativeVerseNoteFlowUiTest`, `NativePreferencesFlowUiTest` and
`NativeAnnotationsFlowUiTest`. `:shared`'s own flows no longer run on Android, only on the JVM.

`NativeReaderMoreOptionsFlowUiTest` exists only there, for the reader's "More options" menu, which only the
native reader has: the reading ruler shortcut turns the ruler on and off, and Annotations opens its screen.
`NativeBookUnmarkAllFlowUiTest` covers the question the native book screen asks before unmarking a finished
book: cancelling keeps every chapter read, confirming unmarks them all.

The test names are backticked sentences, which D8 dexes only from API 30 on, so a build that asks
for one of `:androidApp`'s `*AndroidTest` tasks raises its minSdk to the catalog's `android-deviceTestMinSdk` (30), as build-logic does for the
shared modules' device tests. Another module's task, such as the benchmarks', leaves it alone.

```bash
./gradlew :androidApp:connectedDebugAndroidTest
```

Run them with `connectedDebugAndroidTest`, not `connectedCheck`: only a task whose name ends in
`AndroidTest` raises the minSdk, so `connectedCheck` dexes the test names at the app's own minSdk and
D8 rejects them, as for the shared modules' device tests.

## Running them

```bash
./gradlew :shared:jvmTest -PuiTests=only
```

The Android flows run with `connectedDebugAndroidTest`, as above. On a task emulator, build them with
`:androidApp:assembleDebugAndroidTest`, install both `androidApp/build/outputs/apk/debug/androidApp-debug.apk`
and `androidApp/build/outputs/apk/androidTest/debug/androidApp-debug-androidTest.apk`, and run
`com.quare.bibleplanner.test/com.quare.bibleplanner.e2e.E2eTestRunner`, as
[task-emulator.md](../../.claude/skills/task-emulator.md) describes.

`scripts/ui_test_shard.sh` adds `:shared` to the `desktop` job of `ui-tests`, and gives
`:androidApp`'s flows shard 0 of the `android` job to themselves: they are by far the longest module
on the device (see [CI](../ci.md#ui-tests)). `:shared` has no `src/androidDeviceTest`, so no device
job runs its flows, and the build filters them out of `iosSimulatorArm64Test`: they were written
while the iOS tabs were a native `UITabBar`, outside the Compose semantics tree, and turning them on
for the simulator is its own change. They still compile for iOS and the Android host, so those test
source sets have their own `E2ePlatform`.
