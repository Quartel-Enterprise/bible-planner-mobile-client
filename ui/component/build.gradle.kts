import com.bibleplanner.buildlogic.dependWebTargetsOnWebMain

plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
    alias(libs.plugins.bibleplanner.kotlin.composeMultiplatform)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.ui.component"
    }

    jvm()

    sourceSets {
        /*
         * Why: Calf and compose-shimmer publish only for these targets, so only this source set (and iosMain below
         * it, for AppSwitch and PlatformAlertDialog) names them: the
         * components wrap them behind an expect (AppCircularProgressIndicator, AppSlider, the picker states,
         * AppAdaptiveNavigationBar, AppDropdownMenu, Modifier.shimmer), which a target they don't publish for
         * implements on its own.
         */
        val calfMain = create("calfMain") {
            dependsOn(commonMain.get())
            dependencies {
                implementation(libs.calf.ui)
                implementation(libs.compose.shimmer)
            }
        }

        // Why: Android and the non-mobile targets draw the Material components where iOS draws native ones.
        val nonIosMain = create("nonIosMain") {
            dependsOn(commonMain.get())
        }

        androidMain {
            dependsOn(nonIosMain)
            dependsOn(calfMain)
        }

        // Why: iOS and the non-mobile targets render with Skia, unlike Android.
        val skikoMain = create("skikoMain") {
            dependsOn(commonMain.get())
        }

        val nonMobileMain = create("nonMobileMain") {
            dependsOn(nonIosMain)
            dependsOn(skikoMain)
        }

        jvmMain {
            dependsOn(nonMobileMain)
            dependsOn(calfMain)
        }

        webMain {
            dependsOn(nonMobileMain)
            dependsOn(calfMain)
        }

        iosMain {
            dependsOn(skikoMain)
            dependsOn(calfMain)
        }
        iosArm64Main {
            dependsOn(iosMain.get())
        }
        iosSimulatorArm64Main {
            dependsOn(iosMain.get())
        }

        commonMain.dependencies {
            // Core
            implementation(projects.core.provider.platform)
            implementation(projects.core.utils)
            implementation(projects.core.verseAnnotations)

            // UI
            implementation(projects.ui.theme)
            implementation(projects.ui.utils)
            implementation(projects.ui.icons)

            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.materialIconsExtended)
            implementation(libs.compose.components.resources)

            // Coil (image loading)
            implementation(libs.coil.compose)
            implementation(libs.coil.network.ktor)
        }
    }

    // Why: the dependsOn edges above turn off the default hierarchy.
    dependWebTargetsOnWebMain()
}

compose.resources {
    publicResClass = true
}
