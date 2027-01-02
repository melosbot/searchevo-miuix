package com.searchevo.miuix

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.searchevo.miuix.data.MiuiFreeform
import com.searchevo.miuix.ui.components.disableOverlayWindowTransition
import kotlinx.coroutines.launch

/** Gives the wheel's user-initiated launch an Activity window on Xiaomi ROMs. */
class ForegroundFreeformActivity : ComponentActivity() {
    private var targetPackage: String? = null
    private var dispatched = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        disableOverlayWindowTransition()
        val target = intent.getStringExtra(Intent.EXTRA_PACKAGE_NAME)
        if (savedInstanceState != null || target.isNullOrBlank()) {
            finish()
            return
        }
        targetPackage = target
    }

    override fun onResume() {
        super.onResume()
        if (dispatched) return
        dispatched = true
        val target = targetPackage ?: run {
            finish()
            return
        }
        lifecycleScope.launch {
            try {
                val repo = SearchEvoApp.instance.searchRepository
                if (!repo.launchAppInFreeform(target, isForegroundApp = true, host = this@ForegroundFreeformActivity)) {
                    Toast.makeText(applicationContext, R.string.foreground_freeform_failed, Toast.LENGTH_SHORT).show()
                }
            } finally {
                finish()
            }
        }
    }

    override fun finish() {
        super.finish()
        disableOverlayWindowTransition()
    }

    companion object {
        internal suspend fun open(context: Context, packageName: String): Boolean {
            val repo = SearchEvoApp.instance.searchRepository
            if (!MiuiFreeform.supported) return repo.launchAppInFreeform(packageName, isForegroundApp = true)
            if (packageName == context.packageName || context.packageManager.getLaunchIntentForPackage(packageName) == null) {
                return false
            }

            // Launch the transparent, animation-free host directly above the foreground app
            // so it becomes the top task without bouncing through Home first.
            val relay = Intent(context, ForegroundFreeformActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
                .putExtra(Intent.EXTRA_PACKAGE_NAME, packageName)
            return runCatching { context.startActivity(relay) }.isSuccess ||
                repo.launchAppInFreeform(packageName, isForegroundApp = true)
        }
    }
}
