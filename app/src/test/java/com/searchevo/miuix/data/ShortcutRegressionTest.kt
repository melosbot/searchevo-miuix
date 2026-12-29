package com.searchevo.miuix.data

import android.content.ComponentName
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.net.Uri
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
class ShortcutRegressionTest {
    private val app get() = RuntimeEnvironment.getApplication()

    @Test
    fun `rescanning launcher shortcuts keeps deleted discoveries removed`() = runBlocking {
        val store = SettingsStore(app)
        val keep = staticShortcut("keep")
        val removed = staticShortcut("remove")
        val fresh = staticShortcut("new")
        store.replaceSettings(UserSettings(shortcuts = listOf(keep, removed)))

        store.deleteShortcut(removed.id)
        val added = store.mergeDiscoveredShortcuts(listOf(keep, removed, fresh))

        val saved = store.settingsFlow.first()
        assertEquals(1, added)
        assertEquals(listOf(keep.id, fresh.id), saved.shortcuts.map { it.id })
        assertFalse(removed.id in saved.shortcuts.map { it.id })
    }

    @Test
    fun `deleted discovery stays removed after store reload`() = runBlocking {
        val store = SettingsStore(app)
        val removed = staticShortcut("persisted")
        store.replaceSettings(UserSettings(shortcuts = listOf(removed)))
        store.deleteShortcut(removed.id)

        val reloaded = SettingsStore(app)
        reloaded.mergeDiscoveredShortcuts(listOf(removed))

        assertTrue(reloaded.settingsFlow.first().shortcuts.none { it.id == removed.id })
    }

    @Test
    fun `static shortcut with data uri keeps its parsed component and extras`() = runBlocking {
        val component = registerActivity("com.example.notes", "OpenNote", exported = true)
        val encoded = Intent(Intent.ACTION_VIEW)
            .setComponent(component)
            .setData(Uri.parse("notes://open?id=4"))
            .putExtra("destination", "compose")
            .toUri(Intent.URI_INTENT_SCHEME)
        val shortcut = AppShortcutItem(
            id = "sys_static_com.example.notes_open",
            name = "笔记应用 · 打开笔记",
            packageName = "com.example.notes",
            uri = encoded,
        )
        val repository = SearchRepository(app, SettingsStore(app))

        assertTrue(repository.launchShortcut(shortcut).isLaunched)
        val started = shadowOf(app).nextStartedActivity
        assertEquals(component, started.component)
        assertEquals("notes://open?id=4", started.dataString)
        assertEquals("compose", started.getStringExtra("destination"))
    }

    @Test
    fun `published shortcut with data uri keeps its parsed component and extras`() = runBlocking {
        val component = registerActivity("com.example.notes", "OpenNote", exported = true)
        val encoded = Intent(Intent.ACTION_VIEW)
            .setComponent(component)
            .setData(Uri.parse("notes://compose"))
            .putExtra("destination", "compose")
            .toUri(Intent.URI_INTENT_SCHEME)
        val shortcut = AppShortcutItem(
            id = "sys_dyn_com.example.notes_open",
            name = "笔记应用 · 打开笔记",
            packageName = "com.example.notes",
            uri = encoded,
        )
        val repository = SearchRepository(app, SettingsStore(app))

        assertTrue(repository.launchShortcut(shortcut).isLaunched)
        val started = shadowOf(app).nextStartedActivity
        assertEquals(component, started.component)
        assertEquals("notes://compose", started.dataString)
        assertEquals("compose", started.getStringExtra("destination"))
    }

    @Test
    fun `data uri with embedded intent fragment uses its component and extras`() = runBlocking {
        val component = registerActivity("com.example.pay", "FastStartActivity", exported = true)
        val shortcut = AppShortcutItem(
            id = "custom_pay_code",
            name = "付款码",
            packageName = "com.example.pay",
            uri = "pay://start?appId=20000056#Intent;component=com.example.pay/.FastStartActivity;B.directly=true;end",
        )
        val repository = SearchRepository(app, SettingsStore(app))

        assertTrue(repository.launchShortcut(shortcut).isLaunched)
        val started = shadowOf(app).nextStartedActivity
        assertEquals(component, started.component)
        assertEquals("pay://start?appId=20000056", started.dataString)
        assertTrue(started.getBooleanExtra("directly", false))
    }

