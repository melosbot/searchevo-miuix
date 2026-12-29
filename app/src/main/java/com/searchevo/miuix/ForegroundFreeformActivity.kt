package com.searchevo.miuix

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.searchevo.miuix.data.MiuiFreeform
import com.searchevo.miuix.service.EvoAccessibilityService
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Gives the wheel's user-initiated launch an Activity window on Xiaomi ROMs. */
class ForegroundFreeformActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val target = intent.getStringExtra(Intent.EXTRA_PACKAGE_NAME)
        if (savedInstanceState != null || target.isNullOrBlank()) {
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

    companion object {
        internal suspend fun open(context: Context, packageName: String): Boolean {
            val repo = SearchEvoApp.instance.searchRepository
            if (!MiuiFreeform.supported) return repo.launchAppInFreeform(packageName, isForegroundApp = true)
            if (packageName == context.packageName || context.packageManager.getLaunchIntentForPackage(packageName) == null) {
                return false
            }

            // A launch of the already topmost fullscreen task can be a no-op. Put it behind
            // Home first, then request the existing task using a fresh, transparent host.
            val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val sentHome = runCatching {
                EvoAccessibilityService.instance?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
            }.getOrNull() == true || runCatching { context.startActivity(home) }.isSuccess
            if (sentHome) delay(180)
            val relay = Intent(context, ForegroundFreeformActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
                .putExtra(Intent.EXTRA_PACKAGE_NAME, packageName)
            return runCatching { context.startActivity(relay) }.isSuccess ||
                repo.launchAppInFreeform(packageName, isForegroundApp = !sentHome)
        }
    }
}
