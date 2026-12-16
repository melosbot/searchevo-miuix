package com.searchevo.miuix.data

import kotlinx.serialization.Serializable

@Serializable
enum class SuggestionSourceOption(val label: String) {
    GOOGLE("Google"),
    BING("必应"),
    BAIDU("百度"),
    OFF("仅本地"),
}

@Serializable
enum class ItemDisplayMode(val label: String) {
    ICON_AND_TEXT("图标与文字"),
    ICON_ONLY("仅图标"),
    TEXT_ONLY("仅文字"),
}

@Serializable
data class SearchEngine(
    val id: String,
    val name: String,
    val urlTemplate: String,
    val shortLabel: String = name.take(2),
    val tag: String = EngineTags.standardTag(id),
    val enabled: Boolean = true,
    val customIconPath: String = "",
)

@Serializable
enum class ShortcutType {
    URI,
    SHELL,
}

@Serializable
data class AppShortcutItem(
    val id: String,
    val name: String,
    val category: String = "自定义",
    val packageName: String = "",
    val uri: String = "",
    val customIconPath: String = "",
    val type: ShortcutType = ShortcutType.URI,
    val shellCommand: String = "",
)

internal val AppShortcutItem.isShellShortcut: Boolean
    get() = type == ShortcutType.SHELL

internal val AppShortcutItem.isPublishedDynamicShortcut: Boolean
    get() = id.startsWith("sys_dyn_")

enum class ShortcutLaunchFailure {
    INVALID_URI,
    UNSUPPORTED_COMMAND,
    APP_NOT_INSTALLED,
    UNFREEZE_FAILED,
    TARGET_UNAVAILABLE,
    NO_ACTIVITY,
    PERMISSION_DENIED,
    START_FAILED,
    ROOT_UNAVAILABLE,
    SHELL_FAILED,
    SHELL_TIMEOUT,
}

sealed interface ShortcutLaunchResult {
    data class Launched(
        val unfrozenPackage: String? = null,
        val toastMessage: String? = null,
        val toastLong: Boolean = false,
    ) : ShortcutLaunchResult

    data class Failed(
        val reason: ShortcutLaunchFailure,
        val toastMessage: String? = null,
        val toastLong: Boolean = false,
    ) : ShortcutLaunchResult
}

internal val ShortcutLaunchResult.isLaunched: Boolean
    get() = this is ShortcutLaunchResult.Launched

@Serializable
enum class WheelSlotType {
    BUILTIN,
    APP,
    SHORTCUT,
    ENGINE,
}

@Serializable
data class WheelSlotItem(
    val id: String,
    val label: String,
    val type: WheelSlotType,
    val action: EdgeTriggerAction = EdgeTriggerAction.OVERLAY_SEARCH,
    val packageName: String = "",
    val uri: String = "",
    val customIconPath: String = "",
    val publishedShortcutId: String = "",
    val shortcutType: ShortcutType = ShortcutType.URI,
    val shellCommand: String = "",
    val children: List<WheelSlotItem> = emptyList(),
) {
    companion object {
        const val MAX_WHEEL_SLOTS = 8
        const val MAX_WHEEL_CHILDREN = 8
        const val MIN_CHILDREN_FOR_SUBMENU = 2
    }
}

internal val WheelSlotItem.isShellShortcut: Boolean
    get() = type == WheelSlotType.SHORTCUT && shortcutType == ShortcutType.SHELL

internal val WheelSlotItem.hasSubmenu: Boolean
    get() = children.size >= WheelSlotItem.MIN_CHILDREN_FOR_SUBMENU

internal fun WheelSlotItem.semanticKey(): String = when (type) {
    WheelSlotType.BUILTIN -> "builtin:${action.name}"
    WheelSlotType.APP -> "app:${packageName.trim().lowercase()}"
    WheelSlotType.ENGINE -> "engine:${uri.trim().lowercase()}"
    WheelSlotType.SHORTCUT -> when {
        isShellShortcut -> "shell:${shellCommand.trim()}"
        publishedShortcutId.isNotBlank() -> "dyn:${packageName.trim().lowercase()}:${publishedShortcutId.trim()}"
        else -> "shortcut:${packageName.trim().lowercase()}:${uri.trim()}"
    }
}

