# Store listing screenshots

The screenshots on the Google Play and App Store listings are **generated, not taken by hand**. Each one is a real
screen of the app, laid out in the listing art's design: the logo's blue, a title and a line under it, and the device
with the screen in it, in the listing's three languages (`en-US`, `pt-BR`, `es`). None of the listing images is
versioned: every run rebuilds them from source. The same generators also produce the [README's grid](#the-readme-grid),
which *is* committed.

Like Blitz Split's, the art is drawn in two halves:

- **The captures** are bare screens, with no frame and no words, one PNG per device slot, language and screen. They
  come from where the app really draws them:
  - **App Store**: the SwiftUI app, launched seeded on the iOS simulator by a UI test
    ([SwiftUI captures](#swiftui-captures)), for the screens of `scripts/store-screenshots/screens.tsv`; the other
    screens still come from the shared Compose screens rendered on the simulator
    ([Compose captures](#compose-captures)). Both **need a Mac with Xcode**.
  - **Google Play**: the native Android screens, drawn bare under Robolectric in each native module's unit tests
    ([Play captures of a native screen](#play-captures-of-a-native-screen)), on any machine.
- **The art**: `scripts/store-screenshots/listing-art/compose.mjs` lays every capture out in a headless Chrome, with
  the words of `listing-art/copy.tsv` ([The listing art](#the-listing-art)), for both stores. There is no other
  drawing of the frames: the Kotlin framing both stores used before is gone.

`scripts/store-screenshots/locales.tsv` is the only list of the listing's languages: the captures, the art and the
staging all read it, with the store locales each language is staged under.

The listings' words are versioned instead of generated — see
[Store listing metadata](store-listing-metadata.md).

## Regenerating locally

```bash
./scripts/store-screenshots/capture-ios.sh                  # the SwiftUI captures, needs a Mac
./scripts/store-screenshots/listing-art/frame-app-store.sh  # Compose captures, the art and the staging, needs a Mac
./scripts/store-screenshots/listing-art/frame-play.sh       # Play's captures, art and staging, any machine
```

`frame-app-store.sh` renders the [Compose captures](#compose-captures) (`./gradlew captureComposeAppleScreens`;
`SKIP_COMPOSE_CAPTURES=true` draws the ones already in `build/`), draws the four App Store devices with `compose.mjs`
into `store_listings/listing-art/<device>/<tag>/<file>.png`, and stages them for `deliver` with
`listing-art/stage-app-store.mjs` in `fastlane/screenshots/<locale>/<file>_<device>.png`, flat per locale, each
language under every App Store locale of its row of `locales.tsv` (Spanish under `es-MX` and `es-ES`). `deliver`
infers the device from the image's size, so the suffix only keeps one screen's images apart. Both folders are
git-ignored; regenerate as often as you like.

A quick look at a few: `ART_LOCALES=en-US` narrows the drawing and the staging to some languages, `ART_STORE=app-store`
or `ART_STORE=play` the drawing to one store's devices, and `ART_DEVICES` to some devices by name
(`node scripts/store-screenshots/listing-art/compose.mjs` on its own draws every device that has captures).
`ART_SWIFTUI_CAPTURES=true` draws the screens of `screens.tsv` from the SwiftUI captures
([Where a capture comes from](#the-listing-art)).

`frame-play.sh` does the same for Google Play: it wipes `build/outputs/play-art-captures/`, draws the
[Play captures](#play-captures-of-a-native-screen) (`./gradlew capturePlayArt -PplayArt`; `SKIP_PLAY_CAPTURES=true`
draws the ones already there), draws Play's three devices with `ART_STORE=play node compose.mjs`, and stages them with
`listing-art/stage-play.mjs` in `fastlane/metadata/android/<locale>/images/{phoneScreenshots,sevenInchScreenshots,tenInchScreenshots}/<file>.png`,
each language under every Play locale of its row of `locales.tsv` (`es` under `es-419`, `es-ES` and `es-US`). It
replaces each locale's `images/` folder whole and leaves the versioned listing words beside it alone. Play sorts a
shelf by file name, so the `01_`… prefix is the order there too.

Both staging scripts check everything first: a device and language missing an image of its shelf, or holding one no
shelf shows, stages nothing.

The Gradle captures build the app for real, so they need the same local files a debug build does:
`local.properties` and `androidApp/google-services.json`.

## The listing art

`compose.mjs` draws one page per image in a headless Chrome (`scripts/store-screenshots/chrome.mjs`, driven over the
DevTools protocol with nothing to install) and photographs it at the store's size, without the alpha channel App
Store Connect refuses (`png.mjs`). It finds Chrome itself: `$CHROME`, the Chromium of a Playwright Node can load,
the Mac's Google Chrome, or a Chrome on the `PATH`.

- **What is drawn.** `STORY` in `compose.mjs` lists the images in shelf order, each with its screen's words in
  `copy.tsv`, the capture's file name and theme. `DEVICES` lists the canvases: `iphone_6_5` (1284x2778),
  `iphone_6_7` (1290x2796), `ipad_13` (2048x2732), `ipad_11` (1668x2388, drawing the 13" capture) and Google Play's
  `play_phone` (1242x2484), `play_tablet_7` (1200x1920) and `play_tablet_10` (1600x2560), all upright, the sizes the
  listings had before.
- **The look** is Bible Planner's: the logo's blue dimmed to `#141C3D`, the title bold and white, the line under it
  in a paler blue, and the device under them, as large as the room left allows. The words wrap on their own and
  shrink until they fit their box (two lines of title, two or three of the line); one that still doesn't fit is
  named in a warning.
- **The status bar is drawn by the art**, over the strip the capture leaves empty on top: Apple's 9:41 and the
  Dynamic Island on an iPhone, 9:41 on an iPad, Android's 12:00 on Play's devices, light on a dark screen and dark on
  the light one. That is why the SwiftUI captures hide the app's own status bar.
- **Where a capture comes from.** An App Store screen is drawn from its Compose capture in
  `build/outputs/apple-screenshot-captures/`, unless `ART_SWIFTUI_CAPTURES=true` asks for the SwiftUI ones: then a
  screen of `screens.tsv` is drawn from `build/outputs/swiftui-screenshot-captures/`, and a missing one fails the run
  rather than falling back. The opt-in keeps a stale SwiftUI capture left in `build/` from a past run out of a release,
  whose runner draws from the Compose captures alone. `compose.mjs` also refuses a `screens.tsv` whose screens
  disagree with `STORY` on their file or module. Each image's line in the log says which capture it was drawn from.
- **Words**: `copy.tsv` holds a title and a line for every screen of `STORY` in every language of `locales.tsv`, one
  row each. A unit test refuses a missing one, and `compose.mjs` refuses to draw anything while a word or a capture is
  missing.

The scripts' tests run in CI (`store-art-scripts` in `build-and-test`):
`node --test 'scripts/store-screenshots/**/*.test.mjs'`. CI draws nothing: the captures need a Mac.

## Compose captures

The App Store screens the SwiftUI app isn't captured for yet (the reader, the day study and the chat) come from the
shared Compose screens, rendered on the iOS simulator so they show the SF Symbols and fonts iOS draws:

```
feature/<module>/src/
    commonTest/.../fixture/<Screen>ScreenshotContent.kt         # the screen with its sample data, shared
    iosTest/.../screenshots/<Screen>AppleScreenshotCaptures.kt   # renders it on the iOS simulator
```

`<Screen>AppleScreenshotCaptures` calls `captureAppleScreenshots` from `:ui:testing`, which renders the shared content
once per slot (`AppleScreenshotSlot`: the 6.5" and 6.7" iPhones, the 13" iPad) and per language of `locales.tsv`, at
the slot's logical size and density, and writes
`build/outputs/apple-screenshot-captures/<module>/<slot>/<tag>/<file>.png`. The language is switched through
`AppleLanguages`, the same way the app's language setting does it on iOS. A shot that needs a click first, like a tab
of the study, does it in `beforeCapture`. `configureComposeAppleCaptures(screenshotsName = …)` from `build-logic`, at
the end of each module's `build.gradle.kts`, adds the `iosSimulatorArm64AppleScreenshotsTest` task, which runs only
those classes, with the languages of `locales.tsv`; the regular `iosSimulatorArm64Test` (and so the iOS job of
`ui-tests`) leaves them out. `./gradlew captureComposeAppleScreens` runs all six modules'. Every module still renders
its screens, those the SwiftUI captures cover included, since a release's runner draws from them alone.

- **The capture sizes live in `AppleScreenshotSlot`.** They must match the devices of `compose.mjs` and the
  simulators of `capture-ios.sh`, or a screen is drawn at another size than the others of its shelf.

## SwiftUI captures

The iOS app draws SwiftUI screens now, which the Compose captures above don't show. So the App Store shots of the
screens in `scripts/store-screenshots/screens.tsv` are captured from the app itself, the way Blitz Split captures
its own: a UI test launches a Debug build seeded with sample data and photographs the simulator's screen. So far
that covers the plan (01 and 06), the day (03) and Books (05). The reader, the study and the chat keep their Compose
captures until their seeds exist.

```bash
./scripts/store-screenshots/capture-ios.sh                                        # every slot and language, needs a Mac
STORE_SCREENSHOTS_SLOTS=iphone67 STORE_SCREENSHOTS_LOCALES=pt-BR ./scripts/store-screenshots/capture-ios.sh
ART_SWIFTUI_CAPTURES=true ./scripts/store-screenshots/listing-art/frame-app-store.sh   # draw and stage them
```

1. **The launch.** `StoreScreenshotsUITests` (the `iosAppStoreScreenshots` UI test target) launches the app once
   per language of `locales.tsv` and screen of `screens.tsv`, with `-StoreScreenshotsLanguage <tag>
   -StoreScreenshotsTheme dark|light -StoreScreenshotsScreen <code>`, plus `-AppleLanguages` and `-AppleLocale`.
   For a screen on the Books tab it taps the tab, waits for the screen to settle, and writes the whole screen to
   `build/outputs/swiftui-screenshot-captures/<module>/<slot>/<locale>/<fileName>.png`. The app hides its status
   bar for these launches, because the art draws its own. On the iPad it then adds the status bar's 24 points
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
   art draws the 13" capture. Each slot's log is in `build/store-screenshots/logs/`.
4. **The art.** `frame-app-store.sh` draws each screen of `screens.tsv` from its SwiftUI capture, whatever module it
   is in, and the other screens from their Compose captures ([The listing art](#the-listing-art)). A release's runner
   has no SwiftUI captures, so a release still draws every screen from the Compose ones.

CI only builds the UI tests (`xcode-build`). Like Blitz Split, the captures are taken on a Mac by hand and looked at
before they go anywhere, since the runners' simulators photograph screens before they load.

Not covered yet, as follow-ups:
- the reader, the day study and the chat, which need their Bible text and AI answers seeded;
- the Mac app's window, which Blitz Split photographs with `screencapture` in `capture-mac.sh`.

None of this has been checked on a Mac yet. Look at the first run's captures for anything still covering a screen
(a sheet, a prompt) or a screen photographed before it loaded, and at the art for a status bar drawn over something
the app put in that strip.

## Play captures of a native screen

Every Play capture draws its native screen in its Android module's unit tests, with no frame and no words, next to
its README shots:

```
android/feature/<module>/src/test/kotlin/.../screenshots/
    <Screen>StoreScreenshotContent.kt   # the native screen with its sample data, and the file names
    <Screen>SampleData.kt               # the sample data, when it is long enough for its own file
    <Screen>Screenshots.kt              # <Screen>PlayArtCaptures, naming its screens, and the README classes
```

`<Screen>PlayArtCaptures` extends `PlayArtCaptures` from `:ui:screenshots:testing`, a parameterized Robolectric test
(native graphics, SDK 35, since Robolectric has no SDK 37) whose companion's `@Parameters` function returns
`playArtCases(PlayArtScreen(fileName) { content }, …)`: one case per Play device (`PlayArtDevice`: a 412dp phone at
xxhdpi, a 600dp 7" and an 800dp 10" tablet at xhdpi), language of `locales.tsv` and screen. Each case sets
Robolectric's qualifiers to its language and device, draws the content, runs the screen's `beforeCapture` (a click
on a tab of the study, say), and writes
`build/outputs/play-art-captures/<slot>/<tag>/<file>.png` with a 32dp strip on top in the color of the screen's own
top edge, where the art draws Android's status bar. A screen that takes an `isWide` flag reads `case.device.isWide`,
true on the 10" tablet only.

The native screen takes the same shared `UiState` as the Compose one, so the sample data is the same; it is a copy,
since the shared fixture lives in a test source set the Android module can't see. The content draws the screen in
`android/designsystem`'s `AppTheme` (dark, or the theme the shot asks for) under `ExpressiveTheme`, as the app root
does. `configurePlayStoreScreenshots(screenshotsName = "android_<module>")` from `build-logic`, at the end of the
module's `build.gradle.kts`, adds the Robolectric and Compose test versions the shared modules use and hands the
tests the output folder and the languages (`ART_LOCALES` narrows them). It also makes the captures run one module
at a time, with a 2 GB heap and a 15-minute timeout: several Robolectric JVMs at once, next to the Gradle and
Kotlin daemons and R8 in CI's `build` job, ran the runner out of memory. The module goes in
`nativePlayScreenshotModules` in the root `build.gradle.kts`.

An ordinary unit test run draws the captures too, so a screen that stops rendering fails CI's `build` job.
`-PplayArt` runs them alone and always draws them again: `./gradlew capturePlayArt -PplayArt` for every module,
`ART_LOCALES=en-US ./gradlew :android:feature:books:testDebugUnitTest -PplayArt` for one screen in one language.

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

| To change | Edit |
| --- | --- |
| A title or the line under it | `scripts/store-screenshots/listing-art/copy.tsv`, for both stores |
| The order, a screen in or out of a store | `STORY` in `listing-art/compose.mjs`, the screen's file name and the table above |
| The look, a device's size or layout | `DEVICES`, `PHONE`, `TABLET` and the page's CSS in `compose.mjs` |
| A language | a row of `locales.tsv`, its rows of `copy.tsv`, and the app's own translations (`add-translation`) |
| What an App Store screen shows | its SwiftUI seed ([SwiftUI captures](#swiftui-captures)) or, for a Compose capture, its `<Screen>SampleData` and `<Screen>ScreenshotContent` in the shared module's `commonTest` |
| What a Play screen shows | the native module's `<Screen>StoreScreenshotContent` and sample data |
| A Play device's size or density | `PlayArtDevice` in `:ui:screenshots:testing`, with its canvas in `DEVICES` |

Things that bite:

- **Top-level `private val`s must be packed** (a custom ktlint rule), and a documented declaration
  needs a blank line above it — so only the *first* val of the group can carry a KDoc. Put the
  group's explanation there.
- **Robolectric has no SDK 37.** The library and `PlayArtCaptures` pin the SDK; a hand-written Robolectric test in
  these source sets needs `@Config(sdk = [36])`.
- **Wide layouts are handed in by hand on Play.** Play's tablets (600dp and 800dp) sit below the
  app's 840dp two-pane breakpoint, so screens that take an `isWide` flag get it from
  `PlayArtDevice.isWide`, true on the 10" tablet (see `DayStudyPlayArtCaptures` in
  `:android:feature:day_study`); screens that measure it themselves draw the narrow layout there. The iPad capture is 1024pt wide, so on the App Store those screens show
  their wide layout, as on a real iPad.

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
  macOS job of their own (`listing-art/frame-app-store.sh`, from the Compose captures) while the IPA builds, and one job per locale
  uploads them (`fastlane ios upload_screenshots skip_render:true locale:<code>`) to the editable
  version **before** the build is submitted for review — a submitted version's screenshots are
  locked. It
  calls the `store screenshots` workflow for Play (`listing-art/frame-play.sh`, on Linux) after the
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
  way. To look at the App Store images between releases, run `capture-ios.sh` and
  `frame-app-store.sh` on a Mac.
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
