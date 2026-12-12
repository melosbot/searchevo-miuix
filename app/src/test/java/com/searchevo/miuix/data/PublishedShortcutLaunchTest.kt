package com.searchevo.miuix.data

import android.content.ComponentName
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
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
class PublishedShortcutLaunchTest {
    private val publisher = "com.example.notes"
    private val application get() = RuntimeEnvironment.getApplication()

    @Test
    fun `published action starts its exported activity with its argument`() = runBlocking {
        val component = registerActivity(publisher, "MainActivity", exported = true)
        val repository = SearchRepository(application, SettingsStore(application))

        assertTrue(repository.launchShortcut(publishedShortcut(component)).isLaunched)

        val started = shadowOf(application).nextStartedActivity
        assertEquals(component, started.component)
        assertEquals(publisher, started.`package`)
        assertNull(started.data)
        assertEquals(Intent.ACTION_RUN, started.action)
        assertEquals("compose", started.getStringExtra("destination"))
    }

    @Test
    fun `published action preserves safe singleTop flag for Flutter quick actions`() = runBlocking {
        val component = registerActivity(publisher, "MainActivity", exported = true)
        val repository = SearchRepository(application, SettingsStore(application))
        val flutterShortcut = AppShortcutItem(
            id = "sys_dyn_${publisher}_gcar_shortcut_lock",
            name = "远程锁车",
            packageName = publisher,
            uri = Intent(Intent.ACTION_RUN)
                .setComponent(component)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra("extraAction", "gcar_shortcut_lock")
                .toUri(Intent.URI_INTENT_SCHEME),
        )

        assertTrue(repository.launchShortcut(flutterShortcut).isLaunched)

        val started = shadowOf(application).nextStartedActivity
        assertEquals(component, started.component)
        assertNull(started.data)
        assertTrue((started.flags and Intent.FLAG_ACTIVITY_SINGLE_TOP) != 0)
        assertTrue((started.flags and Intent.FLAG_ACTIVITY_NEW_TASK) != 0)
        assertEquals("gcar_shortcut_lock", started.getStringExtra("extraAction"))
    }

    @Test
    fun `published action requires a public activity in its own app`() = runBlocking {
        val otherApp = registerActivity("com.example.calendar", "MainActivity", exported = true)
        val privateActivity = registerActivity(publisher, "InternalActivity", exported = false)
        val repository = SearchRepository(application, SettingsStore(application))

        assertEquals(
            ShortcutLaunchResult.Failed(ShortcutLaunchFailure.TARGET_UNAVAILABLE),
            repository.launchShortcut(publishedShortcut(otherApp)),
        )
        assertEquals(
            ShortcutLaunchResult.Failed(ShortcutLaunchFailure.PERMISSION_DENIED),
            repository.launchShortcut(publishedShortcut(privateActivity)),
        )
        assertNull(shadowOf(application).nextStartedActivity)
    }

    private fun registerActivity(pkg: String, className: String, exported: Boolean): ComponentName {
        val component = ComponentName(pkg, "$pkg.$className")
        shadowOf(application.packageManager).addOrUpdateActivity(ActivityInfo().apply {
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

    private fun publishedShortcut(component: ComponentName) = AppShortcutItem(
        id = "sys_dyn_${publisher}_compose",
        name = "写笔记",
        packageName = publisher,
        uri = Intent(Intent.ACTION_RUN).setComponent(component)
            .putExtra("destination", "compose").toUri(Intent.URI_INTENT_SCHEME),
    )
}
