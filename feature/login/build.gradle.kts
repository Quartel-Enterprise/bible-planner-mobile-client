import com.bibleplanner.buildlogic.dependWebTargetsOnWebMain

plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
    alias(libs.plugins.bibleplanner.kotlin.composeMultiplatform)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.feature.login"
        withHostTest {}
    }

    jvm()

    sourceSets {
        // Why: compose-auth's native Google and Apple sign-in only exists on Android and iOS (NativeSignInEffect).
        val mobileMain = create("mobileMain") {
            dependsOn(commonMain.get())
            dependencies {
                implementation(project.dependencies.platform(libs.supabase.bom))
                implementation(libs.supabase.compose.auth)
            }
        }
        val nonMobileMain = create("nonMobileMain") {
            dependsOn(commonMain.get())
        }
        androidMain {
            dependsOn(mobileMain)
        }
        // Why: iOS and macOS sign in with the ID token SwiftUI gets from Apple or Google (IdTokenSignIn).
        appleMain {
            dependsOn(commonMain.get())
        }
        iosMain {
            dependsOn(mobileMain)
            dependsOn(appleMain.get())
        }
        iosArm64Main {
            dependsOn(iosMain.get())
        }
        iosSimulatorArm64Main {
            dependsOn(iosMain.get())
        }
        jvmMain {
            dependsOn(nonMobileMain)
        }
        macosMain {
            dependsOn(nonMobileMain)
            dependsOn(appleMain.get())
        }
        macosArm64Main {
            dependsOn(macosMain.get())
        }
        webMain {
            dependsOn(nonMobileMain)
        }

        androidMain.dependencies {
            // NoCredentialException, which AndroidIsGoogleCredentialUnavailable reads to tell a Google
            // credential the platform could not provide from any other sign-in failure.
            implementation(libs.androidx.credentials)
        }
        jvmMain.dependencies {
            // Desktop-only: needed by JvmGoogleSignInStarter to render the OAuth success
            // page using the user's selected theme and language instead of the browser's.
            implementation(projects.core.provider.language)
            implementation(projects.core.preferences.themeSelection)
            implementation(projects.ui.theme)
        }
        webMain.dependencies {
            implementation(libs.kotlinx.browser)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
        commonMain.dependencies {
            // Core
            implementation(projects.core.model)
            api(projects.core.presentation)
            implementation(projects.core.user)
            implementation(projects.core.utils)
            implementation(projects.core.provider.analytics)
            implementation(projects.core.provider.platform)

            // UI
            implementation(projects.ui.component)
            implementation(projects.ui.utils)
            implementation(projects.ui.theme)

            // Compose
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.materialIconsExtended)
            implementation(libs.compose.components.resources)

            // Navigation 3
            implementation(libs.navigation3.ui)

            // Ktor (HttpRequestTimeoutException, used to map login failures to a friendly message)
            implementation(libs.ktor.client.core)

            // Supabase
            implementation(project.dependencies.platform(libs.supabase.bom))
            implementation(libs.supabase.auth)

            // Koin
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)
        }
    }

    // Why: the dependsOn edges above turn off the default hierarchy.
    dependWebTargetsOnWebMain()
}
