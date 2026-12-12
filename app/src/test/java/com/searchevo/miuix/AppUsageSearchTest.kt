package com.searchevo.miuix

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.os.Bundle
import android.os.Looper
import android.os.Process
import androidx.lifecycle.ViewModelProvider
import com.searchevo.miuix.data.AppUsageStatus
import com.searchevo.miuix.data.UserSettings
import com.searchevo.miuix.ui.SearchEvoViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import org.robolectric.shadows.ShadowUsageStatsManager.EventBuilder
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE, application = SearchEvoApp::class)
@ConscryptMode(ConscryptMode.Mode.OFF)
class AppUsageSearchTest {
    @Test
    fun `both search activities refresh the shared ranking on resume without changing local history`() = runBlocking<Unit> {
        val app = SearchEvoApp.instance
        val pm = shadowOf(app.packageManager)
        val local = "example.local"
        val frequent = "example.frequent"
        for (pkg in listOf(local, frequent)) {
            val component = ComponentName(pkg, "$pkg.Main")
            pm.addOrUpdateActivity(ActivityInfo().apply {
                packageName = pkg
                name = component.className
                applicationInfo = ApplicationInfo().apply { packageName = pkg }
            })
            pm.addIntentFilterForActivity(component, IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) })
        }
        val counts = mapOf(local to 50)
        app.settingsStore.replaceSettings(UserSettings(usageCounts = counts))
        val events = shadowOf(app.getSystemService(UsageStatsManager::class.java))
        val now = System.currentTimeMillis()
        listOf(frequent, local, frequent).forEachIndexed { i, pkg ->
            events.addEvent(EventBuilder.buildEvent().setPackage(pkg).setClass("Main")
                .setTimeStamp(now - 5000 + i * 1000).setEventType(UsageEvents.Event.ACTIVITY_RESUMED).build())
        }
        val ops = shadowOf(app.getSystemService(AppOpsManager::class.java))
        fun setMode(mode: Int) = ops.setMode(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), app.packageName, mode)
        setMode(AppOpsManager.MODE_IGNORED)
        val main = Robolectric.buildActivity(MainActivity::class.java).create(Bundle()).start().resume()
        val home = ViewModelProvider(main.get())[SearchEvoViewModel::class.java]
        val homeObserver = launch(Dispatchers.Unconfined) { home.searchState.collect() }
        awaitRanking(home, AppUsageStatus.NOT_GRANTED, local)

        main.pause()
        setMode(AppOpsManager.MODE_ALLOWED)
        main.resume()
        awaitRanking(home, AppUsageStatus.ACTIVE, frequent)
        assertEquals(2, home.searchState.value.apps.first().usageCount)

        main.pause()
        setMode(AppOpsManager.MODE_IGNORED)
        val overlay = Robolectric.buildActivity(OverlaySearchActivity::class.java).create().start().resume()
        val quick = ViewModelProvider(overlay.get())[SearchEvoViewModel::class.java]
        val quickObserver = launch(Dispatchers.Unconfined) { quick.searchState.collect() }
        awaitRanking(quick, AppUsageStatus.NOT_GRANTED, local)
        awaitRanking(home, AppUsageStatus.NOT_GRANTED, local)
        assertEquals(counts, app.settingsStore.currentSnapshot()?.usageCounts)
        quickObserver.cancel()
        homeObserver.cancel()
        overlay.pause().stop().destroy()
        main.stop().destroy()
    }

    private fun awaitRanking(vm: SearchEvoViewModel, status: AppUsageStatus, first: String) {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5)
        while (System.nanoTime() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            val state = vm.searchState.value
            if (state.appUsageStatus == status && state.apps.firstOrNull()?.packageName == first) return
            Thread.sleep(5)
        }
        assertEquals(status, vm.searchState.value.appUsageStatus)
        assertEquals(first, vm.searchState.value.apps.firstOrNull()?.packageName)
    }
}
