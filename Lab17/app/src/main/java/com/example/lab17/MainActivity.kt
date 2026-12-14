package com.example.lab17

import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.gson.Gson
import com.google.gson.JsonParseException
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException

class MainActivity : AppCompatActivity() {
    private lateinit var btnQuery: Button
    private val client = OkHttpClient()
    private val gson = Gson()
    private var currentCall: Call? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        btnQuery = findViewById(R.id.btnQuery)
        btnQuery.setOnClickListener {
            btnQuery.isEnabled = false
            setRequest()
        }
    }

    private fun setRequest() {
        val request = Request.Builder()
            .url("https://api.italkutalk.com/api/air")
            .build()
        val call = client.newCall(request)
        currentCall = call
        call.enqueue(object : Callback {
            override fun onResponse(call: Call, response: Response) {
                val records = try {
                    response.use {
                        if (!it.isSuccessful) throw IOException("HTTP ${it.code}")
                        val json = it.body?.string()
                        gson.fromJson(json, MyObject::class.java)?.result?.records
                    }
                } catch (e: IOException) {
                    return onFailure(call, e)
                } catch (e: JsonParseException) {
                    return showResult(call, emptyList(), "查詢失敗，資料格式錯誤")
                }
                val items = records.orEmpty().mapNotNull { record ->
                    val site = record.SiteName ?: return@mapNotNull null
                    val status = record.Status ?: return@mapNotNull null
                    "地區：$site, 狀態：$status"
                }
                showResult(call, items, "目前沒有空氣品質資料")
            }

            override fun onFailure(call: Call, e: IOException) {
                showResult(call, emptyList(), "查詢失敗，請稍後再試")
            }
        })
    }

    // 成功和失敗都回到主執行緒，讓使用者能再次查詢。
    private fun showResult(call: Call, items: List<String>, message: String) {
        runOnUiThread {
            if (call !== currentCall || isFinishing || isDestroyed) return@runOnUiThread
            currentCall = null
            btnQuery.isEnabled = true
            if (items.isEmpty()) {
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
            } else {
                AlertDialog.Builder(this)
                    .setTitle("臺北市空氣品質")
                    .setItems(items.toTypedArray(), null)
                    .show()
            }
        }
    }

    override fun onDestroy() {
        currentCall?.cancel()
        currentCall = null
        super.onDestroy()
    }
}
