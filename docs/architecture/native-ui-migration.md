## Native UI migration

The app is moving from one Compose Multiplatform UI to a native UI per platform, following the architecture of
[Blitz Split](https://github.com/Quartel-Enterprise/blitz-split-client). Domain, data and the ViewModels stay in
Kotlin Multiplatform; only the drawing changes.

| Platform | Target UI |
| --- | --- |
| Android | Jetpack Compose with Material 3 Expressive, Navigation 3 |
| iOS, iPadOS and macOS | SwiftUI, one XcodeGen project with an iOS and a macOS target |
| Web | Vite, React, TypeScript, Tailwind and shadcn/ui over a JS library built from `:shared` |

Linux and Windows have no app of their own: their users use the web app. Every UI adapts to foldables, dual screens, tablets and iPads. The visible
UI may change wherever it makes the app follow the platform's guidelines (Material, the Human Interface Guidelines,
the web's conventions).

### Steps

The migration is incremental: each step is a series of small pull requests, and the app keeps working on every
platform after each one.

1. **Shared foundation.** ViewModels, `UiState`, `UiEvent` and `UiAction` become plain Kotlin with no Compose type
   (no `StringResource`, `Color` or `ImageVector`: each UI maps an enum to its own text and icon). A picture the
   state carries, such as a picked photo, is an `EncodedImage` (`:core:image`): its encoded bytes and upright size,
   read by `ReadEncodedImage`, which refuses files over a size limit. Each UI decodes it into its own image type, once
   per screen: Compose with `rememberDecodedImage` (decoding, ready or failed), which caps it at 2048 px off the main
   thread; SwiftUI with `UIImage(data:)` over the bytes `NativeBytes` hands it as `Data`, keyed by the byte array so a
   new state with the same photo doesn't decode it again. The ViewModel only read the header, so a screen whose decode
   fails sends the ViewModel an `On…DecodeFailed` event to fall back. Pixel work such as the avatar crop goes through `AvatarImageCropper`, which
   takes and returns bytes.
   `:core:presentation` holds the bridge Swift and JS use to reach them (`FlowWatcher`, `Watch`, `ViewModelHolder`,
   see Blitz Split's [state management](https://github.com/Quartel-Enterprise/blitz-split-client/blob/main/docs/architecture/state-management.md#the-bridge)).
   Navigation becomes a shared back stack the ViewModels drive, which each UI draws. `:shared` becomes the
   composition root that builds the Apple framework and the JS library. The web needs a `js` target with
   `@JsExport` for that: Kotlin/Wasm can't export generic classes, `fun interface`s or lambdas, so the modules the
   web reaches gain a `js` target next to (and later instead of) `wasmJs`. Every multiplatform module now has both
   targets: web code goes in `webMain`, which both share, and `:shared` builds the `shared` JS library with
   TypeScript definitions (`./gradlew :shared:jsBrowserProductionLibraryDistribution`). A module whose build adds its
   own `dependsOn` edges turns off the default hierarchy, so it calls `dependWebTargetsOnWebMain()` (build-logic)
   to wire `jsMain` and `wasmJsMain` to `webMain`. The js target builds ES modules, so `import.meta.url` (the Room
   worker) keeps working once the React app bundles the library.
2. **Android native.** The composables move out of the shared feature modules into Android modules with a design
   system on Material 3 Expressive, laid out like Blitz Split's `android/`:
   - `android/designsystem` holds the theme (`ExpressiveTheme`, Material 3 Expressive over the app's color scheme)
     and the components every screen shares, including the date and time labels (`date` package: medium date, time
     on the system 12/24-hour setting, relative days such as Today or 3 days ago) and their strings.
   - `android/feature/<name>` holds one feature's screen: a `<Name>Content` composable that takes the shared
     ViewModel's state and `onEvent`, its strings in Android `res/values*/strings.xml` (`R.string`), and a
     `<Route>.toNavEntry()` that builds the Navigation 3 entry with the shared ViewModel from Koin.
     Book content is the exception: book names, book group titles and synopses (66 books in every language) stay in
     the shared Compose resources, and native screens read them from there until step 4 gives them one native home.
   - Every module applies the `bibleplanner.android.compose` convention plugin, which adds Compose and the Material
     icons, and to every feature module Koin, Navigation 3, the design system and `android/navigation`. Material 3 comes from the androidx artifact, the only one whose Expressive APIs are
     public; Compose Multiplatform's Android build already depends on it, so both resolve to one library.
   - Each feature module registers itself, so screens can land in parallel pull requests without touching a shared
     file: `settings.gradle.kts` includes every directory under `android/feature`, `:androidApp` depends on all of
     them, and the module lists its `NativeEntryFactory` (`android/navigation`, the class that turns its route into
     `toNavEntry()`) in `src/main/resources/META-INF/services/com.quare.bibleplanner.android.navigation.NativeEntryFactory`.
     The convention plugin fails the build when that file is missing or lists no factory from the module's own package.
   - `:androidApp` binds a `RequiredNativeEntryProvider` (`:core:navigation`) that asks the factories
     `ServiceLoader` finds and fails for a key none of them draws. Every route and main tab has a native screen, so
     the native root (see step 4) draws only these entries and never builds the shared ones on Android. iOS and the web bind
     a `NativeEntryProvider` instead (or nothing), which `RootAppNavDisplay` asks first before falling back to the
     shared entry, until step 4. It is a Koin binding rather than a parameter, so the shared end-to-end flows, whose
     Koin graph binds neither, keep driving the shared screens through `MainActivity`. The shared ViewModel
     becomes `public` with an `internal` constructor so the Android module can name it.
   - The tabs follow the same rule one level down: `android/feature/main` draws the tab bar or rail and runs the
     inner `NavDisplay`, which asks the `RequiredNativeEntryProvider` for each tab key. Each tab draws only its
     body. On narrow screens the bar hides on scroll like the shared one: the tabs draw under it and pad their
     scrolling content's end by `LocalHostedTabBarHeight`, while `LocalHostedTabBarHeightOffset` says how far it
     slid away, so `ReserveHostedTabBarHeightEffect` keeps snackbars and FABs on its visible top. A tab that jumps
     its list in code calls `LocalRevealHostedTabBar` to bring the hidden bar back. A tab keeps its shared elements
     toward root screens with `LocalSharedTransitionScope` (`android/designsystem`) and
     `LocalMainEntryAnimatedContentScope` (`android/navigation`), the root entry's scope that the main screen provides, since the factory only gets the
     tab's key.
   - `assertModuleGraph` keeps them on top: nothing shared depends on `:android:*`, an Android feature never
     depends on another one, and none depends on `:shared`. jscpd doesn't scan `android/` while its screens
     still duplicate the Compose Multiplatform ones they replace.
3. **SwiftUI and React**, one feature at a time, starting with the reading flow (main, reading plan, day, read,
   books). Until a screen is migrated, iOS shows its Compose version. The React app lives in `web/`, next to the
   Compose one in `webApp/` (see [The React web app](#the-react-web-app)).
4. **Removing the old UI.** Compose Multiplatform leaves iOS and the web. The JVM desktop app is already gone: the
   macOS app replaced it on the Mac, and the web app on Windows and Linux. The `jvm` target stays, since the unit
   tests, the shared end-to-end flows and `agent-cli` run on it.
   First `android/*` stops depending on the shared Compose UI modules (`:ui:*`). `android/designsystem` now owns
   the Compose helpers the native screens use: `TransitionScopes` and its shared element modifiers moved there, since
   no shared screen used them, while `ActionCollector`, `SharedTransitionModifierFactory`, `asStable` and
   `toClipEntry` are copies, as the shared screens still use the originals until they are deleted. The shared element
   keys both factories build come from `SharedElementKeys` (`:core:presentation`). What isn't Compose goes down to
   `:core:presentation`: `AppSnackbarController` and `AppSnackbarMessage`, whose `Resource` case holds the string's
   key and a `loadText` lambda instead of a `StringResource` (`StringResource.toSnackbarMessage` in `:ui:utils`
   builds one), so the shared screens keep their own Compose strings and the root still reads them only as the
   message shows.
   Android then gets its own root: `:androidApp` binds `NativeAppRoot` (`:shared` `androidMain`), which
   `MainActivity` draws in place of `AppRoot` (the shared end-to-end flows run on the JVM only;
   `:androidApp`'s device flows bind it, see [End-to-end flows](../testing/end-to-end-tests.md#on-the-native-android-root)).
   `AndroidAppRoot` follows the theme, language and foreground through `AppViewModel` as `AppRoot` does, and draws
   the native entries through `AndroidRootNavDisplay` (`android/navigation`), the native take on
   `RootAppNavDisplay`: it follows the `Navigator`, tracks destinations, keeps the stack across recreation, lays the
   entries out with its own sheet, study panel and verse selection scenes, shows `AppSnackbarController`'s messages,
   and provides the locals the screens read. Its scenes are copies of `:core:navigation`'s, which leave with the
   Compose root. The day study background card
   (`android/feature/day_study`), the in-app update download card (`android/feature/in_app_update`) and the pending
   Bible updates prompt (`android/feature/bible_version`) are native, reusing the shared ViewModels, and the root
   draws the cards below and above the snackbar as the Compose root does.
   Then `android/*` and `:androidApp` stop reading `:ui:utils`. The locals the native root provides and its screens
   read (`LocalIsWideLayout`, the main screen's bottom bar and FAB states, the hosted tab bar's height, offset and
   reveal, `LocalSharedTransitionScope`), the sheet's exit animation and close guard, and `highlightText` are copies
   in `android/designsystem`, and the Material navigation transitions are a copy in `android/navigation`. The hosted
   tab bar's height, offset and reveal and `LocalSharedTransitionScope` had no shared provider, so they left
   `:ui:utils` (the shared reading plan stops calling the reveal, which did nothing), which keeps the bar clearance
   math its shared `MainTabScaffold` reads. The month labels and relative dates read the `android/designsystem` date
   labels instead of the shared Compose resources. `TrackedViewModel` and `UiEvent`, which every shared ViewModel and
   its events extend, then moved to `:core:presentation`, which every feature exposes, so the native screens call
   those ViewModels without `:ui:utils`.
   Then `android/*` and `:androidApp` drop `:ui:component`, and `assertModuleGraph` keeps them off it. The highlight swatch and background colors, the hue and
   lightness color picker and `megabytesText` are copies in `android/designsystem`, the last one reading its format
   from Android res; each copy and its `:ui:component` original say to keep them in sync until `:ui:component` is
   deleted.
   Then `android/*` and `:androidApp` drop `:ui:theme`. `android/designsystem` has a copy of `AppTheme` and its six
   color schemes, which takes the app's `Theme` as a parameter since no native screen reads `LocalTheme`, and of
   `LocalDynamicColorScheme`, which the theme picker reads to preview Material You. The reader and share card fonts
   are copies in its `res/font`, so the APK carries them twice until the shared Compose UI leaves Android.
   `ReaderFont` and `ShareCardFont`, which the shared ViewModels expose, moved to `:core:model`.
   Then `android/designsystem` drops its last `api` dependency on `:ui:utils`, so no `android/*` module or
   `:androidApp` depends directly on a `:ui:*` module, and `assertModuleGraph` keeps them off all of them.
   `:androidApp` still reaches `:ui:theme` and `:ui:utils` through `:shared`'s `api` edges until the shared
   Compose UI leaves Android.
   On iOS it starts with a SwiftUI root that draws the shared back stack without Compose, the default now, with the
   Compose root still selectable for one release (see [The SwiftUI root](#the-swiftui-root)).
   The website switches to the React app, with placeholders for the few routes it doesn't draw yet: the `web-site`
   workflow builds `web/` with the production keys (`scripts/build_web_site.sh`) and deploys it to Cloudflare Pages, in place of
   `:webApp`'s wasm build (see [CI](../ci.md#react-web-app)). `webApp/` and the `wasmJs` targets stay until the
   React site is live, and leave in a later change.

Shared repositories for what Bible Planner and Blitz Split have in common come after step 4.

The shared Compose UI draws plain Material 3 on every platform: the native look on iOS comes from the SwiftUI
screens, not from Compose. So it names no library without a macOS artifact: no adaptive component library (Calf was
removed), and `Modifier.shimmer()` in `:ui:component` is drawn locally rather than by compose-shimmer, which only the
native Android screens in `android/` still use. SF Symbol names stay plain strings (`AppIcon.sfSymbol`) for the iOS
icon painter.

### Making a screen reachable from Swift

A screen is ready for its SwiftUI version once Swift can create its ViewModel and watch it:

1. The ViewModel is `public` with an `internal constructor`, so Koin keeps building it while its dependencies stay
   `internal`. Its `UiState`, `UiEvent`, `UiAction` and every type they reference become `public` too.
2. The ViewModel exposes `stateWatcher` and `actionWatcher`, `FlowWatcher`s over `uiState` and `uiAction` built with
   `viewModelScope`. The feature module takes `:core:presentation` as an `api` dependency.
3. `:shared` exports the feature module in the `Shared` framework (with every module whose types its `UiState`,
   `UiEvent` or `UiAction` use, such as `:core:model`, so Swift sees them without a module prefix), and `NativeViewModels` (in `appleMain`) gains a
   `create<Screen>()` function returning the screen's `ViewModelHolder`.

Swift then keeps the holder for the screen's lifetime, calls `onEvent` on its ViewModel, and calls `clear()` when the
screen goes away.

### Drawing a screen in SwiftUI

The Compose root (which `-useComposeRoot YES` still selects on iOS) hosts each SwiftUI screen in its place, and the
SwiftUI root draws the same screens:

- `NativeScreenFactory` (`:shared` `appleMain`) has one function per SwiftUI screen, which Swift implements
  (`SwiftUINativeScreenFactory`) and passes into `MainViewController`. Each returns a `NativeScreen`: the
  screen's `UIViewController` and a `dispose()` that clears its `ViewModelHolder`.
- `NativeScreenContent` hosts that view controller and keeps the `NativeScreen` in the entry's
  `ViewModelStore`, so it lives exactly as long as the Compose ViewModel it replaces: switching tabs keeps it,
  and leaving the entry for good calls `dispose()`.
- A main tab goes through `NativeTabContentProvider` (`:core:navigation`): the shared main screen still draws
  the tab bar, so `RootMainTabEntries` swaps only the tab's body inside `MainTabScaffold`. A root route goes
  through `NativeEntryProvider`, like the annotations screen.
- The SwiftUI screen keeps its `ViewModelHolder`, watches `stateWatcher` and `actionWatcher`, sends every
  `UiEvent` through `onEvent`, and lets the ViewModel navigate through the shared back stack. Its strings live
  in the app's `<lang>.lproj` tables (`ReadingPlan.strings`, plurals in `.stringsdict`), read through
  `NativeLocalization`, which follows the in-app language the app language screen sets at run time.
  `scripts/check_ios_translations.py` checks that every table has the same keys and format specifiers in `en`,
  `pt-BR` and `es`. Book names, book group titles and testament titles stay in the shared Compose resources until
  step 4: Swift loads them through `NativeBookNames` (`:shared` `appleMain`), group titles keyed by
  `NativeBookNames.getGroupKey` (a constant per group, `BookGroup.key`), since a sealed interface reaches Swift as a
  protocol.
- The Plans tab (`ReadingPlan`) and the Books tab (`Books`) are drawn this way. Both follow the in-app language with
  `followingAppLanguage` (`AppLanguageObserver.swift`). SwiftUI's `Menu` and `Picker` don't report opening or
  closing, so the SwiftUI screens never send a ViewModel's menu open and dismiss events, and their analytics events
  say so.
- Kotlin enums reach Swift as classes, so the screen mirrors each one by `name` in a Swift enum
  (`PlanModeKind`) to map it to text and an SF Symbol with an exhaustive `switch`.
- The `iosApp` folder is a synchronized group in the Xcode project, so new Swift files and `.lproj` tables
  need no `project.pbxproj` change.
- The Day screen (`Day`) is the first root route drawn this way. `IosNativeEntryProvider` builds its entry with
  the `getDayStudyMainPane()` metadata, keeps the screen with `rememberNativeScreen`, and hands it the shared root's
  `LocalIsWideLayout` through `NativeWideLayoutScreen.onWideLayoutChange`: the study panel opens beside the day by the
  root's width, which the SwiftUI screen can't measure from inside its pane. The reader and the studies get the width
  through the same interface, a `NativeScreen` that is also `NativeWideLayoutAware`, the one interface a sheet that
  needs the width (the reader appearance) implements too, and `WideLayoutEffect` sends it. Each of these screens also gets the
  width as it is built (`createDayScreen(route, isWide)` and the studies' factory functions), since `WideLayoutEffect`
  only reaches it after the first frame: a study beside the other pane never shows its bar, and a wide day never shows
  the study card. The day study card (`Day/DayStudyCardSection`) is drawn in SwiftUI too, on narrow screens only as in
  Compose: `DayStudyCardModel` keeps `DayStudyViewModel`, builds it the first time the card shows and sends it
  `OnStart` whenever the day's passages change, with the label from `NativeBookNames.loadReadingLabel`; the card's
  actions reach `DayViewModel` as the same `DayUiEvent`s the Compose card sends (the study route, the paywall, the
  login warning, and the offline and wait notices, which the day shows as an alert). While the quota loads, the badge
  of a study to generate shows a redacted placeholder, here and in the day study's hero. `DayUiState.Loaded` offers `passageRows` and `dayIndex`, since Swift doesn't see `:core:plan` and a
  `Map` keyed by `Pair` reaches it with boxed keys.
- The paywall (`Pro/PaywallView`) is a root route drawn the same way, with `NativeScreenContent`; a failed purchase
  shows an alert in place of the Compose snackbar. The sheets and dialogs around it (paywall teaser, study unlock,
  free notes limit, congrats, subscription details, donation, PIX QR code) are drawn as [SwiftUI sheets](#swiftui-sheets).
- The reader (`Read`) is a root route too, built with the `getReaderPane()` metadata so the verse selection and
  study panel scenes still find it: tapping a verse selects it, and the shared selection panel (highlight, note,
  share, copy) opens over the SwiftUI text. `createReadScreen` also gets a `NativeReadHost`, through which the
  screen tells the root around it what only SwiftUI knows: its bottom bar's height (zero in vertical reading, and on
  wide windows once the chapter loaded), which
  the Compose entry reserves with `ReserveBottomOverlayHeightEffect` and the SwiftUI root keeps its snackbar above.
  The day completion banner over the bar is the reader's own SwiftUI view (`Read/DayCompletionBannerView`), over
  `DayReadingCompleteBannerViewModel`, one per day the reader offers it (`ReadUiState.dayCompletionBanner`); its
  dismissal goes to the reader as `OnDayCompletionBannerDismissed`. `ReadHeaderUiModel.loadedVersionAbbreviation` unwraps the `Loadable` the framework doesn't
  export. The reader fonts ship only in the Compose resources, so `NativeReaderFonts.load` hands Swift each font
  file's bytes (`ReaderFont.fontResource` maps the setting to its file) and `ReaderFontRegistry` registers them with
  Core Text off the main actor; the closest system design stands in only while a font loads or when its file fails to.
- Listening is drawn in SwiftUI too. The reader watches its own `ReadListeningViewModel` beside `ReadViewModel`
  (`stateWatcher`, and `actionWatcher` for the sleep timer's notice), so the same remote config gate
  (`ReadListeningUiState.isAvailable`) shows the listen buttons, the mini player, the word being read and the finish
  offer. `:core:chapter_listening` is exported, since its status and sleep timer enums reach Swift through the
  state. `ListeningPlayerUiModel` exposes its times as clock text and the word being read as plain offsets
  (`spokenWordSpan`), because a `Duration` and an `IntRange` don't reach Swift usable. The player route's entry
  keeps the sheet scene's `getSheetPane()` metadata, but its `NativeListeningPlayerScreen` presents a native page
  sheet instead of a Compose one: `SheetExitAnimationEffect` asks it to slide the sheet away (`dismissSheet`) or back
  (`presentSheet`), and a swipe down sends `OnDismiss`. The speed options and the slider's mapping of a fraction to a
  verse live in `ChapterListeningPlayerViewModel` (`speedOptions`, `OnSeek(fraction)`), so both apps share them.
- The verse selection panel (`Verse`) is drawn in SwiftUI over the SwiftUI reader. Its entry keeps the
  `getVerseSelectionPane()` metadata and the shared entry's instant transitions, so `VerseSelectionSceneStrategy` still
  puts it beside the reader on wide screens, where it fills the pane, and over the reader's bottom on narrow ones.
  There Compose can't wrap a hosted view's content, so the panel reports its height (home indicator included) through
  `NativeVerseSelectionHost` and the entry sizes its view to it, at most 90% of the screen, which leaves the reader
  above it taking the taps that grow the selection. `NativeVerseSelectionScreen.onWideLayoutChange` hands it the
  shared root's `LocalIsWideLayout`, and on narrow screens it slides in, follows a drag on its grabber and slides away
  before sending `OnClearSelectionClick`, as the Compose panel does. `stateWatcher` skips the null state, since an
  emptied selection pops the panel's route. `VerseSelectionUiState.verseNumbersLabel` gives Swift the verses part of
  the reference ("1-3, 5"), and a copy shows the root's snackbar through `NativeSnackbar`.
- The book details screen (`BookDetails`) is a root route too. Its synopsis and the day reading complete's reading
  label ("Genesis 1-3, Mark 1", what the study is generated with) come from the shared Compose resources through
  `NativeBookNames.loadSynopsis` and `loadReadingLabel`. "Mark all as unread" asks first, in a system alert the
  screen shows by itself, and sends `OnUnmarkAllConfirm` only once confirmed, so a cancelled alert reaches neither
  the ViewModel nor analytics; "Mark all as read" still acts at once, through `OnMarkAllReadClick`.
  `OnToggleAllChapters` is for a screen that draws the shared question (`isConfirmingUnmarkAll`), as Android and the
  web do: on a finished book it only opens it.
- The annotations screen (`Annotations`) is a root route too. Its search is the system search field, its type
  filter a segmented control, and its book and period filters SwiftUI `Menu`s, which send only the option picked: the
  menu, row menu and search clear events the Compose dropdowns and field send never come from iOS, and their analytics
  events say so. A row opens its chapter on a tap and its actions (open in chapter, add or edit note, share, remove)
  from its menu, a long press or a swipe; the removal still asks first. The custom period is a sheet with a start and an
  end date picker that sends the same UTC midnights as Material's range picker (`DayPickerDates`). The removal notice
  goes to the root's snackbar through `NativeSnackbar`, since the Compose root draws it over a root route. A passage's
  verses read like everywhere else ("1-3, 5") through `NativeVerseReferences`.
- The chapter study (`Study/ChapterStudyView`) and the day study (`Study/DayStudyView`) are root routes too, built
  with the `getChapterStudyPane()` and `getDayStudyDetailPane()` metadata so the study panel scene still puts them
  beside the reader and the day on wide screens. Their entries hand the screen the root's `LocalIsWideLayout` through
  `NativeWideLayoutScreen.onWideLayoutChange`: beside the other pane the screen hides its navigation bar (the day study shows
  its own header instead), and the chapter study sends `ChapterStudyUiEvent.OnWidthClassChanged` so an outline tap
  keeps the study open. Both read their `Loadable`s through `NativeLoadable` and their text from `Study.strings`;
  the chapter study's reference ("Genesis 3") comes resolved in `ChapterStudyUiState.chapterLabel`
  (null while loading or after a failure, when Swift formats its own). The
  study's sections are SwiftUI views over the shared models (the AI writes plain text, not markdown): the day study's
  tabs are a segmented control instead of a swipeable pager (each tab starts at its top, but what was expanded on it
  stays expanded, as the pager keeps its pages), its chapters and questions expand on a tap, and the
  chapter study's Chat button floats at the bottom like the Compose FAB. The day study's notices (free limit reached,
  wait for other studies) go to the root's snackbar through `NativeSnackbar`, which also shows them beside the day,
  where the Compose pane had no snackbar host. A study generated before opens by itself, as the shared pane does.
- The card that follows the day studies generating in the background (`Study/DayStudyBackgroundGenerationView`)
  is drawn in SwiftUI over the shared root. `RootAppNavDisplay` draws whatever `NativeDayStudyBackgroundOverlay`
  (`:core:navigation`) is bound in place of the shared overlay, handing it the root's wide layout, and iOS binds
  `IosDayStudyBackgroundOverlay`, which places the card where the shared one goes (`DayStudyBackgroundCardLayout`:
  bottom right on wide windows, above the tab bar on narrow ones) and hides the main FAB while it shows. A job's phase
  reaches Swift as `DayStudyBackgroundGenerationUiState.phaseIndexOf`. A view hosted over the whole root would take every tap, so the card reports through
  `NativeOverlayCardHost` whether it shows and how tall it is, and Compose hosts its view at that height only while
  either says so: the card slides up once it knows its height, and slides away before it reports zero.
- The AI chat (`Chat`) is a root route too. The screen sends the same `ChatUiEvent`s as Compose, so sending, retrying,
  the suggestions, the paywall from the locked composer and the login warning for a signed-out send all go through
  `ChatViewModel`, and its back button pops the route once through `NativeNavigator`, as the Compose entry does.
  `createChatScreen` gets a `NativeBottomOverlayHost`, to which the screen reports its composer's height, so the entry
  keeps the root's snackbars above it with `ReserveBottomOverlayHeightEffect`, as the Compose screen does. The thread
  follows its end while an answer streams until the user drags it (`onScrollPhaseChange`), and scrolls on
  `ChatUiAction.ScrollToBottom` only while it follows, as Android's `ChatScrollEffect` does. The history is a sheet
  with the system search field, or on a wide screen a column beside the thread (`ChatHistoryColumn`, below); rename
  is a system alert with a text field and delete a confirmation alert, opened from a row's swipe actions or context
  menu, so the row actions toggle (`OnConversationActionsToggle`), which only expands the Compose row, never comes
  from iOS. History section months come from the system calendar (`RelativeDateText.monthName`).

### Colors in SwiftUI

The brand is one color on Apple platforms: `AccentColor` (the logo's blue, with dark and high contrast variants), in
the app's asset catalog, which the Mac target shares, and in the widget's. Everything else is a system color (labels,
backgrounds, fills, separators, system red for a destructive action), so the screens follow the system's appearance
and accessibility settings.

- On iOS the app's window takes the accent as its tint (`WindowAccentTint` in `ContentView`, and `NativeNotice` for
  its own window): each screen is a hosting controller UIKit shows in a window, whose tint stays the system's blue
  whatever the target's global accent color names. `UIWindow.appearance().tintColor` doesn't reach it either, so a
  new `UIWindow` sets its own tint. The Mac takes the catalog color by itself, when the system's accent is Multicolor.
- State is drawn in the tint: a read day or chapter, a completed week or book, progress, a favorite, a selected
  option. No green for done, no orange for late (a neutral label), no gold for Pro.
- A `Toggle` drawn as a switch takes `.tint(.accentColor)`, since the system's default is green.
- `StreakGold` is the one other named color, for the streak's flame only: never for text, which it can't carry in
  the light appearance. With Increase Contrast on it darkens to keep 3:1 on a white row.
- Verse highlight colors, the share card's gradients and the donation methods' own brand colors are content, not
  theme, and stay as they are.
- The Bible download Live Activity draws on its own dark surface in every appearance, so it uses the accent's dark
  value as a literal rather than `AccentColor`.

### Liquid Glass and bars in SwiftUI

The screens follow Liquid Glass by the rules iOS 27 and macOS 27 give it, on deployment targets (iOS 18, macOS 15)
that have none of it. The material itself arrived with iOS 26 and macOS 26, which is what the availability checks
name:

- Glass is the system's, on navigation and controls only: the bars, the tab bar, menus, alerts and half-height
  sheets draw it by themselves. Content (cards, rows, the reader's text) never sits on glass, and nothing depends on
  seeing through it, since the user can turn its transparency down. The reader's mini player is a control, not
  content, so it floats as a glass card (`glassCard(cornerRadius:)`).
- A screen never checks the system version. `LiquidGlass.swift` names each role and draws the glass where it exists
  and the earlier material elsewhere: `floatingGlassButtonStyle()` for a control that floats over the content (the
  reading plan's shortcut to the active day, above the tab bar on an iPhone) and `BarSymbol.more` for the overflow
  menu's symbol in a bar. A new glass API goes there, behind `#available`, with its fallback. The root draws its
  snackbar and the background study card over the tabs, in the same place, so it reports the room they take
  (`RootBottomOverlay`) and a floating control sits above it.
- One accent per screen: only the main action is `.borderedProminent`, and it stays in the content, never inside a
  glass bar's group of items. The one exception is a wide reader, which has no bottom bar: its read button is a
  navigation bar item of its own, apart from the group. The buttons around it are `.bordered` or `.borderless`.
- A root tab has no large title, since the tab bar names it: `SwiftUITabScreen(usesLargeTitle: false)`. Plans
  and Books are drawn this way, with `BarSymbol.more` and `BarSymbol.filter(isActive:)` in their bars; Profile, with
  no bar item, hides its bar. Books keeps the system's search field, which an iPhone always shows under the bar's buttons
  (`toolbarPrincipal` and a default search toolbar item both leave it there), with the title removed. An iPhone's
  bar then holds the screen's main control as the `.principal` item (the plan order). Two things to know about that
  item: `ViewThatFits` draws nothing in a bar, which offers its items no size, and `toolbar(removing: .title)`
  removes the principal item too, so it is only for a bar that shows neither.
- An iPhone on its side (`verticalSizeClass == .compact`) lays out in two columns, whatever its width class, with
  the compact version of a tall card.
- A list row doesn't stretch across a wide screen: from 600 points the Books list lays each group out as two cards
  side by side, read down the first and then the second (`BookColumns`), in a scroll view, since two `List`s would
  scroll apart. A card drawn by hand takes `GroupedCard.cornerRadius`, the system's own for a grouped section, and a
  row's swipe action becomes its context menu there.
- A list centers its content in a readable column on a wide screen with `readableColumn(maxWidth:)` (the book
  page, Profile): safe area padding, which adds to the list's own margins. `contentMargins(.horizontal, 0, for:
  .scrollContent)` replaces them instead, and takes an inset grouped list's inset away.
- The Day screen's one filled button is the day study card's (generate, view, unlock or subscribe): the card is a
  plain grouped row with a neutral badge, "Mark as read" is the passages section's last row (a toolbar button on the
  Mac, where a passage row ends in its action ("Open") instead of a chevron), the completed date ends in a bordered "Edit", and
  the notes' trash is neutral, since only the alert's confirming button is red.
- The reader's one filled control is the read button. The study button in the navigation bar stands between it and
  the neutral bar buttons: glass with a light wash of the accent and its label in the tint
  (`tintedGlassButtonStyle()`). In paged reading the read button floats at the bottom beside a glass
  group of icons (the chapter before, listen, the chapter after: `glassControlGroup()`), over a fade of the text
  rather than a bar; once read it steps back to a glass capsule in the tint (`floatingSecondaryButtonStyle()`). Laid
  out wide there is no bottom bar: the read button stands in the navigation bar beside the group with listen, the
  appearance and the version, apart from it (`ToolbarSpacer`). The end of a chapter names the chapters before and
  after, the study card there is a button on glass washed with the accent (`tintedGlassCard(cornerRadius:)`, the one
  exception to glass staying on navigation and controls; a plain wash before Liquid Glass), and the mini player floats as a glass
  card (`glassCard(cornerRadius:)`) with tonal controls. Vertical reading, which has no bar, still ends each chapter
  with its read button.
- A study's one filled control is its main action: Generate, Unlock or Subscribe on the offer, Retry on a failure,
  and Chat on an open chapter study, where it floats over a fade of the text; beside the reader, whose read button is
  the filled one, Chat steps back to a bordered capsule in the pane's header (`StudyPaneHeader`). The offer's symbol
  sits on a neutral tile (`AccentIconTile`), its badge is neutral, the bar's reference is secondary, and section
  symbols are outlines in the tint. A study's cards are the grouped card (`studyCard()`), its text column is at most
  680 points wide, and the key verse is the reader's serif straight on the page. The day study's "Ask about this
  reading" card is a button on glass washed with the accent, like the reader's study card. The background study card
  floats as a glass card with nothing filled on it: its symbol is in the tint and "Open" is bordered.
- The chat's one filled control is the send button, a circle beside the field, which floats as a glass capsule over a
  fade of the thread (a bordered field on the Mac). The user's bubble is a light wash of the accent and the
  assistant's a card, each with a small corner toward its side; the context pill, the free questions left and the
  suggestion chips are neutral. Once the free questions run out the subscribe button takes the field's place, and is
  the filled one. In the history, the open conversation takes a neutral selected fill and the rename swipe is gray.
  The history is a sheet, and from 840 points of width on a screen that isn't short (a wide iPad, an open
  iPhone Duo, a Mac window) a column beside the thread (`ChatHistoryColumn`), with a search field of its own and no
  history button in the bar. Both draw the same list, and the column shows the conversations the ViewModel already
  observes, so it sends no event to open.
- The paywall's one filled control is Subscribe, a capsule that floats over a fade of the page rather than on a
  bar. Nothing is gold: the crown is in the tint on a neutral tile, the selected plan is outlined in the tint, and
  the savings badge is neutral. Under the button come the terms a store asks for on the screen that sells a
  subscription: that the selected plan renews by itself and for how much, where the payment happens, and links to the
  Terms of Use and the Privacy Policy (`LegalUrl`). The plans load as a skeleton, and when they fail the card has a
  retry: `PaywallViewModel` loads them once, as it is built, so `PaywallScreenModel.retry` takes a new ViewModel. A
  short screen at least 600 points wide (an iPhone on its side, an open iPhone Duo) lays out in two columns, what Pro
  unlocks beside the plans and the purchase, and a Mac window lays the two plans side by side. While the Mac waits
  for the browser checkout, the screen says where to finish it.
- A sheet that asks for a decision (the paywall teaser, the study unlock, Pro unlocked, donating) has its symbol in
  the tint on a neutral tile (`AccentIconTile`), one filled capsule (`sheetMainButtonStyle()`), a tonal one for the
  second action (`sheetSecondaryButtonStyle()`) and a borderless dismissal. The donation methods take the tint, not
  each service's brand color. The subscription status ends in "Manage subscription", which opens Apple's
  subscriptions page for one bought on the App Store, or in a line naming the store that can change it.
- On iOS and iPadOS the Profile tab has no bar: the tab bar names it, and a band of the bar's material stands under
  the status bar for the rows that scroll behind it. The Mac keeps the title in its window toolbar. Its rows carry an outline symbol in the tint (`ProfileRowSymbol`), never a colored
  tile, and Pro is a row with a crown like the others. Red is for the button that confirms: the Sign out button, the
  "Delete account" row and the symbols of the delete sheets are neutral, while a device's "Sign out" and "Remove
  current photo" stay red, since they act at once. Signed out, Sign in is the one filled control; a session
  error shows no button, since the shared state reports it for a signed-in session too. An account without a photo shows its initials on a neutral circle. The login sheet has a title
  and two capsules, Apple's own button and Google's on a neutral surface with its logo, the only brand colors in the
  app. The photo crop is pure black, and the expanded photo sits on a plain black scrim.
- Annotations has no filled control and no accent of its own: the highlight colors are content, and the only strong
  colors there. A filter menu that is on takes a light wash of the accent with its label in the tint, and a
  passage's symbols off a highlight are neutral. In the release notes both tags are neutral ("Recent" in the label
  color, "Not available yet" a step quieter). The image composer's one filled button is Share; the selected font and
  background are marked in the label color, and Save is a bordered circle that the Mac leaves out while the shared
  save can't write there.
- From 840 points of width, and on an iPhone on its side, the profile lays its sections out in two columns (the
  account, annotations, Pro and the preferences, then the rest). One list can't do that and two would scroll apart,
  so there each section is a card drawn by hand: `ProfileSection` is a list section in the list and that card in
  two columns (`profileUsesCards`), with the same rows in both.
- On a window at least 840 points wide and 500 tall, the theme, the language, the study suggestion and the account
  details open beside the Profile tab, as in the system's Settings, instead of over it. They stay the sheet routes
  they are in the shared back stack: `NativeRootController` draws the sheet route on top (a `SwiftUISheetScreen`
  with a `profilePaneKind`) as the main page's trailing pane, with the width the book beside the Books list takes,
  and doesn't present it. `ProfileSidePane` tells the profile which row to mark and lets it close the open screen
  before it opens another, so the new one takes the pane. The pane closes with its Done button, the Mac's Back
  command or a change of tab, each through the screen's ViewModel. A window that narrows turns it into the sheet; a
  sheet already presented stays one when the window widens. On the Mac the pane leaves the window's toolbar to the
  profile (`setShownInPane`), so `SheetNavigation` draws the title and Done itself there, and Escape closes it. Login, log out, delete account and the other alerts
  stay sheets and alerts over the window.
- From 840 points of width, and on an iPhone on its side, Annotations shows its filters in a column beside the list
  (`AnnotationsFilterColumn`) instead of in the list's first section: the types, the highlight colors, the periods
  and the books as lists of options with their counts, the selected one on a neutral fill with its title in the
  tint. It sends the events the narrow layout's picker and menus send, and the list keeps a readable column of 680
  points beside it.
- Three things the Mac needs said, since AppKit's defaults differ from iOS's. A form lays out in columns, centered,
  unless it takes `.formStyle(.grouped)`, which `SheetNavigation` gives every sheet's content, so a Mac sheet is the
  grouped list iOS draws. A button that is a row of a list or a form would be a push button across the row, so a row
  takes `choiceRowButtonStyle()` (borderless on the Mac, which keeps it in the keyboard's focus order, and the row's own
  style on iOS); `ProfileSection` gives it to every row of the profile's list. And AppKit draws the Sign in with
  Apple button at its own height whatever frame it gets, so on the Mac the Google button takes that height, measured from the button, and the
  Apple one is told to span the width (`sizeThatFits`).
- Loading is a skeleton of the content's shape (`SkeletonBlock`), not a spinner in an empty screen. It pulses
  unless Reduce Motion is on, and the screen labels it once for VoiceOver. `.redacted(reason: .placeholder)` stays
  for a value that loads inside content already on screen, such as the study badge.

### The SwiftUI root

`ContentView` picks the root that draws the app on iOS (`AppRootKind`): the SwiftUI root (`NativeRootView`, the
default) or the Compose root (`MainViewController`), which the `-useComposeRoot YES` launch argument selects for one
release, until the Compose root goes away. Only one of them runs, since only one host per process follows the
`Navigator`'s commands.

The SwiftUI root draws the same `AppBackStack` with the same SwiftUI screens, without the Compose entries around them:

- `NativeRootNavigation` (`:shared` `appleMain`, `nativeui.root`) is the iOS analogue of `RootAppNavDisplay` and the
  web's `NavigationPresenter`: it has `AppBackStack` follow the commands and tracks each destination through the same
  `hostBackStack` (`:shared` `commonMain`) as the web, tracks each tab switch (not on the back stack), takes the root's width (`onWideLayoutChange`, wider than 700 points as in
  Compose, so a day or reader opened wide gets its study companion and a narrowed window drops it), and publishes a
  `NativeRootState` through `stateWatcher`. Each back stack entry is a `NativeRootEntry` that keeps its identity
  while its route stays, so Swift never sees a `NavKey`; `createScreen` builds its screen with the same
  `NativeScreenFactory` functions as `IosNativeEntryProvider` (`NativeRootScreens`).
- The state's layout comes from `toRootLayout` (`:core:model`), which lays the entries out as the Compose scene
  strategies do: overlays (the sheet and dialog routes, shown only while nothing but overlays is above them, as
  `NativeSheetContent` decides, so the listening player, which isn't a native sheet, hides the sheets below it) over
  pages pushed one over another; on wide windows a page holds the day or the
  reader with its study beside it (`StudyPanelScene`), and the verse selection panel joins its reader's page, over
  its bottom on narrow windows and in the study's place on wide ones (`VerseSelectionScene`).
- `NativeRootController` (`iosApp/NativeRoot`) shows the pages in a `UINavigationController` with its bar hidden,
  since every screen brings its own navigation bar in a `UINavigationController`, which neither a SwiftUI
  `NavigationStack` nor another navigation controller can push. A page (`NativeRootPageController`) lays out the
  two panes with the divider the user drags (the share is `DayStudyPanelViewModel`'s, as in Compose) and sizes the
  narrow panel to the height it reports (`NativeVerseSelectionHost`). The sheets present themselves through their
  `NativeSheetScreen` (`present(host:popRoute:)` and `dismissSheet()`), and the listening player from its
  point-sized view, as in the Compose root. Each screen is disposed once its entry leaves the back stack and its
  page has slid away.
- A back swipe the user finishes (an interactive pop, never a page count that differs) pops a page in UIKit and tells
  `NativeRootNavigation.navigateBack()`, so the shared stack stays the
  source of truth (the study beside a day leaves with it); a page with the verse selection panel takes no back
  swipe, since the shared stack would only drop the panel.
- The main route is a SwiftUI `TabView` (`NativeRootTabsView`) over the tabs' SwiftUI screens, each built the first
  time its tab shows; a tap goes through `MainScreenViewModel` as in Compose, which tracks it. On the Mac, the tabs
  sit in the window's sidebar (`.sidebarAdaptable`) instead of segments in the toolbar. Inside the `TabView` a
  `UINavigationController` gets neither the screen's title nor its toolbar, so on iOS `SwiftUITabScreen` hosts each
  tab in a SwiftUI `NavigationStack` under this root, and in `makePageController`'s navigation controller under the
  Compose root.
- `NativeAppSession` does what `AppRoot` does besides drawing: `AppViewModel` starts the app's content, follows the
  foreground and background, and gives the theme the window follows.

- `NativeRootOverlays` gives the SwiftUI root what `RootAppNavDisplay` draws over the screens: the messages of
  `AppSnackbarController` (`snackbarWatcher`, a string resource of a shared Compose screen read as it shows) and the
  background day study card with its `NativeOverlayCardHost`. `NativeRootController` draws them over the pages and
  under the sheets: the snackbar (`NativeRootSnackbar`, one message at a time, a few seconds each, announced to
  VoiceOver, a dismissible one closed by its button or a swipe down) stays above the tab bar on the main page (the tab's safe area,
  `NativeRootTabsModel.bottomInset`) and above the bar of the screen on top, which `NativeReadHost` and
  `NativeBottomOverlayHost` report to the root; the card sits where `DayStudyBackgroundCardLayout` puts it. Each view
  only takes the room its content reports, so the screens below keep their taps. `NativeRootNavigation` opens the
  pending Bible updates prompt when there are new revisions to offer, as `PendingBibleUpdatesPromptOverlay` does. The
  in-app update download progress (`InAppUpdateDownloadOverlay`) has no SwiftUI version: iOS updates through the App
  Store, so its download never starts there.
- The release notes are a SwiftUI screen over `ReleaseNotesViewModel` (`ReleaseNotes/SwiftUIReleaseNotesScreen`,
  `createReleaseNotesScreen`), in both roots.

- A book opened from the Books list shows beside it on a wide window (840 points and at least 500 tall: an iPad on
  its side, an open iPhone Duo, a Mac window), as the Android and web hosts do: the book's route stays a page of the
  shared back stack, and `NativeRootController` draws it on the main page (`bookBesideList`), at the trailing side
  of a narrowed tab view (`NativeRootPageController`'s trailing pane; `BooksSidePane.paneWidth` gives the list 380
  points on an iPad, half an open Duo, and 300 beside the Mac's sidebar). The narrowed list drops to one column by
  itself. The root finds the book by its screen, a `BesideListScreen`: beside the list it closes with an X, and on
  the Mac it leaves the window's title and toolbar to the list (no scene bridging) and draws its own header. One
  book at a time: the list pops the open book before it opens another (`BooksSidePane.closeOpenBook`), and a tab
  switch or the Mac's Back command pops it too. A page pushed from the book (the reader) covers both.
- The pane beside a wide reader shows the chapter's study or the listening player, behind a segmented selector
  (`Read/ReaderSidePanel.swift`). The reader's `ReadListeningViewModel` owns the choice
  (`ReadListeningUiState.sidePanel`, null until the remembered one is read: the pane then draws neither side), and
  the pane is a separate screen (the chapter study's), so the `ReaderPaneCoordinator` singleton links the two: the reader
  mirrors the state into it and sends `OnSidePanelSelect` for a tap on the selector, and reports whether a pane
  shows with `OnSidePanelAvailabilityChange`, when the reader first appears too, since each new ViewModel starts with
  none. The listening side is `ListeningPlayerView(embedded:)` over `createEmbeddedListeningPlayer()`, the player
  that never navigates; with nothing playing it offers to start the reader's chapter. On narrow windows nothing
  changes: listening opens the player's sheet.

- The reader's bar ends in the "More options" menu (`BarSymbol.more`): the annotations, the Bible versions, and
  vertical reading and the reading ruler as menu toggles, checked while on. Each sends
  `ReadUiEvent.OnMoreOptionSelect`, and the ViewModel navigates or flips the setting. A SwiftUI `Menu` doesn't say
  when it opens, so `OnMoreOptionsClick` is never sent. At an accessibility text size in a compact width, the study
  leaves the bar for the menu, and the version shows in the menu's Bible versions entry.

What the SwiftUI root doesn't do yet that the Compose root does:

- The profile tab shows the system symbol, not the user's photo or initials (`MainNavigationIcon.Profile`).
- Going back to the first tab with the forward history `NavTabState` keeps, and the pointer's back and forward
  buttons.

A route the SwiftUI root can't draw shows a page the user can close (`UnsupportedRouteView`).

### Making a screen reachable from React

Members of a Kotlin class that isn't `@JsExport`ed get mangled names in the JS output, and a feature module can't
export its types from `commonMain`, since Kotlin/Wasm only exports functions. So React doesn't reach the ViewModel
itself, as Swift does, but a presenter in `:shared`'s `jsMain` (`com.quare.bibleplanner.bridge`, files marked
`@file:JsExport`), like Blitz Split's:

1. The ViewModel is ready for Swift (above): `public` with an `internal constructor`, and a `stateWatcher`.
2. The presenter (`MainPresenter`) builds the screen's `ViewModelHolder` from Koin, the JS analogue of
   `NativeViewModels.create<Screen>()`.
3. It maps the state to small exported classes of plain values (`JsMainTab`): strings, booleans, numbers, arrays
   and nullable values, with enums and routes as string keys. A sealed type, a `List`, a `Long` or a `Flow` never
   crosses into TypeScript.
4. `observe<Something>(onChange)` watches the `stateWatcher` (or `actionWatcher`) and returns a `JsWatch`, since
   `:core:presentation`'s `Watch` is a common `fun interface`. Each `UiEvent` the web sends becomes a method that
   calls `onEvent`, and `dispose()` clears the holder.

`startBiblePlanner()` starts Koin with the web graph (`initializeKoinForWeb()` in `:shared`'s `webMain`, which the
Compose web app's `main()` calls too) before any presenter is created, and runs `InitializeAppContent` for the page's
lifetime, as the Compose root's `AppViewModel` does elsewhere (it fills the books table, among others). It also
maps the page's visibility (`visibilitychange`) to `AppForegroundStateHolder`, the web's analogue of the lifecycle
events `AppViewModel` receives, since sync subscribes to Realtime, and pulls the account's data, only in the
foreground.
A one-off `UiAction` the web acts on gets its own `observe<Action>(callback)` (`BooksPresenter.observeScrollToTop`),
which React watches with `useAction`; an action that carries a value hands it to the callback
(`DayPresenter.observeMessage`).

### The React web app

`web/` holds the React app: Vite, React and TypeScript (strict), Tailwind with the shadcn/ui tokens of the v2 design
system (shadcn's zinc with the brand primary, light and dark, each in standard, medium and high contrast), shadcn/ui
components in `src/components/ui`
(`components.json`, so `npx shadcn add` works), ESLint and Vitest. It depends on the library
`./gradlew :shared:jsBrowserProductionLibraryDistribution` builds in `shared/build/dist/js/productionLibrary`, as
the local package `bibleplanner-shared` (`file:`), with its TypeScript definitions.
Three things in `vite.config.ts` let Vite bundle it: a plugin that points the Room worker URL
(`bibleplanner-sqlite-worker/worker.js`, a local npm package webpack resolves for `webApp`) at
`core/provider/room/web-worker/worker.js`, a plugin that serves the library's `composeResources` folder in dev and
copies it into the build (the library fetches the reading plans' JSON files and its strings from
`./composeResources/...`), and an alias of Ktor's Node-only `ws` import to the browser's `WebSocket`.
The app installs `@js-joda/core` and `@sqlite.org/sqlite-wasm` itself, at the versions the library and the worker
use, since npm doesn't install the dependencies of a linked build folder.

A screen holds its presenter with the hooks of `src/bridge/usePresenter.ts`:

```tsx
const presenter = usePresenter(() => new MainPresenter())
const tabs = useWatch(presenter, (p, onChange: (tabs: JsMainTab[]) => void) => p.observeTabs(onChange))
```

`usePresenter` creates the presenter in an effect and disposes it on unmount, so StrictMode's second mount never
reuses a cleared ViewModel; `useWatch` mirrors a flow into React state (`null` until the first value) and cancels
its watch on unmount. The hooks are tested with a fake presenter; the Kotlin side is exercised by the app.

User-facing strings live in `src/i18n/messages.ts`, typed so every locale (en, pt-BR, es) has each one, with the
translations the other UIs already use. `useMessages()` reads them; the locale is the app language setting, and until
it loads the first of the browser's languages the app has, and sets `<html lang>`. The theme and language sheets only
store the user's choice, as on the other platforms, where the app root applies it: on the web `AppPreferencesProvider`
watches `AppPreferencesPresenter` (the theme, the contrast and the app language's locale tag), gives the screens their
locale, and sets `<html data-theme>` (the light or dark scheme, the system's for the system theme) and
`<html data-contrast>`, which pick the tokens in `index.css`; an inline script in `index.html` paints the first frame
in the system's scheme. Book names and titles come from the shared Compose resources, which keep following the
browser's language until step 4. `RootErrorBoundary` shows a translated error with a retry instead of
a blank page when a presenter throws (Koin failing to build its ViewModel, say).

The app draws the shared back stack (`src/navigation`). `NavigationPresenter` is the web's host of `AppBackStack`, the
JS analogue of `RootAppNavDisplay`: it has the stack follow the `Navigator`'s commands (one per page, so `App` keeps
exactly one), tracks the destination on top, and reports the entries as `JsRoute`s: an `id` (a number each route keeps
while it is on the stack, since a plain `object` route has no readable `toString()` on JS), a `kind` (`"main"`, `"day"`,
`"delete_notes"`, `"theme"`, `"app_language"`, `"contact_support"`, `"read"`, `"release_notes"`, `"bible_version"`,
`"edit_plan_start_date"`, `"study_suggestion"`, `"reader_appearance"`, `"annotations"`, `"chapter_study"`,
`"day_study"`, `"book_details"`, `"day_reading_complete"`, `"pending_bible_updates"`, `"delete_version"`, `"donation"`,
`"pix_qr"`, `"verse_selection"`, `"verse_note"`, `"delete_highlight_color"`, `"add_notes_free_warning"`, `"chat"`,
`"login"`, `"login_warning"`, `"login_sync_nudge"`, `"paywall"`, `"paywall_teaser"`, `"congrats"`,
`"subscription_details"`, `"account_details"`, `"rename_device"`, `"edit_profile"`, `"edit_name"`,
`"edit_photo_source"`, `"expanded_photo"`, `"crop_photo"`, `"logout"`, `"delete_account"`, `"delete_all_progress"`,
`"share_verse"`, `"share_verse_image"`, or `"unsupported"` for a route the web doesn't draw yet) and the route's
arguments in the field named after its kind (`JsDayRoute`), which the screen's presenter takes back
(`new DayPresenter(route.day)`), so TypeScript never builds a route itself. The presenters' ViewModels push and pop
through the `Navigator` exactly as on the other
platforms; the web never reports a wide layout, so the study opens as a screen of its own, as on a phone.
`NavigationHost` keeps every entry mounted, as each keeps its ViewModel elsewhere, shows the top screen with the dialog
routes above it (`delete_notes`, an alert dialog, and the routes the other UIs draw as sheets, a `SheetDialog` with a
Done button that only sends the dismiss event), and gives a screen that comes back on top its scroll position and
focus. Radix portals dialogs and menus out of the hidden entry, so each entry tells its screen whether it is on top
(`useIsTopScreen`), and a screen's own overlays close while it is covered (`useScreenOverlay` for a menu; the day's date
editor dismisses its picker). A route the web doesn't draw yet shows `UnsupportedRouteScreen`, "not available on the web
yet" with a back button. `HistorySync` keeps the browser history in step: every entry the app pushes adds a history
entry that carries its depth, an app pop goes back in history, and the browser's back and forward buttons pop or re-push
the stack (`NavigationPresenter.navigateBack()` and `navigateForward()` return the new size, so a forward the stack
can't follow is undone). The URL never changes, so a reload starts from the main screen.

The app's frame shows the main screen's tabs as Blitz Split's home does (`src/app/MainNavigation.tsx`): from 768 pixels
wide an icon rail on the left, which widens into a sidebar with the app's name from 1024, and on a phone a bottom
navigation (the snackbar stands on it through `--bottom-bar-height` and centers beside the rail through `--rail-width`,
which `useElementSizeVariable` sets), with the screen that shows beside them, from the tablet up in a panel on the
sidebar surface. `AppFrame` draws it once, around `NavigationHost`, and keeps the tabs (`MainPresenter`) and the
selected one (`MainTabsContext`, which the main screen reads), so the frame stays in place while a screen of the reading
flow opens inside it: the main screen, a day, the reader, the day and chapter studies, the chat, the paywall, the
annotations and the release notes are framed (the reader without the phone's tabs, since it has a bar of its own there,
and the chat too, whose composer needs the height), with the tab they came from still marked (picking it, or another
tab, pops the back stack to the main screen first; a screen the browser's Forward brings back takes its tab with it,
`tabOwning`). The other screens still fill the page: the navigations hide and the elements around the screens stay, so
no screen is mounted again. A framed screen says where it is with a breadcrumb instead of a back button
(`ScreenBreadcrumb` in a `FrameHeader`): each screen names itself by its entry's id (`useScreenLabel`), and the one on
top lists the named
entries under it on the back stack (`useScreenParents`), each a way back to it; a phone keeps the last two names, and a
screen opened from one that has no name there gets a back button before them. A screen leaves its own back event with
its name, and going back one screen, from the breadcrumb or from a tab, sends it (`goBackTo`), so the ViewModel hears it
as it did from the back button. A screen whose ViewModel must hear every way out the app draws (the paywall, whose
dismissal is tracked) asks for its back on any leave: going further back sends it too, and the app pops the rest once
the ViewModel's own pop lands. The navigation names the tab on the desktop and on the phone, so only the tablet, whose
rail draws the icons alone, shows the tab's title over it; the others keep the heading for screen readers.
The Plans tab
(`src/features/reading-plan`, over `ReadingPlanPresenter`) and the Books tab (`src/features/books`, over
`BooksPresenter`) and the Profile tab (`src/features/profile`, over `ProfilePresenter`) switch with plain state, which
unmounts the hidden tab (so its presenter is disposed). The Plans tab's hero leads to the reading as on the other UIs:
its filled button, named after where the reader is in the plan (Start reading, Read now, Read ahead, Continue reading),
opens the day, and a plan that is behind resumes in the reader on the day's first unread chapter (Resume reading,
`OnResumeReadingClick`); marking the day read is the outlined button beside it.
A day of the plan opens the Day screen (`src/features/day`, over `DayPresenter`), and a book its
details route (`src/features/book-details`, over `BookDetailsPresenter`), which is a panel route: `NavigationHost`
hands it to the main screen right below it (`ScreenControls.panel`) instead of drawing it in the main screen's place,
so the main screen stays the one that shows and draws the book inside its frame, beside the books on the desktop (1024+)
and in the tab's place on a tablet or a phone. Picking another book beside the open one pops it first, so the back
stack holds one book, and `usePanelPlace` keeps the page's scroll position and the keyboard focus across the two
layouts. The Day screen is drawn as the v2 design: its title under its week, with asking the AI and marking the day
as outlined buttons, and cards for the passages (a checkbox and a Read button each), the daily study, whose button is
the screen's only filled one, the planned and completed dates, and the notes. The desktop reads the passages and the
notes in a wide column with the study and the dates beside them; a tablet and a phone lead with the study in one
column, and the cards are placed in each layout's order rather than reordered with CSS. The study's card has the
ViewModel the other UIs give it (`DayStudyViewModel`), which `DayPresenter` holds beside the day's and starts with the
day's passages once the day loads, as `DayStudySection` does: the card shows the free quota, Pro or generated badge
beside the title and what generating costs, and its click is the ViewModel's to decide (it starts the study and opens
its screen, opens the one that exists, unlocks or subscribes once the free analyses run out, or asks to log in). The
presenter turns the card's navigation actions into the day's own events, and its notices (offline, others still
generating) show in the day's snackbar. Its notes field
keeps what the user types and skips the state's echoes of it (`useEchoedText`), the completed date is one form with the
browser's date and time inputs that sends the ViewModel's two steps together, and the daily study, the chat and the
reader open through the back stack. The Profile tab follows the SwiftUI one: every row sends its `UiEvent`, so the
theme, app language and contact support sheets (`src/features/preferences`, `src/features/contact-support`) open
through the back stack, as do login, the paywall, the subscription details and the account routes (below), and the
routes the web doesn't draw yet show the placeholder. Its rows are neutral lists in a column of at most 672 pixels (an
icon with no tile, a crown on the Pro row, no gold), the rows that delete included: red is kept for the confirm buttons
of the dialogs that destroy something (deleting the account or the progress, signing out with changes not synced yet),
so the log out button is a plain outlined one, and the icons of those dialogs and the account sheet's log out row are
neutral too. The rows the shared state shows or hides per platform (the privacy options, dynamic colors in the theme
sheet) follow it on JS, except the check for updates, which the web never draws (it is always the latest version), and
links the ViewModels hand over open in a new tab (`openExternalLink`), a `mailto:` one in the email app. A passage opens
the reader (`src/features/read`, over `ReadPresenter`), drawn as the v2 design inside the frame: the chapter's text in a
column of at most 640 pixels, one verse per line, at the appearance settings' size and font (loaded from the shared
Compose resources' font folder), with its highlights and note icons, and muted verse numbers, so the text carries no
accent of its own. What acts on the chapter is drawn twice, each hidden where the
other shows: a row over the text from the tablet up, which stays under the breadcrumb as the text scrolls, and a bar at
the phone's bottom. Both hold the read button, the reader's only filled one until the chapter is read, the study, tonal
(a tint of the primary given over the secondary variant, since shadcn/ui's components stay as they come), the Bible
version and the appearance. The header ends with the More options menu (shadcn/ui's `DropdownMenu`), which sends
`ReadUiEvent.OnMoreOptionsClick` as it opens and `OnMoreOptionSelect` with the entry picked: Annotations, Manage Bible
Versions and Vertical reading, checked while on. The reading ruler's entry is left out, since the web reader doesn't
draw the ruler. The text ends
with the AI study card, on a tinted surface, with what the study costs beside its title (`JsReadState.studyBadges`:
the free analyses left, Pro or generated, known for the chapter in view and the two on each side, so each card of
vertical reading keeps its own), and the chapters before and after, each named. Vertical
reading asks for the chapters before and after as the page reaches its ends and keeps the text in place when one is
added above; each chapter then ends with its own read button, so the row and the bar leave theirs out, and the
chapters around aren't linked.
A click, Enter or Space on a verse selects it (a click that ends selecting text doesn't), with the dotted
underline the apps draw. `ReadPresenter` keeps each chapter's mapped object while the chapter is unchanged (by its
`ChapterRef`), a changed chapter's unchanged verses and the settings likewise, so the memoized `ChapterSection` and
verse rows skip a state change that leaves them alone. The reader leaves out listening, whose audio player has no web implementation
(`UnsupportedChapterAudioPlayer`), the ruler and focused verse aids, and the day completion banner, whose content
comes from the banner's own ViewModel.
The Profile tab's annotations row opens the annotations route (`src/features/annotations`, over
`AnnotationsPresenter`), a screen inside the frame with no accent of its own (neutral filters, no filled button), so the
highlights' colors are the only strong ones: the search field stays visible as in the other UIs' wide layout, so the web
never sends the search's open and close events; the book, period and item menus report opening and dismissal like
Android's dropdowns, but not the close that follows a pick (`useReportedMenu`); the custom range is one form with two
browser date inputs; and a passage opens the reader at its verses through the back stack, and its share sheet (below),
note editor and free notes warning as dialog routes. The day's ask the AI button (and the chapter and day studies, once
drawn) open the AI chat (`src/features/chat`, over `ChatPresenter`), which sends the same `ChatUiEvent`s as Compose, so
sending, retrying, the suggestions, the paywall from the locked composer and the login warning for a signed-out send go
through
`ChatViewModel` (the routes the web doesn't draw yet show the placeholder), and going back from it pops the stack like
the Compose entry's back button. It is drawn inside the frame too, filling what the frame leaves of the window rather
than growing the page (the window's height less the breadcrumb's bar and `--frame-inset`, which the frame sets to what
its panel takes around a screen), so the thread scrolls between the heading and the composer, follows its end while an answer streams until
the user scrolls it (a wheel, a touch, a key or the scroll bar), takes hold again at the end, and scrolls on
`ChatUiAction.ScrollToBottom` only while it follows, as Android's `ChatScrollEffect` does (`useFollowEnd`). The rate
limit's countdown is the ViewModel's `cooldownSeconds`. From 840 pixels wide the history is a column beside the thread
and the heading offers a new conversation and the context; narrower, the heading also offers the history, a sheet from
the end edge. The send button, or the subscribe button that takes its place once the free questions run out, is the
chat's only filled one: the user's bubble is a tint of the primary, and the context pill, the suggestions and the
failure card's retry are neutral. The thread and the composer share a column of at most 680 pixels. Rename and delete
open under a conversation's options button, as in Compose. The composer and the rename field keep what the user types
over the ViewModel's echoes (`useEchoedText`, which the day's notes use too). The other screens come feature by
feature.
A screen's components take the presenter's values through local interfaces (`model.ts`) and its `handle...` methods
through an events interface, so their tests pass plain objects and a fake. Book names
come from the shared Compose resources through `loadBookNames()` and `useBookNames`, and book group and testament
titles through `loadBookTitles()` and `useBookTitles`, read once per page and never copied into `messages.ts`. See
[getting started](../getting-started.md#build-and-run-the-react-web-app) to run it and [CI](../ci.md#react-web-app)
for its checks.

The preference routes are drawn too, and the Profile tab's rows open them (the Bible version, plan start date, study
suggestion and release notes rows), as do the reader's header buttons (its appearance and Bible version). The release
notes (`src/features/release-notes`, over `ReleaseNotesPresenter`) are a screen inside the frame whose GitHub links open
in a new tab, with neutral tags (the latest on the secondary surface, the upcoming outlined). The routes the other UIs
show as a sheet are dialog routes in `NavigationHost`, each in a `SheetDialog` (the title over the content and an
outlined Done button under it, both kept in view while the content scrolls) whose Done only sends the
ViewModel's dismiss event: the Bible versions (`src/features/bible-version`), whose downloads run in the page through
the web graph's `InProcessBibleVersionDownloader`, the study suggestion (`src/features/study-suggestion`), with its
snackbar inside the dialog and the theme sheet's sync switch (`SyncToggle`), and the reader's appearance
(`src/features/reader-appearance`), which offers only what the one-column web reader draws (no reading ruler or focused
verse). The plan start date (`src/features/edit-plan-start-date`) is a dialog with the browser's date input, closed like
the sheets while a screen pushed over it covers it (`useIsTopScreen`). Each sheet sends its first dismissal only
(`useOnce`), since a second would pop the entry below.

The reader's verse actions are dialog routes too. The verse selection panel (`src/features/verse-selection`, over
`VerseSelectionPresenter`) floats over the page's bottom without covering the reader, which keeps taking the clicks that
grow the selection, as the other UIs' non-modal panel does: it sets `--bottom-overlay-height` while it shows
(`useBottomOverlayHeightVariable`), which the reader pads its end with and the snackbar stands on, hides while a screen
pushed over the reader covers it, and closes from its button or Escape, which it listens for on the whole page since
clicking a verse leaves the focus on the verse. The forward history leaves it out, like the custom color removal
(`BackStackController`): both act on state that leaves with them. Its presenter's `dispose()` clears the selection,
so it is kept through StrictMode's remount (`usePresenter` with `isLasting`). A custom color applies on a click and asks for its
removal from its context menu (a right click, a long press on touch, the menu key) or the Delete key, in place of the
other UIs' long press; the picker mixes the color with two range inputs. Copying starts the clipboard write in the click (`beginCopy`), as Safari
requires, finishes it with the text the ViewModel sends, and says so in the app's snackbar (`RootSnackbar`, the web's take on the root snackbar) once the browser's copy
succeeds; sharing opens the share sheet. The verse note
(`src/features/verse-note`) is a dialog with the passage, its text and a textarea that keeps what the user types
(`useEchoedText`), and asks before deleting a stored note; the custom color removal (`src/features/delete-highlight-color`)
is an alert dialog with its two answers (`AlertDialogRoute`), its notice going to the app's snackbar since its dialog
pops right after, and the free notes warning (`src/features/add-notes-free-warning`) a `RouteAlertDialog` like the
day's notes removal.

The book details screen follows the SwiftUI one: its synopsis comes from the shared Compose resources through
`BookDetailsPresenter.loadSynopsis`, and its name and group title through `loadBookNames()` and `loadBookTitles()`.
Unlike it, the web draws the shared "Mark all as unread" question: the button sends `OnToggleAllChapters`, the alert
shows while `isConfirmingUnmarkAll`, and its answer is `OnUnmarkAllConfirm` or `OnUnmarkAllDismiss`.
The day reading complete sheet (`src/features/day-reading-complete`), the pending Bible updates prompt, the delete Bible
version confirmation (`src/features/delete-version`), the donation sheet and its PIX QR code (`src/features/donation`)
are dialog routes. The day reading complete's reading label is written from the state's passages and the book names,
as the Plans tab writes a day's: the study button waits for the names, and when their read fails the label falls
back to each book's id ("GEN 1-3"), as on iOS, so the button stays usable; its offline notice shows in the sheet, and its "won't show again" one in the app's
snackbar (`RootSnackbar`, the web's `AppSnackbarController`), since the sheet closes with it.
`NavigationPresenter` opens the pending Bible updates prompt when `ShouldShowBibleUpdatePromptUseCase` says so, as
`PendingBibleUpdatesPromptOverlay` does in the Compose root. The delete confirmation takes no other answer while
`DeleteVersionViewModel` deletes, and a failed deletion lets the user confirm again. The PIX QR code is the PNG the
other UIs share, read through `PixQrPresenter.loadImage`; the web shares it with the ViewModel's message through the Web
Share API, and offers no share button in a browser without it. The study unlock route stays on the placeholder: it
plays a rewarded video, the web graph's `RewardedAdService` is unsupported (no ad provider), so no shared ViewModel
offers the unlock on JS and the route is never pushed there.

The chapter and day studies are screens too (route kinds `"chapter_study"` and `"day_study"`), opened from the reader's
study button and card and from the day's study row. `ChapterStudyPresenter` and `DayStudyPresenter` word both heroes in
one `JsStudyHero` (badge, subtitle and button keys, the same choices as the Compose heroes), so `src/features/study`
draws the hero with its free quota or Pro badge and lock, the generation's phases, and the offline or generic error with
its retry for both. The chapter study (`src/features/chapter-study`) shows the summary, context, outline (back to the
reader at those verses, as on a phone), people and places, key verse with sharing, cross references (the reader at
them), reflection questions and the AI disclaimer, with an outlined chat button beside its heading; the day study
(`src/features/day-study`) shows its summary, context and questions tabs, with the ask the AI entry on a tinted surface,
and its notices in a snackbar. Both are drawn inside the frame (`StudyPage`): the breadcrumb, then a reading column of
at most 680 pixels headed by the study's title over what it is about, with skeletons in the open study's shape while
it loads. Their badges are the neutral `StudyBadge` and their section labels are muted, so the hero's button is the
only filled one. A day study generated earlier opens on its own: `JsDayStudyState.shouldAutoOpen` carries the condition of the
Compose pane's effect, and the screen sends the same card click. Sharing, the chat and the study unlock still show the
placeholder, but every click sends its `UiEvent`, so analytics stay the same.

The login and paywall routes are drawn too. The login sheet (`src/features/login`, over `LoginPresenter`) is a
`SheetDialog` with a button per provider in its brand's look (Google's on a neutral surface, Apple's in the foreground
color), the last try's error, the terms and Not now. The web graph's sign-in starter (`WebSignInStarter`) sends the page
to the provider's OAuth page through Supabase and back to the site, as the Compose web app does, so the click event
carries only the provider, and no native sign-in result ever reaches the page: the Google account dialog and the result
snackbar the other UIs show never appear on the web. The login warning (`src/features/login-warning`) and the login sync
nudge (`src/features/login-sync-nudge`, with its don't show again checkbox) are alert dialogs, drawn like the delete
notes one with `RouteAlertDialog`. The paywall (`src/features/paywall`, over `PaywallPresenter`) is a screen inside the
frame: its
title, a card with the plans as a radio group and the subscribe button with the restore link, and what Pro unlocks, in
that order in one column on a phone and a tablet, and with the card beside the title and the list on the desktop, with a
snackbar for a failed purchase or restore. The subscribe button is its only filled control (the selected plan is a
primary border on a faint tint, the savings a neutral pill), and skeletons stand for the plans while they load. Under
the button the paywall says that the selected plan renews at its price until cancelled and links the terms of service and
the privacy policy (`PaywallPresenter` hands over `LegalUrl`'s addresses; a click sends `OnLegalLinkClick`, and the
page opens from the `OpenLink` action the ViewModel answers with). While the checkout the subscribe button
opened is awaited, a notice says to finish the payment in the browser's tab; a restore shows none. When the plans don't
load, the error offers a retry, which sends `PaywallUiEvent.OnRetryClick` and moves the focus to the card's heading,
since the skeleton takes the button away. The web graph's billing is the Mac app's
(RevenueCat's REST API, with the checkout in a new tab), so the paywall names Stripe as where the payment goes. The
paywall teaser and the purchase's congratulations (`src/features/paywall-teaser`, `src/features/congrats`) are
`PromptDialog`s, short centered sheets whose buttons are the way out (the teaser's icon on a muted tile,
`PromptIconTile`, the congratulations' a bare check, never gold, and one filled button), as is the donation dialog
(`src/features/donation`), with its icon on the same tile and no filled button, whose ways to give are bordered rows
with each method's icon in its brand's color and whose way out, "Maybe later", stays in view while they scroll, and the
subscription details (`src/features/subscription-details`) a dialog of bordered cards, the active plan and the purchase's details, whose outlined Close sends
`SubscriptionDetailsUiEvent.Dismiss`, which its ViewModel tracks before popping the route. A Google Play subscription
ends in a "Manage subscription" row, which sends `OnManageSubscriptionClick` and opens Play's page from the `OpenLink`
action; one from the App Store names the store instead, and one bought on the website has no page to open yet.

The account routes the Profile tab opens are dialog routes too. Account details (`src/features/account-details`, over
`AccountDetailsPresenter`) and edit profile (`src/features/edit-profile`) are `SheetDialog`s that close through their
ViewModels' `OnClose`, which tracks the dismissal and pops the route; edit profile opens the next route from its UI
rather than its ViewModel, so its presenter swaps the sheet for the route its ViewModel emits through the `Navigator`,
as SwiftUI does through `NativeNavigator`. The name dialog's cancel sends `EditNameUiEvent.OnCancel`. Sign out, delete all progress, delete account and the rename device and name fields are alert
dialogs (`src/features/account`'s `AccountAlertDialog`), which show the ViewModel's progress phases instead of their
actions while it works, and a failure inline while they ask again. A message emitted as a route closes (signed out,
account deleted, name updated, a failed rename) goes to the app's snackbar (`RootSnackbar`), which outlives the route;
since a modal dialog hides everything outside it, a dialog that stays open (account details, the expanded photo)
hosts that snackbar inside itself while it is open. The photo sheet and the expanded photo share
`ProfilePhotoPresenter`, which opens the crop route for a picked photo as their Compose entries do (the sheet gives way
to it, the expanded photo stays under it): the provider's photo, removing the photo, and the gallery, the browser's file
chooser for images (`usePhotoPicker`), opened from the click itself since browsers open it only for one, while the
presenter sends `OnPickFromGalleryClick` for the analytics and leaves the gallery action alone. The camera is never
offered: `ProfilePhotoViewModel` treats the web like the Mac. The crop route (`src/features/crop-photo`, over
`CropPhotoPresenter`) is a screen like the Compose one: the photo, from the state's `EncodedImage` bytes through an
object URL, placed with CSS from the ViewModel's zoom, pan offsets and orientation (`cropGeometry.ts`), with pointer
drag, two-finger pinch, the wheel and a trackpad pinch (a ctrl+wheel), the arrow keys, the zoom slider and the
orientation chips sending the same `CropPhotoUiEvent`s, so the analytics stay the same; an image the browser can't
draw sends `OnPhotoDecodeFailed`. The shared photo reader and cropper read and draw pixels with Skia, which the JS
library never loads, so `CropPhotoPresenter` hands its ViewModel its own browser reader and cropper (through Koin
parameters, which the crop's definition prefers): the browser decodes the photo (`BrowserReadEncodedImage`, whose
natural size is the upright one) into the screen's `BrowserDecodedPhotos`, which keeps it for the canvas crop
(`BrowserAvatarImageCropper`, the square `computeCropRect` finds, as a JPEG) and its object URL, which the screen
shows; the rest of the graph keeps the shared ones. The crop's message (photo updated, unreadable) goes to the app's
snackbar as the route closes, kept by the presenter until React listens. The crop route is a `OneShotRoute`, which
`BackStackController` keeps out of the forward stack, so the browser's Forward never reopens a finished crop.

The share routes are dialog routes too (`src/features/share-verse`, over `ShareVersePresenter`), each with its own
`ShareVerseViewModel` as in Compose. The share sheet (`ShareVerseNavRoute`) shares the text through the Web Share API, or
copies it where the browser has none, and opens the image composer (`ShareVerseImageNavRoute`). The composer's card is a
Compose drawing captured to a PNG on the other platforms, so the web draws it on a canvas from the state's plain values
(`shareCard.ts`: the preset colors the presenter maps from `ShareCardBackground`, the custom color's gradient as
`ShareCardPaletteMapper` computes it, the share card fonts from the shared font folder, the logo from the feature's
Compose resources), and one drawing serves the preview and the image. The PNG goes back to the ViewModel through
`handleShareImageReady` and `handleDownloadImageReady`, which send the same `UiEvent`s as Compose, so the analytics stay
the same, and the ViewModel's action shares it (with its files where the browser shares files, otherwise downloaded) or
downloads it under the ViewModel's file name. Notices (copied, image saved) go to the app's snackbar, drawn inside the
open sheet. The photo background is left out: `ShareVerseViewModel` decodes the picked photo into a Compose
`ImageBitmap`, which the JS library can't do without Skia, so the web never sends `OnPhotoBackgroundClick` or
`OnPhotoPicked`.

### SwiftUI sheets

A route the shared UI draws as a sheet (`getSheetPane()`) is drawn on iOS as a UIKit page sheet instead:
`NativeSheetEntries` keeps the route's sheet metadata, so it stays an overlay over the screens below, and its
entry draws nothing in Compose. `NativeSheetContent` asks the Swift `NativeSheetScreen` to present itself while no
Compose route is above it on the shared back stack (a Compose sheet or dialog opened from it would show behind the
UIKit sheet otherwise), and to dismiss itself when the route is popped. It presents once its host is in a window and
no transition is running (a `transitionCoordinator` completion, or a view reaching or leaving its window, never a
timer), starting again from the window's root whenever the controller it waited for goes away. A swipe down
sends the screen's dismiss `UiEvent`, so the ViewModel pops the route (and tracks the dismissal) as it does for the
Compose sheet's close button; a screen with no ViewModel pops its own route instead, through the `popRoute` Kotlin
hands `present(host:popRoute:)` (`Navigator.navigateBackFrom`, a command applied in order with the others that pops
only while that route is on top).

The login sheet, the Bible version and pending Bible updates sheets and the study suggestion sheet are drawn this way,
and so are a few dialog routes, with the same overlay entry: the login warning and the notification permission as
system alerts with the `.dialog` style below, and the login sync nudge and the plan start date as small sheets. A route with arguments
(`LoginWarningNavRoute`) is matched by type in `NativeSheetEntries.findScreenFactoryOrNull`, since each one is a
new key.
The login sheet signs in without compose-auth on iOS and macOS. It sends `LoginUiEvent.SocialLoginClick(provider)`;
on Android, iOS and macOS the sign-in starter answers `IN_UI`, so the `LoginViewModel` sends
`LoginUiAction.StartNativeSignIn(provider)`. The SwiftUI sheet (`Login/SocialSignInFlow`) then gets an ID token from
the system: Sign in with Apple through `ASAuthorizationController` and Google through Google Sign-In (`GIDSignIn`, with
the app's `GIDClientID`), each with a nonce whose hash the provider signs into the token. It hands the token to
`IdTokenSignIn` (`:feature:login` `appleMain`, from `NativeSocialSignIn` in `:shared`), which signs in to supabase with
it, and sends the result back as a `SocialAuthResult`, the app's own `SocialSignInResult` (a cancelled sign-in is
`ClosedByUser`). Apple shares the user's name only on the first sign-in and never in the token, so `IdTokenSignIn`
saves it as `full_name` in the user's metadata, where the profile reads it, unless the metadata already has a name. The ViewModel closes the sheet as soon as the session arrives, so `LoginScreenModel` keeps the
ViewModel past the sheet until the result has reached it, to track it and report it. Android still starts the sign-in
from compose-auth's states (`rememberNativeSignInLauncher`, `:feature:login` `mobileMain`), which
`:core:provider:supabase` installs with `installNativeSignIn`. Sign in with Apple is Apple's own
`ASAuthorizationAppleIDButton`. A message that outlives its sheet (the login success) shows as a system alert from a window
of its own (`NativeNotice`), since the Compose root's snackbar would sit under any native sheet still on screen;
`NativeMessage.show` picks `NativeNotice` whenever another controller is presented and `NativeSnackbar` otherwise.
The delete notes dialog the day opens (`DeleteNotesRoute`) and the delete Bible version dialog the Bible version sheet
opens (`DeleteVersionNavRoute`) are system alerts the same way, matched by type, each with a progress card while it
deletes. The second stacks on the Bible version sheet and asks again if the deletion fails, once the answered alert
has finished sliding away (UIKit drops an alert presented during another one's dismissal). A dialog whose ViewModel
Koin couldn't build pops its own route on any answer (`ViewModelConnection.send(orLeave:)`), so its clear layer never
stays over the screen.

The paywall's dialog routes take this path too, as a sheet, or as a system alert (the free notes limit, through
`NativeSheetPresenter(viewController:)`, which presents a controller as it is). `NativeScreenModel` keeps
the ViewModel of a screen that only has a state, actions and events. Subscription details closes through
`SubscriptionDetailsUiEvent.Dismiss` (or `OnNothingToShow` when there is no subscription to describe), like every
other sheet. The PIX QR code comes from the shared Compose resources through `PixQrCode`, which `NativePixQrImage`
hands to Swift as `Data`; the PIX sheet (`PixQrImage`) decodes it once and shares that same image through the iOS
`shareContent(message:image:)`, which presents from the topmost presented controller.

The account screens (`Account`) take the same path for their dialog routes too: `SwiftUISheetScreen` takes a
`NativePresentationStyle`, and `.dialog` presents a clear full-screen layer instead of a page sheet, which shows the
system alert (sign out, delete all progress, rename device, edit name) and, while the ViewModel works, a progress card
for each phase. Delete account is a page sheet (a form with the keyword to type) that refuses the swipe down while the
account is being deleted. A route that carries values, like `RenameDeviceNavRoute`, is matched by type in
`NativeSheetEntries`. A few shared routes close themselves or open the next route from their UI rather than their
ViewModel (edit profile's next route, the photo sheet); their SwiftUI versions do the same through `NativeNavigator`
(`:shared` `appleMain`). Account details and edit profile close through their ViewModels' `OnClose`, which tracks the
dismissal and pops the route with `navigateBackFrom`; without a ViewModel the sheet pops its own route the same way
(`ViewModelConnection.send(orLeave:)`). The photo sheet closes through `RouteExit.leave(from:)`, which pops its route
only while it is on top and doesn't latch, so a close that found another route on top still works once it is gone; a
close does shut out the route swap its actions ask for, which happens at most once and never after a close. A message
emitted as the route closes (signed out, account deleted, name updated) goes through `NativeMessage` with the text
Swift resolved: the root's snackbar, or a `NativeNotice`
while another sheet is still open over it, so it is never hidden; one the route stays open for shows as an alert in
it. The name dialog's cancel sends `EditNameUiEvent.OnCancel`. The photo sheet opens the system photo picker or camera and writes the photo
to a JPEG file, which `NativePhotoPicker` turns into the `PlatformFile` the shared crop route reads. The crop screen
(`CropPhotoNavRoute`) is a full-screen SwiftUI entry over `CropPhotoViewModel`: it draws the photo with the
ViewModel's zoom, pan and orientation in the order of the Compose graphics layer, reports its viewport and each
gesture step in points (the cropper only needs one unit throughout), and reads the zoom range and the cover scale
through `NativeCropPhoto`, since the range is generic and `:core:image` isn't exported. The expanded photo
(`ExpandedPhotoNavRoute`) is a `.dialog` over the blurred screens below, sharing the photo sheet's
`EditPhotoSourceScreenModel` with the `PhotoScreenStrategy.expandedPhoto` strategy (the photo sheet takes
`.photoSource`): it pushes the crop route instead of replacing itself, stays open after
a change, and shows every message as an alert in itself, since the root's snackbar would sit under it; that includes the crop
screen's closing message, which goes to the expanded photo while its route is on the back stack.
Otherwise that message waits until the crop screen is disposed and the sheet below it is back on screen
(`NativeSheetPresenter.afterArrivingSheets`), so it shows over that sheet instead of under it. Relative times and dates read
`RelativeTime` and `DateRepresentation` through `RelativeDateText` (`Dates.strings`), and a Kotlin `Instant`
through `NativeDates`.

The verse selection panel's routes take this path too: the delete highlight color dialog is a system alert (its
color dot is left out, since an alert has no room for one), whose deletion message goes to the root's snackbar
through `NativeSnackbar`, and the share route (`ShareVerseNavRoute`, as text or as an image) is a page sheet that
shares the text through the system share sheet. The image composer it opens (`ShareVerseImageNavRoute`) is a page
sheet stacked on it, over its own `ShareVerseViewModel` (`NativeViewModels.createShareVerseImage`). One SwiftUI view,
`ShareCardView`, draws the preview and, through `ImageRenderer` at the screen's scale, the PNG the ViewModel shares
or saves, so the image matches what the user approved. The card reads its palette from the shared
`ShareCardBackgroundUiModel.toColors()` (ARGB values the Compose palette maps too) and its fonts and watermark logo
from the shared Compose resources through `NativeShareCard`, registered with Core Text by `ReaderFontRegistry`. Each
share card font ships only its regular face, so the passage's italic is slanted as Compose synthesises it. Sharing
goes through the same iOS `shareContent` as Compose, and saving through the same FileKit gallery save
(`ShareImageGallery`, with the ViewModel's file name); the composer shows its messages over itself. It can only
capture once the logo and fonts are loaded, and the share sheet opens it once until its route is gone.
The reader appearance, day reading complete and update prompt sheets are page sheets this way too; the day reading
complete and update prompt routes carry values, so `NativeSheetEntries` matches them by type, like
`RenameDeviceNavRoute`. The focused verse option shows only on wide layouts, so `NativeSheetContent` hands the root's
`LocalIsWideLayout` to a `NativeReaderAppearanceScreen`. Swift lists the fonts from `NativeReaderFonts.fonts` and reads the size and ruler limits from `NativeReaderAppearanceLimits`
(constants named `MIN` and `MAX` would meet the Objective-C macros). The day reading complete's "don't show again"
confirmation goes to `NativeSnackbar`; its offline message is an alert in the sheet.

The verse note editor (`VerseNote`) is a page sheet matched by type in `NativeSheetEntries`, opened from the
annotations screen or the reader's selection panel. The editor keeps the saved note until the user types and then
only what they type, as `VerseNoteViewModel` does for a note that loads late. A swipe down closes it without saving,
like the shared sheet's close button, and the delete confirmation is a system alert. The free notes limit stays where
it is: the screen that opens the editor sends the Compose warning route instead when the limit is reached.

### The macOS target

The JVM desktop app, since removed, was replaced on the Mac by a native SwiftUI app that shares the iOS app's screens (step 4). Its
Kotlin side comes first:

- Every multiplatform module compiles for `macosArm64` (the `bibleplanner.kotlin.multiplatform` convention plugin and
  `:shared` add it). Apple silicon only: several libraries the modules use (Compose, Room, DataStore, Navigation 3,
  FileKit, Coil, `software.quare`) publish no `macosX64` variant. The Compose code in the shared modules compiles for
  macOS too (`org.jetbrains.compose.experimental.macos.enabled`), though the macOS app never shows it.
- `:shared` builds the same `Shared` framework for macOS as for iOS, with the same exports, and
  `initializeKoinForMacos(reviewRequester, crashReporter, analyticsService)` (`macosMain`) starts the same graph as `initializeKoinForWeb()` through
  `initializeInProcessKoin` (the in-process Bible version downloader, with `MacosBibleVersionDownloadNotifier` posting
  a system notification when a download ends or fails, where the web posts none), with the Apple modules for the app
  language, the language provider and the login (`appleLoginModule`, shared with iOS).
- What both Apple platforms can run moved from `iosMain` to `appleMain` (see
  [Apple source sets](module-structure.md#apple-source-sets)): the language provider and the app locale with their
  Koin modules (`appleLanguageProviderModule`, `appleAppLanguageModule`), chapter audio playback
  (`AppleChapterAudioPlayer`), the Darwin HTTP engine and session storage of Supabase, `toNSData()`, and the Koin
  bindings that were already the same, the notification permission (`AppleNotificationPermissionRequester`) and the
  download's end notifications with their tap routing (`DownloadResultNotifications`, `NotificationTapRouter`, which
  the shared `NotificationDelegate` in Swift calls). `macosMain` holds what differs: files in the app's own Application Support
  and Caches folders (`resolveAppDataDirectory`, named after the bundle, since an app that isn't sandboxed shares
  those folders), the computer name from the system configuration store, the sharing picker for `shareContent`, and
  `Platform.Desktop.MacOs`, so the shared code treats the Mac as the desktop it replaces.
- Firebase Crashlytics, Analytics and Remote Config come from Swift as on iOS (see below). The rest of what the iOS
  app gets from Swift or from a mobile SDK takes the desktop and web fallback: ads are unsupported, in-app updates are left to the Mac App Store, and purchases go through the RevenueCat web checkout (`nonMobileMain` of
  `:core:provider:billing`, with `NSWorkspace` opening it and `NSNumberFormatter` pricing it). The in-app review is StoreKit's, as on iOS (`createAppleReviewModule`).
- The macOS app signs in as the iOS app does, without compose-auth (which has no macOS artifact): the sign-in starter
  answers `IN_UI` and the SwiftUI sheet gets the Apple or Google ID token itself (see the login sheet above). The
  photo crop works too: `MacosAvatarImageCropper` does the iOS cropper's steps with AppKit.

#### The macOS app

The `macosApp` target of `iosApp/iosApp.xcodeproj` is the native Mac app. It compiles the `iosApp/iosApp` folder, the
same SwiftUI screens and root as the iOS app, without what only iOS has: the app entry and its Compose root, the
AdMob and StoreKit services, the Live Activity, and the UIKit root,
sheet presenter and notice (the target's membership exceptions list them). The `iosApp/macosApp` folder holds the Mac
versions of those: `MacApp` (the app, which calls `initializeKoinForMacos(reviewRequester:crashReporter:analyticsService:remoteConfigDataSource:)`), `NativeRootController` and
`NativeRootPageController` (the root, drawn with AppKit), `NativeSheetPresenter` (a sheet of the window, or a clear
layer over it for a dialog route) and `NativeNotice` (an `NSAlert`, plus the `NativeAlertView` that stands for a
`UIAlertController`). Its "Compile Kotlin Framework" phase runs the same `embedAndSignAppleFrameworkForXcode` task as
iOS's, which builds the `macosArm64` framework for the Mac SDK.

- Kotlin hands Swift the platform's view controller: the screen bridges (`NativeScreen`, `NativeSheetScreen`) and
  everything the SwiftUI root reads (`NativeRootNavigation`, `NativeViewModels`, the `Native*` helpers) are in
  `appleMain` of `:shared`, and name `NativeViewController`, a typealias of `UIViewController` on iOS and of
  `NSViewController` on macOS. Only the Compose root's interop (`IosNativeEntryProvider`, `NativeScreenContent`,
  `NativeSheetContent`) stays in `iosMain`.
- In Swift, `Platform.swift` names what differs: `PlatformViewController`, `PlatformHostingController`,
  `PlatformImage` and `PlatformFont`, the UIKit colors the screens use (AppKit's closest on the Mac), the title, list,
  picker style (`adaptiveSegmentedPickerStyle`: on the Mac always segmented, label hidden) and toolbar placement modifiers, and `PlatformActions` (links, the clipboard, the share sheet). A screen hosted as a
  page goes through `makePageController`: a `UINavigationController` on iOS, a hosting controller that hands its title
  and toolbar items to the window on the Mac. The rest is `#if os(iOS)` where the Mac does without: the camera, the
  size classes (a Mac window lays out as a regular width). The profile photo's library picker shows on both:
  `MacosAvatarImageCropper` decodes, orients and crops the picked image with AppKit.
- The Mac root shows the page on top of the stack only, without a push animation, and has no back swipe: each
  screen's back button, or Command-[ (the View menu's Back), pops it. Escape closes a sheet the way a swipe down does.

The `macos-app` job of the `ios-app` workflow builds it on every pull request, Debug and unsigned (see
[CI](../ci.md#ios-app-build)). The Now Playing controls (`NowPlayingControls` in `appleMain` of
`:core:chapter_listening`, which both media sessions share) and StoreKit's review prompt (`StoreKitReviewRequester`,
handed to `initializeKoinForMacos`) work on the Mac as on iOS, and so do crash reports, analytics and remote config:
the target links Firebase's `FirebaseCore`, `FirebaseCrashlytics`, `FirebaseAnalyticsCore` and `FirebaseRemoteConfig`
products and compiles the iOS app's `IosCrashReporter`, `IosAnalyticsService` and `IosRemoteConfigService`, and crashkios
(`appleMain` of `:core:provider:crashlytics`) installs the hook for unhandled Kotlin exceptions on both. `MacApp`
configures Firebase only when the bundle has a `GoogleService-Info.plist` (`iosApp/macosApp`, gitignored like iOS's,
for the `com.quare.bibleplanner.macos` Firebase app); without one it hands Kotlin none of these services, which binds
`SilentCrashReporter`, keeping crash reporting off as in a debug build, `SilentAnalyticsService`, and
`remoteConfigProxyModule`, the Supabase proxy the web reads remote config from (the Mac's own module in
`:core:remote_config` binds nothing, so `initializeKoinForMacos` picks one or the other). On the Mac,
`IosRemoteConfigService` doesn't wait for the network before its first fetch as on iOS: a Mac often starts offline,
so one attempt answers the first reads at once, and it fetches again once the network is back. `NSApplicationCrashOnExceptions` in the Mac
`Info.plist` makes an uncaught `NSException` crash the app, so Crashlytics records it, where AppKit would log it and
carry on. The build uploads its dSYMs with Crashlytics' run script, as iOS does, and skips it without the
plist. Firebase Performance Monitoring and App Distribution, which the iOS app links, have no macOS version.

On its first launch, the Mac app takes over what the JVM desktop app (removed since) left on the same Mac
(`importDesktopAppDataOnce`, in `macosMain` of `:shared`, before Koin starts):

- If the desktop user is signed out, it copies the Room database from `Application Support/com.quare.bibleplanner`,
  as one consistent `VACUUM INTO` snapshot even while the desktop app runs, and then the DataStore file. It removes
  the keys that describe the desktop install from the copied DataStore: the device id, the session audit's last save
  and the install attribution flag. It skips this when the Mac app already has its own database.
- If the desktop user is signed in (Java's root preferences node holds supabase-kt's `session`), it copies neither.
  The Mac app starts signed out, so it mustn't show that account's data, and the session isn't copied, since two
  apps refreshing the same rotating refresh token would sign each other out. The user signs in and the server
  restores their data.
- From Java's preferences (the `com.quare.bibleplanner` domain) it copies RevenueCat's anonymous id. The analytics
  client id stays behind, since the Mac app reports through Firebase Analytics, under its own app instance id.

The desktop app's files stay as they were. A flag in the Mac app's defaults marks the import done once every step
succeeded, or after three launches. The import reads outside the Mac app's own folders, which works because the app
isn't sandboxed. A sandboxed build, as the Mac App Store requires, would need read-only temporary exceptions for that
folder and those preference domains, or it would find nothing to import.

The Mac app signs in with the iOS app's Google client (`GOOGLE_CLIENT` in `Config.xcconfig`, which both apps'
`Info.plist` read for `GIDClientID` and the callback scheme that Google Sign-In opens in an
`ASWebAuthenticationSession`) and with Sign in with Apple. `macosApp/macosApp.entitlements` holds Sign in with Apple
and the keychain access group Google Sign-In keeps its session in on the Mac. Apple signs its token for the Mac app's
own bundle id, `com.quare.bibleplanner.macos`, so supabase's Apple provider has to accept that id, and running the
app signed needs the Sign in with Apple capability on that App ID.
