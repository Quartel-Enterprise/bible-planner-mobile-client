import org.jetbrains.kotlin.gradle.tasks.KotlinCompile
import org.w3c.dom.Element
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import javax.imageio.ImageIO
import javax.xml.parsers.DocumentBuilderFactory

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.android.kotlinMultiplatformLibrary) apply false
    alias(libs.plugins.android.test) apply false
    alias(libs.plugins.androidx.baselineprofile) apply false
    alias(libs.plugins.compose.hotReload) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.google.services) apply false
    alias(libs.plugins.firebase.crashlytics) apply false
    alias(libs.plugins.jraska.module.graph.assertion)
    alias(libs.plugins.kover)
}

// version.xcconfig is the single source of truth for the app version: iOS reads it through
// `#include` in Config.xcconfig, and the lines below expose the same values to every Gradle
// module as `versionName`/`versionCode` project properties.
val appVersion: Map<String, String> = providers
    .fileContents(layout.projectDirectory.file("version.xcconfig"))
    .asText
    .get()
    .lineSequence()
    .filter { line -> '=' in line && !line.trimStart().startsWith("//") }
    .associate { line ->
        val (key, value) = line.split('=', limit = 2)
        key.trim() to value.trim()
    }

allprojects {
    appVersion.forEach { (key, value) -> extra[key] = value }
}

moduleGraphAssert {
    // Production source sets only: test-only edges (e.g. androidHostTest -> :ui:theme) are not
    // part of the architecture. Configurations a module does not have are simply ignored.
    configurations = setOf(
        "api",
        "implementation",
        "compileOnly",
        "runtimeOnly",
        "debugImplementation",
        "releaseImplementation",
        "commonMainApi",
        "commonMainImplementation",
        "androidMainImplementation",
        "appleMainImplementation",
        "iosMainImplementation",
        "macosMainImplementation",
        "jvmMainImplementation",
        "mobileMainImplementation",
        "webMainImplementation",
        "jsMainImplementation",
        "wasmJsMainImplementation",
    )
    // :core:navigation and :core:provider:koin are the composition root: they wire every feature,
    // so they are the only core modules allowed to see features, and nothing below may see them.
    // Features never see each other: what two of them share lives in core, and a feature drawn
    // inside another is handed to it by the composition root.
    restricted = arrayOf(
        ":feature:.* -X> :feature:.*",
        ":core:(?!(navigation|provider:koin) ).* -X> :(feature|ui):.*",
        ":(feature|ui):.* -X> :core:(navigation|provider:koin)",
        ":core:(?!(navigation|provider:koin) ).* -X> :core:(navigation|provider:koin)",
        ":ui:.* -X> :feature:.*",
        // The :testing modules hold fakes for tests, so production code never depends on them.
        ":(?!\\S*:testing ).* -X> :.*:testing",
        // Native Android screens (step 2 of docs/architecture/native-ui-migration.md) sit on top of
        // the shared modules: nothing shared sees them, and they never see each other or :shared.
        ":android:feature:.* -X> :android:feature:.*",
        ":(?!(android:|androidApp )).* -X> :android:.*",
        ":android:.* -X> :shared",
        // The native screens and the app no longer depend directly on any shared Compose UI module (step 4).
        // Direct edges only: :androidApp still sees :ui:theme and :ui:utils through :shared's api.
        ":(android:.*|androidApp) -X> :ui:.*",
    )
}

// The root merges every module that applies Kover (configureCoverage in build-logic) into one
// report, decides what counts as coverable code and sets the bar. It lives here and not in a
// convention plugin because applying anything from build-logic at the root puts the convention
// plugins on every module's classpath.
private val coverageVariant = "ci"
private val coverageMinPercent = 80

