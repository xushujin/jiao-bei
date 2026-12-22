package com.jiaobei.app.data.history

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import com.jiaobei.app.core.divination.CupFace
import com.jiaobei.app.core.divination.DivinationPattern
import com.jiaobei.app.core.divination.DivinationReading
import com.jiaobei.app.core.divination.TossSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class HistoryDatabaseMigrationTest {

    private lateinit var context: Context
    private val dbName = "migration-test.db"

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        context.deleteDatabase(dbName)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(dbName)
    }

    private fun legacyRow(
        question: String,
        faces: String,
        patternKey: String,
        fortune: String,
        source: String,
        createdAt: Long,
    ): ContentValues = ContentValues().apply {
        put("question", question)
        put("faces", faces)
        put("pattern_key", patternKey)
        put("fortune", fortune)
        put("source", source)
        put("created_at", createdAt)
    }

    private fun createVersion1Database() {
        val file = context.getDatabasePath(dbName)
        file.parentFile?.mkdirs()
        val db = SQLiteDatabase.openOrCreateDatabase(file, null)
        try {
            db.execSQL(HistorySchema.CREATE_V1)
            db.execSQL(HistorySchema.CREATE_INDEX_V1)
            db.insertOrThrow(
                HistorySchema.TABLE,
                null,
                legacyRow("旧版问题一", "YANG,YANG,YANG", "three_yang", "吉", "manual", 1_000L),
            )
            db.insertOrThrow(
                HistorySchema.TABLE,
                null,
                legacyRow("旧版问题二", "SHENG,YANG,YIN", "sheng_yang_yin", "平", "shake", 2_000L),
            )
            db.version = 1
        } finally {
            db.close()
        }
    }

    private fun createVersion2Database() {
        val file = context.getDatabasePath(dbName)
        file.parentFile?.mkdirs()
        val db = SQLiteDatabase.openOrCreateDatabase(file, null)
        try {
            db.execSQL(HistorySchema.CREATE_V1)
            db.execSQL(HistorySchema.CREATE_INDEX_V1)
            db.execSQL(HistorySchema.MIGRATION_1_2_ADD_FAVORITE)
            db.insertOrThrow(
                HistorySchema.TABLE,
                null,
                legacyRow("三圣", "SHENG,SHENG,SHENG", "three_sheng", "上上吉", "manual", 1_000L).apply {
                    put("favorite", 1)
                },
            )
            db.insertOrThrow(
                HistorySchema.TABLE,
                null,
                legacyRow("两圣一阴", "SHENG,SHENG,YIN", "two_sheng_one_yin", "中吉", "shake", 2_000L),
            )
            db.insertOrThrow(
                HistorySchema.TABLE,
                null,
                legacyRow("三阳", "YANG,YANG,YANG", "three_yang", "吉", "manual", 3_000L),
            )
            db.insertOrThrow(
                HistorySchema.TABLE,
                null,
                legacyRow("两阳一阴", "YANG,YANG,YIN", "two_yang_one_yin", "平", "manual", 4_000L),
            )
            db.insertOrThrow(
                HistorySchema.TABLE,
                null,
                legacyRow("一阳两阴", "YANG,YIN,YIN", "one_yang_two_yin", "平", "shake", 5_000L),
            )
            db.insertOrThrow(
                HistorySchema.TABLE,
                null,
                legacyRow("三阴", "YIN,YIN,YIN", "three_yin", "凶", "manual", 6_000L),
            )
            db.version = 2
        } finally {
            db.close()
        }
    }

    private fun columnNames(db: SQLiteDatabase): Set<String> {
        val names = mutableSetOf<String>()
        db.rawQuery("PRAGMA table_info(${HistorySchema.TABLE})", null).use { cursor ->
            while (cursor.moveToNext()) {
                names += cursor.getString(cursor.getColumnIndexOrThrow("name"))
            }
        }
        return names
    }

    @Test
    fun `v1 database upgrades through explicit migrations without losing rows`() = runBlocking {
        createVersion1Database()
        val helper = HistoryDatabase(context, dbName)
        try {
            val repository = HistoryRepository(helper, Dispatchers.Unconfined)
            repository.refresh()

            assertEquals(2, repository.records.first().size)
            val newest = repository.records.first().first()
            assertEquals("旧版问题二", newest.question)
            assertEquals(DivinationPattern.SHENG_BEI, newest.pattern)
            assertEquals(listOf(CupFace.YANG, CupFace.YIN), newest.faces)
            assertEquals("上吉", newest.fortune)
            assertEquals(TossSource.SHAKE, newest.source)
            assertFalse(newest.favorite)

            val oldest = repository.records.first().last()
            assertEquals("旧版问题一", oldest.question)
            assertEquals("xiao_bei", oldest.patternKey)
            assertEquals(listOf(CupFace.YANG, CupFace.YANG), oldest.faces)
            assertEquals("中平", oldest.fortune)
            assertFalse(oldest.favorite)

            assertEquals(3, helper.readableDatabase.version)
            assertTrue("favorite" in columnNames(helper.readableDatabase))

            // The migrated column is writable and ordering stays newest-first.
            repository.setFavorite(newest.id, true)
            repository.insert(
                question = "迁移后的问题",
                reading = DivinationReading(
                    faces = listOf(CupFace.YANG, CupFace.YIN),
                    pattern = DivinationPattern.SHENG_BEI,
                ),
                source = TossSource.MANUAL,
                createdAtMillis = 3_000L,
            )
            val rows = repository.records.first()
            assertEquals(3, rows.size)
            assertEquals("迁移后的问题", rows[0].question)
            assertEquals(listOf(CupFace.YANG, CupFace.YIN), rows[0].faces)
            assertFalse(rows[0].favorite)
            assertTrue(rows.first { it.question == "旧版问题二" }.favorite)
        } finally {
            helper.close()
        }
    }

    @Test
    fun `v2 database converts legacy three-cup rows into valid two-cup rows`() = runBlocking {
        createVersion2Database()
        val helper = HistoryDatabase(context, dbName)
        try {
            val repository = HistoryRepository(helper, Dispatchers.Unconfined)
            repository.refresh()

            assertTrue(helper.readableDatabase.version == 3)
            val rows = repository.records.first()
            assertEquals(6, rows.size)
            val byQuestion = rows.associateBy { it.question }

            val sheng = byQuestion.getValue("三圣")
            assertEquals("sheng_bei", sheng.patternKey)
            assertEquals(listOf(CupFace.YANG, CupFace.YIN), sheng.faces)
            assertEquals("上吉", sheng.fortune)
            assertTrue(sheng.favorite)
            assertEquals(TossSource.MANUAL, sheng.source)

            val sheng2 = byQuestion.getValue("两圣一阴")
            assertEquals("sheng_bei", sheng2.patternKey)
            assertEquals(listOf(CupFace.YANG, CupFace.YIN), sheng2.faces)
            assertEquals("上吉", sheng2.fortune)
            assertFalse(sheng2.favorite)

            val xiao = byQuestion.getValue("三阳")
            assertEquals("xiao_bei", xiao.patternKey)
            assertEquals(listOf(CupFace.YANG, CupFace.YANG), xiao.faces)
            assertEquals("中平", xiao.fortune)

            val xiao2 = byQuestion.getValue("两阳一阴")
            assertEquals("xiao_bei", xiao2.patternKey)
            assertEquals(listOf(CupFace.YANG, CupFace.YANG), xiao2.faces)
            assertEquals("中平", xiao2.fortune)

            val yin = byQuestion.getValue("一阳两阴")
            assertEquals("yin_bei", yin.patternKey)
            assertEquals(listOf(CupFace.YIN, CupFace.YIN), yin.faces)
            assertEquals("不利", yin.fortune)
            assertEquals(TossSource.SHAKE, yin.source)

            val yin2 = byQuestion.getValue("三阴")
            assertEquals("yin_bei", yin2.patternKey)
            assertEquals(listOf(CupFace.YIN, CupFace.YIN), yin2.faces)
            assertEquals("不利", yin2.fortune)

            // Original timestamps and ids survive the rewrite (newest-first order preserved).
            assertEquals(6_000L, rows.first().createdAtMillis)
            assertEquals(1_000L, rows.last().createdAtMillis)
        } finally {
            helper.close()
        }
    }

    @Test
    fun `fresh install creates the current schema directly`() = runBlocking {
        val helper = HistoryDatabase(context, dbName)
        try {
            val repository = HistoryRepository(helper, Dispatchers.Unconfined)
            repository.refresh()
            assertTrue(repository.records.first().isEmpty())
            assertEquals(HistorySchema.VERSION, helper.readableDatabase.version)
            assertEquals(3, helper.readableDatabase.version)
            assertTrue("favorite" in columnNames(helper.readableDatabase))

            val id = repository.insert(
                question = "全新安装",
                reading = DivinationReading(
                    faces = listOf(CupFace.YANG, CupFace.YANG),
                    pattern = DivinationPattern.XIAO_BEI,
                ),
                source = TossSource.SHAKE,
                createdAtMillis = 500L,
            )
            assertEquals(1, repository.records.first().size)
            assertTrue(id > 0)
            val record = repository.records.first().first()
            assertEquals(listOf(CupFace.YANG, CupFace.YANG), record.faces)
            assertEquals("xiao_bei", record.patternKey)
            assertFalse(record.favorite)

            repository.delete(id)
            assertTrue(repository.records.first().isEmpty())
        } finally {
            helper.close()
        }
    }

    @Test
    fun `schema change without an explicit migration fails closed`() {
        val steps = HistorySchema.migrationSteps(1, HistorySchema.VERSION)
        assertEquals(
            listOf(
                HistorySchema.MIGRATION_1_2_ADD_FAVORITE,
                HistorySchema.MIGRATION_2_3_PATTERN,
                HistorySchema.MIGRATION_2_3_FACES,
                HistorySchema.MIGRATION_2_3_FORTUNE,
            ),
            steps,
        )
        assertEquals(
            listOf(
                HistorySchema.MIGRATION_2_3_PATTERN,
                HistorySchema.MIGRATION_2_3_FACES,
                HistorySchema.MIGRATION_2_3_FORTUNE,
            ),
            HistorySchema.migrationSteps(2, HistorySchema.VERSION),
        )
        var error: SQLiteException? = null
        try {
            HistorySchema.migrationSteps(1, HistorySchema.VERSION + 1)
        } catch (expected: SQLiteException) {
            error = expected
        }
        assertTrue(error?.message.orEmpty().contains("Missing explicit migration"))
    }

    @Test
    fun `downgrade is rejected instead of dropping data`() {
        val file = context.getDatabasePath(dbName)
        file.parentFile?.mkdirs()
        val raw = SQLiteDatabase.openOrCreateDatabase(file, null)
        raw.execSQL(HistorySchema.CREATE_V1)
        raw.execSQL(HistorySchema.CREATE_INDEX_V1)
        raw.execSQL(HistorySchema.MIGRATION_1_2_ADD_FAVORITE)
        raw.version = HistorySchema.VERSION + 1
        raw.close()

        val helper = HistoryDatabase(context, dbName)
        var failure: SQLiteException? = null
        try {
            try {
                helper.readableDatabase
            } catch (expected: SQLiteException) {
                failure = expected
            }
            assertTrue(failure != null)
            assertTrue(failure?.message.orEmpty().contains("downgrade", ignoreCase = true))
        } finally {
            helper.close()
        }
    }
}