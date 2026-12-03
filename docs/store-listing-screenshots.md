# Store listing screenshots

The screenshots on the Google Play and App Store listings are **generated, not taken by hand**. Each one is a real
screen of the app, laid out in the listing art's design: the logo's blue, a title and a line under it, and the device
with the screen in it, in the listing's three languages (`en-US`, `pt-BR`, `es`). None of the listing images is
versioned: every run rebuilds them from source. The same captures also make the [README's opening image](#the-readme-image),
which *is* committed.

Like Blitz Split's, the art is drawn in two halves:

- **The captures** are bare screens, with no frame and no words, one PNG per device slot, language and screen. They
  come from where the app really draws them:
  - **App Store**: the SwiftUI app, launched seeded on the iOS simulator by a UI test, every screen of
    `scripts/store-screenshots/screens.tsv` ([SwiftUI captures](#swiftui-captures)). It **needs a Mac with Xcode**.
  - **Mac App Store**: the Mac app's window, launched with the same seed and photographed with `screencapture`
    ([Mac captures](#mac-captures)), on a Mac with a Retina display.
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
./scripts/store-screenshots/listing-art/frame-app-store.sh  # the SwiftUI captures, the art and the staging, needs a Mac
./scripts/store-screenshots/listing-art/frame-mac.sh        # the Mac's window, its art and its staging, needs a Mac
./scripts/store-screenshots/listing-art/frame-play.sh       # Play's captures, art and staging, any machine
```

`frame-app-store.sh` takes the [SwiftUI captures](#swiftui-captures) (`capture-ios.sh`, for the languages of
`ART_LOCALES`; `SKIP_IOS_CAPTURES=true` draws the ones already in `build/`), draws the four App Store devices with `compose.mjs`
into `store_listings/listing-art/<device>/<tag>/<file>.png`, and stages them for `deliver` with
`listing-art/stage-app-store.mjs` in `fastlane/screenshots/<locale>/<file>_<device>.png`, flat per locale, each
language under every App Store locale of its row of `locales.tsv` (Spanish under `es-MX` and `es-ES`). `deliver`
infers the device from the image's size, so the suffix only keeps one screen's images apart. Both folders are
git-ignored; regenerate as often as you like.

A quick look at a few: `ART_LOCALES=en-US` narrows the drawing and the staging to some languages, `ART_STORE=app-store`,
`ART_STORE=mac` or `ART_STORE=play` the drawing to one store's devices, and `ART_DEVICES` to some devices by name
(`node scripts/store-screenshots/listing-art/compose.mjs` on its own draws every device that has captures).

`frame-play.sh` does the same for Google Play: it wipes `build/outputs/play-art-captures/`, draws the
[Play captures](#play-captures-of-a-native-screen) (`./gradlew capturePlayArt -PplayArt`; `SKIP_PLAY_CAPTURES=true`
draws the ones already there), draws Play's three devices with `ART_STORE=play node compose.mjs`, and stages them with
`listing-art/stage-play.mjs` in `fastlane/metadata/android/<locale>/images/{phoneScreenshots,sevenInchScreenshots,tenInchScreenshots}/<file>.png`,
each language under every Play locale of its row of `locales.tsv` (`es` under `es-419`, `es-ES` and `es-US`). It
replaces each locale's `images/` folder whole and leaves the versioned listing words beside it alone. Play sorts a
shelf by file name, so the `01_`… prefix is the order there too.

Both staging scripts check everything first: a device and language missing an image of its shelf, or holding one no
shelf shows, stages nothing.

The captures build the app for real, so they need the same local files a debug build does:
`local.properties`, and `androidApp/google-services.json` or `iosApp/iosApp/GoogleService-Info.plist`.

## The listing art

`compose.mjs` draws one page per image in a headless Chrome (`scripts/store-screenshots/chrome.mjs`, driven over the
DevTools protocol with nothing to install) and photographs it at the store's size, without the alpha channel App
Store Connect refuses (`png.mjs`). It finds Chrome itself: `$CHROME`, the Chromium of a Playwright Node can load,
the Mac's Google Chrome, or a Chrome on the `PATH`.

- **What is drawn.** `STORY` in `compose.mjs` lists the images in shelf order, each with its screen's words in
  `copy.tsv`, the capture's file name and theme. `DEVICES` lists the canvases: `iphone_6_5` (1284x2778),
  `iphone_6_7` (1290x2796), `ipad_13` (2048x2732), `ipad_11` (1668x2388, drawing the 13" capture), the Mac's `mac`
  (2880x1800, landscape, drawing the window as it is, with a shadow in place of a bezel) and Google Play's
  `play_phone` (1242x2484), `play_tablet_7` (1200x1920) and `play_tablet_10` (1600x2560), all upright, the sizes the
  listings had before.
- **The look** is Bible Planner's: the logo's blue dimmed to `#141C3D`, the title bold and white, the line under it
  in a paler blue, and the device under them, as large as the room left allows. The words wrap on their own and
  shrink until they fit their box (two lines of title, two or three of the line); one that still doesn't fit is
  named in a warning.
- **The status bar is drawn by the art**, over the strip the capture leaves empty on top: Apple's 9:41 and the
  Dynamic Island on an iPhone, 9:41 on an iPad, Android's 12:00 on Play's devices, light on a dark screen and dark on
  the light one. That is why the SwiftUI captures hide the app's own status bar.
- **Where a capture comes from.** An App Store screen is drawn from its SwiftUI capture in
  `build/outputs/swiftui-screenshot-captures/`, a Play screen from its capture in `build/outputs/play-art-captures/`.
  A missing one fails the run. `compose.mjs` also refuses a `screens.tsv` that misses a screen of the App Store's
  `STORY`, or disagrees with it on a file or module. Each image's line in the log says which capture it was drawn
  from.
- **Words**: `copy.tsv` holds a title and a line for every screen of `STORY` in every language of `locales.tsv`, one
  row each. A unit test refuses a missing one, and `compose.mjs` refuses to draw anything while a word or a capture is
  missing.

The scripts' tests run in CI (`store-art-scripts` in `build-and-test`):
`node --test 'scripts/store-screenshots/**/*.test.mjs'`. CI draws nothing: the captures need a Mac.

## SwiftUI captures

Every App Store shot is captured from the SwiftUI app itself, the way Blitz Split captures its own: a UI test
launches a Debug build seeded with sample data and photographs the simulator's screen. `scripts/store-screenshots/screens.tsv`
lists the nine screens, with the tab the test taps first and the theme.

```bash
./scripts/store-screenshots/capture-ios.sh                                        # every slot and language, needs a Mac
STORE_SCREENSHOTS_SLOTS=iphone67 STORE_SCREENSHOTS_LOCALES=pt-BR ./scripts/store-screenshots/capture-ios.sh
SKIP_IOS_CAPTURES=true ./scripts/store-screenshots/listing-art/frame-app-store.sh   # draw and stage them
```

1. **The launch.** `StoreScreenshotsUITests` (the `iosAppStoreScreenshots` UI test target) launches the app once
   per language of `locales.tsv` and screen of `screens.tsv`, with `-StoreScreenshotsLanguage <tag>
   -StoreScreenshotsTheme dark|light -StoreScreenshotsScreen <code>`, plus `-AppleLanguages` and `-AppleLocale`.
   It taps the row's tab first: `books` the Books tab, `context` and `questions` the study's second and third
   segment (`questions` then opens the first question). It waits for the screen to settle, and writes the whole
   screen to
   `build/outputs/swiftui-screenshot-captures/<module>/<slot>/<locale>/<fileName>.png`. The app hides its status
   bar for these launches, because the art draws its own. On the iPad it then adds the status bar's 24 points
   back to the top of the safe area, since hiding the bar takes them out.
2. **The seed.** In a Debug build, `iOSApp` reads those arguments (`StoreScreenshotsRun`) and calls the shared
   `StoreScreenshots` around Koin's start:
   - **A fresh start.** `prepare` makes a fresh folder, and Koin then starts on a Room database and a DataStore of
     their own in it. The Supabase session is kept in memory, so every launch is signed out and a simulator signed
     in to a real account never syncs the seed. Analytics are silent, Firebase's included, and the ads consent form
     is never asked for. The developer's own data on the simulator is left alone.
   - **The sample reading.** `seedAndOpen` seeds it through the app's own use cases: the language, the Bible
     version of that language (WEB, ACF, RVR), the theme, the books-order plan started 15 weeks and 3 days ago, so
     today is week 16 in 1 Kings, every day before today read, and the last 14 of them read on consecutive dates up
     to today, so the plan shows the 14-day streak message. The streak chip counts the plan's days read in a row
     from its start, so real data can't make it show 14 at week 16: it shows 108. Genesis 1-3 (week 1, day 1) gets
     the day shot's note in each language (`StoreScreenshotsSample`).
   - **A fake Supabase.** The seed's Koin module swaps the `SupabaseClient` for one whose Ktor engine is a
     `MockEngine` (`StoreScreenshotsServer`), as the E2E app's `FakeSupabaseServer` does, with the same fake Storage
     and client (`FakeBibleStorage`, `createFakeSupabaseClient` in `:core:provider:supabase:testing`): it serves the
     Bible versions' chapter files, Genesis 1:1-12 in the language (`StoreScreenshotsBible`), and answers
     `get-day-study` with a finished study over SSE (`StoreScreenshotsStudy`). Everything else is refused, so
     nothing reaches a real server.
   - **The reader, the study and the chat.** For the reader the seed downloads the version through
     `DownloadBibleUseCase`. For the study it generates Genesis 1-3's study through `GetDayStudyUseCase`, rewarded,
     so the screen finds it cached and opens it by itself. The chat needs a signed-in user to send, so
     `StoreScreenshotsChat` writes the study's first question and its answer straight into Room, as the day's
     thread, which the chat screen then opens.
   - **The screen.** Last, `seedAndOpen` pushes the screen's route: Genesis 1 for the reader, Genesis 1-3 for the
     day, the study and its chat.
   - **Compiled out of a release.** The seed lives in `shared/src/storeScreenshots` (shared with the
     [README image](#the-readme-image)'s web capture) and `shared/src/appleStoreScreenshots`, which only the Xcode
     Debug build compiles: its `Compile Kotlin Framework` phase passes `-Pbibleplanner.storeScreenshots=true`. Every
     other build compiles the no-op twin in `appleStoreScreenshotsOff`.
3. **The slots.** `capture-ios.sh` builds the UI tests once (`build-for-testing`), then runs them
   (`test-without-building`) on one simulator per slot, "Store screenshots <slot>", made once on the newest iOS
   runtime. The slots and their devices:
   - `iphone65`: iPhone 14 Plus.
   - `iphone67`: iPhone 15 Pro Max.
   - `ipad13`: 12.9-inch iPad Pro, 6th generation.

   Each device's screen is the size of the slot's canvas in `compose.mjs`, in points and scale. The iPad 11"
   art draws the 13" capture. Each slot's log is in `build/store-screenshots/logs/`.
4. **The art.** `frame-app-store.sh` runs `capture-ios.sh`, then draws each screen from its SwiftUI capture
   ([The listing art](#the-listing-art)) and stages it.

CI only builds the UI tests (`xcode-build`). Like Blitz Split, the captures are taken on a Mac by hand and looked at
before they go anywhere, since the runners' simulators photograph screens before they load.

None of this has been checked on a Mac yet. Look at the first run's captures for anything still covering a screen
(a sheet, a prompt) or a screen photographed before it loaded, and at the art for a status bar drawn over something
the app put in that strip. On the reader, the study's tabs and its question, and the chat's composer in particular:
the seed has only Genesis 1:1-12, the test taps the study's segments by position, and the chat is signed out.

## Mac captures

The Mac App Store shots are the Mac app's window, launched with the iOS app's seed: the seed lives in `appleMain`
(`shared/src/storeScreenshots` and `shared/src/appleStoreScreenshots`), and the Mac app's Debug framework compiles it
too.

```bash
./scripts/store-screenshots/capture-mac.sh                              # every language, needs a Mac
STORE_SCREENSHOTS_LOCALES=pt-BR ./scripts/store-screenshots/capture-mac.sh
SKIP_MAC_CAPTURES=true ./scripts/store-screenshots/listing-art/frame-mac.sh   # draw and stage them
```

1. **The launch.** `capture-mac.sh` builds the Debug `macosApp`, then `open`s it once per language of `locales.tsv`
   and screen of `screens.tsv` whose tab is `-`, with the same arguments the UI test passes on iOS. No UI test drives
   it: a Mac's test runner is sandboxed and can't write the captures out. So the screens that need a tap (Books, the
   study's context and questions) are left out, and the Mac's shelf holds six images (`tapped` in `STORY`).
2. **The window.** In a Debug build, `MacApp` calls `StoreScreenshots.prepare` before `initializeKoinForMacos`, which
   puts the seed's modules last (`overrideModules`), and `seedAndOpen` after it, as on iOS. Firebase is left off.
   `StoreScreenshotsRun.sizeWindow` gives the window 1440x900 points on the first Retina screen, hides the other
   apps' windows (they come back with a click on their Dock icon), and prints the window's number, which
   `capture-mac.sh` hands to `screencapture -l` to photograph that window alone, without its shadow, into
   `build/outputs/swiftui-screenshot-captures/<module>/mac/<locale>/<fileName>.png`. A launch `open` starts behind
   the other apps asks itself to reopen, or it would get no window.
3. **The defaults.** The seed sets the app's language and the window keeps its frame, both in the app's own defaults,
   the ones the developer's installed Bible Planner reads. So `capture-mac.sh` exports that domain
   (`defaults export com.quare.bibleplanner.macos`) before the first launch and, once the app has quit, however the run
   ends, empties the domain and imports the export back, since `defaults import` only adds keys. When the import
   fails, the export stays in `build/store-screenshots/mac-app-defaults.plist` to import by hand.
4. **The art.** `frame-mac.sh` runs `capture-mac.sh`, draws the `mac` canvas with `ART_STORE=mac node compose.mjs`
   and stages it with `listing-art/stage-mac.mjs` in `fastlane/screenshots_mac/<locale>/<file>_mac.png`, apart
   from the iOS app's, since the Mac app (`com.quare.bibleplanner.macos`) is an App Store Connect app of its own.

What it takes: whatever runs the script needs the Screen Recording permission (System Settings > Privacy &
Security), and the window has to be on a Retina display: the script stops at the first capture narrower than 2880
pixels. Leave the keyboard and mouse alone while it runs, about ten seconds a capture.

None of this has been checked on a Mac yet. Look at the first run's captures for the window's size and title bar, a
screen photographed before it loaded, and the two-pane layouts a 1440-point window gets.

## Play captures of a native screen

Every Play capture draws its native screen in its Android module's unit tests, with no frame and no words:

```
android/feature/<module>/src/test/kotlin/.../screenshots/
    <Screen>StoreScreenshotContent.kt   # the native screen with its sample data, and the file names
    <Screen>SampleData.kt               # the sample data, when it is long enough for its own file
    <Screen>Screenshots.kt              # <Screen>PlayArtCaptures, naming its screens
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

The sample data tells the same story as the iOS seed's (`StoreScreenshotsSample`, `StoreScreenshotsBible`,
`StoreScreenshotsStudy`, `StoreScreenshotsChat` in `shared/src/storeScreenshots`); keep the two in step. The content draws the screen in
`android/designsystem`'s `AppTheme` (dark, or the theme the shot asks for) under `ExpressiveTheme`, as the app root
does. `configurePlayStoreScreenshots()` from `build-logic`, at the end of the
module's `build.gradle.kts`, adds the Robolectric and Compose test versions the shared modules use and hands the
tests the output folder and the languages (`ART_LOCALES` narrows them). It also makes the captures run one module
at a time, with a 2 GB heap and a 15-minute timeout: several Robolectric JVMs at once, next to the Gradle and
Kotlin daemons and R8 in CI's `build` job, ran the runner out of memory. The module goes in
`nativePlayScreenshotModules` in the root `build.gradle.kts`.

An ordinary unit test run draws the captures too, so a screen that stops rendering fails CI's `build` job.
`-PplayArt` runs them alone and always draws them again: `./gradlew capturePlayArt -PplayArt` for every module,
`ART_LOCALES=en-US ./gradlew :android:feature:books:testDebugUnitTest -PplayArt` for one screen in one language.

## What the images show

| # | Screen | Play | App Store | Mac | Notes |
|---|--------|------|-----------|-----|-------|
| 01 | Reading plan (dark) | ✓ | ✓ | ✓ | 1 Kings 10-12, week 16 — see below |
| 02 | Reader | ✓ | ✓ | ✓ | Genesis 1:1-12 — the first-frame slot, see below |
| 03 | Day | ✓ | ✓ | ✓ | Genesis 1-3 |
| 04 | Day study — summary | ✓ | ✓ | ✓ | Genesis 1-3 |
| 05 | Books | ✓ | ✓ | | Needs a tap on its tab |
| 06 | Reading plan (light) | ✓ | ✓ | ✓ | The only light shot: "light or dark, it follows you" |
| 07 | Day study — context | | ✓ | | App Store only |
| 08 | Day study — questions | ✓ | ✓ | | Needs a tap on its tab |
| 09 | AI chat | ✓ | ✓ | ✓ | One exchange about Genesis 1-3 |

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
| What an App Store or Mac screen shows | its seed in `shared/src/storeScreenshots` ([SwiftUI captures](#swiftui-captures)) |
| The Mac window's size | `StoreScreenshotsRun.windowSize`, with `mac` in `DEVICES` |
| An App Store screen's tab or theme | its row of `scripts/store-screenshots/screens.tsv`, and `StoreScreenshotsUITests` for a new tab |
| What a Play screen shows | the native module's `<Screen>StoreScreenshotContent` and sample data |
| A Play device's size or density | `PlayArtDevice` in `:ui:screenshots:testing`, with its canvas in `DEVICES` |
| The README image's layout, captions or bezels | `scripts/readme-hero/hero.html`, then `READMEHERO_CAPTURES=none ./scripts/readme-hero/generate.sh` |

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

## The README image

The [README](../README.md) opens on one image, `docs/images/readme-hero-{dark,light}.webp`: the plan of the sample
reading on Android, the iPhone, the Mac and the web, each drawn by its own native UI, side by side, in the theme of
the reader's GitHub: two linked images, one with `#gh-light-mode-only` and one with `#gh-dark-mode-only`, so a click
opens the image in the reader's theme, as in Blitz Split. It is versioned, since a reader has to see the app without
running anything, and committing it again is part of a change that moves the plan screen.

```bash
./scripts/readme-hero/generate.sh                                   # capture all four, then draw the image (a Mac)
READMEHERO_CAPTURES=android,web ./scripts/readme-hero/generate.sh   # capture again only those, keep the others
READMEHERO_CAPTURES=none ./scripts/readme-hero/generate.sh          # draw the image again from the captures
```

Each capture is the store screenshots' `01_reading_plan` (dark) and `06_reading_plan_light` (light) in English, as
they are, into `build/outputs/readme-hero/<platform>-{dark,light}.png`:

- **Android**: the plan's [Play captures](#play-captures-of-a-native-screen) with `-PreadmeHero`, which narrows them
  to the English phone (`playArt.devices`). Any machine.
- **iPhone**: [`capture-ios.sh`](#swiftui-captures) on the 6.7" slot, with `STORE_SCREENSHOTS_SCREENS` naming the two
  file names and `STORE_SCREENSHOTS_OUTPUT` a folder of its own. Needs a Mac with Xcode.
- **Mac**: [`capture-mac.sh`](#mac-captures), likewise. It takes the Mac's screen for about half a minute.
- **Web**: the shared JS library built with `-Pbibleplanner.storeScreenshots=true`, bundled by Vite into
  `build/readme-hero/web-dist` (never `web/dist`) and served by `vite preview`. `capture-web.mjs` opens it in a
  headless Chrome with a profile of its own and sets `window.__storeScreenshots` before the page runs, so
  `web/src/main.tsx` awaits `startStoreScreenshots` (`shared/src/jsStoreScreenshots`) before `startShared`: Koin
  starts on the seed's overrides (`createStoreScreenshotsModule`, the fake Supabase and clock the Apple captures
  use) and the seed writes the sample reading into the empty database. Every other build of the library has the
  `jsStoreScreenshotsOff` twin, which refuses, and a page without the request never calls it. Any machine with Chrome.

Then `compose.mjs` fills `hero.html` (the devices' bezels, the browser's bar and the captions) with the captures and
photographs it at 1280x680, twice that in pixels, as a transparent WebP per theme, so the image sits on GitHub's
page in either theme. A layout change is a change to `hero.html` alone; `READMEHERO_CAPTURES=none` draws it again. Run
by hand on a machine that can't make every capture (Linux: Android and the web), `node scripts/readme-hero/compose.mjs
build/outputs/readme-hero docs/images` leaves out the devices it has no captures for, for a draft; `generate.sh`
refuses to.

The common seed lives in `shared/src/storeScreenshots` (compiled into `appleMain` and `jsMain` only with the flag),
`StoreScreenshotsModule.kt` holding the Koin overrides both platforms start with; the Apple-only parts (the run's own
Room and DataStore folder) stay in `shared/src/appleStoreScreenshots`.

## How they reach the stores

- **A production release refreshes Play's listing.** `release.yml` calls the `store screenshots`
  workflow (`listing-art/frame-play.sh`, on Linux) after the AAB is on the production track with a
  completed rollout. It is non-blocking: a failure ships the release with the previous images,
  visibly, and never holds the binary. Betas, test tracks and drafts skip it.
- **The Mac App Store's too**, with `APP_VERSION=X.Y.Z fastlane mac upload_screenshots`, which
  captures, draws, stages and uploads every locale to the Mac app's editable version.
- **The App Store's are uploaded by hand, from a Mac.** Their captures need the simulator and a
  look before they go anywhere, so the release no longer renders them: App Store Connect copies the
  previous version's screenshots onto a new version, which the release creates right after its
  gate (`ios-prepare-version`), and `ios-submit` submits with those. To refresh them, while the
  version is editable (before the release submits it, or with `submit_ios_for_review` off):
  `APP_VERSION=X.Y.Z fastlane ios prepare_version` if the release hasn't created it yet, then
  `APP_VERSION=X.Y.Z fastlane ios upload_screenshots`, which captures, draws, stages and uploads
  every locale, then tidies the shelves. A submitted version's screenshots are locked, and the
  `submit` lane leaves the build unsubmitted while a locale has none at all.
- **Rendering and uploading can be separate.** Play's workflow renders on one job and uploads on
  others, with the images handed over as the `store-screenshots` artifact: the render is the slow
  half and the store's API the one that fails, so retrying a failed upload sends the images that
  were already rendered. `skip_render:true` makes either `upload_screenshots` lane upload what is
  already staged. Either way they refuse to upload from an empty folder: both stores replace the
  listing's screenshots with what is staged, so that would wipe it.
- **A locale can be uploaded alone.** Both lanes take `locale:<code>` (`fastlane android
  upload_screenshots skip_render:true locale:es-419`) and then touch that locale alone, so a locale
  the store refused is the only one sent again; Play's workflow runs one job per locale, one after
  the other: Play keeps a single edit active per app, so two uploads at once would step on each
  other's.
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
  way. To look at the App Store images between releases, run `frame-app-store.sh` on a Mac.
- **Duplicates on App Store Connect are removed after the last upload, and the shelves sorted.**
  `deliver` re-uploads a screenshot when App Store Connect has not yet published its checksum, so
  a shelf can end up with the same file twice; `fastlane ios finish_screenshots` walks the editable
  version once every locale is in, drops every later copy, puts every shelf in file-name order (trying a
  shelf again for a little while when App Store Connect has not finished deleting a copy), then
  checks that no locale was left without screenshots. A shelf it can't tidy up doesn't stop the
  others. For every locale at once, `fastlane ios upload_screenshots` does all of it itself; after
  per-locale uploads, run `fastlane ios finish_screenshots`.
- **Create the App Store version before capturing the screenshots.** Creating a version,
  App Store Connect copies the previous version's screenshots into it, and keeps at it for a while.
  In 2.13.0 the first upload created the version and deleted en-US while the copy was still
  running: each en-US shelf kept a stray copy, App Store Connect refused to reorder those shelves,
  and since `deliver` reorders every locale's shelves at the end of each upload, all four locales'
  uploads failed though every screenshot had landed. So the release's `ios-prepare-version` runs
  `fastlane ios prepare_version` right after the gate, and the copy is over long before the first
  upload; run it by hand first when the release hasn't. Should a stray still get through, the upload carries on
  past `deliver`'s refused sort, and `finish_screenshots` removes it and sorts, provided it sits
  behind the new screenshot.
- **"Screenshot Set Already Exists!" is retried in place.** `deliver` deletes a locale's
  screenshots before it uploads, and App Store Connect can still hold a deleted screenshot set when
  `deliver` recreates it. The iOS lane waits 30 seconds and runs the upload again, up to three
  attempts. If the race outlasts them, the lane names the locale left empty: upload it again
  with `locale:<code>`. Until then the `submit` lane won't submit the build.

The Play service account needs the **Manage store presence** permission for listing uploads;
release permissions alone let AAB uploads through while screenshot validation fails with "the
caller does not have permission".
