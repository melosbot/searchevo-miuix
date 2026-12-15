package com.searchevo.miuix.ui

import com.searchevo.miuix.data.ShortcutLaunchFailure

internal fun shortcutLaunchFailureMessage(reason: ShortcutLaunchFailure): String = when (reason) {
    ShortcutLaunchFailure.INVALID_URI -> "捷径 URI 格式无效"
    ShortcutLaunchFailure.UNSUPPORTED_COMMAND -> "不支持此类命令捷径"
    ShortcutLaunchFailure.APP_NOT_INSTALLED -> "目标应用未安装"
    ShortcutLaunchFailure.UNFREEZE_FAILED -> "应用已冻结，解冻失败，请检查 Root 权限"
    ShortcutLaunchFailure.TARGET_UNAVAILABLE -> "目标应用未开放该捷径入口"
    ShortcutLaunchFailure.NO_ACTIVITY -> "未找到可打开该捷径的应用"
    ShortcutLaunchFailure.PERMISSION_DENIED -> "目标应用未允许打开该捷径"
    ShortcutLaunchFailure.START_FAILED -> "无法启动该捷径"
    ShortcutLaunchFailure.ROOT_UNAVAILABLE -> "未获取 Root 权限，请检查 Root 授权"
    ShortcutLaunchFailure.SHELL_FAILED -> "Shell 命令执行失败"
    ShortcutLaunchFailure.SHELL_TIMEOUT -> "Shell 命令执行超时"
}
