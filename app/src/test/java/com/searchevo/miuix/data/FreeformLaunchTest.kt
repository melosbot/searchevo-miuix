package com.searchevo.miuix.data

import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.ResolveInfo
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
@ConscryptMode(ConscryptMode.Mode.OFF)
class FreeformLaunchTest {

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
    fun `launchAppInFreeform prefers Root windowingMode 5 and bounces Home when converting foreground app`() = runBlocking {
        val app = RuntimeEnvironment.getApplication()
        val pm = Shadows.shadowOf(app.packageManager)
        val pkg = "com.example.chat"
        val cls = "com.example.chat.MainActivity"
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            setPackage(pkg)
            setClassName(pkg, cls)
        }
        pm.addResolveInfoForIntent(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(pkg),
            ResolveInfo().apply {
                activityInfo = ActivityInfo().apply {
                    packageName = pkg
                    name = cls
                    applicationInfo = ApplicationInfo().apply {
                        packageName = pkg
                        enabled = true
                    }
                }
            },
        )
        pm.addOrUpdateActivity(
            ActivityInfo().apply {
                packageName = pkg
                name = cls
                enabled = true
                exported = true
                applicationInfo = ApplicationInfo().apply {
                    packageName = pkg
                    enabled = true
                }
            },
        )
        assertEquals(launcherIntent.component, app.packageManager.getLaunchIntentForPackage(pkg)?.component)

        val executedCommands = mutableListOf<String>()
        val repo = SearchRepository(
            context = app,
            settingsStore = SettingsStore(app),
            rootShellExecutor = object : RootShellExecutor {
                override suspend fun execute(command: String, timeoutMs: Long): RootShellResult {
                    executedCommands += command
                    return RootShellResult(RootShellStatus.SUCCESS, exitCode = 0)
                }
            },
        )

        assertTrue(repo.launchAppInFreeform(pkg, isForegroundApp = true))
        assertEquals(1, executedCommands.size)
        assertTrue(executedCommands[0].contains("CATEGORY_HOME") || executedCommands[0].contains("android.intent.category.HOME"))
        assertTrue(executedCommands[0].contains("am start --user 0 --windowingMode 5 -f 0x10000000 -n '$pkg/$cls'"))

        assertTrue(repo.launchAppInFreeform(pkg, isForegroundApp = false))
        assertEquals(2, executedCommands.size)
        assertFalse(executedCommands[1].contains("android.intent.category.HOME"))
        assertEquals("am start --user 0 --windowingMode 5 -f 0x10000000 -n '$pkg/$cls'", executedCommands[1])
    }
}