    @Test
    fun `hexin shortcut without uri scheme opens its explicit activity`() = runBlocking {
        val component = registerActivity(
            "com.hexin.yuqing",
            "view.activity.ShortCutEntranceActivity",
            exported = true,
        )
        val shortcut = AppShortcutItem(
            id = "custom_hexin",
            name = "问财捷径",
            packageName = "com.hexin.yuqing",
            uri = "CQY#Intent;launchFlags=0x10008000;component=com.hexin.yuqing/.view.activity.ShortCutEntranceActivity;end",
        )
        val repository = SearchRepository(app, SettingsStore(app))

        assertTrue(repository.launchShortcut(shortcut).isLaunched)
        val started = shadowOf(app).nextStartedActivity
        assertEquals(component, started.component)
        assertEquals("CQY", started.dataString)
        assertEquals(0x10008000 or Intent.FLAG_ACTIVITY_NEW_TASK, started.flags and (0x10008000 or Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    @Test
    fun `alipay payment template uses its component and extras`() = runBlocking {
        val component = registerActivity("com.eg.android.AlipayGphone", "FastStartActivity", exported = true)
        val template = AppShortcutItem(
            id = "tpl_alipay_pay",
            name = "支付宝付款码",
            category = "支付宝",
            packageName = "com.eg.android.AlipayGphone",
            uri = "alipayss://platformapi/startapp?appId=20000056&source=shortcut#Intent;component=com.eg.android.AlipayGphone/.FastStartActivity;B.directly=true;B.fromDesktop=true;end",
        )
        val repository = SearchRepository(app, SettingsStore(app))

        assertTrue(repository.launchShortcut(template).isLaunched)
        val started = shadowOf(app).nextStartedActivity
        assertEquals(component, started.component)
        assertEquals("alipayss://platformapi/startapp?appId=20000056&source=shortcut", started.dataString)
        assertTrue(started.getBooleanExtra("directly", false))
        assertTrue(started.getBooleanExtra("fromDesktop", false))
    }

    @Test
    fun `launch failures identify why the shortcut could not open`() = runBlocking {
        val privateComponent = registerActivity("com.example.notes", "PrivateActivity", exported = false)
        val privateUri = Intent(Intent.ACTION_VIEW).setComponent(privateComponent).toUri(Intent.URI_INTENT_SCHEME)
        val repository = SearchRepository(app, SettingsStore(app))
        shadowOf(app).checkActivities(true)

        assertEquals(
            ShortcutLaunchResult.Failed(ShortcutLaunchFailure.APP_NOT_INSTALLED),
            repository.launchShortcut(staticShortcut("missing", uri = "missing://open", pkg = "com.example.missing")),
        )
        assertEquals(
            ShortcutLaunchResult.Failed(ShortcutLaunchFailure.PERMISSION_DENIED),
            repository.launchShortcut(staticShortcut("private", uri = privateUri, pkg = "com.example.notes")),
        )
        assertEquals(
            ShortcutLaunchResult.Failed(ShortcutLaunchFailure.INVALID_URI),
            repository.launchShortcut(staticShortcut("empty", uri = " ")),
        )
        assertEquals(
            ShortcutLaunchResult.Failed(ShortcutLaunchFailure.UNSUPPORTED_COMMAND),
            repository.launchShortcut(staticShortcut("command", uri = "shell pm list packages")),
        )
        assertNull(shadowOf(app).nextStartedActivity)
    }

    private fun staticShortcut(
        key: String,
        uri: String = "intent:#Intent;action=android.intent.action.VIEW;package=com.example.notes;S.entry=$key;end",
        pkg: String = "com.example.notes",
    ) = AppShortcutItem(
        id = "sys_static_com.example.notes_$key",
        name = "笔记应用 · $key",
        category = "笔记应用",
        packageName = pkg,
        uri = uri,
    )

    private fun registerActivity(pkg: String, className: String, exported: Boolean): ComponentName {
        val component = ComponentName(pkg, "$pkg.$className")
        shadowOf(app.packageManager).addOrUpdateActivity(ActivityInfo().apply {
            packageName = pkg
            name = component.className
            enabled = true
            this.exported = exported
            applicationInfo = ApplicationInfo().apply {
                packageName = pkg
                enabled = true
            }
        })
        return component
    }
}
