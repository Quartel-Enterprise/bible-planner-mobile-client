import com.bibleplanner.buildlogic.dependWebTargetsOnWebMain
import com.codingfeline.buildkonfig.compiler.FieldSpec
import java.util.Properties

plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
    alias(libs.plugins.buildkonfig)
    alias(libs.plugins.kotlin.serialization)
}

buildkonfig {
    packageName = "com.quare.bibleplanner.core.provider.billing"
    // defaults that can be overridden
    defaultConfigs {
        val properties = Properties()
        val localPropertiesFile = rootProject.file("local.properties")
        if (localPropertiesFile.exists()) {
            properties.load(localPropertiesFile.inputStream())
        }
        val revenueKeys = listOf(
            "REVENUECAT_TEST_API_KEY",
            "REVENUECAT_APP_STORE_API_KEY",
            "REVENUECAT_PLAY_STORE_API_KEY",
            "REVENUECAT_WEB_BILLING_API_KEY",
            "REVENUECAT_WEB_PURCHASE_LINK",
            "REVENUECAT_WEB_BILLING_SANDBOX_API_KEY",
            "REVENUECAT_WEB_PURCHASE_LINK_SANDBOX",
        )
        revenueKeys.forEach { name ->
            buildConfigField(
                type = FieldSpec.Type.STRING,
                name = name,
                value = properties.getProperty(name).orEmpty(),
            )
            if (!properties.containsKey(name)) {
                logger.warn(getRevenueErrorMessage(name))
            }
        }
    }
}

private fun getRevenueErrorMessage(keyName: String): String =
    "⚠️ $keyName not found in local.properties. RevenueCat features will not work correctly. See docs/setup_revenuecat.md for setup instructions."
kotlin {
    android {
        namespace = "com.quare.bibleplanner.core.provider.billing"
        withHostTest {}
    }

    jvm()

    listOf(
        iosArm64(),
        iosSimulatorArm64(),
    ).forEach {}

    sourceSets {

        named { it.lowercase().startsWith("ios") }.configureEach {
            languageSettings {
                optIn("kotlinx.cinterop.ExperimentalForeignApi")
            }
        }

        commonMain.dependencies {
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.kotlinx.coroutines.core)
            implementation(projects.core.provider.analytics)
            implementation(projects.core.remoteConfig)
            implementation(projects.core.user)
            implementation(libs.kotlinx.datetime)
            implementation(projects.core.date)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }

        jvmTest.dependencies {
            implementation(libs.ktor.client.mock)
        }

        val mobileMain = create("mobileMain") {
            dependsOn(commonMain.get())
            dependencies {
                api(libs.revenuecat.core)
                api(libs.revenuecat.result)
                implementation(projects.core.provider.platform)
                implementation(projects.core.utils)
            }
        }

        androidMain {
            dependsOn(mobileMain)
            dependencies {
                implementation(project.dependencies.platform(libs.firebase.bom))
            }
        }

        iosMain {
            dependsOn(mobileMain)
        }

        iosArm64Main {
            dependsOn(iosMain.get())
        }

        iosSimulatorArm64Main {
            dependsOn(iosMain.get())
        }

        val nonMobileMain = create("nonMobileMain") {
            dependsOn(commonMain.get())
            dependencies {
                implementation(libs.ktor.client.core)
                implementation(libs.ktor.client.contentNegotiation)
                implementation(libs.ktor.serialization.kotlinxJson)
                implementation(libs.kotlinx.serialization.json)
                implementation(libs.kermit)
                implementation(projects.core.utils)
                implementation(projects.core.provider.platform)
            }
        }

        // Why: RevenueCat's SDK has no macOS artifact, so macOS buys through the web checkout, as desktop does.
        macosMain {
            dependsOn(nonMobileMain)
            dependencies {
                implementation(libs.ktor.client.darwin)
            }
        }

        macosArm64Main {
            dependsOn(macosMain.get())
        }

        jvmMain {
            dependsOn(nonMobileMain)
            dependencies {
                implementation(libs.ktor.client.cio)
            }
        }

        webMain {
            dependsOn(nonMobileMain)
            dependencies {
                implementation(libs.ktor.client.js)
                implementation(libs.kotlinx.browser)
            }
        }
    }

    // Why: the dependsOn edges above turn off the default hierarchy.
    dependWebTargetsOnWebMain()
}
