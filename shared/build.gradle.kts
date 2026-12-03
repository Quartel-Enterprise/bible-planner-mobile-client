import com.bibleplanner.buildlogic.configureKotlinJvmTarget
import com.bibleplanner.buildlogic.getAndroidSdkVersions
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.targets.native.tasks.KotlinNativeTest

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlinMultiplatformLibrary)
    alias(libs.plugins.bibleplanner.kotlin.composeMultiplatform)
}

// Why: the store captures' seed (docs/store-listing-screenshots.md) is compiled only into the framework of an Xcode
// Debug build and the JS library scripts/readme-hero builds, which pass this; every other build, a release's and the
// deployed site's included, gets its no-op twin.
val includesStoreScreenshots = providers.gradleProperty("bibleplanner.storeScreenshots").orNull == "true"

// The platform's seed (<platform>StoreScreenshots) with the flag, or its twin without.
fun getStoreScreenshotsSourceDir(platform: String): String = if (includesStoreScreenshots) {
    "src/${platform}StoreScreenshots/kotlin"
} else {
    "src/${platform}StoreScreenshotsOff/kotlin"
}

kotlin {
    val androidSdkVersions = getAndroidSdkVersions()
    android {
        compileSdk = androidSdkVersions.compileSdk
        minSdk = androidSdkVersions.minSdk
        namespace = "com.quare.bibleplanner.shared"
        experimentalProperties["android.experimental.kmp.enableAndroidResources"] = true
        withHostTest {}
    }

    // Why: NativeViewController is an expect class, the platform view controller the SwiftUI screen bridges name.
    compilerOptions.freeCompilerArgs.add("-Xexpect-actual-classes")

    // Why: the native macOS app shares the iOS app's SwiftUI screens, so it links the same framework.
    listOf(
        iosArm64(),
        iosSimulatorArm64(),
        macosArm64(),
    ).forEach { appleTarget ->
        appleTarget.binaries.framework {
            baseName = "Shared"
            isStatic = true
            export(projects.core.remoteConfig)
            export(projects.core.provider.analytics)
            export(projects.core.provider.crashlytics)
            export(projects.core.provider.ads)
            export(projects.core.model)
            export(projects.core.presentation)
            export(projects.feature.readingPlan)
            export(projects.feature.books)
            export(projects.feature.read)
            export(projects.core.chapterListening)
            export(projects.core.verseAnnotations)
            export(projects.feature.main)
            export(projects.core.profile)
            export(projects.core.books)
            export(projects.feature.day)
            export(projects.feature.releaseNotes)
            export(projects.feature.profile)
            export(projects.feature.preferences.themeSelection)
            export(projects.feature.preferences.appLanguage)
            export(projects.feature.contactSupport)
            export(projects.core.provider.billing)
            export(projects.core.provider.platform)
            export(projects.core.preferences.studySuggestion)
            export(projects.core.utils)
            export(projects.feature.login)
            export(projects.feature.loginWarning)
            export(projects.feature.loginSyncNudge)
            export(projects.feature.notificationPermission)
            export(projects.feature.preferences.bibleVersion)
            export(projects.feature.preferences.editPlanStartDate)
            export(projects.feature.preferences.studySuggestion)
            export(projects.feature.paywall)
            export(projects.feature.paywallTeaser)
            export(projects.feature.subscriptionDetails)
            export(projects.feature.donation)
            export(projects.feature.donation.pixQr)
            export(projects.feature.studyUnlock)
            export(projects.feature.addNotesFreeWarning)
            export(projects.feature.congrats)
            export(projects.feature.accountDetails)
            export(projects.feature.editProfile)
            export(projects.feature.logout)
            export(projects.feature.deleteAccount)
            export(projects.feature.deleteProgress)
            export(projects.core.date)
            export(projects.core.devices)
            export(projects.feature.verse.selectionMenu)
            export(projects.feature.verse.share)
            export(projects.feature.bookDetails)
            export(projects.feature.dayReadingComplete)
            export(projects.feature.inAppUpdate)
            export(projects.feature.verse.annotations)
            export(projects.feature.verse.addNote)
            export(projects.feature.chapterStudy)
            export(projects.feature.dayStudy)
            export(projects.core.chapterStudy)
            export(projects.core.dayStudy)
            export(projects.feature.chat)
            export(projects.feature.deleteNotes)
            export(projects.feature.deleteVersion)
        }
    }

    jvm()

    // Why: the React web app imports the ViewModels from this library, see docs/architecture/native-ui-migration.md.
    js {
        outputModuleName = "shared"
        browser()
        // Why: ES modules give the React app plain named exports and keep import.meta.url (the Room worker).
        useEsModules()
        binaries.library()
        generateTypeScriptDefinitions()
    }

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
    }

    sourceSets {
        androidMain.dependencies {
            implementation(projects.core.notification)
            implementation(libs.compose.ui.toolingPreview)
            implementation(libs.androidx.activity.compose)

            // Koin
            implementation(libs.koin.android)

            // WorkManager
            implementation(libs.androidx.work.runtime.ktx)

            implementation(libs.kermit)

            // Room: framework SQLite driver, so the Android app does not ship the
            // bundled libsqliteJni.so native library (missing-ABI-split crashes).
            implementation(libs.androidx.sqlite.framework)
        }

        // Why: the iOS and the macOS app start the store captures' seed, and the React app's library starts it for the
        // README's image; see docs/store-listing-screenshots.md.
        appleMain {
            kotlin.srcDir(getStoreScreenshotsSourceDir("apple"))
            if (includesStoreScreenshots) {
                kotlin.srcDir("src/storeScreenshots/kotlin")
                dependencies {
                    // Why: the seed runs on a DataStore of its own.
                    implementation(projects.core.provider.dataStore)
                    addStoreScreenshotsSeedDependencies()
                }
            }
        }
        jsMain {
            kotlin.srcDir(getStoreScreenshotsSourceDir("js"))
            if (includesStoreScreenshots) {
                kotlin.srcDir("src/storeScreenshots/kotlin")
                dependencies { addStoreScreenshotsSeedDependencies() }
            }
        }

        appleMain.dependencies {
            implementation(libs.androidx.sqlite.bundled)
            implementation(libs.quare.loadable)

            // Why: the SwiftUI Profile tab and the contact support sheet reach their ViewModels through the framework.
            api(projects.feature.profile)
            api(projects.feature.contactSupport)
            // Why: the SwiftUI account screens reach these modules' types through the Shared framework.
            api(projects.feature.accountDetails)
            api(projects.feature.editProfile)
            api(projects.core.date)
            // Why: the SwiftUI annotations screen and verse note sheet reach their ViewModels through the framework.
            api(projects.feature.verse.annotations)
            api(projects.feature.verse.addNote)
            // Why: the SwiftUI chapter and day studies reach their ViewModels and study models through the framework.
            api(projects.feature.chapterStudy)
            api(projects.feature.dayStudy)
            api(projects.core.chapterStudy)
            api(projects.core.dayStudy)
            // Why: the SwiftUI chat reaches its ViewModel and the send failure model through the framework.
            api(projects.feature.chat)
            // Why: the delete notes and delete Bible version alerts reach their ViewModels through the framework.
            api(projects.feature.deleteNotes)
            api(projects.feature.deleteVersion)
            // Why: the SwiftUI crop screen reads the picked photo's size and the cropper's cover scale (NativeCropPhoto).
            implementation(projects.core.image)
        }

        // Why: the desktop app data import edits the copied DataStore and logs what it couldn't copy.
        macosMain.dependencies {
            implementation(projects.core.provider.dataStore)
            implementation(libs.kermit)
        }

        // Why: the bridge package exports the presenters React uses, see docs/architecture/native-ui-migration.md.
        jsMain {
            languageSettings.optIn("kotlin.js.ExperimentalJsExport")
            dependencies {
                // Why: the delete notes dialog the React day opens; commonMain reaches it only through :core:navigation.
                implementation(projects.feature.deleteNotes)
                // Why: the reader's header keeps its Bible version abbreviation in a Loadable, which ReadJsMapping unwraps.
                implementation(libs.quare.loadable)
                // Why: the Profile tab and the contact support sheet it opens, which commonMain reaches the same way.
                implementation(projects.feature.profile)
                implementation(projects.feature.contactSupport)
                // Why: the signed in user the contact support state carries.
                implementation(projects.core.user)
                // Why: the release notes' relative dates, and the study suggestion's settings, also a Loadable (above).
                implementation(projects.core.date)
                // Why: the annotations route the Profile tab opens, which commonMain reaches only through :core:navigation.
                implementation(projects.feature.verse.annotations)
                // Why: the verse note editor the reader and the annotations open, reached only through :core:navigation.
                implementation(projects.feature.verse.addNote)
                // Why: the delete Bible version confirmation the React Bible version sheet opens, reached the same way.
                implementation(projects.feature.deleteVersion)
                // Why: the chapter and day study routes, which commonMain reaches only through :core:navigation.
                implementation(projects.feature.chapterStudy)
                implementation(projects.feature.dayStudy)
                implementation(projects.core.chapterStudy)
                implementation(projects.core.dayStudy)
                // Why: the AI chat route, which commonMain reaches only through :core:navigation.
                implementation(projects.feature.chat)
                // Why: the login warning and the login sync nudge, which commonMain reaches only through :core:navigation.
                implementation(projects.feature.loginWarning)
                implementation(projects.feature.loginSyncNudge)
                // Why: the back stack a web sign-in saves before the page leaves for the provider (SignInReturnStack).
                implementation(libs.kotlinx.serialization.json)
                // Why: the account details and edit profile routes, which commonMain reaches only through :core:navigation.
                implementation(projects.feature.accountDetails)
                implementation(projects.feature.editProfile)
                // Why: the browser's photo reader and cropper the crop route uses on JS (image/BrowserPhotos.kt).
                implementation(projects.core.image)
            }
        }

        jvmMain.dependencies {
            implementation(libs.androidx.sqlite.bundled)
        }
        jvmTest.dependencies {
            // Why: the end-to-end flows' ViewModels need a Dispatchers.Main, which Calf used to bring in on the JVM.
            implementation(libs.kotlinx.coroutines.swing)
        }
        commonMain.dependencies {
            // Feature
            api(projects.feature.materialYou)
            api(projects.feature.inAppUpdate)
            api(projects.feature.notificationPermission)
            api(projects.feature.preferences.themeSelection)
            api(projects.feature.preferences.studySuggestion)
            api(projects.feature.readingPlan)
            api(projects.feature.books)
            api(projects.feature.read)
            api(projects.core.chapterListening)
            api(projects.core.verseAnnotations)
            api(projects.feature.main)
            api(projects.core.profile)
            api(projects.feature.day)
            api(projects.feature.releaseNotes)
            api(projects.feature.deleteProgress)
            api(projects.feature.deleteAccount)
            api(projects.feature.login)
            api(projects.feature.logout)
            api(projects.feature.preferences.editPlanStartDate)
            api(projects.feature.preferences.bibleVersion)
            api(projects.feature.preferences.appLanguage)
            api(projects.feature.bookDetails)
            api(projects.feature.dayReadingComplete)
            api(projects.feature.loginWarning)
            api(projects.feature.loginSyncNudge)
            api(projects.feature.paywall)
            api(projects.feature.paywallTeaser)
            api(projects.feature.subscriptionDetails)
            api(projects.feature.donation)
            api(projects.feature.donation.pixQr)
            api(projects.feature.studyUnlock)
            api(projects.feature.addNotesFreeWarning)
            api(projects.feature.congrats)
            api(projects.feature.verse.selectionMenu)
            api(projects.feature.verse.share)

            // Core
            api(projects.core.books)
            api(projects.core.model)
            api(projects.core.navigation)
            api(projects.core.plan)
            api(projects.core.preferences.materialYou)
            api(projects.core.preferences.themeSelection)
            api(projects.core.preferences.studySuggestion)
            api(projects.core.inAppUpdate)
            api(projects.core.sync)
            api(projects.core.remoteConfig)
            api(projects.core.provider.koin)
            api(projects.core.provider.language)
            api(projects.core.provider.platform)
            api(projects.core.provider.room)
            api(projects.core.provider.supabase)
            api(projects.core.provider.billing)
            api(projects.core.provider.analytics)
            api(projects.core.provider.crashlytics)
            api(projects.core.provider.ads)
            api(projects.core.presentation)
            implementation(projects.core.studyUnlock)
            api(projects.core.utils)
            api(projects.core.devices)
            implementation(projects.core.installAttribution)

            // UI
            api(projects.ui.theme)
            api(projects.ui.utils)

            // Compose
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.ui.toolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)

            // Koin
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)

            // Room
            implementation(libs.androidx.room.runtime)

            // Date
            implementation(libs.kotlinx.datetime)
        }

        // The end-to-end flows: the whole app, with only the outside world faked through Koin (:shared:testing).
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(projects.shared.testing)
        }
    }
}

configureKotlinJvmTarget()

// The end-to-end flows run on the JVM only (Android draws its native root, whose copies of the flows are
// :androidApp's): they were written while the iOS tabs were a native UITabBar a Compose test couldn't reach, and
// turning them on for the simulator and the Mac is its own change.
tasks.withType<KotlinNativeTest>().configureEach {
    filter.excludeTestsMatching("com.quare.bibleplanner.e2e.*")
}

/*
 * Why: the seed runs signed out, on a Supabase session kept in memory, against a fake Supabase that serves the reader's
 * verses and the study (StoreScreenshotsServer), as the end-to-end tests' does.
 */
fun org.jetbrains.kotlin.gradle.plugin.KotlinDependencyHandler.addStoreScreenshotsSeedDependencies() {
    implementation(project.dependencies.platform(libs.supabase.bom))
    implementation(libs.supabase.auth)
    implementation(libs.ktor.client.mock)
    implementation(libs.kotlinx.serialization.json)
    implementation(projects.core.provider.supabase.testing)
}
