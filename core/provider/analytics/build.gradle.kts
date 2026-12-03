import com.bibleplanner.buildlogic.dependWebTargetsOnWebMain
import org.gradle.api.tasks.PathSensitivity

plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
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

        // Why: the iOS and Mac apps both hand Koin their Swift Firebase analytics service.
        val appleMain = maybeCreate("appleMain").apply {
            dependsOn(commonMain.get())
        }

        macosMain {
            dependsOn(appleMain)
        }

        macosArm64Main {
            dependsOn(macosMain.get())
        }

        iosMain {
            dependsOn(appleMain)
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
