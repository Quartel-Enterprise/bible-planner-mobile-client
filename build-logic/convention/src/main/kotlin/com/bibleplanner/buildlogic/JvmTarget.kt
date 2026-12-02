package com.bibleplanner.buildlogic

import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile

/*
 * Why: an inline function only inlines into code built for the same JVM target or a newer one, so every module
 * builds for the catalog's jvmTarget, whatever JDK runs Gradle. :androidApp reads the same catalog entry.
 */
val Project.jvmTargetVersion: String
    get() = libs
        .findVersion("jvmTarget")
        .get()
        .requiredVersion

val Project.javaVersion: JavaVersion
    get() = JavaVersion.toVersion(jvmTargetVersion)

fun Project.configureKotlinJvmTarget() {
    val target = JvmTarget.fromTarget(jvmTargetVersion)
    tasks.withType<KotlinJvmCompile>().configureEach {
        compilerOptions.jvmTarget.set(target)
    }
}
