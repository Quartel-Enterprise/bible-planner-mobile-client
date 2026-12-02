import com.bibleplanner.buildlogic.dependWebTargetsOnWebMain

plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.core.remoteconfig"
        withHostTest {}
    }

    jvm()

    listOf(
        iosArm64(),
        iosSimulatorArm64(),
    ).forEach {}

    sourceSets {
        commonMain.dependencies {
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.kotlinx.coroutines.core)
        }

        androidMain.dependencies {
            implementation(project.dependencies.platform(libs.firebase.bom))
            implementation(libs.firebase.config)
            implementation(libs.kermit)
            implementation(libs.koin.android)
            implementation(projects.core.utils)
        }

        val nonMobileMain = create("nonMobileMain") {
            dependsOn(commonMain.get())
            dependencies {
                implementation(projects.core.utils)
                implementation(project.dependencies.platform(libs.supabase.bom))
                implementation(libs.supabase.functions)
                implementation(libs.ktor.client.core)
                implementation(libs.kotlinx.serialization.json)
                implementation(libs.kermit)
            }
        }

        jvmMain {
            dependsOn(nonMobileMain)
        }

        /*
         * Why: the iOS and Mac apps read Firebase Remote Config in Swift; the Mac app binds the Supabase proxy of
         * desktop and web (remoteConfigProxyModule) only when its build has no GoogleService-Info.plist.
         */
        macosMain {
            dependsOn(nonMobileMain)
        }

        macosArm64Main {
            dependsOn(macosMain.get())
        }

        webMain {
            dependsOn(nonMobileMain)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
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
    }

    // Why: the dependsOn edges above turn off the default hierarchy.
    dependWebTargetsOnWebMain()
}
