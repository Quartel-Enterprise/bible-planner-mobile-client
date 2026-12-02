## Module Structure

The project uses a multi-module Gradle setup. Every new feature gets its own module.

```
shared/              # Kotlin Multiplatform library with the shared code (UI + logic)
└── testing/         # The end-to-end harness (E2eApp and its fakes), for :shared's flows and :androidApp's device tests
androidApp/          # Android application module
desktopApp/          # Desktop (JVM) application module
iosApp/              # iOS and native macOS apps (Xcode project); macosApp/ holds the Mac-only Swift files
android/             # Native Android UI on Material 3 Expressive (see native-ui-migration.md, step 2)
├── designsystem/    # ExpressiveTheme, the components the native screens share, and their Compose helpers (ActionCollector, TransitionScopes, the root's locals, the sheet's close guard), the highlight colors and the color picker, AppTheme with the app's color schemes, and the reader and share card fonts in res/font
├── navigation/      # NativeEntryFactory, which each screen lists in META-INF/services for ServiceLoader, and AndroidRootNavDisplay
└── feature/         # One module per migrated screen: <Name>Content, res strings, <Route>.toNavEntry()
core/
├── books/           # Books domain + data + DI
├── model/           # Shared data models and nav routes
├── navigation/      # RootAppNavDisplay
├── plan/            # Plan data (JSON) domain + data
│   └── testing/     # In-memory fakes of plan's interfaces, for other modules' tests
├── presentation/    # Bridge that lets SwiftUI and React use the shared ViewModels (FlowWatcher, Watch, ViewModelHolder), the app snackbar queue (AppSnackbarController), SharedElementKeys, and TrackedViewModel and UiEvent, the base of every shared ViewModel and its events
├── utils/           # Kotlin extension utilities
└── provider/
    ├── koin/        # Koin initialization — register new modules here
    ├── platform/    # Platform detection (expect/actual)
    ├── room/        # Room database, DAOs, entities
    └── data_store/  # DataStore setup
feature/
├── reading_plan/
├── day/
├── theme_selection/
├── material_you/
└── delete_progress/
ui/
├── theme/           # AppTheme, colors, Theme enum
├── component/       # Shared composables
├── utils/           # ActionCollector, observe() extension
├── testing/         # setUiTestContent for the Compose UI tests (test-only dependency)
└── screenshots/
    └── testing/     # ScreenshotTest base of the screenshot tests (test-only dependency)
```

## Dependency rules

- A feature never depends on another feature. `assertModuleGraph` fails the build on the first
  `:feature:* -> :feature:*` edge in a production source set; tests may still depend on a feature
  (the Day store screenshots draw the real study card).
