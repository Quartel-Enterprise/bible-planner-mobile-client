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
        // Why: iOS and the non-mobile targets (macOS among them) render with Skia, unlike Android.
        val skikoMain = create("skikoMain") {
            dependsOn(commonMain.get())
        }

        val nonMobileMain = create("nonMobileMain") {
            dependsOn(skikoMain)
        }

        jvmMain {
            dependsOn(nonMobileMain)
        }

        macosMain {
            dependsOn(nonMobileMain)
        }

        macosArm64Main {
            dependsOn(macosMain.get())
        }

        webMain {
            dependsOn(nonMobileMain)
        }

        iosMain {
            dependsOn(skikoMain)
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
