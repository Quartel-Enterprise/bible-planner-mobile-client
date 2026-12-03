# Store listing screenshots

The screenshots on the Google Play and App Store listings are **generated, not captured**. Each
one renders a real screen of the app from hand-written sample data, inside a device frame drawn by
the [store-screenshots](https://github.com/lucianosantosdev/store-screenshots) library, with a title
and description in the listing's three locales (`en-US`, `pt-BR`, `es`). None of the listing images
is versioned: every one is rebuilt from source, locally or in CI. The same generators also produce
the [README's grid](#the-readme-grid), which *is* committed.

The two stores are rendered differently, because the app is not drawn the same way on each:

- **Google Play** — the screen renders under Robolectric, inside the frame. Any machine can do it.
  The Android app draws its native screens (`android/*`, see
  [the native UI migration](architecture/native-ui-migration.md)), so every Play shot renders its
  native screen, in the unit tests of its `:android:feature:*` module
  (see [Play shots of a native screen](#play-shots-of-a-native-screen)), and so does the README grid.
  The shared Compose screens only feed the App Store captures.
- **App Store** — the screen renders on the **iOS simulator** first, so it shows what iOS really
  draws: SF Symbols instead of Material icons, the San Francisco font, and the iPad's own wide
  layout. Robolectric then puts that PNG into the iPhone or iPad frame, with the
  same banner. Robolectric can't do the first half itself: it runs the app's Android code, and SF
  Symbols only exist in UIKit. So the App Store shots **need a Mac with Xcode**.

The listings' words are versioned instead of generated — see
[Store listing metadata](store-listing-metadata.md).

## Regenerating locally

```bash
./gradlew collectPlayStoreScreenshots   # Play only, any machine
./gradlew collectAppStoreScreenshots    # App Store only, needs a Mac with Xcode
./gradlew collectStoreScreenshots       # both
```

Each one runs the generators its store needs (the six shared modules for the App Store; the native
modules for Play), **deletes its platform's folder in `store_listings/` and rewrites it**, so a renamed or removed screen cannot leave a stale image behind. The folder is git-ignored;
regenerate as often as you like. The App Store run also builds the iOS test binaries, so its first
run on a machine takes a while. The layout is made for eyeballing:

```
store_listings/<store>/<language>/<device>/<screen>.png

android/{en,pt_br,es}/{phone,tablet_7,tablet_10}
ios/{en,pt_br,es}/{iphone_6_5,iphone_6_7,ipad_11,ipad_13}
```

Two variations:

- **One screen changed** and you want a fast look — run that module's Play generator alone, e.g.
  `./gradlew :android:feature:read:testDebugUnitTest`. It writes the Play shots to
  `build/outputs/store-screenshots/android_read/`. The shared module's `testAndroidHostTest`, on its
  own, renders nothing, since it leaves the iPhone and iPad classes out (see
  [below](#how-the-app-store-half-works)). Mind that every generator first wipes the whole
  `build/outputs/store-screenshots/` directory, so a `collect*` straight after only collects that
  one module — for the full `store_listings/`, run one of the commands above.
- **See exactly what fastlane uploads** — `./gradlew stagePlayStoreScreenshots` writes the Play
  layout to `fastlane/metadata/android/` (with `es` fanned out to `es-419`/`es-ES`/`es-US`), and
  `./gradlew stageAppStoreScreenshots` writes the App Store one to `fastlane/screenshots/` (flat per
  locale with a device suffix, since `deliver` infers the device from the image size). These are
  what the fastlane lanes run.

The generators build the app for real, so they need the same local files a debug build does:
`local.properties` and `androidApp/google-services.json`.

## How the App Store half works

Each screen has three pieces, and the App Store shots go through all of them:

```
feature/<module>/src/
    commonTest/.../fixture/<Screen>ScreenshotContent.kt   # the screen with its sample data, shared
    iosTest/.../screenshots/<Screen>AppleScreenshotCaptures.kt   # renders it on the iOS simulator
    androidHostTest/.../screenshots/<Screen>Screenshots.kt       # frames it
```

1. **The capture.** `<Screen>AppleScreenshotCaptures` calls `captureAppleScreenshots` from
   `:ui:testing`, which renders the shared content once per slot (`AppleScreenshotSlot`: the 6.5"
   and 6.7" iPhones, the 13" iPad) and per locale, at the slot's logical size and density, and
   writes a PNG to `build/outputs/apple-screenshot-captures/<module>/`. The locale is switched
   through `AppleLanguages`, the same way the app's language setting does it on iOS. A shot that
   needs a click first, like a tab of the study, does it in `beforeCapture`.
2. **The frame.** The iPhone and iPad classes of `<Screen>Screenshots` take an `appleSlot` and draw
   `AppleScreenshotImage`, the captured PNG. The iPad 11" class
   uses the 13" capture: the screen inside the frame is the same size, only the canvas is taller.
   The Apple classes use `edgeToEdge = true`: the capture fills the whole screen and leaves the
   status bar's height free at the top itself, so the frame's clock and icons sit on the app's
   background, as on a real device. That is why the light plan shot asks for dark status bar
   content.
3. **The wiring.** `configureAppleStoreScreenshots(screenshotsName = …)` from `build-logic`, called
   at the end of each module's `build.gradle.kts`, adds the `iosSimulatorArm64AppleScreenshotsTest`
   task, which runs only the `*AppleScreenshotCaptures` classes; the regular `iosSimulatorArm64Test`
   (and so the iOS job of `ui-tests`) leaves them out. It then decides from the tasks the build was
   asked for: a build that runs an `*AppStoreScreenshots` task or `collectStoreScreenshots` makes
   `testAndroidHostTest` depend on the captures and run the iPhone and iPad classes. Any other build
   leaves those classes out, so the Play listing, the README and a module's host tests never need
   a simulator.

Things that bite, on the iOS side:

- **The capture sizes live in `AppleScreenshotSlot`.** They must match the frame's screen in the
  store-screenshots library, or the PNG is stretched to fit it. Check them after a library upgrade.

## SwiftUI captures

The iOS app draws SwiftUI screens now, which the Compose captures above don't show. So the App Store shots of the
screens in `scripts/store-screenshots/screens.tsv` are captured from the app itself, the way Blitz Split captures
its own: a UI test launches a Debug build seeded with sample data and photographs the simulator's screen. So far
that covers the plan (01 and 06), the day (03) and Books (05). The reader, the study and the chat keep their Compose
captures until their seeds exist.

```bash
./scripts/store-screenshots/capture-ios.sh                                        # every slot and language, needs a Mac
STORE_SCREENSHOTS_SLOTS=iphone67 STORE_SCREENSHOTS_LOCALES=pt-BR ./scripts/store-screenshots/capture-ios.sh
./gradlew collectAppStoreScreenshots -Pbibleplanner.swiftUiCaptures=true          # frame them
```

1. **The launch.** `StoreScreenshotsUITests` (the `iosAppStoreScreenshots` UI test target) launches the app once
   per language of `locales.tsv` and screen of `screens.tsv`, with `-StoreScreenshotsLanguage <tag>
   -StoreScreenshotsTheme dark|light -StoreScreenshotsScreen <code>`, plus `-AppleLanguages` and `-AppleLocale`.
   For a screen on the Books tab it taps the tab, waits for the screen to settle, and writes the whole screen to
   `build/outputs/swiftui-screenshot-captures/<module>/<slot>/<locale>/<fileName>.png`. The app hides its status
   bar for these launches, because the frame draws its own. On the iPad it then adds the status bar's 24 points
   back to the top of the safe area, since hiding the bar takes them out.
2. **The seed.** In a Debug build, `iOSApp` reads those arguments (`StoreScreenshotsRun`) and calls the shared
   `StoreScreenshots` around Koin's start:
   - **A fresh start.** `prepare` makes a fresh folder, and Koin then starts on a Room database and a DataStore of
     their own in it. The Supabase session is kept in memory, so every launch is signed out and a simulator signed
     in to a real account never syncs the seed. Analytics are silent, Firebase's included, and the ads consent form
     is never asked for. The developer's own data on the simulator is left alone.
   - **The sample reading.** `seedAndOpen` seeds it through the app's own use cases: the language, the theme, the
     books-order plan started 15 weeks and 3 days ago, so today is week 16 in 1 Kings as in the Compose plan shot,
     every day before today read, and the last 14 of them read on consecutive dates up to today, so the plan shows
     the 14-day streak message. The streak chip counts the plan's days read in a row from its start, so real data
     can't make it show the Compose shot's 14 at week 16: it shows 108. Genesis 1-3 (week 1, day 1) gets the
     Compose day shot's note in each language.
   - **The screen.** Last, `seedAndOpen` pushes the screen's route (the day: Genesis 1-3).
   - **Compiled out of a release.** The seed lives in `shared/src/iosStoreScreenshots`, which only the Xcode Debug
     build compiles: its `Compile Kotlin Framework` phase passes `-Pbibleplanner.storeScreenshots=true`. Every
     other build compiles the no-op twin in `iosStoreScreenshotsOff`.
3. **The slots.** `capture-ios.sh` builds the UI tests once (`build-for-testing`), then runs them
   (`test-without-building`) on one simulator per slot, "Store screenshots <slot>", made once on the newest iOS
   runtime. The slots and their devices:
   - `iphone65`: iPhone 14 Plus.
   - `iphone67`: iPhone 15 Pro Max.
   - `ipad13`: 12.9-inch iPad Pro, 6th generation.

   Each device's screen is the slot's size in points and scale, as `AppleScreenshotSlot` has it. The iPad 11"
   frame reuses the 13" capture, as before. Each slot's log is in `build/store-screenshots/logs/`.
4. **The frames.** `configureAppleStoreScreenshots(…, hasSwiftUiCaptures = true)` marks the modules every one of
   whose shots the table covers.
   - **With `-Pbibleplanner.swiftUiCaptures=true`**, those modules' frames read the SwiftUI captures and skip the
     simulator's Compose render.
   - **Without it**, they render as before. The release's `stageAppStoreScreenshots` runs without it, so a release
     keeps the Compose captures until it runs `capture-ios.sh` first.

CI only builds the UI tests (`xcode-build`). Like Blitz Split, the captures are taken on a Mac by hand and looked at
before they go anywhere, since the runners' simulators photograph screens before they load.

Not covered yet, as follow-ups:
- the reader, the day study and the chat, which need their Bible text and AI answers seeded;
- the Mac app's window, which Blitz Split photographs with `screencapture` in `capture-mac.sh`.

Neither has been checked on a Mac yet. Look at the first run's captures for anything still covering a screen
(a sheet, a prompt) or a screen photographed before it loaded.

## Play shots of a native screen

A screen whose Play shots have moved to its native Android module keeps them in that module's unit
tests, apart from the shared module's App Store classes, along with its README shots:

```
android/feature/<module>/src/test/kotlin/.../screenshots/
    <Screen>StoreScreenshotContent.kt   # the native screen with its sample data, and the file names
    <Screen>SampleData.kt               # the sample data, when it is long enough for its own file
    <Screen>Screenshots.kt              # banner copy per locale, one subclass per Play form factor
```

The native screen takes the same shared `UiState` as the Compose one, so the sample data is the
same; it is a copy, since the shared fixture lives in a test source set the Android module can't
see. The content draws the screen in `android/designsystem`'s `AppTheme` (dark, or the theme the shot
asks for) under `ExpressiveTheme`, as the app root does. `configurePlayStoreScreenshots(screenshotsName = "android_<module>")` from
`build-logic`, at the end of the module's `build.gradle.kts`, adds the store-screenshots library and
the Robolectric and Roborazzi versions the shared generators use, and points the unit tests at their
own folder under `build/outputs/store-screenshots/`. It also makes the generators run one module at
a time, with a 2 GB heap and a 15-minute timeout: several Robolectric JVMs at once, next to the
Gradle and Kotlin daemons and R8 in CI's `build` job, ran the runner out of memory, and CI runs them
in a step of their own after R8. The module goes in
`nativePlayScreenshotModules` in the root `build.gradle.kts`, and its `Phone`, `Tablet7` and
`Tablet10` classes leave the shared module's `<Screen>Screenshots`, so no screen is shot twice.

`./gradlew :android:feature:books:testDebugUnitTest` renders one screen's Play shots alone.

## What the images show

| # | Screen | Play | App Store | Notes |
|---|--------|------|-----------|-------|
| 01 | Reading plan (dark) | ✓ | ✓ | 1 Kings 10-12, week 16 — see below |
| 02 | Reader | ✓ | ✓ | Genesis 1:1-12 — the first-frame slot, see below |
| 03 | Day | ✓ | ✓ | Genesis 1-3 |
| 04 | Day study — summary | ✓ | ✓ | Genesis 1-3 |
| 05 | Books | ✓ | ✓ | |
| 06 | Reading plan (light) | ✓ | ✓ | The only light shot: "light or dark, it follows you" |
| 07 | Day study — context | | ✓ | App Store only |
| 08 | Day study — questions | ✓ | ✓ | |
| 09 | AI chat | ✓ | ✓ | One exchange about Genesis 1-3 |

Every shot renders the app in **dark theme** on the logo's blue dimmed to `#141C3D`, so the app's
own accents stay the brightest thing in each image; the full-strength `#4A6CF7` is the same blue
the accents use and out-glows them.

**Genesis, but the plan at week 16.** The day, reader, study and chat fixtures open on Genesis 1-3
because that is the passage a shopper recognises from a thumbnail. The plan screenshot
deliberately stands at week 16 of 1 Kings instead: Genesis is day 1 of the plan, where the
progress card has nothing to show, and that card is the argument for a plan that keeps its place.
The fixtures say so in their comments — do not "fix" the divergence.

**The reader is second, and the order is the filename prefix.** Both stores show the shots in
filename order, so `01_`…`09_` *is* the shelf order — renaming a prefix reorders the listing. Only
the first two or three are visible without swiping, and the reader is the one shot that shows the
Bible text. It sits there because the listings spent years telling shoppers the app did not
include that text (see [Store listing metadata](store-listing-metadata.md)); the light plan, which
used to hold the slot, argued "light or dark" with a second picture of a screen already shown.
Moving a screen means changing its `fileName` and this table together.

**Play holds 8, the App Store 10.** Play caps a listing at eight screenshots per device type and
the App Store at ten per display size. The study's context tab (07) is the thinnest image, so it
only fills an App Store slot: the native Play generator in `:android:feature:day_study` has no
context shot.

## Where to edit

Each generator is split over three source sets of its feature module:

```
feature/<module>/src/
    commonTest/kotlin/.../fixture/
        <Screen>SampleData.kt          # the UiState the screen renders, hand-written per locale
        <Screen>ScreenshotContent.kt   # the screen as the shots show it, and the file names
    iosTest/kotlin/.../screenshots/
        <Screen>AppleScreenshotCaptures.kt   # the App Store captures on the iOS simulator
    androidHostTest/kotlin/.../screenshots/
        <Screen>Screenshots.kt         # banner copy per locale, background, one subclass per form factor
```

The sample data and the content sit in `commonTest` so that the App Store's simulator captures and
the Robolectric classes that frame them render exactly the same screen; the Compose UI tests reuse
the sample data too.

Generators: `reading_plan`, `books`, `day`, `chat`, `day_study` and `read` (App Store only, see
[Play shots of a native screen](#play-shots-of-a-native-screen) and
[the README grid](#the-readme-grid)). Adding a module means one new entry in `storeScreenshotModules`
in the root `build.gradle.kts` plus the same additions to the module's
`build.gradle.kts` the others have (`withHostTest`, the `androidHostTest` dependencies, `:ui:theme`
in `commonTest`, the `Test` task's output directory, and the `configureAppleStoreScreenshots` call).

Things that bite:

- **Top-level `private val`s must be packed** (a custom ktlint rule), and a documented declaration
  needs a blank line above it — so only the *first* val of the group can carry a KDoc. Put the
  group's explanation there.
- **Robolectric has no SDK 37.** The library pins the SDK; a hand-written Robolectric test in
  these source sets needs `@Config(sdk = [36])`.
- **Wide layouts are handed in by hand on Play.** The frame's content area on the tablet slots sits
  below the app's 840dp two-pane breakpoint, so screens that take an `isWide` flag get it
  explicitly per form factor (see `DayStudyScreenshots` in `:android:feature:day_study`); screens that measure it themselves render
  the narrow layout there. The iPad capture is 1024pt wide, so on the App Store those screens show
  their wide layout, as on a real iPad.
- **Apple slots render at the slot's logical size** since store-screenshots 1.5.8 (428×926,
  430×932, 1024×1366). On 1.5.7 and earlier the Apple frames measured content at the bezel's
  on-canvas footprint (~348dp on the 6.5" slot), which drew everything ~20% too large.

## The README grid

The [README](../README.md)'s ten images come out of the native Play generators in `android/feature/*`,
from the same fixtures, as a second variant, so the README shows the screens the Android app draws:

```bash
./gradlew updateReadmeScreenshots
```

It rewrites `docs/screenshots/`, which — unlike `store_listings/` — **is versioned**: a reader has
to see the app without running anything. Committing the result is part of the change that moved the
screen.

What the variant does differently:

- **No banner copy.** `FramedLayout` guards the title and description on `isNotEmpty()`, so the
  `screenshot()` call simply passes neither and the device takes the whole canvas.
- **English only.** The file is committed once and read in one language, so there is no locale loop.
- **One form factor.** The phone frame for the grid; a landscape 10" tablet, through
  `ScreenshotStyle.mockupFrame` with `MockupOrientation.Landscape`, for the one wide shot.
- **Written small.** The task scales each PNG down before writing it — 460px wide for the phone
  shots, 1200px for the landscape one — in halving steps, since a single draw from 1242px leaves
  hairlines ragged. All ten weigh about 750 KB.

The classes are named `Readme*Screenshots` and sit in the same file as the native Play generators
for that screen; `README_SCREENSHOTS_SUBDIR` and `README_SCREENSHOTS_LOCALE` (`:ui:screenshots:testing`)
name their folder and locale. `configurePlayStoreScreenshots` runs them only in a build that asks
for `updateReadmeScreenshots`, and such a build runs nothing else unless it also asks for a Play
task, so neither the listings nor CI's `nativeAndroidUnitTests` render the README shots, and the
README never renders the listings'. Two of the screens have no listing counterpart — the book
details, and the chapter with its verses highlighted:

| File | Generator | Note |
|---|---|---|
| `plan.png`, `plan_light.png` | `reading_plan` | |
| `day.png` | `day` | |
| `study.png` | `day_study` | The summary tab only. |
| `books.png` | `books` | |
| `book.png`, `wide_book.png` | `book_details` | README-only module: Psalms, half read, synopsis open — 150 chapters is what fills the landscape shot's column. |
| `reader.png`, `highlights.png` | `read` | `highlights` is the same chapter with `areVersesHighlighted`. |
| `chat.png` | `chat` | |

`:android:feature:book_details` is therefore in `readmeScreenshotModules` but not in
`nativePlayScreenshotModules` in the root `build.gradle.kts`; every other native generator feeds both.

## How they reach the stores

- **A production release refreshes both listings.** `release.yml` renders the iOS screenshots on a
  macOS job of their own (`stageAppStoreScreenshots`) while the IPA builds, and one job per locale
  uploads them (`fastlane ios upload_screenshots skip_render:true locale:<code>`) to the editable
  version **before** the build is submitted for review — a submitted version's screenshots are
  locked. It
  calls the `store screenshots` workflow for Play (`stagePlayStoreScreenshots`, on Linux) after the
  AAB is on the production track with a completed rollout. Every screenshot job is non-blocking:
  a failure ships the release with the previous images, visibly, and never holds the binary.
  Betas, test tracks and drafts skip both.
- **Rendering and uploading are separate jobs**, for both stores, with the images handed over as
  a build artifact (`app-store-screenshots`, `store-screenshots`). The render is the slow half and
  the store's API the one that fails, so retrying a failed upload sends the images that were
  already rendered. Run by hand without `skip_render`, both `upload_screenshots` lanes still
  render first. Either way they refuse to upload from an empty folder: both stores replace the
  listing's screenshots with what is staged, so that would wipe it.
- **Each locale is uploaded by a job of its own**, on both stores, from the list of locales the
  render staged. Both lanes take `locale:<code>` (`fastlane android upload_screenshots
  skip_render:true locale:es-419`) and then touch that locale alone, so a locale the store refused
  is the only one **Re-run failed jobs** sends again; the other locales stay where they landed. The
  jobs run one after the other, not in parallel: Play keeps a single edit active per app, so two
  uploads at once would step on each other's, and App Store Connect's screenshot-set race below
  only gets worse with two uploads at once.
- **Play's 5xx answers are retried in place.** `supply` already retries each HTTP call a few
  times, but 2.12.1's upload still died on an `Internal error encountered` from Play's API, which
  threw away the edit with all five locales in it. The Android lane now runs the upload up to
  three times, 30 seconds apart, when the error is the server's. It also sends only the images
  whose SHA-256 differs from what Play holds (`sync_image_upload`), so a release whose screenshots
  did not change, or a re-run of an upload that already landed, uploads nothing.
- **Between releases**, the `store screenshots` workflow (Actions → *store screenshots* → Run
  workflow) republishes Play's listing on demand; App Store screenshots can only change with a new
  version. It defaults to `validate_only`, which regenerates and validates against the Play API
  without publishing, and uploads the rendered Play images as a `store-screenshots` artifact either
  way. To look at the App Store images between releases, run `collectAppStoreScreenshots` on a
  Mac.
- **Duplicates on App Store Connect are removed after the last upload, and the shelves sorted.**
  `deliver` re-uploads a screenshot when App Store Connect has not yet published its checksum, so
  a shelf can end up with the same file twice; `ios-screenshots-finish` walks the editable version
  once every locale is in, drops every later copy, puts every shelf in file-name order (trying a
  shelf again for a little while when App Store Connect has not finished deleting a copy), then
  checks that no locale was left without screenshots. A shelf it can't tidy up doesn't stop the
  others. Run by hand for every locale at once, `fastlane ios upload_screenshots` does all of it
  itself; `fastlane ios finish_screenshots` runs that pass on its own while a version is editable.
- **The App Store version is created before the screenshots are rendered.** Creating a version,
  App Store Connect copies the previous version's screenshots into it, and keeps at it for a while.
  In 2.13.0 the first upload created the version and deleted en-US while the copy was still
  running: each en-US shelf kept a stray copy, App Store Connect refused to reorder those shelves,
  and since `deliver` reorders every locale's shelves at the end of each upload, all four locales'
  uploads failed though every screenshot had landed. `ios-screenshots-render` now runs
  `fastlane ios prepare_version` first, so the copy is over long before the first upload. Should a
  stray still get through, the upload carries on past `deliver`'s refused sort, and
  `ios-screenshots-finish` removes it and sorts, provided it sits behind the new screenshot.
- **"Screenshot Set Already Exists!" is retried in place.** `deliver` deletes a locale's
  screenshots before it uploads, and App Store Connect can still hold a deleted screenshot set when
  `deliver` recreates it. The iOS lane waits 30 seconds and runs the upload again, up to three
  attempts. If the race outlasts them, the locale left empty keeps `ios-submit` from submitting
  the build, and re-running that locale's `ios-screenshots-upload` job submits it once the upload
  goes through.

The Play service account needs the **Manage store presence** permission for listing uploads;
release permissions alone let AAB uploads through while screenshot validation fails with "the
caller does not have permission".
