package com.jiaobei.app.data.history

import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException

/**
 * Versioned history schema. Every schema change must add a new explicit migration step;
 * destructive fallback is intentionally not implemented anywhere.
 *
 * v1: initial divinations table.
 * v2: adds favorite flag for bookmarking a reading.
 * v3: normalizes legacy three-cup rows into the traditional two-cup model (3 patterns).
 */
object HistorySchema {
    const val DB_NAME: String = "jiaobei_history.db"
    const val VERSION: Int = 3
    const val TABLE: String = "divinations"

    const val CREATE_V1: String = """
        CREATE TABLE $TABLE (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            question TEXT NOT NULL,
            faces TEXT NOT NULL,
            pattern_key TEXT NOT NULL,
            fortune TEXT NOT NULL,
            source TEXT NOT NULL,
            created_at INTEGER NOT NULL
        )
    """

    const val CREATE_INDEX_V1: String =
        "CREATE INDEX idx_${TABLE}_created_at ON $TABLE(created_at DESC, id DESC)"

    const val MIGRATION_1_2_ADD_FAVORITE: String =
        "ALTER TABLE $TABLE ADD COLUMN favorite INTEGER NOT NULL DEFAULT 0"

    /**
     * v3 rewrites legacy three-cup history rows into valid two-cup rows without losing any row:
     * any reading containing a legacy SHENG face becomes 圣杯, otherwise a YANG majority becomes
     * 笑杯 and a YIN majority becomes 阴杯. Faces and fortune are then rewritten to match.
     */
    const val MIGRATION_2_3_PATTERN: String = """
        UPDATE $TABLE SET pattern_key = CASE
            WHEN pattern_key LIKE '%sheng%' THEN 'sheng_bei'
            WHEN (length(faces) - length(replace(faces, 'YANG', ''))) >=
                 (length(faces) - length(replace(faces, 'YIN', ''))) THEN 'xiao_bei'
            ELSE 'yin_bei'
        END
    """

    const val MIGRATION_2_3_FACES: String = """
        UPDATE $TABLE SET faces = CASE pattern_key
            WHEN 'sheng_bei' THEN 'YANG,YIN'
            WHEN 'xiao_bei' THEN 'YANG,YANG'
            ELSE 'YIN,YIN'
        END
    """

    const val MIGRATION_2_3_FORTUNE: String = """
        UPDATE $TABLE SET fortune = CASE pattern_key
            WHEN 'sheng_bei' THEN '上吉'
            WHEN 'xiao_bei' THEN '中平'
            ELSE '不利'
        END
    """

    /** SQL steps keyed by the version they upgrade from. */
    val MIGRATIONS: Map<Int, List<String>> = mapOf(
        1 to listOf(MIGRATION_1_2_ADD_FAVORITE),
        2 to listOf(
            MIGRATION_2_3_PATTERN,
            MIGRATION_2_3_FACES,
            MIGRATION_2_3_FORTUNE,
        ),
    )

    fun migrationSteps(fromVersion: Int, toVersion: Int): List<String> {
        if (fromVersion > toVersion) {
            throw SQLiteException("Database downgrade is not supported: $fromVersion -> $toVersion")
        }
        val steps = mutableListOf<String>()
        for (version in fromVersion until toVersion) {
            val next = MIGRATIONS[version]
                ?: throw SQLiteException("Missing explicit migration: $version -> ${version + 1}")
            steps += next
        }
        return steps
    }

    fun applyMigrations(database: SQLiteDatabase, fromVersion: Int, toVersion: Int) {
        for (sql in migrationSteps(fromVersion, toVersion)) {
            database.execSQL(sql)
        }
    }
}