- Only the composition root — `:core:navigation` and `:core:provider:koin` — depends on features.
- A `:testing` module (e.g. `:core:books:testing`) is only ever a test dependency: `assertModuleGraph`
  fails on a production edge to one. See [Shared fakes](../testing/fakes-and-coroutines.md#shared-fakes).
- The native Android modules (`:android:*`) sit on top of the shared ones: nothing in `core`, `feature`,
  `ui` or `shared` depends on them, an `:android:feature:*` module never depends on another one, and
  none of them depends on `:shared`. Only `:androidApp` wires them in. Neither they nor `:androidApp`
  depend directly on a `:ui:*` module: the native screens draw with `android/designsystem`, not the
  shared Compose UI. `:androidApp` still sees `:ui:theme` and `:ui:utils` through `:shared`'s `api`
  edges, which `assertModuleGraph` doesn't check, so don't import them there.
- Core never depends on `:ui:*`, and `:ui:*` never depends on features. `:ui:*` may depend on core,
  which is why domain types a screen also draws, like `Theme`, `ContrastType`, `ReaderFont` and
  `ShareCardFont`, live in `core/model` and not in `ui/theme`.

When two features need the same thing, it goes down, never sideways:

| Need | Where it goes | Example |
|---|---|---|
| Domain or data another feature reads | A `:core:*` module holding the `domain/` and `data/` layers; the feature keeps `presentation/` | `core/day_study`, `core/chapter_study`, `core/in_app_update`, `core/preferences/{theme_selection,material_you,study_suggestion}` |
| A string or composable another feature shows | `ui/component` | the language names, `Language.toStringResource()`, the AI study states both studies show (`AiStudyGeneratingContent`, `AiStudyErrorContent`, `AiDisclaimerText`) |
| A feature's screen drawn inside another's | The host declares a slot interface; `:core:navigation` implements it with the other feature's composable and passes it to the host's entry | `DayStudySectionSlot` (study card in Day), `DayCompletionBannerSlot` (banner in Read) |
| A host composing other features' entries | The host takes them as a parameter from `:core:navigation` | `MainTabEntries` (Plans, Books and Profile tabs) |

When a feature's domain moves to core, split its Koin module the same way: the core module keeps
the plain name (`dayStudyModule`) and the feature's presentation module takes a `feature` prefix
(`featureDayStudyModule`), as `profileModule` / `featureProfileModule` already did.

### Apple source sets

Every multiplatform module compiles for `iosArm64`, `iosSimulatorArm64` and `macosArm64` (the
`bibleplanner.kotlin.multiplatform` convention plugin adds them). Code for one Apple platform goes in
`iosMain` or `macosMain`; code that only needs Foundation, AVFoundation or another framework both have
goes in `appleMain`, which both depend on (`AppleLanguageProvider`, `AppleChapterAudioPlayer`,
`toNSData()`). A module whose build adds its own `dependsOn` edges turns off the default hierarchy, so
it wires `appleMain` and `macosMain` itself: macOS takes the `nonMobileMain` fallback where a module has
one, since the mobile SDKs it replaces (compose-auth, RevenueCat, AdMob) have no macOS artifact.

### Within every `feature/` or `core/` module

```
src/commonMain/kotlin/.../
├── data/
│   ├── datasource/      # Local or remote data access
│   ├── dto/             # Raw data transfer objects (JSON parsing)
│   ├── mapper/          # DTO/Entity → Domain model mappers
│   └── repository/      # Repository implementations
├── di/                  # Koin module definition (one file per module)
├── domain/
│   ├── repository/      # Repository interfaces
│   └── usecase/         # Use case interfaces + impl/ subpackage
└── presentation/
    ├── viewmodel/       # ViewModel
    ├── model/           # UiState, UiEvent, UiAction
    ├── mapper/          # Domain model → presentation model (if needed)
    ├── content/         # Content composables (Loaded/Loading variants)
    └── component/       # Sub-composables for the screen
```

## Naming Conventions

| Artifact | Convention | Example |
|---|---|---|
| Use case interface | `VerbNoun` or `VerbNounUseCase` | `GetSelectedReadingPlanFlow` |
| Use case impl | Same name + suffix in `impl/` | `GetSelectedReadingPlanFlowUseCase` |
| Repository interface | `NounRepository` | `BooksRepository` |
| Repository impl | `NounRepositoryImpl` | `BooksRepositoryImpl` |
| ViewModel | `FeatureViewModel` | `DayViewModel` |
| UiState | `FeatureUiState` | `DayUiState` |
| UiEvent | `FeatureUiEvent` | `DayUiEvent` |
| UiAction | `FeatureUiAction` | `DayUiAction` |
| Koin module | `featureModule` (val) | `readingPlanModule` |
| Nav route | `FeatureNavRoute` | `DayNavRoute` |
| DTO | `NounDto` | `WeekPlanDto` |
| Entity | `NounEntity` | `BookEntity` |
| Mapper | `NounMapper` / `NounMapperImpl` | `ReadingPlanPreferenceMapper` |
| Root composable extension | `EntryProviderScope<NavKey>.featureName()` | `EntryProviderScope<NavKey>.day()` |