internal fun AppShortcutItem.toWheelSlot(): WheelSlotItem = WheelSlotItem(
    id = "",
    label = name.trim(),
    type = WheelSlotType.SHORTCUT,
    packageName = if (isShellShortcut) "" else packageName,
    uri = if (isPublishedDynamicShortcut || isShellShortcut) "" else uri,
    customIconPath = customIconPath,
    publishedShortcutId = if (isPublishedDynamicShortcut) id else "",
    shortcutType = type,
    shellCommand = if (isShellShortcut) shellCommand else "",
)

@Serializable
enum class EdgeTriggerMode(val label: String) {
    PIE_WHEEL("扇形轮盘"),
    DIRECT_SWIPE("直接手势"),
}

@Serializable
enum class ThemeModeOption {
    SYSTEM,
    LIGHT,
    DARK,
    MONET_SYSTEM,
}

@Serializable
enum class OverlayBackgroundBlurMode(val label: String) {
    FULL_SCREEN("全屏模糊"),
    PROGRESSIVE("渐进模糊"),
    NONE("不模糊"),
}

@Serializable
enum class OverlayBlurPreset(val label: String) {
    LIQUID_GLASS("液态玻璃"),
    COLORED_THICK("炫彩厚玻璃"),
    REGULAR("标准磨砂"),
    THIN("通透轻玻璃"),
    CRYSTAL("纯净晶透"),
}

@Serializable
enum class OverlayStrokeStyle(val label: String) {
    SMALL("细描边"),
    MIDDLE("中描边"),
    BIG("粗描边"),
    NONE("无描边"),
}

data class FloatingGlassStyle(
    val themeMode: ThemeModeOption = ThemeModeOption.SYSTEM,
    val enableGlassBlur: Boolean = true,
    val blurPreset: OverlayBlurPreset = OverlayBlurPreset.LIQUID_GLASS,
    val strokeStyle: OverlayStrokeStyle = OverlayStrokeStyle.SMALL,
    val bgBlurMode: OverlayBackgroundBlurMode = OverlayBackgroundBlurMode.PROGRESSIVE,
    val blurRadiusDp: Int = 40,
)

fun UserSettings.toFloatingGlassStyle(): FloatingGlassStyle = FloatingGlassStyle(
    themeMode = themeMode,
    enableGlassBlur = enableGlassBlur,
    blurPreset = overlayBlurPreset,
    strokeStyle = overlayStrokeStyle,
    bgBlurMode = overlayBgBlurMode,
    blurRadiusDp = overlayBlurRadiusDp,
)

@Serializable
enum class OcrModelProfileOption(
    val label: String,
    val detModelAssetPath: String,
    val recModelAssetPath: String,
    val recConfigAssetPath: String,
    val detThresh: Float,
    val detBoxThresh: Float,
    val detUnclipRatio: Float,
) {
    LITE(
        label = "PP-OCRv6 Tiny",
        detModelAssetPath = "models/lite/det/inference.onnx",
        recModelAssetPath = "models/lite/rec/inference.onnx",
        recConfigAssetPath = "models/lite/rec/inference.yml",
        detThresh = 0.2f,
        detBoxThresh = 0.4f,
        detUnclipRatio = 1.4f,
    ),
    STANDARD(
        label = "PP-OCRv6 Small",
        detModelAssetPath = "models/det/inference.onnx",
        recModelAssetPath = "models/rec/inference.onnx",
        recConfigAssetPath = "models/rec/inference.yml",
        detThresh = 0.3f,
        detBoxThresh = 0.6f,
        detUnclipRatio = 1.5f,
    ),
}

@Serializable
enum class OcrModeOption(
    val label: String,
    val detLimitSideLen: Int,
    val recMaxWidth: Int,
    val numThreads: Int,
    val recBatchSize: Int,
    val minBoxWidth: Int,
    val minBoxHeight: Int,
) {
    NORMAL("标准", 1600, 1344, 4, 4, 10, 8),
    FAST("极速", 1280, 1024, 6, 6, 10, 8),
    DOCUMENT("高精度", 1920, 1536, 4, 4, 0, 0),
}

