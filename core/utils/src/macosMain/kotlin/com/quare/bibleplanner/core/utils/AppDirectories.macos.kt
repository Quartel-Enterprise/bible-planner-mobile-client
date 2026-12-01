package com.quare.bibleplanner.core.utils

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSBundle
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathDirectory
import platform.Foundation.NSUserDomainMask

private const val FALLBACK_DIRECTORY_NAME = "com.quare.bibleplanner.macos"

/*
 * Why: unlike iOS, a Mac app that isn't sandboxed shares Application Support and Caches with every other app, so
 * the app keeps its files in a folder named after its bundle, apart from the JVM desktop app's folder too.
 */
fun resolveAppDataDirectory(): String = resolveAppDirectory(NSApplicationSupportDirectory)

fun resolveAppCacheDirectory(): String = resolveAppDirectory(NSCachesDirectory)

@OptIn(ExperimentalForeignApi::class)
private fun resolveAppDirectory(directory: NSSearchPathDirectory): String {
    val fileManager = NSFileManager.defaultManager
    val root = fileManager.URLForDirectory(
        directory = directory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    )
    val appDirectory = requireNotNull(
        root?.URLByAppendingPathComponent(NSBundle.mainBundle.bundleIdentifier ?: FALLBACK_DIRECTORY_NAME),
    )
    fileManager.createDirectoryAtURL(
        url = appDirectory,
        withIntermediateDirectories = true,
        attributes = null,
        error = null,
    )
    return requireNotNull(appDirectory.path)
}