kover {
    // The variant has to exist here too, even though the root has no sources of its own
    currentProject {
        createVariant(coverageVariant) {}
    }
    reports {
        filters {
            excludes {
                // Composables are left to the Compose UI tests, which cover only the main screens
                // so far. docs/code-quality.md has the numbers for lifting this.
                annotatedBy(
                    "androidx.compose.runtime.Composable",
                    "org.jetbrains.compose.ui.tooling.preview.Preview",
                    "androidx.compose.ui.tooling.preview.Preview",
                )
                // The annotation leaves behind the top-level Dp constants of the composable-only
                // packages, which no unit test can reach either. The reader keeps its screen under
                // presentation/screen, so its content and component packages are listed as well.
                packages(
                    "*.presentation.content",
                    "*.presentation.component",
                    "*.presentation.screen.content",
                    "*.presentation.screen.component",
                )
                // Koin modules are wiring, with no behaviour of their own
                packages("*.di")
                // Navigation entries: EntryProviderScope extensions that only hand a route to a
                // screen composable
                classes("*.presentation.*RootKt", "*.presentation.*NavigationKt")
                // Generated by Room, kotlinx.serialization, BuildKonfig, Compose resources and the
                // Compose compiler. `DefaultImpls` is the shim beside an interface with a method
                // body, for Java callers only: the body itself is measured on the interface.
                classes(
                    "*_Impl",
                    "*_Impl$*",
                    "*$\$serializer",
                    "*ComposableSingletons$*",
                    "*\$DefaultImpls",
                    "*.generated.resources.*",
                )
                // BuildKonfig objects, each module generating its own into a `generated` package
                packages("*.generated")
                // The agent CLI's entry point: it starts the whole app against the real backend
                classes(
                    "com.quare.bibleplanner.tools.agentcli.MainKt",
                    "com.quare.bibleplanner.tools.agentcli.MainKt$*",
                )
            }
        }
        verify {
            rule("Line coverage of the merged report") {
                minBound(coverageMinPercent)
            }
        }
    }
}

// The merged rule is an average, so a new file with no tests barely moves it. This holds every
// file a change adds to the same bar on its own. Files the filters above exclude are not in the
// report and are skipped, and so are files with nothing to execute (interfaces, plain models) and
// the platform source sets the jvm target does not compile (androidMain, iosMain).
tasks.register("verifyNewFilesCoverage") {
    group = "verification"
    description = "Fails when a file added since coverage.baseRef (origin/main) is under the coverage bar."
    val variantSuffix = coverageVariant.replaceFirstChar { char -> char.uppercase() }
    dependsOn("koverXmlReport$variantSuffix")
    val report = layout.buildDirectory.file("reports/kover/report$variantSuffix.xml")
    val baseRef = providers.gradleProperty("coverage.baseRef").orElse("origin/main")
    // Against the working tree rather than HEAD, so a local run also sees files staged with git add
    val addedFiles = providers
        .exec { commandLine("git", "diff", "--name-only", "--diff-filter=A", baseRef.get()) }
        .standardOutput
        .asText
        .map { output -> output.lines().filter { path -> path.endsWith(".kt") } }
    val minPercent = coverageMinPercent
    val sourceRoot = Regex("/src/(?:[A-Za-z]+Main|main)/kotlin/")
    doLast {
        val factory = DocumentBuilderFactory.newInstance()
        // The report names a DTD that is not on disk, and the parser would otherwise try to load it
        factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false)
        val sourceFiles = factory.newDocumentBuilder().parse(report.get().asFile).getElementsByTagName("sourcefile")
        // "<package path>/<File>.kt" to (covered, total) lines
        val linesBySource = (0 until sourceFiles.length)
            .map { index -> sourceFiles.item(index) as Element }
            .groupBy { sourceFile ->
                "${(sourceFile.parentNode as Element).getAttribute("name")}/${sourceFile.getAttribute("name")}"
            }.mapValues { (_, sameSource) ->
                val counters = sameSource.mapNotNull { sourceFile ->
                    val children = sourceFile.childNodes
                    (0 until children.length)
                        .map { index -> children.item(index) }
                        .filterIsInstance<Element>()
                        .firstOrNull { child -> child.tagName == "counter" && child.getAttribute("type") == "LINE" }
                }
                val covered = counters.sumOf { counter -> counter.getAttribute("covered").toInt() }
                covered to covered + counters.sumOf { counter -> counter.getAttribute("missed").toInt() }
            }.filterValues { lines -> lines.second > 0 }
        val measured = addedFiles.get().mapNotNull { path ->
            val source = sourceRoot.split(path, limit = 2).getOrNull(1) ?: return@mapNotNull null
            linesBySource[source]?.let { lines -> path to lines }
        }
        val belowTheBar = measured.filter { (_, lines) -> lines.first * 100 < minPercent * lines.second }
        logger.lifecycle(
            "verifyNewFilesCoverage: ${measured.size} new measured file(s), ${belowTheBar.size} below $minPercent%",
        )
        if (belowTheBar.isNotEmpty()) {
            val details = belowTheBar.joinToString(separator = "\n") { (path, lines) ->
                "  ${lines.first * 100 / lines.second}% (${lines.first}/${lines.second} lines)  $path"
            }
            throw GradleException("New files must have at least $minPercent% line coverage:\n$details")
        }
    }
}

