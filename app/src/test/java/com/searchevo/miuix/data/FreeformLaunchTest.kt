package com.searchevo.miuix.data

import android.app.Activity
import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.graphics.Rect
import android.os.Bundle
import android.os.Looper
import android.util.MiuiMultiWindowUtils
import com.searchevo.miuix.ForegroundFreeformActivity
import com.searchevo.miuix.SearchEvoApp
import kotlinx.coroutines.runBlocking
import miui.app.MiuiFreeFormManager
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = SearchEvoApp::class)
@ConscryptMode(ConscryptMode.Mode.OFF)
class FreeformLaunchTest {
    private val app get() = SearchEvoApp.instance
    private val pkg = "com.example.chat"
    private val component = ComponentName(pkg, "$pkg.MainActivity")
    private val commands = mutableListOf<String>()
    private var shellStatus = RootShellStatus.SUCCESS
    private val repo by lazy {
        SearchRepository(app, app.settingsStore, object : RootShellExecutor {
            override suspend fun execute(command: String, timeoutMs: Long): RootShellResult {
                commands += command
                return RootShellResult(shellStatus)
            }
        })
    }

    @Before
    fun installApp() {
        val pm = shadowOf(app.packageManager)
        pm.addOrUpdateActivity(ActivityInfo().apply {
            packageName = pkg
            name = component.className
            exported = true
            applicationInfo = ApplicationInfo().apply { packageName = pkg }
        })
        pm.addIntentFilterForActivity(component, IntentFilter(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        })
        runBlocking { app.settingsStore.replaceSettings(UserSettings()) }
    }

    @After
    fun clearRom() {
        MiuiFreeFormManager.create = null
        MiuiMultiWindowUtils.reset()
    }

    @Test
    fun `parseForegroundPackageFromDumpsys extracts top app while skipping excluded system and launcher packages`() {
        val excluded = setOf("com.searchevo.miuix", "com.android.systemui", "com.miui.home")
        val dumpsys = """
            mCurrentFocus=Window{a1b2 u0 com.android.systemui/com.android.systemui.statusbar.phone.StatusBar}
            topResumedActivity=ActivityRecord{1234 u0 com.tencent.mm/.ui.chatting.ChattingUI t45}
            mFocusedApp=ActivityRecord{9999 u0 com.miui.home/.launcher.Launcher t1}
        """.trimIndent()
        assertEquals("com.tencent.mm", parseForegroundPackageFromDumpsys(dumpsys, excluded))

        val homeOnly = "topResumedActivity=ActivityRecord{9999 u0 com.miui.home/.launcher.Launcher t1}"
        assertNull(parseForegroundPackageFromDumpsys(homeOnly, excluded))
    }

    @Test
    fun `generic freeform still uses the shell and only sends the foreground app home`() = runBlocking {
        val command = "am start --user 0 --windowingMode 5 -f 0x10000000 -n '$pkg/${component.className}'"
        assertTrue(repo.launchAppInFreeform(pkg, isForegroundApp = true))
        assertTrue(commands.single().contains("android.intent.category.HOME"))
        assertTrue(commands.single().endsWith(command))
        assertTrue(repo.launchAppInFreeform(pkg))
        assertEquals(2, commands.size)
        assertEquals(command, commands.last())
        assertEquals(2, app.settingsStore.currentSnapshot()?.usageCounts?.get(pkg))
    }

