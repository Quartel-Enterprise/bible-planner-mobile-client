package com.quare.bibleplanner.migration

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.driver.bundled.SQLITE_OPEN_READWRITE
import androidx.sqlite.execSQL
import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.datastore.DATA_STORE_FILE_NAME
import com.quare.bibleplanner.core.provider.room.utils.DatabaseUtils
import com.quare.bibleplanner.core.utils.DESKTOP_APP_DIRECTORY_NAME
import com.quare.bibleplanner.core.utils.resolveAppDataDirectory
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import okio.Path.Companion.toPath
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDefaults
import platform.Foundation.NSUserDomainMask

private const val IMPORTED_KEY = "desktop_app_data_imported"
private const val ATTEMPTS_KEY = "desktop_app_data_import_attempts"
private const val MAX_ATTEMPTS = 3
private const val JAVA_PREFERENCES_DOMAIN = "com.quare.bibleplanner"
private const val JAVA_PREFERENCES_ROOT_KEY = "/com/quare/bibleplanner/"
private const val JAVA_USER_ROOT_DOMAIN = "com.apple.java.util.prefs"
private const val JAVA_USER_ROOT_KEY = "/"
private const val SUPABASE_SESSION_KEY = "session"
private val javaPreferences = listOf(
    "billing/" to "rc_anonymous_app_user_id",
)
private val perInstallPreferenceKeys = listOf(
    stringPreferencesKey("device_installation_id"),
    longPreferencesKey("supabase_session_last_saved_at"),
    booleanPreferencesKey("install_attribution_reported"),
)

/*
 * Why: the native Mac app replaces the JVM desktop app, which keeps its data apart from it: Room and DataStore in
 * Application Support/com.quare.bibleplanner, and RevenueCat's anonymous id in Java's preferences (the
 * com.quare.bibleplanner domain). On the Mac app's first launch, this copies them over, so a desktop user keeps their
 * plans, settings and anonymous Pro purchase. The analytics client id stays behind: the Mac app reports through
 * Firebase Analytics, which keeps its own app instance id. The desktop app's files stay as they were. A step that
 * fails leaves the flag unset, so the next launch tries again, up to MAX_ATTEMPTS launches. It runs before crash
 * reporting starts, so an unexpected exception goes to onUnexpectedFailure, for the caller to report once it has.
 */
internal fun importDesktopAppDataOnce(onUnexpectedFailure: (Throwable) -> Unit) {
    val defaults = NSUserDefaults.standardUserDefaults
    if (defaults.boolForKey(IMPORTED_KEY)) return
    val attempt = defaults.integerForKey(ATTEMPTS_KEY) + 1
    val result = runCatching {
        val isDataImported = findDesktopDataDirectory()?.let(::isDatabaseAndDataStoreImported) ?: true
        importJavaPreferences(defaults)
        isDataImported
    }
    val isDataImported = result.getOrDefault(false)
    if (isDataImported || attempt >= MAX_ATTEMPTS) {
        defaults.setBool(
            value = true,
            forKey = IMPORTED_KEY,
        )
    } else {
        defaults.setInteger(
            value = attempt,
            forKey = ATTEMPTS_KEY,
        )
    }
    result.exceptionOrNull()?.let(onUnexpectedFailure)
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

/*
 * Why: only a signed-out desktop user's database is theirs alone: a signed-in user's holds their account's data,
 * which would show in a Mac app that starts signed out (the session isn't copied, since two apps refreshing the same
 * rotating token would sign each other out). They sign in and the server restores it. The DataStore comes over only
 * with the database, so the Mac app never pairs one app's settings and sync state with the other's data. Returns
 * whether nothing is left to retry.
 */
private fun isDatabaseAndDataStoreImported(desktopDirectory: String): Boolean {
    val fileManager = NSFileManager.defaultManager
    val macDirectory = resolveAppDataDirectory()
    val desktopDatabase = "$desktopDirectory/${DatabaseUtils.PATH}"
    val macDatabase = "$macDirectory/${DatabaseUtils.PATH}"
    if (fileManager.fileExistsAtPath(macDatabase) || !fileManager.fileExistsAtPath(desktopDatabase)) return true
    if (isDesktopUserSignedIn()) return true
    val isDatabaseCopied = copyDatabase(
        from = desktopDatabase,
        to = macDatabase,
    )
    if (!isDatabaseCopied) return false
    return isDataStoreImported(
        desktopDirectory = desktopDirectory,
        macDirectory = macDirectory,
    )
}

// Why: Java's user root node keeps supabase-kt's SettingsSessionManager session under "session" while signed in.
private fun isDesktopUserSignedIn(): Boolean = NSUserDefaults(suiteName = JAVA_USER_ROOT_DOMAIN)
    .dictionaryForKey(JAVA_USER_ROOT_KEY)
    ?.get(SUPABASE_SESSION_KEY) != null

/*
 * Why: VACUUM INTO writes one consistent snapshot of the database and its WAL, even while the desktop app is
 * running and writing, where copying the three files one after another could pair different moments.
 */
@OptIn(ExperimentalForeignApi::class)
private fun copyDatabase(
    from: String,
    to: String,
): Boolean = runCatching {
    val connection = BundledSQLiteDriver().open(
        fileName = from,
        flags = SQLITE_OPEN_READWRITE,
    )
    try {
        connection.execSQL("VACUUM INTO '${to.replace("'", "''")}'")
    } finally {
        connection.close()
    }
}.onFailure { throwable ->
    Logger.w(throwable) { "Couldn't copy the desktop app's database" }
    NSFileManager.defaultManager.removeItemAtPath(
        path = to,
        error = null,
    )
}.isSuccess

@OptIn(ExperimentalForeignApi::class)
private fun isDataStoreImported(
    desktopDirectory: String,
    macDirectory: String,
): Boolean {
    val fileManager = NSFileManager.defaultManager
    val source = "$desktopDirectory/$DATA_STORE_FILE_NAME"
    val target = "$macDirectory/$DATA_STORE_FILE_NAME"
    if (!fileManager.fileExistsAtPath(source) || fileManager.fileExistsAtPath(target)) return true
    val isCopied = fileManager.copyItemAtPath(
        srcPath = source,
        toPath = target,
        error = null,
    )
    if (!isCopied) {
        Logger.w { "Couldn't copy the desktop app's $DATA_STORE_FILE_NAME" }
        return false
    }
    return removePerInstallKeys(target)
}

/*
 * Why: the device id, the session audit's last save and the install attribution flag describe the desktop install.
 * Kept, the Mac app would register as the desktop's device (and unregister it on logout), report a lost session and
 * never report its own install. The DataStore opened here is closed before Koin opens the same file.
 */
private fun removePerInstallKeys(dataStorePath: String): Boolean = runBlocking {
    val job = Job()
    val dataStore = PreferenceDataStoreFactory.createWithPath(
        scope = CoroutineScope(Dispatchers.Default + job),
        produceFile = { dataStorePath.toPath() },
    )
    val result = runCatching {
        dataStore.edit { preferences ->
            perInstallPreferenceKeys.forEach { key -> preferences.remove(key) }
        }
    }
    job.cancelAndJoin()
    result
        .onFailure { throwable -> Logger.w(throwable) { "Couldn't clear the desktop install's keys" } }
        .isSuccess
}

/*
 * Why: Java keeps a user node like /com/quare/bibleplanner/billing in the preferences domain named after its first
 * three components, as a dictionary under "/com/quare/bibleplanner/" with one nested dictionary per child node. The
 * keys are the ones the desktop app writes and the Mac app reads (AnonymousAppUserIdProvider).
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
