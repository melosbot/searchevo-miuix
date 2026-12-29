package com.searchevo.miuix

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/**
 * Pure Android View crash screen running in isolated `:crash` process.
 * Zero Compose/MIUIX dependency so it can reliably capture and display any runtime stack trace.
 */
class CrashActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val trace = intent.getStringExtra(EXTRA_TRACE) ?: "未获取到堆栈信息"
        val deviceInfo = buildString {
            appendLine("App: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("----------------------------------------")
            append(trace)
        }

        val dp = resources.displayMetrics.density
        val pad = (16 * dp).toInt()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#121212"))
            setPadding(pad, (44 * dp).toInt(), pad, (28 * dp).toInt())
        }

        val title = TextView(this).apply {
            text = "搜索进化 MIUIX 遇到未捕获异常"
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
        }

        val subtitle = TextView(this).apply {
            text = "点击下方按钮复制崩溃堆栈，提交反馈前请检查并移除敏感信息："
            textSize = 13f
            setTextColor(Color.parseColor("#B0B0B0"))
            setPadding(0, (6 * dp).toInt(), 0, (12 * dp).toInt())
        }

        val copyBtn = Button(this).apply {
            text = "复制完整崩溃日志"
            setOnClickListener {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("SearchEVO Crash", deviceInfo))
                Toast.makeText(this@CrashActivity, "崩溃日志已复制", Toast.LENGTH_SHORT).show()
            }
        }

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f,
            ).apply {
                topMargin = (12 * dp).toInt()
            }
        }

        val logView = TextView(this).apply {
            text = deviceInfo
            textSize = 11.5f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.parseColor("#FF8A80"))
            setTextIsSelectable(true)
        }

        scroll.addView(logView)
        root.addView(title)
        root.addView(subtitle)
        root.addView(copyBtn)
        root.addView(scroll)
        setContentView(root)
    }

    companion object {
        const val EXTRA_TRACE = "extra_trace"

        fun launch(context: Context, throwable: Throwable) {
            val trace = android.util.Log.getStackTraceString(throwable).take(MAX_TRACE_CHARS)
            val intent = Intent(context, CrashActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                putExtra(EXTRA_TRACE, trace)
            }
            runCatching { context.startActivity(intent) }
        }

        private const val MAX_TRACE_CHARS = 32_768
    }
}
