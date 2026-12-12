package com.searchevo.miuix.data

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import java.util.Locale

/**
 * Android settings index and media-file search metadata shared by the two search surfaces.
 */
object LocalSearchIndex {

    private data class RawSettingSpec(
        val id: String,
        val title: String,
        val subtitle: String,
        val intentAction: String,
        val keywords: String,
    )

    private val rawSpecs: List<RawSettingSpec> = listOf(
        RawSettingSpec("wifi", "Wi-Fi", "WLAN 无线网络与热点", Settings.ACTION_WIFI_SETTINGS, "wlan wifi internet network 无线 局域网"),
        RawSettingSpec("bluetooth", "蓝牙", "蓝牙配对与设备连接", Settings.ACTION_BLUETOOTH_SETTINGS, "bluetooth bt 耳机 车载 连接"),
        RawSettingSpec("mobile", "移动网络与 SIM 卡", "蜂窝数据、漫游与双卡", Settings.ACTION_NETWORK_OPERATOR_SETTINGS, "sim 5g 4g cellular data 流量 蜂窝"),
        RawSettingSpec("airplane", "飞行模式", "关闭全部无线通信", Settings.ACTION_AIRPLANE_MODE_SETTINGS, "airplane flight 飞行"),
        RawSettingSpec("vpn", "VPN", "虚拟专用网络配置", Settings.ACTION_VPN_SETTINGS, "vpn proxy 代理 科学"),
        RawSettingSpec("nfc", "NFC", "碰一碰支付与门禁卡", Settings.ACTION_NFC_SETTINGS, "nfc 刷卡 门禁 钱包"),
        RawSettingSpec("cast", "投屏与无线显示", "投射屏幕至电视或电脑", Settings.ACTION_CAST_SETTINGS, "cast mirracast 投屏 无线显示"),
        RawSettingSpec("display", "显示与亮度", "亮度、刷新率与深色模式", Settings.ACTION_DISPLAY_SETTINGS, "display brightness dark refresh rate 屏幕 护眼 刷新率"),
        RawSettingSpec("sound", "声音与振动", "音量、铃声与触感反馈", Settings.ACTION_SOUND_SETTINGS, "sound volume ringtone vibrate 静音 铃声 音量"),
        RawSettingSpec(
            "notify",
            "通知与状态栏",
            "应用通知权限与角标管理",
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Settings.ACTION_ALL_APPS_NOTIFICATION_SETTINGS
            } else {
                Settings.ACTION_APP_NOTIFICATION_SETTINGS
            },
            "notification status bar 通知 推送 权限",
        ),
        RawSettingSpec("dnd", "勿扰模式", "免打扰时段与规则", Settings.ACTION_AUTOMATIC_ZEN_RULE_SETTINGS, "dnd do not disturb 勿扰 静音"),
        RawSettingSpec("apps", "应用管理", "卸载、清除缓存与默认设置", Settings.ACTION_APPLICATION_SETTINGS, "apps manage 卸载 清除缓存 权限"),
        RawSettingSpec("default_apps", "默认应用", "浏览器、桌面与数字助手设置", Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS, "default browser launcher assist 默认 桌面 助手"),
        RawSettingSpec("battery", "电池与省电", "耗电排行与后台限制", Intent.ACTION_POWER_USAGE_SUMMARY, "battery power usage 续航 充电 耗电 省电"),
        RawSettingSpec("storage", "存储空间", "机身容量与缓存清理", Settings.ACTION_INTERNAL_STORAGE_SETTINGS, "storage space 内存 容量 清理 空间"),
        RawSettingSpec("data_usage", "流量使用", "移动数据与 WLAN 流量统计", Settings.ACTION_DATA_USAGE_SETTINGS, "data usage 流量 统计"),
        RawSettingSpec("privacy", "隐私保护", "权限使用记录与剪切板保护", Settings.ACTION_PRIVACY_SETTINGS, "privacy permission clipboard 隐私 权限"),
        RawSettingSpec("location", "定位服务", "GPS 与位置信息权限", Settings.ACTION_LOCATION_SOURCE_SETTINGS, "gps location positioning 定位 位置"),
        RawSettingSpec("security", "安全与密码", "锁屏密码、加密与设备管理", Settings.ACTION_SECURITY_SETTINGS, "security lock password 安全 密码"),
        RawSettingSpec(
            "biometric",
            "指纹与生物识别",
            "指纹解锁与人脸录入",
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Settings.ACTION_BIOMETRIC_ENROLL
            } else {
                Settings.ACTION_SECURITY_SETTINGS
            },
            "fingerprint face unlock 指纹 人脸 解锁",
        ),
        RawSettingSpec("accessibility", "无障碍", "SearchEVO 服务与辅助功能", Settings.ACTION_ACCESSIBILITY_SETTINGS, "accessibility 无障碍 辅助 服务"),
        RawSettingSpec("dev", "开发者选项", "USB 调试、动画缩放与日志", Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS, "developer adb usb debug 调试 动画"),
        RawSettingSpec("about", "关于手机", "系统版本、型号与序列号", Settings.ACTION_DEVICE_INFO_SETTINGS, "about phone version model imei 版本 型号 参数"),
        RawSettingSpec("ime", "输入法", "虚拟键盘与输入管理", Settings.ACTION_INPUT_METHOD_SETTINGS, "keyboard input method 键盘 输入法"),
        RawSettingSpec("locale", "语言与地区", "系统显示语言设置", Settings.ACTION_LOCALE_SETTINGS, "language locale 中文 English 语言"),
        RawSettingSpec("date", "日期与时间", "时区、24 小时制与自动校准", Settings.ACTION_DATE_SETTINGS, "date time timezone 日期 时间 时区"),
        RawSettingSpec("overlay", "悬浮窗权限", "显示在其他应用上层授权", Settings.ACTION_MANAGE_OVERLAY_PERMISSION, "overlay window 悬浮窗 权限"),
        RawSettingSpec("usage_stats", "应用使用情况", "SearchEVO 频率排序授权", Settings.ACTION_USAGE_ACCESS_SETTINGS, "usage access 频率 统计 权限"),
        RawSettingSpec("unknown_src", "未知来源安装", "APK 侧载安装权限", Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "install unknown apk 安装 包"),
        RawSettingSpec("sync", "账户与同步", "系统账号与数据同步", Settings.ACTION_SYNC_SETTINGS, "account sync 账号 同步"),
        RawSettingSpec("home", "系统桌面与启动器", "切换默认桌面", Settings.ACTION_HOME_SETTINGS, "home launcher 桌面 启动器"),
        RawSettingSpec("assist", "语音与数字助手", "默认助手应用设置", Settings.ACTION_VOICE_INPUT_SETTINGS, "voice assist 小爱 助手"),
        RawSettingSpec("print", "打印服务", "无线打印机与后台打印", Settings.ACTION_PRINT_SETTINGS, "print 打印"),
        RawSettingSpec("sdcard", "外部存储卡", "SD 卡与 OTG 存储管理", Settings.ACTION_MEMORY_CARD_SETTINGS, "sd card otg u盘 存储卡"),
    )

    val systemSettings: List<SystemSettingItem> by lazy {
        rawSpecs.map { spec ->
            val py = PinyinMatcher.buildIndex("${spec.title} ${spec.subtitle}")
            SystemSettingItem(
                id = spec.id,
                title = spec.title,
                subtitle = spec.subtitle,
                intentAction = spec.intentAction,
                keywords = spec.keywords,
                fullPinyin = py.fullPinyin,
                initials = py.initials,
            )
        }
    }

    fun searchSystemSettings(query: String, limit: Int = 14): List<SystemSettingItem> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return systemSettings.take(limit)
        return systemSettings.mapNotNull { item ->
            val s = PinyinMatcher.score(trimmed, item.title, item.fullPinyin, item.initials, "${item.subtitle} ${item.keywords}")
            if (s > 0) item to s else null
        }.sortedByDescending { it.second }
            .map { it.first }
            .take(limit)
    }

    fun openUsageAccessSettings(context: Context): Boolean {
        val list = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val detail = Intent(list).setData(Uri.fromParts("package", context.packageName, null))
        // Some ROMs expose only the list, not the per-app screen.
        return runCatching { context.startActivity(detail) }.isSuccess ||
            runCatching { context.startActivity(list) }.isSuccess
    }

    fun openSystemSetting(context: Context, item: SystemSettingItem): Boolean {
        if (item.intentAction == Settings.ACTION_USAGE_ACCESS_SETTINGS) return openUsageAccessSettings(context)
        val intent = Intent(item.intentAction).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            when (action) {
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES -> data = Uri.fromParts("package", context.packageName, null)
                Settings.ACTION_APP_NOTIFICATION_SETTINGS -> putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        }
        return runCatching { context.startActivity(intent) }.isSuccess
    }

    fun localFileReadPermissions(): Array<String> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        val media = arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO, Manifest.permission.READ_MEDIA_AUDIO)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            media + Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
        } else media
    }

    fun hasLocalFilePermission(context: Context): Boolean = localFileReadPermissions().any {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes < 1024L) return "${bytes} B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
        val gb = mb / 1024.0
        return String.format(Locale.US, "%.2f GB", gb)
    }
}