@Serializable
enum class OcrEngineOption(val label: String, val shortLabel: String) {
    PADDLE_OFFLINE("PP-OCRv6 离线", "PP-OCRv6"),
    BAIDU_GENERAL("百度标准版", "百度标准"),
    BAIDU_ACCURATE("百度高精度", "百度高精度"),
    XUNFEI_ONLINE("讯飞在线", "讯飞在线"),
    COPY_EVO_PLUGIN("CopyEVO 插件", "CopyEVO"),
    ANDROID_SYSTEM("系统无障碍取词", "系统直取"),
}

@Serializable
data class OcrConfig(
    val engine: OcrEngineOption = OcrEngineOption.PADDLE_OFFLINE,
    val modelProfile: OcrModelProfileOption = OcrModelProfileOption.LITE,
    val mode: OcrModeOption = OcrModeOption.NORMAL,
    val baiduApiKey: String = "",
    val baiduSecretKey: String = "",
    val xunfeiAppId: String = "",
    val xunfeiApiKey: String = "",
)

@Serializable
enum class EdgeTriggerAction(val label: String) {
    OVERLAY_SEARCH("悬浮快搜"),
    SCREEN_OCR("截屏 OCR 识字"),
    SCREEN_CONTENT("屏幕取词分词"),
    QR_SCAN("专业扫码"),
    CLIPBOARD_TRANSLATE("剪贴板翻译"),
    MAIN_APP("打开主界面"),
    GLOBAL_HOME("返回桌面"),
    GLOBAL_RECENTS("最近任务"),
    FREEFORM_FOREGROUND("小窗前台"),
    FREEZE_FOREGROUND("冻结前台"),
    NONE("不触发"),
}

@Serializable
enum class SearchSectionType(val title: String, val desc: String) {
    APPS("应用", "已安装应用全拼/首字母搜索与常用宫格"),
    SHORTCUTS("应用捷径", "支付宝/微信/淘宝/自定义 URI 直达"),
    BROWSER("浏览器", "Chrome / Edge 书签与历史"),
    CONTACTS("联系人", "完整通讯录姓名/拼音/号码检索"),
    SMS("短信", "短信内容与验证码检索"),
    SETTINGS("系统设置", "Wi-Fi、蓝牙、电池、开发者选项等系统设置直达"),
    FILES("本机文件", "检索允许访问的本机媒体"),
}

