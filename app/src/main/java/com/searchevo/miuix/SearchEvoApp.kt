package com.searchevo.miuix

import android.app.ActivityManager
import android.app.Application
import android.content.BroadcastReceiver
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Process
import androidx.core.content.ContextCompat
import com.searchevo.miuix.data.IconStorage
import com.searchevo.miuix.data.JiebaSegmenter
import com.searchevo.miuix.data.SearchRepository
import com.searchevo.miuix.data.SettingsStore
import com.searchevo.miuix.ocr.CopyEvoOcrEngine
import com.searchevo.miuix.ui.components.BuiltinActionIcons
import com.searchevo.miuix.ui.components.IconLibraryRenderer
import com.searchevo.miuix.ui.components.LucideIconsCatalog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.launch
import kotlin.system.exitProcess

class SearchEvoApp : Application() {

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    lateinit var settingsStore: SettingsStore
        private set
    lateinit var searchRepository: SearchRepository
        private set
    // The quick-search activity is recreated on every open. Keep its ranked index
    // in the same process scope as the catalog and the package-change receiver.
    internal val appSearchIndex by lazy {
        searchRepository.appIndex.shareIn(appScope, SharingStarted.Lazily, replay = 1)
    }
    private val jiebaDelegate = lazy { JiebaSegmenter(this) }
    val jiebaSegmenter: JiebaSegmenter
        get() = jiebaDelegate.value

    private var isPrimaryProcess = true

    private val packageChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent == null) return
            if (intent.action == Intent.ACTION_PACKAGE_REMOVED &&
                intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)
            ) {
                return
            }
            val pkg = intent.data?.schemeSpecificPart?.takeIf { it.isNotBlank() } ?: return
            val pendingResult = goAsync()
            appScope.launch(Dispatchers.IO) {
                try {
                    searchRepository.refreshSinglePackage(pkg)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        instance = this

        val processName = resolveProcessName()
        isPrimaryProcess = !processName.endsWith(":ocr") && !processName.endsWith(":crash")
        if (!isPrimaryProcess) {
            return
        }

        installCrashHandler()

        settingsStore = SettingsStore(this)
        searchRepository = SearchRepository(this, settingsStore)

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(this, packageChangeReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (!isPrimaryProcess) return
        if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN || level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL) {
            val keepRecent = level == ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN
            searchRepository.trimUiCaches(keepRecentIcons = keepRecent)
            IconStorage.trimMemory(keepRecent = keepRecent)
        }
        if (level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND ||
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL
        ) {
            // Keep Jieba dictionary warm across ordinary app switches; evict on real background pressure.
            if (jiebaDelegate.isInitialized()) {
                jiebaDelegate.value.trimMemory()
            }
            BuiltinActionIcons.trimMemory()
            LucideIconsCatalog.trimMemory()
            IconLibraryRenderer.trimMemory()
            CopyEvoOcrEngine.trimMemory()
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        if (isPrimaryProcess) {
            searchRepository.trimUiCaches()
            IconStorage.trimMemory(keepRecent = false)
            BuiltinActionIcons.trimMemory()
            LucideIconsCatalog.trimMemory()
            IconLibraryRenderer.trimMemory()
            if (jiebaDelegate.isInitialized()) {
                jiebaDelegate.value.trimMemory()
            }
            CopyEvoOcrEngine.trimMemory()
        }
    }

    private fun resolveProcessName(): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return getProcessName()
        }
        val pid = Process.myPid()
        val am = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        return am?.runningAppProcesses?.firstOrNull { it.pid == pid }?.processName ?: packageName
    }

    private fun installCrashHandler() {
        val processName = resolveProcessName()
        if (processName.endsWith(":crash") || processName.endsWith(":ocr")) return
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching { CrashActivity.launch(applicationContext, throwable) }
            try {
                Thread.sleep(350)
            } catch (_: InterruptedException) {
            }
            if (previous != null) {
                previous.uncaughtException(thread, throwable)
            } else {
                Process.killProcess(Process.myPid())
                exitProcess(10)
            }
        }
    }

    companion object {
        @Volatile
        lateinit var instance: SearchEvoApp
            private set
    }
}
