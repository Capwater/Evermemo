package com.evermemo.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class MemoDbHelper private constructor(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_MEMOS (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_CONTENT TEXT NOT NULL,
                $COL_CREATED_AT INTEGER NOT NULL,
                $COL_UPDATED_AT INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            "CREATE INDEX idx_memos_updated_at ON $TABLE_MEMOS ($COL_UPDATED_AT DESC, $COL_ID DESC)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Schema v1 only.
    }

    fun getAllMemos(): List<Memo> {
        val result = ArrayList<Memo>()
        readableDatabase.query(
            TABLE_MEMOS,
            arrayOf(COL_ID, COL_CONTENT, COL_CREATED_AT, COL_UPDATED_AT),
            null,
            null,
            null,
            null,
            "$COL_UPDATED_AT DESC, $COL_ID DESC"
        ).use { cursor ->
            val idxId = cursor.getColumnIndexOrThrow(COL_ID)
            val idxContent = cursor.getColumnIndexOrThrow(COL_CONTENT)
            val idxCreated = cursor.getColumnIndexOrThrow(COL_CREATED_AT)
            val idxUpdated = cursor.getColumnIndexOrThrow(COL_UPDATED_AT)
            while (cursor.moveToNext()) {
                result.add(
                    Memo(
                        id = cursor.getLong(idxId),
                        content = cursor.getString(idxContent),
                        createdAt = cursor.getLong(idxCreated),
                        updatedAt = cursor.getLong(idxUpdated)
                    )
                )
            }
        }
        return result
    }

    fun getMemoById(id: Long): Memo? {
        readableDatabase.query(
            TABLE_MEMOS,
            arrayOf(COL_ID, COL_CONTENT, COL_CREATED_AT, COL_UPDATED_AT),
            "$COL_ID = ?",
            arrayOf(id.toString()),
            null,
            null,
            null
        ).use { cursor ->
            if (!cursor.moveToFirst()) return null
            return Memo(
                id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID)),
                content = cursor.getString(cursor.getColumnIndexOrThrow(COL_CONTENT)),
                createdAt = cursor.getLong(cursor.getColumnIndexOrThrow(COL_CREATED_AT)),
                updatedAt = cursor.getLong(cursor.getColumnIndexOrThrow(COL_UPDATED_AT))
            )
        }
    }

    fun insertMemo(content: String, now: Long = System.currentTimeMillis()): Long {
        val values = ContentValues().apply {
            put(COL_CONTENT, content)
            put(COL_CREATED_AT, now)
            put(COL_UPDATED_AT, now)
        }
        return writableDatabase.insert(TABLE_MEMOS, null, values)
    }

    fun updateMemo(id: Long, content: String, now: Long = System.currentTimeMillis()) {
        val values = ContentValues().apply {
            put(COL_CONTENT, content)
            put(COL_UPDATED_AT, now)
        }
        writableDatabase.update(TABLE_MEMOS, values, "$COL_ID = ?", arrayOf(id.toString()))
    }

    fun deleteMemo(id: Long) {
        writableDatabase.delete(TABLE_MEMOS, "$COL_ID = ?", arrayOf(id.toString()))
    }

    companion object {
        private const val DB_NAME = "evermemo.db"
        private const val DB_VERSION = 1

        private const val TABLE_MEMOS = "memos"
        private const val COL_ID = "id"
        private const val COL_CONTENT = "content"
        private const val COL_CREATED_AT = "created_at"
        private const val COL_UPDATED_AT = "updated_at"

        @Volatile
        private var instance: MemoDbHelper? = null

        fun getInstance(context: Context): MemoDbHelper {
            return instance ?: synchronized(this) {
                instance ?: MemoDbHelper(context.applicationContext).also { instance = it }
            }
        }
    }
}
