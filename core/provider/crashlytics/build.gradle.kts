import com.codingfeline.buildkonfig.compiler.FieldSpec
import java.util.Properties

plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
    alias(libs.plugins.buildkonfig)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.core.provider.crashlytics"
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
            implementation(libs.kermit)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }

        androidMain.dependencies {
            implementation(project.dependencies.platform(libs.firebase.bom))
            implementation(libs.firebase.crashlytics)
            implementation(libs.koin.android)
        }

        jvmMain.dependencies {
            implementation(libs.sentry)
        }

        iosMain.dependencies {
            implementation(libs.crashkios.crashlytics)
        }

        // Why: the Mac app reports to the desktop app's Sentry project; the macosApp target links Sentry Cocoa.
        macosMain.dependencies {
            implementation(libs.sentryKotlinMultiplatform)
        }
    }
}

val sentryDsn: String = run {
    val properties = Properties()
    val localPropertiesFile = rootProject.file("local.properties")
    if (localPropertiesFile.exists()) {
        properties.load(localPropertiesFile.inputStream())
    }
    properties.getProperty("SENTRY_DSN").orEmpty()
}

buildkonfig {
    packageName = "com.quare.bibleplanner.core.provider.crashlytics.generated"
    objectName = "CrashlyticsBuildKonfig"

    defaultConfigs {
        buildConfigField(FieldSpec.Type.STRING, "SENTRY_DSN", sentryDsn)
        buildConfigField(FieldSpec.Type.STRING, "APP_VERSION", project.property("versionName").toString())
    }
}

// Only the JVM and macOS targets read SENTRY_DSN, so the warning belongs to those compilations
// instead of firing on every Android and iOS build that configures this module.
listOf("compileKotlinJvm", "compileKotlinMacosArm64").forEach { taskName ->
    tasks.named(taskName) {
        // Copied into a local so doFirst captures the flag, not the enclosing build script,
        // which the configuration cache cannot serialize.
        val isSentryDsnMissing = sentryDsn.isBlank()
        doFirst {
            if (isSentryDsnMissing) {
                logger.warn(
                    "⚠️ SENTRY_DSN not found in local.properties. Desktop and macOS crash reporting will be disabled.",
                )
            }
        }
    }
}