subprojects {
    val modulePath = path
    pluginManager.withPlugin("org.jetbrains.kotlinx.kover") {
        rootProject.dependencies.add("kover", rootProject.dependencies.project(modulePath))
    }

    // Configure Kotlin compiler to use -Xexpect-actual-classes flag
    // This suppresses warnings about expect/actual classes being in Beta
    tasks.withType<KotlinCompile>().configureEach {
        compilerOptions {
            freeCompilerArgs.add("-Xexpect-actual-classes")
        }
    }
}

// Store listing screenshots are collected out of the generators' Fastlane-shaped output into
// store_listings/, one folder per platform and language, for eyeballing. Screens are produced by
// the `testAndroidHostTest` task of whichever feature module owns the screen. The App Store's go
// through the iOS simulator first (see configureAppleStoreScreenshots in build-logic), so they are
// generated by their own tasks and need a Mac; the Play ones build anywhere.
private val storeScreenshotLocales = mapOf(
    "pt-BR" to "pt_br",
    "en-US" to "en",
    "es" to "es",
)

private val playScreenshotDevices = mapOf(
    "images/phoneScreenshots" to "phone",
    "images/sevenInchScreenshots" to "tablet_7",
    "images/tenInchScreenshots" to "tablet_10",
)

private val appleScreenshotDevices = mapOf(
    "iphone65" to "iphone_6_5",
    "iphone67" to "iphone_6_7",
    "ipad13" to "ipad_13",
    "ipad11" to "ipad_11",
)

private val storeScreenshotModules = listOf(
    ":feature:reading_plan",
    ":feature:day",
    ":feature:day_study",
    ":feature:books",
    ":feature:read",
    ":feature:chat",
)

// The screens whose Play shots come from the native Android screen: their unit tests render it (see
// configurePlayStoreScreenshots in build-logic), and the README's too, while the shared module above
// keeps only its App Store shots.
private val nativePlayScreenshotModules = listOf(
    ":android:feature:books",
    ":android:feature:reading_plan",
    ":android:feature:day",
    ":android:feature:chat",
)

// The unit tests of every native Android module, which the build job of CI runs next to the app's.
tasks.register("nativeAndroidUnitTests") {
    group = "verification"
    description = "Runs the unit tests of every android/* module, including the native Play screenshot generators."
    dependsOn(
        subprojects
            .filter { module -> module.path.startsWith(":android:") && module.subprojects.isEmpty() }
            .map { module -> "${module.path}:testDebugUnitTest" },
    )
}

// The App Store shots come from the shared modules alone; the native modules only render Play ones,
// so the App Store tasks, which run on the release's Mac, leave them out.
private val appStoreScreenshotTasks = storeScreenshotModules.map { modulePath -> "$modulePath:testAndroidHostTest" }

// A shared module whose screen has a native Play generator renders no Play shot any more, so the Play
// tasks leave it out instead of running its README and unit tests for nothing.
private val sharedPlayScreenshotModules = storeScreenshotModules.filterNot { modulePath ->
    ":android$modulePath" in nativePlayScreenshotModules
}
private val playStoreScreenshotTasks =
    sharedPlayScreenshotModules.map { modulePath -> "$modulePath:testAndroidHostTest" } +
        nativePlayScreenshotModules.map { modulePath -> "$modulePath:testDebugUnitTest" }

// The generators all write into one shared directory and never clean it, so a screen that gets
// renamed would otherwise leave its old file there and be collected forever.
private val clearGeneratedStoreScreenshots = tasks.register<Delete>("clearGeneratedStoreScreenshots") {
    delete(layout.buildDirectory.dir("outputs/store-screenshots"))
}

// The README grid carries one screen the listings do not — the book details — so that module runs
// for the README task alone; every other native generator produces both sets from the same fixtures.
private val readmeScreenshotModules = nativePlayScreenshotModules + ":android:feature:book_details"
private val readmeScreenshotTasks = readmeScreenshotModules.map { modulePath -> "$modulePath:testDebugUnitTest" }

// Each generator module paired with the test task that renders its shots.
private val screenshotGeneratorTasks =
    storeScreenshotModules.map { modulePath -> modulePath to "testAndroidHostTest" } +
        readmeScreenshotModules.map { modulePath -> modulePath to "testDebugUnitTest" }

screenshotGeneratorTasks.forEach { (modulePath, taskName) ->
    project(modulePath).tasks.matching { task -> task.name == taskName }.configureEach {
        dependsOn(clearGeneratedStoreScreenshots)
    }
}

