package com.quare.bibleplanner.migration

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.provider.room.utils.DatabaseUtils
import com.quare.bibleplanner.core.utils.resolveAppDataDirectory
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDefaults
import platform.Foundation.NSUserDomainMask

private const val IMPORTED_KEY = "desktop_app_data_imported"
private const val DESKTOP_APP_DIRECTORY_NAME = "com.quare.bibleplanner"
private const val JAVA_PREFERENCES_DOMAIN = "com.quare.bibleplanner"
private const val JAVA_PREFERENCES_ROOT_KEY = "/com/quare/bibleplanner/"
private const val DATABASE_FILE_NAME = DatabaseUtils.PATH
private const val DATA_STORE_FILE_NAME = "prefs.preferences_pb"
private val databaseFileSuffixes = listOf("", "-wal", "-shm")
private val javaPreferences = listOf(
    "analytics/" to "ga_client_id",
    "billing/" to "rc_anonymous_app_user_id",
)

/*
 * Why: the native Mac app replaces the JVM desktop app, which keeps its data apart from it: Room and DataStore in
 * Application Support/com.quare.bibleplanner, and the analytics client id and RevenueCat's anonymous id in Java's
 * preferences (the com.quare.bibleplanner domain). On the Mac app's first launch, this copies them over, so a desktop
 * user keeps their plans, settings, anonymous Pro purchase and analytics identity. The desktop app's files stay as
 * they were. The file names are the ones both apps use (DatabaseUtils.PATH, and createCommonDataStore's, which
 * :core:provider:data_store keeps private), and the keys are the ones the desktop app writes (ClientIdProvider,
 * AnonymousAppUserIdProvider); the Mac app reads RevenueCat's today, and the analytics id waits for Mac analytics.
 * The DataStore comes over only with the database, so the Mac app never pairs one app's settings and sync state
 * with the other's data. The Supabase session isn't copied: two apps refreshing the same rotating token
 * would sign each other out, so a signed-in user signs in again and gets their data back from the server.
 */
internal fun importDesktopAppDataOnce() {
    val defaults = NSUserDefaults.standardUserDefaults
    if (defaults.boolForKey(IMPORTED_KEY)) return
    findDesktopDataDirectory()?.let { desktopDirectory ->
        importDatabaseAndDataStore(desktopDirectory)
    }
    importJavaPreferences(defaults)
    defaults.setBool(
        value = true,
        forKey = IMPORTED_KEY,
    )
}

@OptIn(ExperimentalForeignApi::class)
private fun findDesktopDataDirectory(): String? {
    val applicationSupport = NSFileManager.defaultManager
        .URLForDirectory(
            directory = NSApplicationSupportDirectory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = false,
            error = null,
        )?.path
        ?: return null
    val directory = "$applicationSupport/$DESKTOP_APP_DIRECTORY_NAME"
    return directory.takeIf(NSFileManager.defaultManager::fileExistsAtPath)
}

@OptIn(ExperimentalForeignApi::class)
private fun importDatabaseAndDataStore(desktopDirectory: String) {
    val fileManager = NSFileManager.defaultManager
    val macDirectory = resolveAppDataDirectory()
    val macDatabase = "$macDirectory/$DATABASE_FILE_NAME"
    if (fileManager.fileExistsAtPath(macDatabase)) return
    importDatabase(
        desktopDirectory = desktopDirectory,
        macDirectory = macDirectory,
    )
    if (fileManager.fileExistsAtPath(macDatabase)) {
        importDataStore(
            desktopDirectory = desktopDirectory,
            macDirectory = macDirectory,
        )
    }
}

// Why: the database copies with its WAL and shared-memory files, or not at all, so SQLite never opens half of it.
@OptIn(ExperimentalForeignApi::class)
private fun importDatabase(
    desktopDirectory: String,
    macDirectory: String,
) {
    val fileManager = NSFileManager.defaultManager
    if (!fileManager.fileExistsAtPath("$desktopDirectory/$DATABASE_FILE_NAME")) return
    val names = databaseFileSuffixes
        .map { suffix -> DATABASE_FILE_NAME + suffix }
        .filter { name -> fileManager.fileExistsAtPath("$desktopDirectory/$name") }
    val isCopied = names.all { name ->
        fileManager.copyItemAtPath(
            srcPath = "$desktopDirectory/$name",
            toPath = "$macDirectory/$name",
            error = null,
        )
    }
    if (!isCopied) {
        Logger.w { "Couldn't copy the desktop app's database; the Mac app starts with an empty one" }
        names.forEach { name ->
            fileManager.removeItemAtPath(
                path = "$macDirectory/$name",
                error = null,
            )
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun importDataStore(
    desktopDirectory: String,
    macDirectory: String,
) {
    val fileManager = NSFileManager.defaultManager
    val source = "$desktopDirectory/$DATA_STORE_FILE_NAME"
    val target = "$macDirectory/$DATA_STORE_FILE_NAME"
    if (!fileManager.fileExistsAtPath(source) || fileManager.fileExistsAtPath(target)) return
    val isCopied = fileManager.copyItemAtPath(
        srcPath = source,
        toPath = target,
        error = null,
    )
    if (!isCopied) {
        Logger.w { "Couldn't copy the desktop app's $DATA_STORE_FILE_NAME" }
    }
}

/*
 * Why: Java keeps a user node like /com/quare/bibleplanner/analytics in the preferences domain named after its first
 * three components, as a dictionary under "/com/quare/bibleplanner/" with one nested dictionary per child node.
 */
private fun importJavaPreferences(defaults: NSUserDefaults) {
    val javaRoot = NSUserDefaults(suiteName = JAVA_PREFERENCES_DOMAIN)
        .dictionaryForKey(JAVA_PREFERENCES_ROOT_KEY)
        ?: return
    javaPreferences.forEach { (node, key) ->
        val value = (javaRoot[node] as? Map<*, *>)?.get(key) as? String
        if (value != null && defaults.stringForKey(key) == null) {
            defaults.setObject(
                value = value,
                forKey = key,
            )
        }
    }
}
