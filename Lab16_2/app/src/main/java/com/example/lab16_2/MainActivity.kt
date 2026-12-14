package com.example.lab16_2

import android.content.ContentValues
import android.database.Cursor
import android.database.SQLException
import android.net.Uri
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : AppCompatActivity() {
    private val uri = Uri.parse("content://com.example.lab16")
    private lateinit var edBook: EditText
    private lateinit var edPrice: EditText
    private val items = ArrayList<String>()
    private lateinit var adapter: ArrayAdapter<String>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        edBook = findViewById(R.id.edBook)
        edPrice = findViewById(R.id.edPrice)
        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, items)
        findViewById<ListView>(R.id.listView).adapter = adapter
        setListener()
    }

    private fun setListener() {
        findViewById<Button>(R.id.btnInsert).setOnClickListener { saveBook(insert = true) }
        findViewById<Button>(R.id.btnUpdate).setOnClickListener { saveBook(insert = false) }
        findViewById<Button>(R.id.btnDelete).setOnClickListener { deleteBook() }
        findViewById<Button>(R.id.btnQuery).setOnClickListener { queryBooks() }
    }

    private fun saveBook(insert: Boolean) {
        val name = edBook.text.toString().trim()
        val input = edPrice.text.toString()
        if (name.isEmpty() || input.isBlank()) return showToast("欄位請勿留空")
        val price = input.toIntOrNull()?.takeIf { it >= 0 } ?: return showToast("請輸入有效價格")
        val values = ContentValues().apply {
            if (insert) put("book", name)
            put("price", price)
        }
        val action = if (insert) "新增" else "更新"
        performAction(action) {
            val success = if (insert) {
                contentResolver.insert(uri, values) != null
            } else {
                contentResolver.update(uri, values, name, null) > 0
            }
            if (success) {
                showToast("$action:$name,價格:$price")
                cleanEditText()
            } else {
                showToast("${action}失敗")
            }
        }
    }

    private fun deleteBook() {
        val name = edBook.text.toString().trim()
        if (name.isEmpty()) return showToast("書名請勿留空")
        performAction("刪除") {
            val count = contentResolver.delete(uri, name, null)
            if (count > 0) {
                showToast("刪除:$name")
                cleanEditText()
            } else {
                showToast("刪除失敗")
            }
        }
    }

    private fun queryBooks() {
        val name = edBook.text.toString().trim()
        performAction("查詢") {
            // 書名留空時查詢所有書籍。
            val cursor = contentResolver.query(uri, null, name.ifEmpty { null }, null, null)
            if (cursor == null) showToast("請先安裝主系統") else cursor.use { showBooks(it) }
        }
    }

    private fun showBooks(cursor: Cursor) {
        items.clear()
        while (cursor.moveToNext()) {
            items.add("書名:${cursor.getString(0)}\t\t\t\t價格:${cursor.getInt(1)}")
        }
        adapter.notifyDataSetChanged()
        showToast("共有${items.size}筆資料")
    }

    private fun performAction(action: String, block: () -> Unit) {
        try {
            block()
        } catch (e: SQLException) {
            showToast("${action}失敗")
        } catch (e: IllegalArgumentException) {
            showToast("請先安裝主系統")
        } catch (e: SecurityException) {
            showToast("無法存取主系統")
        }
    }

    private fun cleanEditText() {
        edBook.text.clear()
        edPrice.text.clear()
    }

    private fun showToast(message: String) =
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
}
