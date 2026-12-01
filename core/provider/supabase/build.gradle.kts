import com.bibleplanner.buildlogic.dependWebTargetsOnWebMain
import com.codingfeline.buildkonfig.compiler.FieldSpec
import java.util.Properties

plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.buildkonfig)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.core.provider.supabase"
        withHostTest {}
    }
    jvm()
    sourceSets {
        commonMain.dependencies {
            // Core
            implementation(projects.core.date)
            implementation(projects.core.provider.dataStore)
            implementation(projects.core.utils)

            // DataStore
            implementation(libs.datastore)
            implementation(libs.datastore.preferences)

            // Supabase
            implementation(project.dependencies.platform(libs.supabase.bom))
            implementation(libs.supabase.auth)
            implementation(libs.supabase.storage)
            implementation(libs.supabase.postgrest)
            implementation(libs.supabase.realtime)
            implementation(libs.supabase.functions)

            // Ktor
            implementation(libs.ktor.client.core)

            // Serialization
            implementation(libs.kotlinx.serialization.json)

            // Koin
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)

            // Logging
            implementation(libs.kermit)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)

            // Shared fakes
            implementation(projects.core.provider.dataStore.testing)
            implementation(projects.core.provider.supabase.testing)
        }

        // Why: compose-auth's native Google and Apple sign-in only exists on Android and iOS (installNativeSignIn).
        val mobileMain = create("mobileMain") {
            dependsOn(commonMain.get())
            dependencies {
                implementation(project.dependencies.platform(libs.supabase.bom))
                implementation(libs.supabase.compose.auth)
            }
        }
        androidMain {
            dependsOn(mobileMain)
            dependencies {
                implementation(libs.ktor.client.okhttp)
            }
        }
        // Why: iOS and macOS share the Darwin HTTP engine and the session storage.
        appleMain {
            dependsOn(commonMain.get())
            dependencies {
                implementation(libs.ktor.client.darwin)
            }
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
        val nonMobileMain = create("nonMobileMain") {
            dependsOn(commonMain.get())
        }
        webMain {
            dependsOn(nonMobileMain)
            dependencies {
                implementation(libs.ktor.client.js)
            }
        }
        // Why: compose-auth's native sign-in has no macOS artifact, so macOS takes the non-mobile fallback.
        macosMain {
            dependsOn(nonMobileMain)
            dependsOn(appleMain.get())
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
    }

    // Why: the dependsOn edges above turn off the default hierarchy.
    dependWebTargetsOnWebMain()
}

buildkonfig {
    packageName = "com.quare.bibleplanner.core.provider.supabase.generated"
    objectName = "SupabaseBuildKonfig"

    defaultConfigs {
        val properties = Properties()
        val localPropertiesFile = rootProject.file("local.properties")
        if (localPropertiesFile.exists()) {
            properties.load(localPropertiesFile.inputStream())
        }
        val propertiesKeys = listOf("SUPABASE_URL", "SUPABASE_API_KEY", "SUPABASE_GOOGLE_WEB_CLIENT_ID")
        propertiesKeys.forEach { propertyKey ->
            val propertyValue = properties.getProperty(propertyKey).orEmpty()
            if (propertyValue.isBlank()) {
                logger.warn("⚠️ $propertyKey not found in local.properties.")
            }
            buildConfigField(FieldSpec.Type.STRING, propertyKey, propertyValue)
        }
    }
}
