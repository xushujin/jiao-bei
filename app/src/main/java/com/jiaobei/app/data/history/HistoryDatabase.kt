package com.jiaobei.app.data.history

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteOpenHelper

/** SQLite helper with explicit, fail-closed migrations only. */
class HistoryDatabase(
    context: Context,
    databaseName: String = HistorySchema.DB_NAME,
) : SQLiteOpenHelper(context.applicationContext, databaseName, null, HistorySchema.VERSION) {

    override fun onCreate(database: SQLiteDatabase) {
        database.execSQL(HistorySchema.CREATE_V1)
        database.execSQL(HistorySchema.CREATE_INDEX_V1)
        // Fresh installs walk the exact same explicit migration chain as upgraded installs.
        HistorySchema.applyMigrations(database, fromVersion = 1, toVersion = HistorySchema.VERSION)
    }

    override fun onUpgrade(database: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        HistorySchema.applyMigrations(database, fromVersion = oldVersion, toVersion = newVersion)
    }

    override fun onDowngrade(database: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        throw SQLiteException("Database downgrade is not supported: $oldVersion -> $newVersion")
    }
}