@Serializable
data class EdgeConfig(
    val overlayEnabled: Boolean = false,
    val triggerMode: EdgeTriggerMode = EdgeTriggerMode.PIE_WHEEL,
    val leftEdgeEnabled: Boolean = true,
    val rightEdgeEnabled: Boolean = true,
    val cornerGestureEnabled: Boolean = true,
    val cornerHorizontalWidthDp: Int = 60,
    val cornerHorizontalHeightDp: Int = 10,
    val cornerVerticalWidthDp: Int = 10,
    val cornerVerticalHeightDp: Int = 60,
    val edgeWidthDp: Int = 22,
    /** Capped <= 196dp to stay within Android's 200dp per-edge systemGestureExclusionRects quota */
    val edgeHeightDp: Int = 168,
    val edgeVerticalBias: Float = 0.56f,
    /** Outer ring orbit radius (default 156dp gives clean clearance outside the 78dp Quick Search center zone) */
    val wheelRadiusDp: Int = 156,
    /** Generous center deadzone reserved for Quick Search release (default 78dp, adjustable 48..116dp) */
    val wheelCenterZoneDp: Int = 78,
    /** Diameter of each pie wheel orb (GestureEVO default 55dp, adjustable 42..68dp) */
    val wheelOrbSizeDp: Int = 54,
    /** Drag distance for the side wheel. Corner feedback starts with the first movement. */
    val wheelTriggerSlopDp: Int = 8,
    /** Enable soft compositor blur behind the pie wheel */
    val wheelBackgroundBlur: Boolean = true,
    /** Pure floating icons without circular glass backing (like GestureEVO transparentIconBackground) */
    val wheelTransparentOrbs: Boolean = false,
    /** Hide center deadzone orb so thumb isn't visually obstructed (release inside deadzone still opens Quick Search) */
    val wheelHideCenterHub: Boolean = true,
    /** Enable hold-to-expand level-2 submenu on wheel slots with >= 2 children */
    val wheelSubmenuEnabled: Boolean = true,
    /** Hold duration before expanding level-2 submenu (300..1200ms) */
    val wheelSubmenuHoldMs: Int = DEFAULT_SUBMENU_HOLD_MS,
    /** Default 0f = completely invisible on screen */
    val handleAlpha: Float = 0f,
    val previewVisible: Boolean = false,
    val hyperOsAntiConflict: Boolean = true,
    val hideInLandscape: Boolean = true,
    val allowTapTrigger: Boolean = false,
    val hapticFeedback: Boolean = true,
    val shortSwipeAction: EdgeTriggerAction = EdgeTriggerAction.OVERLAY_SEARCH,
    val longSwipeAction: EdgeTriggerAction = EdgeTriggerAction.SCREEN_CONTENT,
    val swipeUpAction: EdgeTriggerAction = EdgeTriggerAction.OVERLAY_SEARCH,
    val swipeDownAction: EdgeTriggerAction = EdgeTriggerAction.QR_SCAN,
    val cornerAction: EdgeTriggerAction = EdgeTriggerAction.OVERLAY_SEARCH,
) {
    fun normalizedCornerSize() = copy(
        cornerHorizontalWidthDp = cornerHorizontalWidthDp.coerceIn(CORNER_HORIZONTAL_WIDTH_DP),
        cornerHorizontalHeightDp = cornerHorizontalHeightDp.coerceIn(CORNER_HORIZONTAL_HEIGHT_DP),
        cornerVerticalWidthDp = cornerVerticalWidthDp.coerceIn(CORNER_VERTICAL_WIDTH_DP),
        cornerVerticalHeightDp = cornerVerticalHeightDp.coerceIn(CORNER_VERTICAL_HEIGHT_DP),
        wheelSubmenuHoldMs = wheelSubmenuHoldMs.coerceIn(SUBMENU_HOLD_MS_RANGE),
    )

    companion object {
        // Each arm must extend past the elbow, even at the opposite slider's maximum.
        val CORNER_HORIZONTAL_WIDTH_DP = 32..150
        val CORNER_HORIZONTAL_HEIGHT_DP = 4..40
        val CORNER_VERTICAL_WIDTH_DP = 3..30
        val CORNER_VERTICAL_HEIGHT_DP = 44..400
        val SUBMENU_HOLD_MS_RANGE = 300..1200
        const val DEFAULT_SUBMENU_HOLD_MS = 600
        const val SUBMENU_ARM_DISTANCE_DP = 22f
        const val SUBMENU_HOLD_PROGRESS_DELAY_MS = 120L
    }
}

@Serializable
data class UserSettings(
    val themeMode: ThemeModeOption = ThemeModeOption.SYSTEM,
    val enableGlassBlur: Boolean = true,
    val overlayFullScreenBlur: Boolean = true,
    val overlayBgBlurMode: OverlayBackgroundBlurMode = OverlayBackgroundBlurMode.PROGRESSIVE,
    val overlayBlurRadiusDp: Int = 40,
    val overlayBlurPreset: OverlayBlurPreset = OverlayBlurPreset.LIQUID_GLASS,
    val overlayStrokeStyle: OverlayStrokeStyle = OverlayStrokeStyle.SMALL,
    val engines: List<SearchEngine> = DefaultPresets.defaultEngines,
    val shortcuts: List<AppShortcutItem> = emptyList(),
    val deletedShortcutIds: Set<String> = emptySet(),
    val wheelSlots: List<WheelSlotItem> = DefaultPresets.defaultWheelSlots,
    val pinnedPackages: Set<String> = emptySet(),
    val pinnedAppOrder: List<String> = emptyList(),
    val pinnedEngineIds: List<String> = emptyList(),
    val pinnedShortcutIds: List<String> = emptyList(),
    val hiddenPackages: Set<String> = emptySet(),
    val usageCounts: Map<String, Int> = emptyMap(),
    val engineUsageCounts: Map<String, Int> = emptyMap(),
    val contactUsageCounts: Map<Long, Int> = emptyMap(),
    val shortcutUsageCounts: Map<String, Int> = emptyMap(),
    val searchHistory: List<String> = emptyList(),
    val sectionOrder: List<SearchSectionType> = SearchSectionType.entries,
    val disabledSections: Set<SearchSectionType> = emptySet(),
    val appGridColumns: Int = 5,
    val homeAppCount: Int = 15,
    val enableClipboardHint: Boolean = true,
    val useCustomTabs: Boolean = true,
    val enterOpensFirstResult: Boolean = false,
    val exitAfterCopy: Boolean = false,
    val preferXiaomiScanner: Boolean = true,
    val enableRootBrowserSync: Boolean = false,
    val lastBrowserSyncTime: Long = 0L,
    val suggestionSource: SuggestionSourceOption = SuggestionSourceOption.GOOGLE,
    val engineDisplayMode: ItemDisplayMode = ItemDisplayMode.ICON_AND_TEXT,
    val wheelDisplayMode: ItemDisplayMode = ItemDisplayMode.ICON_AND_TEXT,
    val enableContactsSearch: Boolean = true,
    val enableSmsSearch: Boolean = true,
    val enableCalculator: Boolean = true,
    val jiebaSingleCharMode: Boolean = false,
    val ocrConfig: OcrConfig = OcrConfig(),
    val edgeConfig: EdgeConfig = EdgeConfig(),
)

