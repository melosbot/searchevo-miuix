package com.searchevo.miuix.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.searchevo.miuix.data.ShellToastDirective

/**
 * Root / ADB shell accessible Broadcast interface for showing custom Toasts from shell scripts.
 * Guarded by `android.permission.DUMP` in AndroidManifest.xml so `su` (uid 0) and `adb shell`
 * (uid 2000) can invoke it freely while normal third-party apps cannot spam Toasts.
 *
 * Example:
 * ```sh
 * am broadcast -a com.searchevo.miuix.ACTION_TOAST -p com.searchevo.miuix --es msg "切换完成"
 * am broadcast -a com.searchevo.miuix.ACTION_TOAST -p com.searchevo.miuix --es msg "长提示" --ez long true
 * ```
 */
class ShellToastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_TOAST) return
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
        val appContext = context.applicationContext ?: context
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
        const val EXTRA_MSG = "msg"
        const val EXTRA_TEXT = "text"
        const val EXTRA_MESSAGE = "message"
        const val EXTRA_LONG = "long"
    }
}