    @Test
    fun `the wheel gets an activity token and reuses the task with the original ROM logical bounds`() {
        val bounds = Rect(28, 156, 1108, 2496)
        var caller: Activity? = null
        MiuiFreeFormManager.create = { host, _, _, _ ->
            caller = host as Activity
            ActivityOptions.makeBasic().apply {
                ActivityOptions::class.java.getMethod("setLaunchWindowingMode", Int::class.javaPrimitiveType).invoke(this, 5)
                launchBounds = bounds
            }
        }
        assertTrue(runBlocking { ForegroundFreeformActivity.open(app, pkg) })
        val relay = shadowOf(app).nextStartedActivityForResult.intent
        assertNull("should not bounce through Home before launching the relay", shadowOf(app).nextStartedActivityForResult)
        assertEquals(ComponentName(app, ForegroundFreeformActivity::class.java), relay.component)
        assertTrue(relay.flags and Intent.FLAG_ACTIVITY_NO_ANIMATION != 0)
        assertFalse(app.packageManager.getActivityInfo(relay.component!!, 0).exported)
        assertNull(caller)
        val controller = Robolectric.buildActivity(ForegroundFreeformActivity::class.java, relay).create().start().resume()
        val activity = controller.get()
        try {
            for (i in 1..120) {
                shadowOf(Looper.getMainLooper()).idleFor(16, TimeUnit.MILLISECONDS)
                if (activity.isFinishing) break
                Thread.sleep(5)
            }
            assertSame(activity, caller)
            val request = shadowOf(activity).nextStartedActivityForResult
            assertEquals(component, request.intent.component)
            assertTrue(request.intent.flags and Intent.FLAG_ACTIVITY_REORDER_TO_FRONT != 0)
            assertEquals(0, request.intent.flags and (Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED or Intent.FLAG_ACTIVITY_CLEAR_TASK))
            assertEquals(5, request.options.getInt("android.activity.windowingMode"))
            assertEquals(bounds, request.options.getParcelable("android:activity.launchBounds", Rect::class.java))
            assertNull(shadowOf(activity).nextStartedActivityForResult)
            assertTrue(activity.isFinishing)
            assertEquals(1, app.settingsStore.currentSnapshot()?.usageCounts?.get(pkg))
        } finally {
            controller.destroy()
        }
        val restored = Robolectric.buildActivity(ForegroundFreeformActivity::class.java, relay).create(Bundle())
        assertTrue(restored.get().isFinishing)
        assertNull(shadowOf(app).nextStartedActivityForResult)
        restored.destroy()
    }

    @Test
    fun `empty fullscreen or inaccessible vendor options fall back once without launching fullscreen`() {
        val host = Robolectric.buildActivity(Activity::class.java).setup()
        try {
            runBlocking {
                MiuiFreeFormManager.create = { _, _, _, _ -> Bundle() }
                assertTrue(repo.launchAppInFreeform(pkg, host = host.get()))
                MiuiFreeFormManager.create = { _, _, _, _ -> Bundle().apply { putInt("android.activity.windowingMode", 1) } }
                assertTrue(repo.launchAppInFreeform(pkg, host = host.get()))
                MiuiFreeFormManager.create = { _, _, _, _ -> throw SecurityException() }
                assertTrue(repo.launchAppInFreeform(pkg, host = host.get()))
                assertEquals(3, commands.size)
                assertEquals(3, app.settingsStore.currentSnapshot()?.usageCounts?.get(pkg))
                assertNull(shadowOf(app).nextStartedActivity)
            }
        } finally {
            host.pause().stop().destroy()
        }
    }

    @Test
    fun `unlaunchable wheel target stays on screen and a finishing host does not relaunch anything`() {
        val host = Robolectric.buildActivity(Activity::class.java).setup()
        try {
            host.get().finish()
            runBlocking {
                assertFalse(ForegroundFreeformActivity.open(app, "com.example.missing"))
                assertFalse(ForegroundFreeformActivity.open(app, app.packageName))
                assertFalse(repo.launchAppInFreeform(pkg, host = host.get()))
            }
            assertTrue(commands.isEmpty())
            assertNull(shadowOf(app).nextStartedActivity)
            assertNull(app.settingsStore.currentSnapshot()?.usageCounts?.get(pkg))
        } finally {
            host.pause().stop().destroy()
        }
    }

