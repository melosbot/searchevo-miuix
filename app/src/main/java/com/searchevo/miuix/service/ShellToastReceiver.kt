package com.searchevo.miuix.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.browser.customtabs.CustomTabsIntent
import com.searchevo.miuix.data.ShellCustomTabDirective
import com.searchevo.miuix.data.ShellToastDirective

/**
 * Root / ADB shell accessible Broadcast interface for showing custom Toasts and opening
 * Custom Tabs from shell scripts.
 * Guarded by `android.permission.DUMP` in AndroidManifest.xml so `su` (uid 0) and `adb shell`
 * (uid 2000) can invoke it freely while normal third-party apps cannot abuse it.
 *
 * Examples:
 * ```sh
 * am broadcast -a com.searchevo.miuix.ACTION_TOAST -p com.searchevo.miuix --es msg "切换完成"
 * am broadcast -a com.searchevo.miuix.ACTION_TOAST -p com.searchevo.miuix --es msg "长提示" --ez long true
 * am broadcast -a com.searchevo.miuix.ACTION_OPEN_CUSTOM_TAB -p com.searchevo.miuix --es url "http://127.0.0.1:9090"
 * am broadcast -a com.searchevo.miuix.ACTION_OPEN_CUSTOM_TAB -p com.searchevo.miuix -d "https://example.com" --es pkg com.android.chrome
 * ```
 */
class ShellToastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val appContext = context.applicationContext ?: context
        when (intent?.action) {
            ACTION_TOAST -> handleToast(appContext, intent)
            ACTION_OPEN_CUSTOM_TAB -> handleOpenCustomTab(appContext, intent)
        }
    }

    private fun handleToast(appContext: Context, intent: Intent) {
        val raw = intent.getStringExtra(EXTRA_MSG)
            ?: intent.getStringExtra(EXTRA_TEXT)
            ?: intent.getStringExtra(EXTRA_MESSAGE)
            ?: return
        val message = raw.trim().take(ShellToastDirective.MAX_TOAST_CHARS)
        if (message.isEmpty()) return
        val duration = if (intent.getBooleanExtra(EXTRA_LONG, false)) {
            Toast.LENGTH_LONG
        } else {
            Toast.LENGTH_SHORT
        }
        postToast(appContext, message, duration)
    }

    private fun handleOpenCustomTab(appContext: Context, intent: Intent) {
        val rawUrl = intent.getStringExtra(EXTRA_URL)
            ?: intent.getStringExtra(EXTRA_URI)
            ?: intent.dataString
        val normalized = ShellCustomTabDirective.normalizeUrl(rawUrl) ?: return
        val browserPackage = (intent.getStringExtra(EXTRA_PKG) ?: intent.getStringExtra(EXTRA_PACKAGE))
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
        openCustomTab(appContext, normalized, browserPackage)
    }

    private fun postToast(appContext: Context, message: String, duration: Int) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            Toast.makeText(appContext, message, duration).show()
        } else {
            Handler(Looper.getMainLooper()).post {
                Toast.makeText(appContext, message, duration).show()
            }
        }
    }

    companion object {
        const val ACTION_TOAST = "com.searchevo.miuix.ACTION_TOAST"
        const val ACTION_OPEN_CUSTOM_TAB = "com.searchevo.miuix.ACTION_OPEN_CUSTOM_TAB"
        const val EXTRA_MSG = "msg"
        const val EXTRA_TEXT = "text"
        const val EXTRA_MESSAGE = "message"
        const val EXTRA_LONG = "long"
        const val EXTRA_URL = "url"
        const val EXTRA_URI = "uri"
        const val EXTRA_PKG = "pkg"
        const val EXTRA_PACKAGE = "package"

        /**
         * Launches an http(s) URL in Chrome Custom Tabs with `FLAG_ACTIVITY_NEW_TASK`,
         * optionally targeting a specific browser package before falling back to the
         * system Custom Tabs handler or standard `ACTION_VIEW`.
         */
        internal fun openCustomTab(
            context: Context,
            normalizedUrl: String,
            browserPackage: String? = null,
        ): Boolean {
            val uri = Uri.parse(normalizedUrl)
            if (browserPackage != null) {
                val targeted = runCatching {
                    val customTabs = buildCustomTabsIntent()
                    customTabs.intent.setPackage(browserPackage)
                    customTabs.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    customTabs.launchUrl(context, uri)
                }.isSuccess
                if (targeted) return true
            }
            val defaultCustomTab = runCatching {
                val customTabs = buildCustomTabsIntent()
                customTabs.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                customTabs.launchUrl(context, uri)
            }.isSuccess
            if (defaultCustomTab) return true

            return runCatching {
                val fallback = Intent(Intent.ACTION_VIEW, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
            }.isSuccess
        }

        private fun buildCustomTabsIntent(): CustomTabsIntent = CustomTabsIntent.Builder()
            .setShowTitle(true)
            .setUrlBarHidingEnabled(true)
            .setShareState(CustomTabsIntent.SHARE_STATE_ON)
            .setColorScheme(CustomTabsIntent.COLOR_SCHEME_SYSTEM)
            .build()
    }
}