data class InstalledApp(
    val packageName: String,
    val label: String,
    val fullPinyin: String,
    val initials: String,
    val isPinned: Boolean = false,
    val pinOrder: Int = Int.MAX_VALUE,
    val isHidden: Boolean = false,
    val isFrozen: Boolean = false,
    val usageCount: Int = 0,
)

data class ContactItem(
    val id: Long,
    val name: String,
    val phone: String,
    val extraPhones: List<String> = emptyList(),
    val noteOrOrg: String = "",
    val fullPinyin: String,
    val initials: String,
    val usageCount: Int = 0,
)

data class SmsItem(
    val id: Long,
    val address: String,
    val body: String,
    val timestamp: Long,
    val otpCode: String? = null,
)

data class SystemSettingItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val intentAction: String,
    val keywords: String,
    val fullPinyin: String = "",
    val initials: String = "",
)

data class LocalFileItem(
    val id: Long,
    val name: String,
    val relativePath: String,
    val mimeType: String,
    val sizeBytes: Long,
    val dateModifiedSec: Long,
    val contentUri: String,
)

enum class SearchFilterTab(val title: String, val section: SearchSectionType? = null) {
    ALL("全部"),
    APPS("应用", SearchSectionType.APPS),
    SHORTCUTS("捷径", SearchSectionType.SHORTCUTS),
    BROWSER("网页", SearchSectionType.BROWSER),
    CONTACTS("联系人", SearchSectionType.CONTACTS),
    SMS("短信", SearchSectionType.SMS),
    SETTINGS("设置", SearchSectionType.SETTINGS),
    FILES("文件", SearchSectionType.FILES),
}

internal fun UserSettings.isSearchSectionEnabled(section: SearchSectionType): Boolean =
    section !in disabledSections && when (section) {
        SearchSectionType.CONTACTS -> enableContactsSearch
        SearchSectionType.SMS -> enableSmsSearch
        else -> true
    }

fun UserSettings.orderedEnabledSearchSections(): List<SearchSectionType> =
    sectionOrder.filter(::isSearchSectionEnabled)

fun UserSettings.orderedSearchFilterTabs(): List<SearchFilterTab> =
    listOf(SearchFilterTab.ALL) + orderedEnabledSearchSections().mapNotNull { sec ->
        SearchFilterTab.entries.firstOrNull { it.section == sec }
    }