private fun registerCollectStoreScreenshots(
    name: String,
    storeDescription: String,
    platform: String,
    devices: Map<String, String>,
    generatorTasks: List<String>,
): TaskProvider<Task> = tasks.register(name) {
    group = "store-screenshots"
    description = "Regenerates the $storeDescription screenshots and collects them into store_listings/$platform/."
    dependsOn(generatorTasks)
    val generatedDir = layout.buildDirectory.dir("outputs/store-screenshots")
    val platformDir = layout.projectDirectory.dir("store_listings/$platform")
    val locales = storeScreenshotLocales
    doLast {
        // Wiped first so a screen that was renamed or dropped cannot leave a stale image behind.
        platformDir.asFile.deleteRecursively()
        var collected = 0
        val modules = generatedDir
            .get()
            .asFile
            .list()
            .orEmpty()
        locales.forEach { (locale, language) ->
            devices.forEach { (sourcePath, device) ->
                // store_listings/<platform>/<language>/<device>/<screen>.png
                val destination = platformDir.asFile.resolve("$language/$device")
                destination.mkdirs()
                modules.forEach { module ->
                    val source = generatedDir.get().asFile.resolve("$module/$locale/$sourcePath")
                    source.listFiles { file -> file.extension == "png" }?.forEach { png ->
                        png.copyTo(destination.resolve(png.name), overwrite = true)
                        collected++
                    }
                }
            }
        }
        logger.lifecycle("$name: collected $collected screenshot(s) into store_listings/$platform/")
    }
}

private val collectPlayStoreScreenshots = registerCollectStoreScreenshots(
    name = "collectPlayStoreScreenshots",
    storeDescription = "Google Play",
    platform = "android",
    devices = playScreenshotDevices,
    generatorTasks = playStoreScreenshotTasks,
)

private val collectAppStoreScreenshots = registerCollectStoreScreenshots(
    name = "collectAppStoreScreenshots",
    storeDescription = "App Store",
    platform = "ios",
    devices = appleScreenshotDevices,
    generatorTasks = appStoreScreenshotTasks,
)

tasks.register("collectStoreScreenshots") {
    group = "store-screenshots"
    description = "Regenerates every store screenshot, Play and App Store, and collects it into store_listings/."
    dependsOn(collectPlayStoreScreenshots, collectAppStoreScreenshots)
}

// Play and Apple each fan a single generated Spanish set out to their own regional codes, read off
// the two consoles: Play carries es-419/es-ES/es-US, App Store Connect carries es-MX/es-ES.
private val playStoreLocales = mapOf(
    "en-US" to listOf("en-US"),
    "pt-BR" to listOf("pt-BR"),
    "es" to listOf("es-419", "es-ES", "es-US"),
)

private val appStoreLocales = mapOf(
    "en-US" to listOf("en-US"),
    "pt-BR" to listOf("pt-BR"),
    "es" to listOf("es-MX", "es-ES"),
)

// Generator output directory to the images/ subdirectory Play expects it under.
private val playStoreDevices = mapOf(
    "images/phoneScreenshots" to "phoneScreenshots",
    "images/sevenInchScreenshots" to "sevenInchScreenshots",
    "images/tenInchScreenshots" to "tenInchScreenshots",
)

tasks.register("stagePlayStoreScreenshots") {
    group = "store-screenshots"
    description = "Regenerates the Google Play screenshots into the layout fastlane uploads from."
    dependsOn(playStoreScreenshotTasks)
    val generatedDir = layout.buildDirectory.dir("outputs/store-screenshots")
    val playDir = layout.projectDirectory.dir("fastlane/metadata/android")
    val playLocales = playStoreLocales
    val playDevices = playStoreDevices
    doLast {
        var staged = 0
        val modules = generatedDir
            .get()
            .asFile
            .list()
            .orEmpty()
        playLocales.forEach { (locale, storeLocales) ->
            playDevices.forEach { (sourcePath, imagesDir) ->
                storeLocales.forEach { storeLocale ->
                    val destination = playDir.asFile.resolve("$storeLocale/images/$imagesDir")
                    destination.deleteRecursively()
                    destination.mkdirs()
                    modules.forEach { module ->
                        val source = generatedDir.get().asFile.resolve("$module/$locale/$sourcePath")
                        source.listFiles { file -> file.extension == "png" }?.forEach { png ->
                            png.copyTo(destination.resolve(png.name), overwrite = true)
                            staged++
                        }
                    }
                }
            }
        }
        logger.lifecycle("stagePlayStoreScreenshots: staged $staged screenshot(s) for fastlane")
    }
}

