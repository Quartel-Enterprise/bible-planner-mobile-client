import com.bibleplanner.buildlogic.dependWebTargetsOnWebMain

plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.core.provider.ads"
        withHostTest {}
    }

    jvm()

    listOf(
        iosArm64(),
        iosSimulatorArm64(),
    ).forEach {}

    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.utils)
            implementation(projects.core.provider.platform)
            implementation(libs.kotlinx.coroutines.core)
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.kermit)
        }

        commonTest.dependencies {
            implementation(projects.core.provider.ads.testing)
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }

        val nonMobileMain = create("nonMobileMain") {
            dependsOn(commonMain.get())
        }

        jvmMain {
            dependsOn(nonMobileMain)
        }

        // Why: AdMob has no macOS SDK, so macOS takes the fallback that never loads an ad.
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
            dependsOn(commonMain.get())
        }
        iosArm64Main {
            dependsOn(iosMain.get())
        }
        iosSimulatorArm64Main {
            dependsOn(iosMain.get())
        }

        androidMain.dependencies {
            implementation(libs.play.services.ads)
            implementation(libs.user.messaging.platform)
            implementation(libs.koin.android)
        }
    }

    // Why: the dependsOn edges above turn off the default hierarchy.
    dependWebTargetsOnWebMain()
}

dependencies {
    constraints {
        "androidMainImplementation"(libs.play.hsdp)
    }
}
