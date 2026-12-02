import com.bibleplanner.buildlogic.dependWebTargetsOnWebMain
import com.codingfeline.buildkonfig.compiler.FieldSpec
import org.gradle.api.tasks.PathSensitivity
import java.util.Properties

plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
    alias(libs.plugins.buildkonfig)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.core.provider.analytics"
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
            implementation(projects.core.model)
            implementation(projects.core.user)
            implementation(projects.core.remoteConfig)
            implementation(libs.kotlinx.serialization.json)
        }

        androidMain.dependencies {
            implementation(project.dependencies.platform(libs.firebase.bom))
            implementation(libs.firebase.analytics)
            implementation(libs.koin.android)
        }

        // Why: the desktop app and the native macOS app send GA4 events through the Measurement Protocol.
        val measurementProtocolMain = create("measurementProtocolMain") {
            dependsOn(commonMain.get())
            dependencies {
                implementation(libs.ktor.client.core)
                implementation(libs.kermit)
                implementation(projects.core.utils)
            }
        }

        jvmMain {
            dependsOn(measurementProtocolMain)
            dependencies {
                implementation(libs.ktor.client.cio)
            }
        }

        macosMain {
            dependsOn(measurementProtocolMain)
            dependencies {
                implementation(libs.ktor.client.darwin)
            }
        }

        macosArm64Main {
            dependsOn(macosMain.get())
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

        webMain {
            dependsOn(commonMain.get())
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }

        jvmTest.dependencies {
            implementation(libs.ktor.client.mock)
        }
    }

    // Why: the dependsOn edges above turn off the default hierarchy.
    dependWebTargetsOnWebMain()
}

tasks.withType<Test>().configureEach {
    if (name == "jvmTest") {
        inputs
            .files(
                fileTree(rootProject.layout.projectDirectory.dir("feature")) {
                    include("**/*.kt")
                    exclude("**/build/**")
                },
            ).withPropertyName("featureUiEventSources")
            .withPathSensitivity(PathSensitivity.RELATIVE)
        inputs
            .dir(rootProject.layout.projectDirectory.dir("docs/analytics/events"))
            .withPropertyName("analyticsEventsCatalog")
            .withPathSensitivity(PathSensitivity.RELATIVE)
        inputs
            .file(rootProject.layout.projectDirectory.file("docs/analytics/README.md"))
            .withPropertyName("analyticsEventIndex")
            .withPathSensitivity(PathSensitivity.RELATIVE)
    }
}

buildkonfig {
    packageName = "com.quare.bibleplanner.core.provider.analytics.generated"
    objectName = "AnalyticsBuildKonfig"

    defaultConfigs {
        val properties = Properties()
        val localPropertiesFile = rootProject.file("local.properties")
        if (localPropertiesFile.exists()) {
            properties.load(localPropertiesFile.inputStream())
        }
        val propertiesKeys = listOf("GA_MEASUREMENT_ID", "GA_MEASUREMENT_API_SECRET")
        propertiesKeys.forEach { propertyKey ->
            val propertyValue = properties.getProperty(propertyKey).orEmpty()
            if (propertyValue.isBlank()) {
                logger.warn(
                    "⚠️ $propertyKey not found in local.properties. Desktop and macOS analytics will be disabled.",
                )
            }
            buildConfigField(FieldSpec.Type.STRING, propertyKey, propertyValue)
        }
    }
}
