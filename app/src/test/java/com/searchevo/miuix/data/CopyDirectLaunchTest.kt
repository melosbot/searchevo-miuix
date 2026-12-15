package com.searchevo.miuix.data

import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
class CopyDirectLaunchTest {

    private val app get() = RuntimeEnvironment.getApplication()

    private fun registerExportedViewActivity(
        packageName: String,
        className: String,
        scheme: String,
        host: String? = null,
        exported: Boolean = true,
        enabled: Boolean = true,
    ) {
        val shadowPm = shadowOf(app.packageManager)
        val pkgInfo = PackageInfo().apply {
            this.packageName = packageName
            applicationInfo = ApplicationInfo().apply {
                this.packageName = packageName
                this.enabled = enabled
            }
        }
        shadowPm.installPackage(pkgInfo)
        val component = ComponentName(packageName, className)
        val activityInfo = ActivityInfo().apply {
            this.packageName = packageName
            this.name = className
            this.exported = exported
            this.enabled = enabled
        }
        shadowPm.addOrUpdateActivity(activityInfo)
        val filter = IntentFilter(Intent.ACTION_VIEW).apply {
            addCategory(Intent.CATEGORY_DEFAULT)
            addCategory(Intent.CATEGORY_BROWSABLE)
            addDataScheme(scheme)
            if (host != null) addDataAuthority(host, null)
        }
        shadowPm.addIntentFilterForActivity(component, filter)
    }

    @Test
    fun `uninstalled target app is filtered out and returns null`() {
        val repo = SearchRepository(app, SettingsStore(app))
        val match = repo.resolveCopyDirect("您的快递 SF1234567890123 已签收")
        assertNull(match)
    }

    @Test
    fun `installed cainiao resolves intent with package, data, extras, and NEW_TASK flag`() {
        registerExportedViewActivity(
            packageName = "com.cainiao.wireless",
            className = "com.cainiao.wireless.QueryActivity",
            scheme = "guoguo",
            host = "go",
        )
        val repo = SearchRepository(app, SettingsStore(app))
        val match = repo.resolveCopyDirect("快递单号 SF1234567890123")
        assertNotNull(match)
        val resolved = match!!
        assertEquals("菜鸟", resolved.appName)
        assertEquals("com.cainiao.wireless", resolved.packageName)
        assertEquals("guoguo://go/query_package_pro", resolved.intent.dataString)
        assertEquals("1", resolved.intent.getStringExtra("operationType"))
        assertEquals("SF1234567890123", resolved.intent.getStringExtra("mailNo"))
        assertTrue((resolved.intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK) != 0)

        assertTrue(repo.launchCopyDirect(resolved))
        val started = shadowOf(app).nextStartedActivity
        assertNotNull(started)
        assertEquals("com.cainiao.wireless", started.`package`)
        assertEquals("SF1234567890123", started.getStringExtra("mailNo"))
        assertTrue((started.flags and Intent.FLAG_ACTIVITY_NEW_TASK) != 0)
    }

    @Test
    fun `non-exported activity is rejected and fallback rule is selected when first app is missing`() {
        // First map rule (Amap) not exported -> should skip and resolve Baidu Map
        registerExportedViewActivity(
            packageName = "com.autonavi.minimap",
            className = "com.autonavi.minimap.PrivatePoiActivity",
            scheme = "androidamap",
            exported = false,
        )
        registerExportedViewActivity(
            packageName = "com.baidu.BaiduMap",
            className = "com.baidu.BaiduMap.PoiActivity",
            scheme = "baidumap",
            exported = true,
        )
        val repo = SearchRepository(app, SettingsStore(app))
        val match = repo.resolveCopyDirect("北京市海淀区中关村大街1号")
        assertNotNull(match)
        assertEquals("百度地图", match!!.appName)
        assertEquals("com.baidu.BaiduMap", match.packageName)
    }

    @Test
    fun `empty-template rule uses package launcher intent when installed`() {
        val shadowPm = shadowOf(app.packageManager)
        val pkg = "com.taobao.taobao"
        val cls = "com.taobao.tao.TBMainActivity"
        shadowPm.installPackage(
            PackageInfo().apply {
                packageName = pkg
                applicationInfo = ApplicationInfo().apply {
                    packageName = pkg
                    enabled = true
                }
            },
        )
        val component = ComponentName(pkg, cls)
        shadowPm.addOrUpdateActivity(
            ActivityInfo().apply {
                packageName = pkg
                name = cls
                exported = true
                enabled = true
            },
        )
        shadowPm.addIntentFilterForActivity(
            component,
            IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) },
        )

        val repo = SearchRepository(app, SettingsStore(app))
        val match = repo.resolveCopyDirect("打开淘宝 ￥Ab12Cd34Ef￥")
        assertNotNull(match)
        assertEquals("淘宝", match!!.appName)
        assertEquals(pkg, match.packageName)
    }
}
