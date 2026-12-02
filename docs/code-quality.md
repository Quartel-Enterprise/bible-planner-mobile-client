# Code quality

The project uses ktlint for formatting and style, extended with the custom rules in
[`Quartel-Enterprise/ktlint-rules`](https://github.com/Quartel-Enterprise/ktlint-rules). What those rules enforce, and the
conventions behind them, is documented in [Code style](architecture/code-style.md).

## Running it

`scripts/ktlint.sh` runs the same check CI runs:

```bash
./scripts/ktlint.sh            # check (what CI runs)
```

```bash
./scripts/ktlint.sh --format   # autocorrect what can be autocorrected
```

The script is a small wrapper that comes from ktlint-rules and never changes here. It reads
`quare-ktlint-rules` in `gradle/libs.versions.toml` and downloads that release's runner, the ruleset jar,
and the ktlint CLI the release is built against, once per version into `~/.cache/ktlint`. There is no
Gradle ktlint task: the CLI checks the files on disk without configuring the build.

The runner comes from the release tag on GitHub, trusted the same way as a GitHub Action pinned to a tag
(ktlint-rules releases are immutable, so a tag can't be moved). The jar and its POM come from Maven Central
and the runner refuses them unless they are signed by the Quare release key. CI always checks the signature;
a machine without gpg falls back to the `.sha1` checksum with a warning, which catches a corrupt download but
not a tampered one, so install gpg (`brew install gnupg`) to get the same guarantee locally.

The ktlint plugin for Android Studio can show the violations while typing; its setup is in the
[ktlint-rules README](https://github.com/Quartel-Enterprise/ktlint-rules#in-the-ide).

## Changing a custom rule

The rules are shared with the other Quare projects, so a new or changed rule goes to
[ktlint-rules](https://github.com/Quartel-Enterprise/ktlint-rules) first. To try it here before it is
released, build the jar there (`./gradlew jar`) and point the script at it, from any directory:

```bash
KTLINT_RULESET_JAR=~/StudioProjects/ktlint-rules/build/libs/ktlint-rules-<version>.jar ./scripts/ktlint.sh
```

Once it is released, bump the version in its two places, together: `quare-ktlint-rules` in the catalog,
which picks the rules and the runner everywhere, and the `ktlint-rules` action ref in
`.github/workflows/static-analysis.yml`, which only versions the CI steps (the action warns when the two
differ). A ktlint upgrade is a ruleset release too: the ruleset picks the ktlint version, so it never
drifts from the rules.

Project-specific settings go in `.editorconfig` instead of the ruleset: turning a rule off for some
files, or `ktlint_quare_composable_extra_suffixes` for a composable suffix only this app uses.

## In CI

The `static-analysis` workflow runs the same script, through the ktlint-rules action, on every pull
request — and on every push to `main` — that touches a `.kt` or `.kts` file, the version catalog, the
ktlint script or `.editorconfig`.

## Copied code

`./scripts/cpd.sh` runs [jscpd](https://github.com/kucherenko/jscpd) on the production Kotlin and Swift and fails on
copied code `.jscpd-baseline.json` doesn't list, and on copied code it still lists after it was removed. The
`duplication` workflow runs it on every pull request and every push to `main`, with no paths filter, since `main`'s
ruleset requires it. The check is shared with the other Quare apps
([copied-code-check](https://github.com/Quartel-Enterprise/copied-code-check)). What it counts, the baseline and when to take a copy in are in
[DRY](architecture/dry.md#enforcement).

## Test coverage

[Kover](https://github.com/Kotlin/kotlinx-kover) measures the line coverage of the tests that run on
the `jvm` target (every module's `commonTest` and `jvmTest`), and two rules gate it, both at
**80%**:

- **The merged report.** Every measured module is merged into one report at the root and the total
  has to stay at or above the bar.
- **Each new file.** The total is an average, so a new file with no tests barely moves it.
  `verifyNewFilesCoverage` lists the `.kt` files added since the base branch
  (`git diff --diff-filter=A`) and holds each one to the same bar on its own. Files that are not in
  the report are skipped: the ones the filters below exclude, the ones with nothing to execute
  (interfaces, models without logic), and the platform source sets the `jvm` target does not
  compile (`androidMain`, `iosMain`, `mobileMain`).

```bash
./gradlew :koverVerifyCi :verifyNewFilesCoverage   # both rules (what CI runs)
```

```bash
./gradlew :koverHtmlReportCi                       # build/reports/kover/htmlCi/index.html
```

`verifyNewFilesCoverage` compares against `origin/main`; pass `-Pcoverage.baseRef=<ref>` for another
base. It reads the working tree, so a new file only needs `git add` to be seen, not a commit.

The colon matters: without it Gradle also runs the task of the same name in every module. `Ci` is a
Kover variant that holds only the `jvm` target, so the report runs each module's tests once instead
of once per Android build variant.

### What is measured

Only what a JVM test can reach. Left out:

| Excluded | How | Why |
| --- | --- | --- |
| `@Composable` and `@Preview` functions | annotation filter | only the main screens have Compose UI tests yet, see below |
| `*.presentation.content`, `*.presentation.component`, `*.presentation.screen.content`, `*.presentation.screen.component` | package filter | composable-only packages (the reader keeps its screen under `presentation/screen`); the annotation filter leaves their top-level `Dp` constants behind |
| `*.di` | package filter | Koin modules: wiring, no behaviour of their own |
| `*.presentation.*Root`, `*.presentation.*Navigation` | class filter | the `EntryProviderScope` extensions that hand a route to a screen |
| `*_Impl`, `$$serializer`, `ComposableSingletons`, `$DefaultImpls`, `*.generated.resources.*` | class filter | generated by Room, kotlinx.serialization, the Compose compiler and Compose Resources |
| `*.generated` | package filter | the BuildKonfig objects each module generates |
| `:ui:*` | Kover is not applied (`configureCoverage` in `build-logic`) | composables and theme constants |
| `:core:*:testing`, `:shared:testing` | Kover is not applied (`configureCoverage` in `build-logic`) | the fakes and the end-to-end harness tests share: test code that lives in `commonMain` only so other modules can depend on it |
| `:shared`, `:androidApp`, `:desktopApp` | they don't use the multiplatform convention plugin | app entry points and the iOS umbrella |
| `com.quare.bibleplanner.tools.agentcli.MainKt` | class filter | the [agent CLI](agent-cli.md)'s entry point, which starts the whole app against the real backend |

The filters and both rules live in the root `build.gradle.kts`; the modules only apply the plugin,
through `bibleplanner.kotlin.multiplatform`. A new module is measured as soon as it uses it;
`:tools:agent-cli`, a plain JVM module, calls `configureCoverage()` itself.
Excluding more code is a change to that table and to the filters, reviewed like any other: the
default for new code is to be measured and tested.

The [Compose UI tests](testing/compose-ui-tests.md) stay out of the report too: `unit-tests` runs
`jvmTest` with `-PuiTests=exclude`, and they run in the `desktop` job of `ui-tests` instead. That
loses nothing today, since what they exercise is the composables the filters leave out. Measuring
the composables would take both back: the UI tests in the coverage run and the two filters gone.
With both, the merged report drops from 95% to 67% (September 2026): the seven screens with UI tests
sit between 70% and 84%, and about thirty modules whose UI has no tests yet pull the total down.
Chat, the paywall, the verse actions and the profile editor are the largest of them. Revisit it once
enough of that UI is covered to clear the bar.

Branch coverage is reported but not gated: `@Serializable` classes carry generated branches
(`write$Self`, the synthetic constructor) that no test of ours should chase.

### In CI

The `unit-tests` job of the `build-and-test` workflow runs `jvmTest` (without the UI tests) and both rules in one Gradle
call with `--continue`, so a coverage failure doesn't hide a test failure, and uploads the HTML
report as the `coverage-report` artifact. The same call compiles the desktop app, since `jvmTest`
has already compiled the jvm target it depends on. On a pull request it first fetches the tip of the
base branch, which the depth-1 checkout does not bring, so the new-files rule has something to diff
against. The `build` job of the same workflow assembles `:androidApp:assembleRelease` — the only
variant R8 runs on, so a missing keep rule fails there instead of on a device. It builds with the placeholder `google-services.json` that
`scripts/write_placeholder_google_services.sh` writes, since the real one lives only in the
`Production` environment, which needs a manual approval.

## Module graph

The dependencies between Gradle modules are checked by
[modules-graph-assert](https://github.com/jraska/modules-graph-assert), configured in the
`moduleGraphAssert` block of the root `build.gradle.kts`. It only looks at production source sets
(test-only dependencies are ignored) and enforces the layering: `:core:navigation` and
`:core:provider:koin` are the composition root and the only core modules allowed to depend on
`:feature:*` or `:ui:*`. No feature, UI or other core module may depend on them, `:ui:*` never
depends on `:feature:*`, a feature never depends on another feature, and no production code depends
on a `:testing` module (they hold the fakes tests share) — see
[Module structure](architecture/module-structure.md#dependency-rules) for where shared code goes
instead.

```bash
./gradlew assertModuleGraph                  # run every check (what CI runs)
```

The height of the graph (its longest dependency chain) is not enforced, since part of it is the
intentional composition root. Keep an eye on it instead, as a deeper graph compiles less in
parallel:

```bash
./gradlew generateModulesGraphStatistics     # module count, edge count, height, longest path
```

```bash
./gradlew generateModulesGraphvizText -Pmodules.graph.of.module=:feature:day
```

A new dependency that breaks a rule means the code is in the wrong module, not that the rule needs
an exception: move the shared piece down to a `:core:*` module, or have the composition root hand
it over, instead.

The `module-graph` workflow runs `assertModuleGraph` on every pull request — and on every push to
`main` — that touches a Gradle build script, `build-logic` or the version catalog: the only files
that can change the module graph. It is a separate workflow so that Kotlin-only changes skip the
full Gradle configuration it needs.

## String resources

Three scripts guard the `strings.xml` files, and the `translations` workflow runs all of them on every
pull request — and on every push to `main`:

```bash
python3 scripts/check_translations.py        # every string exists in values-pt-rBR and values-es
python3 scripts/check_unused_strings.py      # every string is referenced by the code
python3 scripts/check_compose_apostrophes.py # no Compose Resources string escapes an apostrophe as \'
```

The same workflow runs `python3 scripts/check_ios_translations.py` for the SwiftUI screens' tables: every
`.strings` and `.stringsdict` table in `iosApp/iosApp/en.lproj` must exist in `pt-BR.lproj` and
`es.lproj` with the same keys, and each key (each plural variant, in a `.stringsdict`) must use the same
format specifiers in every language.

`check_unused_strings.py` reports a string no code references anymore, so a leftover of a removed
feature doesn't keep being translated. A Compose Resources string counts as used when some Kotlin
file imports its accessor (`import bibleplanner.feature.day.generated.resources.day_title`); an
Android `res/` string when some code references `R.string.<name>` or some XML `@string/<name>`.
Android Lint's `UnusedResources` can't do this: it doesn't see Compose Resources accessors.

When it fails, delete the reported strings from `values/strings.xml` and from every translation next
to it.

`check_compose_apostrophes.py` exists because Compose Resources does not process the Android-style
`\'` escape: the backslash reaches the screen and the user reads `doesn\'t`. Under `composeResources`,
write the apostrophe as it is (`doesn't`), in every locale.
