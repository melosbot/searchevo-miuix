package com.searchevo.miuix.ui

import com.searchevo.miuix.data.ShortcutLaunchFailure
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShortcutLaunchMessageTest {
    @Test
    fun `failure messages describe the cause without misreporting root access`() {
        assertEquals("目标应用未安装", shortcutLaunchFailureMessage(ShortcutLaunchFailure.APP_NOT_INSTALLED))
        assertEquals("未找到可打开该捷径的应用", shortcutLaunchFailureMessage(ShortcutLaunchFailure.NO_ACTIVITY))
        assertEquals("目标应用未允许打开该捷径", shortcutLaunchFailureMessage(ShortcutLaunchFailure.PERMISSION_DENIED))
        assertEquals("捷径 URI 格式无效", shortcutLaunchFailureMessage(ShortcutLaunchFailure.INVALID_URI))
        assertEquals("目标应用未开放该捷径入口", shortcutLaunchFailureMessage(ShortcutLaunchFailure.TARGET_UNAVAILABLE))
        assertEquals("无法启动该捷径", shortcutLaunchFailureMessage(ShortcutLaunchFailure.START_FAILED))
        assertEquals("不支持此类命令捷径", shortcutLaunchFailureMessage(ShortcutLaunchFailure.UNSUPPORTED_COMMAND))
        assertEquals("Shell 命令执行失败", shortcutLaunchFailureMessage(ShortcutLaunchFailure.SHELL_FAILED))
        assertEquals("Shell 命令执行超时", shortcutLaunchFailureMessage(ShortcutLaunchFailure.SHELL_TIMEOUT))

        val rootRequiredReasons = setOf(
            ShortcutLaunchFailure.UNFREEZE_FAILED,
            ShortcutLaunchFailure.ROOT_UNAVAILABLE,
        )
        rootRequiredReasons.forEach { reason ->
            assertTrue("$reason 应提示 Root 权限", shortcutLaunchFailureMessage(reason).contains("Root"))
        }
        ShortcutLaunchFailure.entries.filterNot { it in rootRequiredReasons }.forEach { reason ->
            assertFalse("$reason 不应提示 Root 权限", shortcutLaunchFailureMessage(reason).contains("Root"))
        }
    }
}
