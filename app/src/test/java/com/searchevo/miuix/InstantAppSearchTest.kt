package com.searchevo.miuix

import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.os.Bundle
import android.os.Looper
import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.ViewModelProvider
import com.searchevo.miuix.data.AppShortcutItem
import com.searchevo.miuix.data.SearchFilterTab
import com.searchevo.miuix.data.SearchSectionType
import com.searchevo.miuix.data.UserSettings
import com.searchevo.miuix.ui.SearchEvoViewModel
import com.searchevo.miuix.ui.SearchUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE, application = SearchEvoApp::class)
@ConscryptMode(ConscryptMode.Mode.OFF)
class InstantAppSearchTest {
    private val app = SearchEvoApp.instance

    private fun install(pkg: String, label: String) {
        val pm = shadowOf(app.packageManager)
        val component = ComponentName(pkg, "$pkg.Main")
        pm.addOrUpdateActivity(ActivityInfo().apply {
            packageName = pkg
            name = component.className
            nonLocalizedLabel = label
            applicationInfo = ApplicationInfo().apply { packageName = pkg }
        })
        pm.addIntentFilterForActivity(component, IntentFilter(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        })
    }

    private fun SearchEvoViewModel.await(condition: (SearchUiState) -> Boolean): SearchUiState {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5)
        while (System.nanoTime() < deadline) {
            Snapshot.sendApplyNotifications()
            shadowOf(Looper.getMainLooper()).idle()
            val state = searchState.value
            if (condition(state)) return state
            Thread.sleep(2)
        }
        error("No expected result for ${queryField.text}: ${searchState.value.apps.map { it.label }}")
    }

    @Test
    fun `typing reuses the ranked catalog and independent sources cannot restore an old result`() = runBlocking<Unit> {
        install("example.bank", "中国银行")
        install("example.home", "米家")
        val options = UserSettings(shortcuts = listOf(AppShortcutItem("s", "银行转账")))
        app.settingsStore.replaceSettings(options)
        val activity = Robolectric.buildActivity(MainActivity::class.java).create(Bundle())
        val vm = ViewModelProvider(activity.get())[SearchEvoViewModel::class.java]
        val observer = launch(Dispatchers.Unconfined) { vm.searchState.collect() }
        try {
            val initial = vm.await { !it.isLoadingApps && it.shortcuts.any { sc -> sc.id == "s" } }
            val catalog = initial.allAppsIncludingHidden
            for (q in listOf("z", "zg", "zgy", "zgyh", "ZhongGuoYinHang")) {
                vm.setQuery(q)
                val state = vm.await { it.query == q && it.apps.any { a -> a.label == "中国银行" } }
                assertSame(catalog, state.allAppsIncludingHidden)
            }
            vm.setQuery("yh")
            vm.await { it.query == "yh" && it.shortcuts.any { sc -> sc.id == "s" } }
            vm.setQuery("zgyh")
            vm.setQuery("mj")
            val home = vm.await { it.query == "mj" }
            assertEquals(listOf("米家"), home.apps.map { it.label })
            assertTrue(home.shortcuts.isEmpty())
            assertSame(catalog, home.allAppsIncludingHidden)

            val overlay = Robolectric.buildActivity(OverlaySearchActivity::class.java).create()
            val quick = ViewModelProvider(overlay.get())[SearchEvoViewModel::class.java]
            val quickObserver = launch(Dispatchers.Unconfined) { quick.searchState.collect() }
            try {
                quick.setQuery("mj")
                val quickHome = quick.await { it.query == "mj" && it.apps.isNotEmpty() }
                assertSame(catalog, quickHome.allAppsIncludingHidden)
                assertSame(home.apps.single(), quickHome.apps.single())
            } finally {
                quickObserver.cancel()
                overlay.destroy()
            }

            vm.setFilter(SearchFilterTab.APPS)
            vm.setQuery("")
            vm.await { it.filter == SearchFilterTab.APPS && it.query.isEmpty() && it.apps.size == 2 }
            app.settingsStore.replaceSettings(options.copy(hiddenPackages = setOf("example.home")))
            vm.await { it.allAppsIncludingHidden.any { a -> a.isHidden } && it.apps.singleOrNull()?.label == "中国银行" }
            app.settingsStore.replaceSettings(options.copy(disabledSections = setOf(SearchSectionType.APPS)))
            vm.await { it.apps.isEmpty() && it.allAppsIncludingHidden.size == 2 }
        } finally {
            observer.cancel()
            activity.destroy()
        }
    }
}
