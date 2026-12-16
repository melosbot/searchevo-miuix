package com.searchevo.miuix.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.searchevo.miuix.R
import com.searchevo.miuix.data.AppShortcutItem
import com.searchevo.miuix.data.AppUsageStatus
import com.searchevo.miuix.data.DefaultPresets
import com.searchevo.miuix.data.EngineTags
import com.searchevo.miuix.data.IconStorage
import com.searchevo.miuix.data.InstalledApp
import com.searchevo.miuix.data.PinyinMatcher
import com.searchevo.miuix.data.SearchEngine
import com.searchevo.miuix.data.ShortcutType
import com.searchevo.miuix.data.WheelSlotItem
import com.searchevo.miuix.data.WheelSlotType
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow
import top.yukonga.miuix.kmp.glass.GlassTabRow
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.FreezePanes
import top.yukonga.miuix.kmp.icon.symbol.SmallWindow
import top.yukonga.miuix.kmp.icon.symbol.Unlock
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun SheetGlassTabRow(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
) {
    if (backdrop != null) {
        GlassSegmentedTabRow(
            tabs = tabs,
            selectedIndex = selectedIndex,
            onSelect = onSelect,
            backdrop = backdrop,
            modifier = modifier,
        )
    } else {
        GlassTabRow(
            tabs = tabs,
            selectedIndex = selectedIndex,
            onSelect = onSelect,
            backdrop = null,
            surfaceAlpha = 0f,
            modifier = modifier,
        )
    }
}

@Composable
fun SheetSelectableRowCard(
    title: String,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(10.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MiuixTheme.textStyles.body2,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (trailing != null) {
                Spacer(Modifier.width(8.dp))
                trailing()
            }
        }
    }
    if (onClick != null) {
        GlassCard(modifier = modifier.fillMaxWidth(), onClick = onClick) { content() }
    } else {
        GlassCard(modifier = modifier.fillMaxWidth()) { content() }
    }
}

@Composable
fun EditorDialogActionRow(
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    confirmText: String = "保存",
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (onDelete != null) {
            GlassDialogButton(
                onClick = onDelete,
                role = GlassDialogButtonRole.Destructive,
                modifier = Modifier.weight(1f),
            ) {
                Text("删除", style = MiuixTheme.textStyles.button, color = MiuixTheme.colorScheme.onError)
            }
        }
        GlassDialogButton(
            onClick = onCancel,
            role = GlassDialogButtonRole.Normal,
            modifier = Modifier.weight(1f),
        ) {
            Text("取消", style = MiuixTheme.textStyles.button)
        }
        GlassDialogButton(
            onClick = onConfirm,
            role = GlassDialogButtonRole.Primary,
            modifier = Modifier.weight(1f),
        ) {
            Text(confirmText, style = MiuixTheme.textStyles.button, color = MiuixTheme.colorScheme.onPrimary)
        }
    }
}