// deliver reads fastlane/screenshots/<locale>/*.png flat and infers the device from the image size,
// so the suffix only keeps one screen's iPhone and iPad shots from colliding.
tasks.register("stageAppStoreScreenshots") {
    group = "store-screenshots"
    description = "Regenerates the App Store screenshots into the layout fastlane uploads from. Needs a Mac."
    dependsOn(appStoreScreenshotTasks)
    val generatedDir = layout.buildDirectory.dir("outputs/store-screenshots")
    val appleDir = layout.projectDirectory.dir("fastlane/screenshots")
    val appleLocales = appStoreLocales
    val appleDevices = appleScreenshotDevices
    doLast {
        var staged = 0
        val modules = generatedDir
            .get()
            .asFile
            .list()
            .orEmpty()
        appleLocales.forEach { (locale, storeLocales) ->
            storeLocales.forEach { storeLocale ->
                val destination = appleDir.asFile.resolve(storeLocale)
                destination.deleteRecursively()
                destination.mkdirs()
                appleDevices.forEach { (sourcePath, suffix) ->
                    modules.forEach { module ->
                        val source = generatedDir.get().asFile.resolve("$module/$locale/$sourcePath")
                        source.listFiles { file -> file.extension == "png" }?.forEach { png ->
                            png.copyTo(destination.resolve("${png.nameWithoutExtension}_$suffix.png"), overwrite = true)
                            staged++
                        }
                    }
                }
            }
        }
        logger.lifecycle("stageAppStoreScreenshots: staged $staged screenshot(s) for fastlane")
    }
}

// The README's screenshots are versioned, unlike the listings' — a reader has to see them without
// running anything — so they are written small enough to be worth committing: the phone shots at
// three to a row of GitHub's content column, the landscape one at its full width.
private val readmePortraitWidth = 460
private val readmeLandscapeWidth = 1200

tasks.register("updateReadmeScreenshots") {
    group = "store-screenshots"
    description = "Regenerates the screenshots the README shows and commits them to docs/screenshots/."
    dependsOn(readmeScreenshotTasks)
    val generatedDir = layout.buildDirectory.dir("outputs/store-screenshots")
    val screenshotsDir = layout.projectDirectory.dir("docs/screenshots")
    val portraitWidth = readmePortraitWidth
    val landscapeWidth = readmeLandscapeWidth
    doLast {
        // Drawn down in halving steps before the last one: a single draw straight from 1242px to
        // 460px samples too few of the pixels it skips and leaves the app's hairline dividers and
        // small text ragged.
        fun BufferedImage.renderAt(targetWidth: Int): BufferedImage {
            val targetHeight = (height.toLong() * targetWidth / width).toInt()
            val scaled = BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_RGB)
            val graphics = scaled.createGraphics()
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
            graphics.drawImage(this, 0, 0, targetWidth, targetHeight, null)
            graphics.dispose()
            return scaled
        }

        fun BufferedImage.renderScaledTo(targetWidth: Int): BufferedImage {
            var current = this
            while (current.width > targetWidth * 2) {
                current = current.renderAt(current.width / 2)
            }
            return if (current.width == targetWidth) current else current.renderAt(targetWidth)
        }

        val generated = generatedDir
            .get()
            .asFile
            .listFiles()
            .orEmpty()
            .sortedBy { module -> module.name }
            .flatMap { module ->
                module
                    .resolve("en-US/images/readme")
                    .listFiles { file -> file.extension == "png" }
                    .orEmpty()
                    .sortedBy { png -> png.name }
            }
        // Collected before anything is deleted: the folder is versioned, and a filtered test run
        // that produced nothing would otherwise empty it and take the README's images with it.
        check(generated.isNotEmpty()) {
            "No README screenshots were generated under ${generatedDir.get().asFile}."
        }
        // Wiped so a shot that was renamed or dropped cannot stay in the folder — and in the
        // README — forever.
        screenshotsDir.asFile.deleteRecursively()
        screenshotsDir.asFile.mkdirs()
        generated.forEach { png ->
            val image = ImageIO.read(png)
            val targetWidth = if (image.width > image.height) landscapeWidth else portraitWidth
            ImageIO.write(image.renderScaledTo(targetWidth), "png", screenshotsDir.asFile.resolve(png.name))
        }
        logger.lifecycle("updateReadmeScreenshots: wrote ${generated.size} screenshot(s) into docs/screenshots/")
    }
}
