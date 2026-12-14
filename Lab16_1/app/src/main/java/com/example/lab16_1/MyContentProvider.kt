package com.example.lab16_1

import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.net.Uri

class MyContentProvider : ContentProvider() {
    private lateinit var dbrw: SQLiteDatabase

    override fun onCreate(): Boolean {
        val app = context ?: return false
        dbrw = MyDBHelper(app).writableDatabase
        return true
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? {
        val name = values?.getAsString("book")?.takeIf { it.isNotBlank() } ?: return null
        val price = values.getAsString("price")?.toIntOrNull()?.takeIf { it >= 0 } ?: return null
        val book = ContentValues().apply {
            put("book", name)
            put("price", price)
        }
        val id = dbrw.insert("myTable", null, book)
        return if (id == -1L) null else ContentUris.withAppendedId(uri, id)
    }

    // 子系統以 selection 傳入書名，SQL 條件由主系統建立。
    override fun update(
        uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<String>?
    ): Int {
        val name = selection ?: return 0
        val price = values?.getAsString("price")?.toIntOrNull()?.takeIf { it >= 0 } ?: return 0
        val changes = ContentValues().apply { put("price", price) }
        return dbrw.update("myTable", changes, "book = ?", arrayOf(name))
    }

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?): Int {
        val name = selection ?: return 0
        return dbrw.delete("myTable", "book = ?", arrayOf(name))
    }

    override fun query(
        uri: Uri, projection: Array<String>?, selection: String?,
        selectionArgs: Array<String>?, sortOrder: String?
    ): Cursor {
        val where = if (selection == null) null else "book = ?"
        val args = selection?.let { arrayOf(it) }
        return dbrw.query("myTable", arrayOf("book", "price"), where, args, null, null, null)
    }

    override fun getType(uri: Uri): String? = null
}
