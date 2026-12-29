package com.searchevo.miuix.data

import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.graphics.drawable.ColorDrawable
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
@ConscryptMode(ConscryptMode.Mode.OFF)
class AppCatalogLabelTest {
    private val context = RuntimeEnvironment.getApplication()
    private val pm = shadowOf(context.packageManager)
    private val repo = SearchRepository(context, SettingsStore(context))

    private fun install(pkg: String, appLabel: String?, launcherLabel: String) {
        val info = ApplicationInfo().apply {
            packageName = pkg
            nonLocalizedLabel = appLabel
        }
        pm.installPackage(PackageInfo().apply {
            packageName = pkg
            applicationInfo = info
        })
        val component = ComponentName(pkg, "$pkg.LauncherAlias")
        pm.addOrUpdateActivity(ActivityInfo().apply {
            packageName = pkg
            name = component.className
            applicationInfo = info
            nonLocalizedLabel = launcherLabel
        })
        pm.addIntentFilterForActivity(component, IntentFilter(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        })
    }

    @Test
    fun `initial scan and package updates index the application name not an activity alias`() = runBlocking {
        val pkg = "com.xiaomi.smarthome"
        install(pkg, "米家", "blocks")
        val initial = repo.ensureAppCatalogLoaded().single { it.packageName == pkg }
        assertEquals(RawInstalledApp(pkg, "米家", "mijia", "mj", false), initial)
        repo.refreshSinglePackage(pkg)
        assertEquals(initial, repo.rawAppCatalog.value!!.single { it.packageName == pkg })
    }

    @Test
    fun `recent icons survive closing search but not a package change or memory pressure`() = runBlocking {
        val pkg = "example.home"
        install(pkg, "米家", "blocks")
        pm.setApplicationIcon(pkg, ColorDrawable(android.graphics.Color.BLUE))
        val icon = checkNotNull(repo.getAppIconBitmap(pkg))
        repo.trimUiCaches(keepRecentIcons = true)
        assertSame(icon, repo.getCachedAppIconBitmap(pkg))
        repo.refreshSinglePackage(pkg)
        assertNull(repo.getCachedAppIconBitmap(pkg))
        checkNotNull(repo.getAppIconBitmap(pkg))
        repo.trimUiCaches()
        assertNull(repo.getCachedAppIconBitmap(pkg))
    }

    @Test
    fun `disabled packages without a launcher stay searchable until removed`() = runBlocking {
        val pkg = "example.frozen"
        pm.installPackage(PackageInfo().apply {
            packageName = pkg
            applicationInfo = ApplicationInfo().apply {
                packageName = pkg
                nonLocalizedLabel = "重庆银行"
                enabled = false
            }
        })
        val initial = repo.ensureAppCatalogLoaded().single { it.packageName == pkg }
        assertTrue(initial.isFrozen)
        assertEquals("cqyh", initial.initials)
        repo.refreshSinglePackage(pkg)
        assertEquals(initial, repo.rawAppCatalog.value!!.single { it.packageName == pkg })
        pm.removePackage(pkg)
        repo.refreshSinglePackage(pkg)
        assertTrue(repo.rawAppCatalog.value!!.none { it.packageName == pkg })
    }

    @Test
    fun `missing application label falls back to a launcher label before the package name`() = runBlocking {
        val pkg = "example.bank"
        install(pkg, null, "中国银行")
        val initial = repo.ensureAppCatalogLoaded().single { it.packageName == pkg }
        assertEquals(RawInstalledApp(pkg, "中国银行", "zhongguoyinhang", "zgyh", false), initial)
        repo.refreshSinglePackage(pkg)
        assertEquals(initial, repo.rawAppCatalog.value!!.single { it.packageName == pkg })
    }
}
