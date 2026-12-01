package com.quare.bibleplanner.core.provider.room.db

import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.quare.bibleplanner.core.provider.room.utils.DatabaseUtils
import com.quare.bibleplanner.core.utils.resolveAppDataDirectory

fun getDatabaseBuilder(): RoomDatabase.Builder<AppDatabase> = Room
    .databaseBuilder<AppDatabase>(
        name = "${resolveAppDataDirectory()}/${DatabaseUtils.PATH}",
    ).setDriver(BundledSQLiteDriver())