private fun <T> sortByPinnedThenUsage(
    items: List<T>,
    pinnedIds: List<String>,
    usageCounts: Map<String, Int>,
    idOf: (T) -> String,
): List<T> {
    if (items.size <= 1) return items
    val pinIndex = HashMap<String, Int>(pinnedIds.size)
    pinnedIds.forEachIndexed { idx, id -> if (id !in pinIndex) pinIndex[id] = idx }
    val baseIndex = HashMap<String, Int>(items.size)
    items.forEachIndexed { idx, item -> baseIndex[idOf(item)] = idx }
    return items.sortedWith(
        compareByDescending<T> { idOf(it) in pinIndex }
            .thenBy { pinIndex[idOf(it)] ?: Int.MAX_VALUE }
            .thenByDescending { usageCounts[idOf(it)] ?: 0 }
            .thenBy { baseIndex[idOf(it)] ?: Int.MAX_VALUE }
    )
}

fun sortEnginesByPriority(
    engines: List<SearchEngine>,
    pinnedIds: List<String>,
    usageCounts: Map<String, Int>,
): List<SearchEngine> = sortByPinnedThenUsage(engines, pinnedIds, usageCounts) { it.id }

fun UserSettings.sortedEngines(): List<SearchEngine> =
    sortEnginesByPriority(engines, pinnedEngineIds, engineUsageCounts)

fun UserSettings.sortedEnabledEngines(): List<SearchEngine> =
    sortedEngines().filter { it.enabled }

fun sortShortcutsByPriority(
    shortcuts: List<AppShortcutItem>,
    pinnedIds: List<String>,
    usageCounts: Map<String, Int>,
): List<AppShortcutItem> = sortByPinnedThenUsage(shortcuts, pinnedIds, usageCounts) { it.id }

object DefaultPresets {
    val googleTranslateEngine = SearchEngine(
        id = "gtranslate",
        name = "Google 翻译",
        urlTemplate = "https://translate.google.com/?sl=auto&tl=zh-CN&text={query}&op=translate",
        shortLabel = "谷译",
    )

    val defaultEngines = listOf(
        SearchEngine("baidu", "百度", "https://www.baidu.com/s?wd={query}", "百度"),
        SearchEngine("bing", "必应", "https://www.bing.com/search?q={query}", "必应"),
        SearchEngine("google", "Google", "https://www.google.com/search?q={query}", "谷歌"),
        googleTranslateEngine,
        SearchEngine("translate", "必应翻译", "https://www.bing.com/translator?text={query}", "必译"),
        SearchEngine("zhihu", "知乎", "https://www.zhihu.com/search?type=content&q={query}", "知乎"),
        SearchEngine("bilibili", "B站", "https://search.bilibili.com/all?keyword={query}", "B站"),
        SearchEngine("xiaohongshu", "小红书", "https://www.xiaohongshu.com/search_result?keyword={query}", "红书"),
        SearchEngine("taobao", "淘宝", "https://s.taobao.com/search?q={query}", "淘宝"),
        SearchEngine("jd", "京东", "https://search.jd.com/Search?keyword={query}", "京东"),
        SearchEngine("github", "GitHub", "https://github.com/search?q={query}", "GH"),
        SearchEngine("douban", "豆瓣", "https://www.douban.com/search?q={query}", "豆瓣"),
    )

    val defaultWheelSlots = listOf(
        WheelSlotItem("wheel_search", "快搜", WheelSlotType.BUILTIN, EdgeTriggerAction.OVERLAY_SEARCH),
        WheelSlotItem("wheel_ocr", "截屏OCR", WheelSlotType.BUILTIN, EdgeTriggerAction.SCREEN_OCR),
        WheelSlotItem("wheel_scan", "扫码", WheelSlotType.BUILTIN, EdgeTriggerAction.QR_SCAN),
        WheelSlotItem("wheel_screen", "取词分词", WheelSlotType.BUILTIN, EdgeTriggerAction.SCREEN_CONTENT),
        WheelSlotItem(
            id = "wheel_alipay_scan",
            label = "支付宝扫",
            type = WheelSlotType.SHORTCUT,
            packageName = "com.eg.android.AlipayGphone",
            uri = "alipayqr://platformapi/startapp?saId=10000007",
        ),
        WheelSlotItem(
            id = "wheel_wechat_scan",
            label = "微信扫",
            type = WheelSlotType.SHORTCUT,
            packageName = "com.tencent.mm",
            uri = "#Intent;action=android.intent.action.MAIN;category=android.intent.category.LAUNCHER;package=com.tencent.mm;component=com.tencent.mm/.ui.LauncherUI;B.LauncherUI.From.Scaner.Shortcut=true;end",
        ),
    )

