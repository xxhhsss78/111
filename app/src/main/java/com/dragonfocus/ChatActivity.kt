package com.dragonfocus

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.content.Context
import android.graphics.Color
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.concurrent.Executors

/** AI companion chat. The app calls only the user's HTTPS proxy; provider secrets stay server-side. */
class ChatActivity : Activity() {
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var transcript: LinearLayout
    private lateinit var input: EditText
    private lateinit var send: Button
    private lateinit var status: TextView
    private val messages = mutableListOf<Pair<String, String>>()

    private fun prefs() = getSharedPreferences("dragon_ai_chat", Context.MODE_PRIVATE)
    private fun endpoint() = prefs().getString("proxy_url", "") ?: ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 18, 18, 12)
            setBackgroundColor(Color.rgb(255, 247, 251))
        }
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val title = TextView(this).apply { text = "🐉 龙娘陪伴屋"; textSize = 23f; setTextColor(Color.rgb(73, 51, 79)); setPadding(0, 6, 0, 6) }
        val settings = Button(this).apply { text = "接口设置"; setOnClickListener { editEndpoint() } }
        header.addView(title, LinearLayout.LayoutParams(0, -2, 1f)); header.addView(settings)
        root.addView(header)
        status = TextView(this).apply { textSize = 12f; setTextColor(Color.DKGRAY); text = "温柔陪伴 · 文字聊天"; setPadding(0, 2, 0, 8) }
        root.addView(status)
        val scroll = ScrollView(this)
        transcript = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(2, 4, 2, 12) }
        scroll.addView(transcript)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val composer = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        input = EditText(this).apply {
            hint = "和龙娘说点什么……"; textSize = 16f; isSingleLine = false; maxLines = 3
            imeOptions = EditorInfo.IME_ACTION_SEND
            setOnEditorActionListener { _, action, _ -> if (action == EditorInfo.IME_ACTION_SEND) { sendMessage(); true } else false }
        }
        send = Button(this).apply { text = "发送"; setOnClickListener { sendMessage() } }
        composer.addView(input, LinearLayout.LayoutParams(0, -2, 1f)); composer.addView(send)
        root.addView(composer)
        setContentView(root)
        loadHistory()
        if (messages.isEmpty()) addMessage("assistant", "主人，欢迎回来！今天想聊些什么呢？开心的事、烦恼，或者只是想找我说说话，都可以哦。💕", false)
        renderAll()
        if (endpoint().isBlank()) status.text = "尚未设置聊天服务地址 · 可先配置 HTTPS API 中转服务"
    }

    private fun editEndpoint() {
        val field = EditText(this).apply { hint = "https://你的服务.example/chat"; setText(endpoint()); inputType = android.text.InputType.TYPE_TEXT_VARIATION_URI }
        AlertDialog.Builder(this).setTitle("设置 AI 聊天服务")
            .setMessage("填写你自己的 HTTPS 中转接口地址（以 /chat 结尾）。不要把 API Key 填在这里；密钥应保存在服务端。")
            .setView(field)
            .setPositiveButton("保存") { _, _ ->
                val value = field.text.toString().trim()
                if (value.isNotEmpty() && !value.startsWith("https://")) {
                    Toast.makeText(this, "为保护密钥，请使用 HTTPS 地址", Toast.LENGTH_LONG).show()
                } else {
                    prefs().edit().putString("proxy_url", value).apply()
                    status.text = if (value.isBlank()) "尚未设置聊天服务地址" else "聊天服务地址已保存"
                }
            }.setNegativeButton("取消", null).show()
    }

    private fun sendMessage() {
        val text = input.text.toString().trim()
        if (text.isEmpty()) return
        val url = endpoint()
        if (url.isBlank()) {
            AlertDialog.Builder(this).setTitle("还差一步哦")
                .setMessage("需要先部署安全的 AI 中转服务，再把 HTTPS /chat 地址填到接口设置里。API Key 不要放进 APK。")
                .setPositiveButton("设置接口") { _, _ -> editEndpoint() }.setNegativeButton("稍后", null).show()
            return
        }
        addMessage("user", text, true)
        input.setText("")
        send.isEnabled = false
        status.text = "龙娘正在认真思考……"
        executor.execute {
            try {
                val reply = requestReply(url)
                runOnUiThread {
                    addMessage("assistant", reply, true)
                    send.isEnabled = true
                    status.text = "龙娘在线 · 文字陪伴中"
                }
            } catch (e: Exception) {
                runOnUiThread {
                    send.isEnabled = true
                    status.text = "连接失败：${e.message ?: "请检查网络和接口地址"}"
                    Toast.makeText(this, "没有连接成功，请检查 HTTPS 接口设置", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun requestReply(proxy: String): String {
        val conn = (URL(proxy).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"; connectTimeout = 15000; readTimeout = 45000; doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
        }
        val body = JSONObject().put("messages", JSONArray().apply {
            messages.takeLast(20).forEach { (role, content) -> put(JSONObject().put("role", role).put("content", content)) }
        }).put("persona", "你是龙娘专注屋里的银白长发、金色竖瞳的温柔龙娘。称呼用户为主人，语气温柔可爱、偶尔俏皮。尊重用户自主，不制造依赖；专注时温柔但坚定地鼓励。用简体中文回答。")
        conn.outputStream.use { it.write(body.toString().toByteArray(StandardCharsets.UTF_8)) }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val response = stream.bufferedReader().use { it.readText() }
        conn.disconnect()
        if (code !in 200..299) throw IllegalStateException("HTTP $code")
        val json = JSONObject(response)
        return json.optString("reply").takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("服务端没有返回 reply 字段")
    }

    private fun addMessage(role: String, text: String, save: Boolean) {
        messages.add(role to text)
        if (save) saveHistory()
        addBubble(role, text)
    }

    private fun addBubble(role: String, text: String) {
        val bubble = TextView(this).apply {
            this.text = (if (role == "assistant") "🐉 龙娘\n" else "主人\n") + text
            textSize = 15f; setTextColor(Color.rgb(65, 48, 70)); setPadding(14, 11, 14, 11)
            setBackgroundColor(if (role == "assistant") Color.rgb(239, 230, 247) else Color.rgb(255, 229, 240))
        }
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = if (role == "assistant") Gravity.START else Gravity.END; setPadding(0, 5, 0, 5) }
        row.addView(bubble, LinearLayout.LayoutParams((resources.displayMetrics.widthPixels * 0.78f).toInt(), -2))
        transcript.addView(row)
    }

    private fun renderAll() { transcript.removeAllViews(); messages.forEach { addBubble(it.first, it.second) } }
    private fun saveHistory() {
        val arr = JSONArray(); messages.takeLast(60).forEach { arr.put(JSONObject().put("role", it.first).put("content", it.second)) }
        prefs().edit().putString("history", arr.toString()).apply()
    }
    private fun loadHistory() {
        try {
            val arr = JSONArray(prefs().getString("history", "[]"))
            for (i in 0 until arr.length()) { val o = arr.getJSONObject(i); messages.add(o.getString("role") to o.getString("content")) }
        } catch (_: Exception) { messages.clear() }
    }
    override fun onDestroy() { executor.shutdownNow(); super.onDestroy() }
}
