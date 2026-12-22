package com.jiaobei.app.data.history

import android.content.ContentValues
import android.database.Cursor
import com.jiaobei.app.core.divination.CUP_COUNT
import com.jiaobei.app.core.divination.CupFace
import com.jiaobei.app.core.divination.DivinationPattern
import com.jiaobei.app.core.divination.DivinationReading
import com.jiaobei.app.core.divination.TossSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Stores readings in SQLite and exposes one sorted in-memory snapshot for Compose. */
class HistoryRepository(
    private val database: HistoryDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val mutex = Mutex()
    private val _records = MutableStateFlow<List<DivinationRecord>>(emptyList())
    val records: StateFlow<List<DivinationRecord>> = _records.asStateFlow()

    suspend fun refresh() {
        withContext(ioDispatcher) {
            mutex.withLock { _records.value = queryAll() }
        }
    }

    suspend fun insert(
        question: String,
        reading: DivinationReading,
        source: TossSource,
        createdAtMillis: Long,
    ): Long = withContext(ioDispatcher) {
        mutex.withLock {
            val values = ContentValues().apply {
                put(COL_QUESTION, question)
                put(COL_FACES, reading.faces.joinToString(",") { it.storageKey })
                put(COL_PATTERN_KEY, reading.pattern.key)
                put(COL_FORTUNE, reading.pattern.fortune.label)
                put(COL_SOURCE, source.storageKey)
                put(COL_CREATED_AT, createdAtMillis)
                put(COL_FAVORITE, 0)
            }
            val id = database.writableDatabase.insertOrThrow(HistorySchema.TABLE, null, values)
            _records.value = queryAll()
            id
        }
    }

    suspend fun setFavorite(id: Long, favorite: Boolean) {
        withContext(ioDispatcher) {
            mutex.withLock {
                val values = ContentValues().apply { put(COL_FAVORITE, if (favorite) 1 else 0) }
                database.writableDatabase.update(
                    HistorySchema.TABLE,
                    values,
                    "$COL_ID = ?",
                    arrayOf(id.toString()),
                )
                _records.value = queryAll()
            }
        }
    }

    suspend fun delete(id: Long) {
        withContext(ioDispatcher) {
            mutex.withLock {
                database.writableDatabase.delete(HistorySchema.TABLE, "$COL_ID = ?", arrayOf(id.toString()))
                _records.value = queryAll()
            }
        }
    }

    suspend fun clear() {
        withContext(ioDispatcher) {
            mutex.withLock {
                database.writableDatabase.delete(HistorySchema.TABLE, null, null)
                _records.value = emptyList()
            }
        }
    }

    private fun queryAll(): List<DivinationRecord> {
        val columns = arrayOf(
            COL_ID,
            COL_QUESTION,
            COL_FACES,
            COL_PATTERN_KEY,
            COL_FORTUNE,
            COL_SOURCE,
            COL_CREATED_AT,
            COL_FAVORITE,
        )
        val result = mutableListOf<DivinationRecord>()
        database.readableDatabase.query(
            HistorySchema.TABLE,
            columns,
            null,
            null,
            null,
            null,
            "$COL_CREATED_AT DESC, $COL_ID DESC",
        ).use { cursor ->
            while (cursor.moveToNext()) {
                cursor.toRecordOrNull()?.let(result::add)
            }
        }
        return result
    }

    private fun Cursor.toRecordOrNull(): DivinationRecord? {
        val faces = getString(getColumnIndexOrThrow(COL_FACES))
            .split(",")
            .map { CupFace.fromStorageKey(it.trim()) ?: return null }
        if (faces.size != CUP_COUNT) return null
        val patternKey = getString(getColumnIndexOrThrow(COL_PATTERN_KEY))
        val pattern = DivinationPattern.fromKey(patternKey) ?: return null
        return DivinationRecord(
            id = getLong(getColumnIndexOrThrow(COL_ID)),
            question = getString(getColumnIndexOrThrow(COL_QUESTION)),
            faces = faces,
            patternKey = pattern.key,
            fortune = getString(getColumnIndexOrThrow(COL_FORTUNE)),
            source = TossSource.fromStorageKey(getString(getColumnIndexOrThrow(COL_SOURCE))),
            createdAtMillis = getLong(getColumnIndexOrThrow(COL_CREATED_AT)),
            favorite = getInt(getColumnIndexOrThrow(COL_FAVORITE)) != 0,
        )
    }

    companion object {
        private const val COL_ID = "id"
        private const val COL_QUESTION = "question"
        private const val COL_FACES = "faces"
        private const val COL_PATTERN_KEY = "pattern_key"
        private const val COL_FORTUNE = "fortune"
        private const val COL_SOURCE = "source"
        private const val COL_CREATED_AT = "created_at"
        private const val COL_FAVORITE = "favorite"
    }
}