    @Test
    fun `no shell or ROM leaves geometry to the window manager and invalid targets never start`() = runBlocking {
        shellStatus = RootShellStatus.ROOT_UNAVAILABLE
        assertFalse(repo.launchAppInFreeform(app.packageName))
        assertFalse(repo.launchAppInFreeform("not a package"))
        assertTrue(commands.isEmpty())
        assertTrue(repo.launchAppInFreeform(pkg))
        val request = shadowOf(app).nextStartedActivityForResult
        assertEquals(5, request.options.getInt("android.activity.windowingMode"))
        assertFalse(request.options.containsKey("android:activity.launchBounds"))
        assertEquals(1, commands.size)
    }

    @Test
    fun `ungated makeActivityOptions bypasses checkAuthority rejection from getActivityOptions`() {
        val bounds = Rect(174, 273, 1330, 2123)
        MiuiFreeFormManager.create = { _, _, _, _ -> null }
        var seenLeft = 0
        var seenTop = 0
        MiuiMultiWindowUtils.makeOptions = { _, _, left, top ->
            seenLeft = left
            seenTop = top
            ActivityOptions.makeBasic().apply {
                ActivityOptions::class.java
                    .getMethod("setLaunchWindowingMode", Int::class.javaPrimitiveType)
                    .invoke(this, 5)
                launchBounds = bounds
            }
        }
        val host = Robolectric.buildActivity(Activity::class.java).setup()
        try {
            assertTrue(runBlocking { repo.launchAppInFreeform(pkg, host = host.get()) })
            assertEquals(MiuiFreeform.POS_AUTO, seenLeft)
            assertEquals(MiuiFreeform.POS_AUTO, seenTop)
            assertTrue("should not fall back to shell when makeActivityOptions succeeds", commands.isEmpty())
            val request = shadowOf(host.get()).nextStartedActivityForResult
            assertEquals(component, request.intent.component)
            assertEquals(5, request.options.getInt("android.activity.windowingMode"))
            assertEquals(bounds, request.options.getParcelable("android:activity.launchBounds", Rect::class.java))
        } finally {
            host.pause().stop().destroy()
        }
    }

    @Test
    fun `static MiuiMultiWindowUtils rect and scale assemble native options when makeActivityOptions is absent`() {
        val bounds = Rect(174, 273, 1330, 2123)
        MiuiFreeFormManager.create = { _, _, _, _ -> null }
        var scaleQueriedForPkg: String? = null
        MiuiMultiWindowUtils.customRect7 = { _, left, top, landscape, targetPkg, normal, desktop ->
            assertEquals(Int.MIN_VALUE, left)
            assertEquals(Int.MIN_VALUE, top)
            assertFalse(landscape)
            assertEquals(pkg, targetPkg)
            assertTrue(normal)
            assertFalse(desktop)
            bounds
        }
        MiuiMultiWindowUtils.oriScale5 = { _, landscape, normal, desktop, targetPkg ->
            assertFalse(landscape)
            assertTrue(normal)
            assertFalse(desktop)
            scaleQueriedForPkg = targetPkg
            0.7f
        }
        val host = Robolectric.buildActivity(Activity::class.java).setup()
        try {
            assertTrue(runBlocking { repo.launchAppInFreeform(pkg, host = host.get()) })
            assertEquals(pkg, scaleQueriedForPkg)
            assertTrue("should not fall back to shell when native rect assembly succeeds", commands.isEmpty())
            val request = shadowOf(host.get()).nextStartedActivityForResult
            assertEquals(5, request.options.getInt("android.activity.windowingMode"))
            assertEquals(bounds, request.options.getParcelable("android:activity.launchBounds", Rect::class.java))
        } finally {
            host.pause().stop().destroy()
        }
    }

    @Test
    fun `fallback rect matches MIUI full-width logical bounds proportion`() {
        val portrait = MiuiFreeform.rectFor(1156, 2510)
        assertEquals(Rect(173, 273, 1329, 2122), portrait)
        assertNull(MiuiFreeform.rectFor(0, 100))
    }
}