@Composable
fun EditorIconPickerRow(
    packageName: String,
    fallbackLetter: String,
    customIconPath: String,
    onPickImage: () -> Unit,
    onFetchIcon: (() -> Unit)? = null,
    onClearIcon: () -> Unit,
    clearLabel: String = "清除",
    useShellDefaultIcon: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (useShellDefaultIcon && customIconPath.isBlank()) {
            ShellShortcutIconView(size = 34.dp)
        } else {
            AppIconView(
                packageName = packageName,
                fallbackLetter = fallbackLetter,
                customIconPath = customIconPath,
                size = 34.dp,
            )
        }
        TextButton(
            text = "换图标",
            onClick = onPickImage,
            insideMargin = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        )
        if (onFetchIcon != null) {
            TextButton(
                text = "获取高清",
                onClick = onFetchIcon,
                insideMargin = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            )
        }
        if (customIconPath.isNotBlank()) {
            TextButton(
                text = clearLabel,
                onClick = onClearIcon,
                insideMargin = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
fun DualFieldCredentialDialog(
    show: Boolean,
    backdrop: Backdrop?,
    title: String,
    summary: String,
    firstLabel: String,
    secondLabel: String,
    firstState: TextFieldState,
    secondState: TextFieldState,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
) {
    GlassDialog(
        show = show,
        onDismissRequest = onDismiss,
        backdrop = backdrop,
        title = title,
        summary = summary,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassTextField(
                state = firstState,
                label = firstLabel,
                useLabelAsPlaceholder = true,
                lineLimits = TextFieldLineLimits.SingleLine,
                modifier = Modifier.fillMaxWidth(),
            )
            GlassTextField(
                state = secondState,
                label = secondLabel,
                useLabelAsPlaceholder = true,
                lineLimits = TextFieldLineLimits.SingleLine,
                modifier = Modifier.fillMaxWidth(),
            )
            EditorDialogActionRow(
                onCancel = onDismiss,
                onConfirm = {
                    onSave(firstState.text.toString().trim(), secondState.text.toString().trim())
                },
            )
        }
    }
}

@Composable
fun EngineEditorDialog(
    show: Boolean,
    editingEngineId: String,
    engines: List<SearchEngine>,
    backdrop: Backdrop?,
    nameState: TextFieldState,
    urlState: TextFieldState,
    tagState: TextFieldState,
    iconPathDraft: String,
    onIconPathChange: (String) -> Unit,
    onPickIcon: () -> Unit,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit = {},
    onSave: (SearchEngine) -> Unit,
    onDelete: (String) -> Unit,
    onShowNotice: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    GlassDialog(
        show = show,
        onDismissRequest = onDismiss,
        onDismissFinished = onDismissFinished,
        backdrop = backdrop,
        title = if (editingEngineId.isBlank()) "添加搜索引擎" else "编辑搜索引擎",
        summary = "搜索词占位符使用 {query}",
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val engineNameText = nameState.text.toString()
            val engineUrlText = urlState.text.toString()
            val tag = EngineTags.normalize(tagState.text.toString())
            val tagError = when {
                tag.isEmpty() -> null
                !EngineTags.isValid(tag) -> "标签须为 1–12 个汉字、字母或数字"
                engines.any { it.id != editingEngineId && it.tag == tag } -> "标签 -$tag 已被使用"
                else -> null
            }
            if (editingEngineId.isEmpty()) {
                val presets = DefaultPresets.defaultEngines.filter { preset ->
                    preset.id in setOf("google", "gtranslate") && engines.none { it.tag == preset.tag }
                }
                if (presets.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        presets.forEach { preset ->
                            TextButton(
                                text = "${preset.name} · -${preset.tag}",
                                onClick = {
                                    nameState.setTextAndPlaceCursorAtEnd(preset.name)
                                    urlState.setTextAndPlaceCursorAtEnd(preset.urlTemplate)
                                    tagState.setTextAndPlaceCursorAtEnd(preset.tag)
                                },
                                insideMargin = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
            GlassTextField(
                state = nameState,
                label = "引擎名称（如：知乎、GitHub）",
                useLabelAsPlaceholder = true,
                lineLimits = TextFieldLineLimits.SingleLine,
                modifier = Modifier.fillMaxWidth(),
            )
            GlassTextField(
                state = urlState,
                label = "搜索 URL 模板（含 {query}）",
                useLabelAsPlaceholder = true,
                lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = 3),
                modifier = Modifier.fillMaxWidth(),
            )
            GlassTextField(
                state = tagState,
                label = "快捷标签（可选）",
                useLabelAsPlaceholder = true,
                lineLimits = TextFieldLineLimits.SingleLine,
                modifier = Modifier.fillMaxWidth(),
            )
            if (tagError != null) {
                Text(tagError, color = MiuixTheme.colorScheme.error, style = MiuixTheme.textStyles.footnote1)
            }
            EditorIconPickerRow(
                packageName = "",
                fallbackLetter = engineNameText.ifBlank { "搜" },
                customIconPath = iconPathDraft,
                onPickImage = onPickIcon,
                onFetchIcon = {
                    if (engineUrlText.isNotBlank()) {
                        scope.launch {
                            val fetched = IconStorage.fetchFaviconForUrl(
                                context,
                                engineUrlText,
                                engineNameText.ifBlank { "eng" },
                            )
                            if (fetched != null) {
                                onIconPathChange(fetched)
                                onShowNotice("已获取网站图标")
                            } else {
                                onShowNotice("未获取到图标，可手动上传")
                            }
                        }
                    }
                },
                onClearIcon = { onIconPathChange("") },
            )
            Spacer(Modifier.height(4.dp))
            EditorDialogActionRow(
                onCancel = onDismiss,
                onConfirm = {
                    if (engineNameText.isNotBlank() && engineUrlText.isNotBlank() && tagError == null) {
                        val existing = engines.firstOrNull { it.id == editingEngineId }
                        val name = engineNameText.trim()
                        onSave(
                            SearchEngine(
                                id = editingEngineId,
                                name = name,
                                urlTemplate = engineUrlText.trim(),
                                shortLabel = existing?.shortLabel ?: name.take(2),
                                tag = tag,
                                enabled = existing?.enabled ?: true,
                                customIconPath = iconPathDraft,
                            ),
                        )
                        onDismiss()
                    }
                },
                onDelete = if (editingEngineId.isNotBlank()) {
                    {
                        onDelete(editingEngineId)
                        onDismiss()
                    }
                } else {
                    null
                },
            )
        }
    }
}

@Composable
fun ShortcutEditorDialog(
    show: Boolean,
    editingShortcutId: String,
    backdrop: Backdrop?,
    shortcutType: ShortcutType,
    onShortcutTypeChange: (ShortcutType) -> Unit,
    nameState: TextFieldState,
    categoryState: TextFieldState,
    pkgState: TextFieldState,
    uriState: TextFieldState,
    shellCommandState: TextFieldState,
    iconPathDraft: String,
    onIconPathChange: (String) -> Unit,
    onPickIcon: () -> Unit,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
    onSave: (AppShortcutItem) -> Unit,
    onDelete: (String) -> Unit,
    onShowNotice: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isShell = shortcutType == ShortcutType.SHELL

    GlassDialog(
        show = show,
        onDismissRequest = onDismiss,
        onDismissFinished = onDismissFinished,
        backdrop = backdrop,
        title = if (editingShortcutId.isBlank()) "新增应用捷径" else "编辑应用捷径",
        summary = if (isShell) "通过 Root (su -c) 执行 Shell 命令，超时 10 秒" else "支持 URL Scheme 或 intent:#Intent;... 格式",
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val scNameText = nameState.text.toString()
            val scPkgText = pkgState.text.toString()
            val scUriText = uriState.text.toString()
            val scShellText = shellCommandState.text.toString()
            SheetGlassTabRow(
                tabs = listOf("URI / Intent", "Shell 命令"),
                selectedIndex = if (isShell) 1 else 0,
                onSelect = { onShortcutTypeChange(if (it == 1) ShortcutType.SHELL else ShortcutType.URI) },
                backdrop = backdrop,
                modifier = Modifier.fillMaxWidth(),
            )
            GlassTextField(
                state = nameState,
                label = if (isShell) "捷径名称（如：切换移动数据）" else "捷径名称（如：支付宝扫一扫）",
                useLabelAsPlaceholder = true,
                lineLimits = TextFieldLineLimits.SingleLine,
                modifier = Modifier.fillMaxWidth(),
            )
            GlassTextField(
                state = categoryState,
                label = if (isShell) "分组标签（如：Shell / 系统）" else "分组标签（如：支付宝 / 微信 / 购物）",
                useLabelAsPlaceholder = true,
                lineLimits = TextFieldLineLimits.SingleLine,
                modifier = Modifier.fillMaxWidth(),
            )
            if (!isShell) {
                GlassTextField(
                    state = pkgState,
                    label = "关联包名（可选，用于显示图标）",
                    useLabelAsPlaceholder = true,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    modifier = Modifier.fillMaxWidth(),
                )
                GlassTextField(
                    state = uriState,
                    label = "直达 URI / Intent",
                    useLabelAsPlaceholder = true,
                    lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = 3),
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                GlassTextField(
                    state = shellCommandState,
                    label = "Shell 命令（如：svc wifi disable）",
                    useLabelAsPlaceholder = true,
                    lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = 4),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = "内置指令：evo_toast \"文案\"（-l 长显示，空串静默）、evo_customtab \"https://...\"；或广播 ACTION_TOAST / ACTION_OPEN_CUSTOM_TAB",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
            EditorIconPickerRow(
                packageName = if (isShell) "" else scPkgText,
                fallbackLetter = scNameText.ifBlank { "捷" },
                customIconPath = iconPathDraft,
                onPickImage = onPickIcon,
                onFetchIcon = if (isShell) null else {
                    {
                        scope.launch {
                            val fetched = when {
                                scPkgText.isNotBlank() -> IconStorage.saveIconFromPackage(context, scPkgText.trim(), "app_${scPkgText.trim()}")
                                scUriText.startsWith("http", ignoreCase = true) -> IconStorage.fetchFaviconForUrl(context, scUriText, scNameText.ifBlank { "sc" })
                                else -> null
                            }
                            if (fetched != null) {
                                onIconPathChange(fetched)
                                onShowNotice("已获取图标")
                            } else {
                                onShowNotice("请填写包名/网址或手动上传")
                            }
                        }
                    }
                },
                onClearIcon = { onIconPathChange("") },
                clearLabel = "默认",
                useShellDefaultIcon = isShell,
            )
            Spacer(Modifier.height(4.dp))
            EditorDialogActionRow(
                onCancel = onDismiss,
                onConfirm = {
                    val name = scNameText.trim()
                    val cat = categoryState.text.toString().trim().ifBlank { if (isShell) "Shell" else "自定义" }
                    if (isShell) {
                        val cmd = scShellText.trim()
                        if (name.isEmpty() || cmd.isEmpty()) {
                            onShowNotice("请填写名称和 Shell 命令")
                            return@EditorDialogActionRow
                        }
                        onSave(
                            AppShortcutItem(
                                id = editingShortcutId,
                                name = name,
                                category = cat,
                                packageName = "",
                                uri = "",
                                customIconPath = iconPathDraft,
                                type = ShortcutType.SHELL,
                                shellCommand = cmd,
                            ),
                        )
                        onDismiss()
                    } else if (name.isNotBlank() && scUriText.isNotBlank()) {
                        onSave(
                            AppShortcutItem(
                                id = editingShortcutId,
                                name = name,
                                category = cat,
                                packageName = scPkgText.trim(),
                                uri = scUriText.trim(),
                                customIconPath = iconPathDraft,
                                type = ShortcutType.URI,
                                shellCommand = "",
                            ),
                        )
                        onDismiss()
                    } else {
                        onShowNotice("请填写名称和 URI")
                    }
                },
                onDelete = if (editingShortcutId.isNotBlank()) {
                    {
                        onDelete(editingShortcutId)
                        onDismiss()
                    }
                } else {
                    null
                },
            )
        }
    }
}

@Composable
fun AppQuickActionSheet(
    show: Boolean,
    app: InstalledApp?,
    appUsageStatus: AppUsageStatus,
    shortcuts: List<AppShortcutItem>,
    wheelSlotCount: Int,
    backdrop: Backdrop?,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onTogglePin: (InstalledApp) -> Unit,
    onToggleHide: (InstalledApp) -> Unit,
    onAddToWheel: (WheelSlotItem) -> Unit,
    onToggleFreeze: (InstalledApp) -> Unit,
    onLaunchFreeform: (InstalledApp) -> Unit,
    onOpenDetails: (InstalledApp) -> Unit,
    onShowNotice: (String) -> Unit,
) {
    GlassBottomSheet(
        show = show && app != null,
        onDismissRequest = onDismiss,
        onDismissFinished = onDismissFinished,
        backdrop = backdrop,
        progressiveBlur = false,
        title = app?.label ?: "应用操作",
    ) { _ ->
        if (app != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val appShortcuts = remember(shortcuts, app.packageName) {
                    shortcuts.filter { it.packageName == app.packageName }.take(6)
                }
                if (appShortcuts.isNotEmpty()) {
                    SmallTitle(
                        text = "快捷操作 (${appShortcuts.size})",
                        insideMargin = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                    )
                    appShortcuts.forEach { sc ->
                        SheetSelectableRowCard(
                            title = sc.name.substringAfter(" · ", sc.name),
                            onClick = {
                                onDismiss()
                                onLaunchShortcut(sc)
                            },
                            leading = {
                                AppIconView(
                                    packageName = sc.packageName,
                                    fallbackLetter = sc.name,
                                    customIconPath = sc.customIconPath,
                                    size = 28.dp,
                                )
                            },
                        )
                    }
                }
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "包名：${app.packageName}",
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                        Text(
                            text = stringResource(
                                if (appUsageStatus == AppUsageStatus.ACTIVE) R.string.app_usage_global else R.string.app_usage_local,
                                app.usageCount,
                            ),
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    GlassDialogButton(
                        onClick = {
                            onTogglePin(app)
                            onDismiss()
                        },
                        role = GlassDialogButtonRole.Primary,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = if (app.isPinned) "取消置顶" else "置顶为常用",
                            style = MiuixTheme.textStyles.button,
                            color = MiuixTheme.colorScheme.onPrimary,
                        )
                    }
                    GlassDialogButton(
                        onClick = {
                            onToggleHide(app)
                            onDismiss()
                        },
                        role = GlassDialogButtonRole.Normal,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("隐藏应用", style = MiuixTheme.textStyles.button)
                    }
                }
                GlassDialogButton(
                    onClick = {
                        if (wheelSlotCount >= 8) {
                            onShowNotice("轮盘最多 8 个扇区")
                        } else {
                            onAddToWheel(
                                WheelSlotItem(
                                    id = "",
                                    label = app.label.trim(),
                                    type = WheelSlotType.APP,
                                    packageName = app.packageName,
                                ),
                            )
                            onShowNotice("已加入轮盘：${app.label}")
                        }
                        onDismiss()
                    },
                    role = GlassDialogButtonRole.Normal,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("+ 加入扇形轮盘", style = MiuixTheme.textStyles.button)
                }
                GlassDialogButton(
                    onClick = {
                        onToggleFreeze(app)
                        onDismiss()
                    },
                    role = GlassDialogButtonRole.Normal,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        EvoSymbolIcon(
                            symbol = if (app.isFrozen) MiuixIcons.Symbol.Unlock else MiuixIcons.Symbol.FreezePanes,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurface,
                            size = EvoIcons.SizeRow,
                        )
                        Text(
                            text = if (app.isFrozen) "Root 解冻并打开" else "Root 冻结应用",
                            style = MiuixTheme.textStyles.button,
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    GlassDialogButton(
                        onClick = {
                            onLaunchFreeform(app)
                            onDismiss()
                        },
                        role = GlassDialogButtonRole.Normal,
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            EvoSymbolIcon(
                                symbol = MiuixIcons.Symbol.SmallWindow,
                                contentDescription = null,
                                tint = MiuixTheme.colorScheme.onSurface,
                                size = EvoIcons.SizeRow,
                            )
                            Text("小窗打开", style = MiuixTheme.textStyles.button)
                        }
                    }
                    GlassDialogButton(
                        onClick = {
                            onOpenDetails(app)
                            onDismiss()
                        },
                        role = GlassDialogButtonRole.Normal,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("应用详情", style = MiuixTheme.textStyles.button)
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
fun AppManagerSheet(
    show: Boolean,
    allApps: List<InstalledApp>,
    backdrop: Backdrop?,
    onDismiss: () -> Unit,
    onTogglePinApp: (String) -> Unit,
    onToggleHideApp: (String) -> Unit,
    onCommitPinnedAppsOrder: (List<String>) -> Unit,
) {
    val queryState = rememberTextFieldState()
    var isMounted by remember { mutableStateOf(false) }
    var isReorderingPinned by remember { mutableStateOf(false) }
    LaunchedEffect(show) {
        if (show) isMounted = true
    }

    GlassBottomSheet(
        show = show,
        onDismissRequest = onDismiss,
        onDismissFinished = {
            if (!show) {
                isMounted = false
                isReorderingPinned = false
                queryState.setTextAndPlaceCursorAtEnd("")
            }
        },
        backdrop = backdrop,
        progressiveBlur = false,
        title = "置顶与隐藏应用",
    ) { _ ->
        if (!isMounted) return@GlassBottomSheet
        val pinnedApps = remember(allApps) {
            allApps.filter { it.isPinned }.sortedBy { it.pinOrder }
        }
        LaunchedEffect(pinnedApps.size) {
            if (pinnedApps.size <= 1) isReorderingPinned = false
        }
        val query = queryState.text.toString()
        val filtered = remember(allApps, query) {
            val q = query.trim()
            if (q.isEmpty()) allApps
            else allApps.filter {
                PinyinMatcher.score(q, it.label, it.fullPinyin, it.initials, it.packageName) > 0
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            GlassTextField(
                state = queryState,
                label = "搜索应用（拼音/名称/包名）",
                useLabelAsPlaceholder = true,
                lineLimits = TextFieldLineLimits.SingleLine,
                modifier = Modifier.fillMaxWidth(),
            )

            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                if (pinnedApps.isNotEmpty() && query.isBlank()) {
                    item(key = "mgr_pinned_title") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            SmallTitle(
                                text = "已置顶常用 (${pinnedApps.size})",
                                insideMargin = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                            )
                            if (pinnedApps.size > 1) {
                                ReorderModeTogglePill(
                                    isReordering = isReorderingPinned,
                                    onToggle = { isReorderingPinned = !isReorderingPinned },
                                )
                            }
                        }
                    }
                    item(key = "mgr_pinned_reorder") {
                        SmoothReorderColumn(
                            items = pinnedApps,
                            itemKey = { it.packageName },
                            reorderEnabled = isReorderingPinned,
                            onReorderCommit = { reordered ->
                                onCommitPinnedAppsOrder(reordered.map { it.packageName })
                            },
                            itemSpacing = 8.dp,
                            highlightDraggingBg = false,
                            modifier = Modifier.fillMaxWidth(),
                        ) { app, _, dragHandle ->
                            SheetSelectableRowCard(
                                title = app.label,
                                subtitle = app.packageName,
                                leading = { AppIconView(app.packageName, app.label, size = 34.dp) },
                                trailing = {
                                    if (isReorderingPinned) {
                                        dragHandle()
                                    } else {
                                        TextButton(
                                            text = "取消置顶",
                                            onClick = { onTogglePinApp(app.packageName) },
                                            insideMargin = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                },
                            )
                        }
                    }
                }

                item(key = "mgr_all_title") {
                    SmallTitle(
                        text = "全部应用 (${filtered.size})",
                        insideMargin = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                    )
                }

                items(filtered, key = { "all_${it.packageName}" }) { app ->
                    SheetSelectableRowCard(
                        title = app.label,
                        subtitle = when {
                            app.isHidden -> "已隐藏"
                            app.isPinned -> "已置顶"
                            else -> app.packageName
                        },
                        leading = { AppIconView(app.packageName, app.label, size = 34.dp) },
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(
                                    text = if (app.isPinned) "已置顶" else "置顶",
                                    onClick = { onTogglePinApp(app.packageName) },
                                    colors = if (app.isPinned) ButtonDefaults.textButtonColorsPrimary() else ButtonDefaults.textButtonColors(),
                                    insideMargin = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                TextButton(
                                    text = if (app.isHidden) "显示" else "隐藏",
                                    onClick = { onToggleHideApp(app.packageName) },
                                    insideMargin = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        },
                    )
                }
            }
        }
    }
}
