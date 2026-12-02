rootProject.name = "BiblePlanner"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

include(":androidApp")
include(":shared")
include(":shared:testing")
include(":desktopApp")
include(":webApp")
include(":ui:theme")
include(":ui:component")
include(":ui:icons")
include(":ui:utils")
include(":ui:testing")
include(":ui:screenshots:testing")
include(":core:model")
include(":core:navigation")
include(":core:books")
include(":core:books:testing")
include(":core:plan")
include(":core:plan:testing")
include(":core:clear")
include(":core:sync")
include(":core:utils")
include(":core:presentation")
include(":core:user")
include(":core:date")
include(":core:devices")
include(":core:install_attribution")
include(":core:profile")
include(":core:image")
include(":core:verse_annotations")
include(":core:provider:koin")
include(":core:provider:platform")
include(":core:provider:room")
include(":core:provider:room:testing")
include(":core:provider:data_store")
include(":core:provider:data_store:testing")
include(":core:provider:supabase")
include(":core:provider:supabase:testing")
include(":core:provider:analytics")
include(":core:provider:crashlytics")
include(":core:provider:ads")
include(":core:provider:ads:testing")
include(":core:preferences:material_you")
include(":core:preferences:material_you:testing")
include(":core:preferences:theme_selection")
include(":core:preferences:theme_selection:testing")
include(":core:preferences:study_suggestion")
include(":core:in_app_update")
include(":core:day_study")
include(":core:day_study:testing")
include(":core:chapter_study")
include(":core:chapter_study:testing")
include(":core:study_unlock")
include(":core:chapter_listening")
include(":feature:reading_plan")
include(":feature:day")
include(":feature:day_study")
include(":feature:chapter_study")
include(":feature:day_reading_complete")
include(":feature:study_unlock")
include(":feature:chat")
include(":feature:preferences:theme_selection")
include(":feature:preferences:study_suggestion")
include(":feature:material_you")
include(":feature:delete_progress")
include(":feature:delete_account")
include(":feature:delete_version")
include(":feature:delete_notes")
include(":feature:logout")
include(":feature:add_notes_free_warning")
include(":feature:preferences:edit_plan_start_date")
include(":feature:login")
include(":feature:login_warning")
include(":feature:login_sync_nudge")
include(":core:login_nudge")
include(":core:review")
include(":feature:preferences:bible_version")
include(":feature:preferences:app_language")
include(":feature:read")
include(":feature:verse:share")
include(":feature:verse:add_note")
include(":feature:verse:selection_menu")
include(":feature:verse:annotations")
include(":android:designsystem")
include(":android:navigation")
// Why: every native screen is its own module under android/feature, found here so that adding one edits no shared file.
file("android/feature")
    .listFiles { dir -> dir.resolve("build.gradle.kts").isFile }
    .orEmpty()
    .sortedBy { dir -> dir.name }
    .forEach { dir -> include(":android:feature:${dir.name}") }

include(":feature:paywall")
include(":feature:paywall_teaser")
include(":feature:congrats")
include(":feature:subscription_details")
include(":feature:account_details")
include(":feature:edit_profile")
include(":core:provider:billing")
include(":core:provider:language")
include(":core:remote_config")
include(":feature:contact_support")
include(":feature:profile")
include(":feature:main")
include(":feature:books")
include(":feature:book_details")
include(":feature:release_notes")
include(":feature:donation")
include(":feature:donation:pix_qr")
include(":core:utils:json_reader")
include(":core:network")
include(":core:notification")
include(":feature:notification_permission")
include(":feature:in_app_update")
include(":tools:baseline-profile")
include(":tools:agent-cli")
