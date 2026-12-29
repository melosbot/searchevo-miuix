package com.searchevo.miuix.ui

import com.searchevo.miuix.data.ShortcutLaunchFailure
import com.searchevo.miuix.data.ShortcutLaunchResult

internal data class ShortcutLaunchFeedback(
    val message: String,
    val isLong: Boolean = false,
    val isCustomToast: Boolean = false,
)

internal fun ShortcutLaunchResult.resolveFeedback(
    label: String,
    isShell: Boolean,
): ShortcutLaunchFeedback? {
    val custom = toastMessage
    if (custom != null) {
        return custom.takeIf { it.isNotEmpty() }?.let {
            ShortcutLaunchFeedback(message = it, isLong = toastLong, isCustomToast = true)
        }
    }
    return when (this) {
        is ShortcutLaunchResult.Launched -> when {
            isShell -> ShortcutLaunchFeedback("已执行「$label」")
            unfrozenPackage != null -> ShortcutLaunchFeedback("已解冻并启动「$label」")
            else -> null
        }
        is ShortcutLaunchResult.Failed -> ShortcutLaunchFeedback(shortcutLaunchFailureMessage(reason))
    }
}

internal fun shortcutLaunchFailureMessage(reason: ShortcutLaunchFailure): String = when (reason) {
    ShortcutLaunchFailure.INVALID_URI -> "捷径 URI 格式无效"
    ShortcutLaunchFailure.UNSUPPORTED_COMMAND -> "不支持此类命令捷径"
    ShortcutLaunchFailure.APP_NOT_INSTALLED -> "目标应用未安装"
    ShortcutLaunchFailure.UNFREEZE_FAILED -> "应用已冻结，解冻失败，请授权 Root 或 Shizuku"
    ShortcutLaunchFailure.TARGET_UNAVAILABLE -> "目标应用未开放该捷径入口"
    ShortcutLaunchFailure.NO_ACTIVITY -> "未找到可打开该捷径的应用"
    ShortcutLaunchFailure.PERMISSION_DENIED -> "目标应用未允许打开该捷径"
    ShortcutLaunchFailure.START_FAILED -> "无法启动该捷径"
    ShortcutLaunchFailure.ROOT_UNAVAILABLE -> "未获取 Root 或 Shizuku 权限"
    ShortcutLaunchFailure.SHELL_FAILED -> "Shell 命令执行失败"
    ShortcutLaunchFailure.SHELL_TIMEOUT -> "Shell 命令执行超时"
}
