package com.quare.bibleplanner.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.quare.bibleplanner.core.utils.resolveAppDataDirectory

actual fun createDataStore(): DataStore<Preferences> = createCommonDataStore(
    producePath = { dataStoreFileName -> "${resolveAppDataDirectory()}/$dataStoreFileName" },
)
