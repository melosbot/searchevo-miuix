package com.searchevo.miuix.data

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.searchevo.miuix.OverlaySearchActivity
import com.searchevo.miuix.ScreenContentActivity
import com.searchevo.miuix.ScreenOcrActivity
import com.searchevo.miuix.TranslateActivity
import com.searchevo.miuix.ocr.OnlineOcrEngines
import com.searchevo.miuix.service.EvoAccessibilityService

/**
 * Shared entrypoint router for Quick Search, Screen OCR, Screen Content, and in-app Google Translate
 * across main screens, Edge handles, Pie Wheel slots, and Quick Settings Tiles.
 */
object ActionRouter {

    fun buildTranslateIntent(context: Context, text: String): Intent =
        Intent(context, TranslateActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            if (text.isNotBlank()) {
                putExtra(TranslateActivity.EXTRA_TEXT, text.trim())
            }
        }

    fun openTranslate(context: Context, text: String) {
        runCatching { context.startActivity(buildTranslateIntent(context, text)) }
    }

    fun openOverlaySearch(context: Context, delayMs: Long = 0L) {
        val acc = EvoAccessibilityService.instance
        if (acc != null) {
            acc.captureScreenAndOpenOverlaySearch(delayMs = delayMs)
        } else {
            val intent = Intent(context, OverlaySearchActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            runCatching { context.startActivity(intent) }
        }
    }

    fun openScreenContent(context: Context) {
        val acc = EvoAccessibilityService.instance
        if (acc != null) {
            acc.captureAndOpenScreenContent()
        } else {
            val intent = Intent(context, ScreenContentActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
    }

    fun openScreenOcr(context: Context, engine: OcrEngineOption) {
        if (engine == OcrEngineOption.COPY_EVO_PLUGIN) {
            if (OnlineOcrEngines.launchCopyEvoPlugin(context)) {
                return
            }
            runOnMain {
                Toast.makeText(context, "未检测到外接 CopyEVO，已转用内置识屏", Toast.LENGTH_SHORT).show()
            }
        }
        runOnMain {
            val acc = EvoAccessibilityService.instance
            if (acc != null) {
                acc.captureScreenForOcr()
            } else {
                val intent = Intent(context, ScreenOcrActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching { context.startActivity(intent) }
            }
        }
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            Handler(Looper.getMainLooper()).post(block)
        }
    }
}