    val shortcutTemplates = listOf(
        AppShortcutItem("tpl_alipay_scan", "支付宝扫一扫", "支付宝", "com.eg.android.AlipayGphone", "alipayqr://platformapi/startapp?saId=10000007"),
        AppShortcutItem("tpl_alipay_pay", "支付宝付款码", "支付宝", "com.eg.android.AlipayGphone", "alipayss://platformapi/startapp?appId=20000056&source=shortcut#Intent;component=com.eg.android.AlipayGphone/.FastStartActivity;B.directly=true;B.fromDesktop=true;end"),
        AppShortcutItem("tpl_alipay_receive", "支付宝收款码", "支付宝", "com.eg.android.AlipayGphone", "alipayqr://platformapi/startapp?saId=20000123"),
        AppShortcutItem("tpl_alipay_transit", "支付宝乘车码", "支付宝", "com.eg.android.AlipayGphone", "alipayqr://platformapi/startapp?saId=200011235"),
        AppShortcutItem("tpl_alipay_bill", "支付宝账单", "支付宝", "com.eg.android.AlipayGphone", "alipays://platformapi/startapp?appId=20000003"),
        AppShortcutItem("tpl_alipay_forest", "蚂蚁森林", "支付宝", "com.eg.android.AlipayGphone", "alipays://platformapi/startapp?appId=60000002"),
        AppShortcutItem("tpl_alipay_cainiao", "菜鸟裹裹", "支付宝", "com.eg.android.AlipayGphone", "alipays://platformapi/startapp?saId=2021001141626787"),
        AppShortcutItem("tpl_wechat_scan", "微信扫一扫", "微信", "com.tencent.mm", "#Intent;action=android.intent.action.MAIN;category=android.intent.category.LAUNCHER;package=com.tencent.mm;component=com.tencent.mm/.ui.LauncherUI;B.LauncherUI.From.Scaner.Shortcut=true;end"),
        AppShortcutItem("tpl_wechat_pay", "微信付款码", "微信", "com.tencent.mm", "#Intent;action=com.tencent.mm.action.BIZSHORTCUT;launchFlags=0x4000000;S.LauncherUI.Shortcut.LaunchType=launch_type_offline_wallet;end"),
        AppShortcutItem("tpl_taobao_order", "淘宝订单", "购物", "com.taobao.taobao", "taobao://taobao.trade.order/orderlist.htm"),
        AppShortcutItem("tpl_jd_order", "京东订单", "购物", "com.jingdong.app.mall", "openapp.jdmobile://virtual?params={category:jump,des:orderlist}"),
        AppShortcutItem("tpl_amap", "高德地图", "出行", "com.autonavi.minimap", "androidamap://rootmap"),
        AppShortcutItem("tpl_bili_hot", "B站热门", "影音", "tv.danmaku.bili", "bilibili://pegasus/channel/v2?tab=hot"),
        AppShortcutItem("tpl_sys_wifi", "Wi-Fi 设置", "系统", "com.android.settings", "intent:#Intent;action=android.settings.WIFI_SETTINGS;end"),
        AppShortcutItem("tpl_sys_bt", "蓝牙设置", "系统", "com.android.settings", "intent:#Intent;action=android.settings.BLUETOOTH_SETTINGS;end"),
        AppShortcutItem("tpl_sys_apps", "应用管理", "系统", "com.android.settings", "intent:#Intent;action=android.settings.APPLICATION_SETTINGS;end"),
        AppShortcutItem("tpl_sys_battery", "电池与省电", "系统", "com.android.settings", "intent:#Intent;action=android.intent.action.POWER_USAGE_SUMMARY;end"),
        AppShortcutItem("tpl_clock_timer", "新建计时器", "系统", "com.android.deskclock", "intent:#Intent;action=android.intent.action.SET_TIMER;launchFlags=0x1000c000;end"),
        AppShortcutItem("tpl_clock_alarm", "新建闹钟", "系统", "com.android.deskclock", "intent:#Intent;action=android.intent.action.SET_ALARM;launchFlags=0x1000c000;end"),
    )
}
