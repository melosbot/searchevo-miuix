package com.searchevo.miuix.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.searchevo.miuix.data.AppShortcutItem
import com.searchevo.miuix.data.DefaultPresets
import com.searchevo.miuix.data.EdgeTriggerAction
import com.searchevo.miuix.data.IconStorage
import com.searchevo.miuix.data.InstalledApp
import com.searchevo.miuix.data.PinyinMatcher
import com.searchevo.miuix.data.SearchEngine
import com.searchevo.miuix.data.ShortcutType
import com.searchevo.miuix.data.WheelSlotItem
import com.searchevo.miuix.data.WheelSlotType
import com.searchevo.miuix.data.isShellShortcut
import com.searchevo.miuix.data.toWheelSlot
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.anim.folmeSpring
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassMotion
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.util.UUID

/**
 * 4-mode visual Shortcut Creator Sheet (App Picker / Curated Templates / Web Bookmark / Custom URI).
 * Always kept composed per MIUIX GlassBottomSheet lifecycle rules.
 */
@Composable
fun ShortcutCreatorSheet(
    show: Boolean,
    backdrop: Backdrop?,
    allApps: List<InstalledApp>,
    existingShortcuts: List<AppShortcutItem>,
    onDismiss: () -> Unit,
    onAddShortcut: (AppShortcutItem) -> Unit,
    onTestShortcut: (AppShortcutItem) -> Unit,
    onShowNotice: (String) -> Unit = {},
) {
    val context = LocalContext.current
    var modeTab by remember { mutableIntStateOf(0) }
    val appQueryState = rememberTextFieldState()

    val webNameState = rememberTextFieldState()
    val webUrlState = rememberTextFieldState("https://")

    val customNameState = rememberTextFieldState()
    val customCatState = rememberTextFieldState("自定义")
    val customPkgState = rememberTextFieldState()
    val customUriState = rememberTextFieldState()
    val customShellState = rememberTextFieldState()
    var customShortcutType by remember { mutableStateOf(ShortcutType.URI) }

    var isMounted by remember { mutableStateOf(false) }
    LaunchedEffect(show) {
        if (show) isMounted = true
    }

    val tabs = remember { listOf("选应用", "热门模板", "网页书签", "高级/命令") }

    GlassBottomSheet(
        show = show,
        onDismissRequest = onDismiss,
        onDismissFinished = {
            if (!show) {
                isMounted = false
                appQueryState.setTextAndPlaceCursorAtEnd("")
            }
        },
        backdrop = backdrop,
        progressiveBlur = false,
        title = "自定义创建捷径",
    ) { _ ->
        if (!isMounted) return@GlassBottomSheet
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SheetGlassTabRow(
                tabs = tabs,
                selectedIndex = modeTab,
                onSelect = { modeTab = it },
                backdrop = backdrop,
                modifier = Modifier.fillMaxWidth(),
            )

            AnimatedContent(
                targetState = modeTab,
                transitionSpec = {
                    val forward = targetState >= initialState
                    val slideSpec = folmeSpring<IntOffset>(damping = 0.92f, response = 0.31f)
                    (slideInHorizontally(animationSpec = slideSpec) { if (forward) it / 10 else -it / 10 } + fadeIn(GlassMotion.fadeIn())) togetherWith
                        (slideOutHorizontally(animationSpec = slideSpec) { if (forward) -it / 10 else it / 10 } + fadeOut(GlassMotion.fadeOut()))
                },
                label = "creatorTab",
            ) { currentMode ->
                when (currentMode) {
                // Tab 0: Pick any installed app -> 1-tap shortcut!
                0 -> {
                    GlassTextField(
                        state = appQueryState,
                        label = "搜索手机应用（拼音/名称）…",
                        useLabelAsPlaceholder = true,
                        lineLimits = TextFieldLineLimits.SingleLine,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    val appQuery = appQueryState.text.toString()
                    val filtered = remember(allApps, appQuery) {
                        val q = appQuery.trim()
                        if (q.isEmpty()) allApps
                        else allApps.filter {
                            PinyinMatcher.score(q, it.label, it.fullPinyin, it.initials, it.packageName) > 0
                        }
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 16.dp),
                    ) {
                        items(filtered, key = { "pick_${it.packageName}" }) { app ->
                            SheetSelectableRowCard(
                                title = app.label,
                                subtitle = app.packageName,
                                onClick = {
                                    val launchIntent = context.packageManager.getLaunchIntentForPackage(app.packageName)
                                    val uri = launchIntent?.toUri(android.content.Intent.URI_INTENT_SCHEME)
                                        ?: "intent:#Intent;action=android.intent.action.MAIN;category=android.intent.category.LAUNCHER;package=${app.packageName};end"
                                    onAddShortcut(
                                        AppShortcutItem(
                                            id = "app_${app.packageName}_${UUID.randomUUID().toString().take(6)}",
                                            name = app.label,
                                            category = "应用直达",
                                            packageName = app.packageName,
                                            uri = uri,
                                        ),
                                    )
                                    onShowNotice("已添加「${app.label}」到捷径")
                                },
                                leading = { AppIconView(app.packageName, app.label, size = 36.dp) },
                                trailing = {
                                    Text(
                                        text = "+ 添加",
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = MiuixTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                },
                            )
                        }
                    }
                }

                // Tab 1: Curated 1-tap domestic & system shortcut templates
                1 -> {
                    val existingUris = remember(existingShortcuts) { existingShortcuts.map { it.uri }.toSet() }
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 16.dp),
                    ) {
                        items(DefaultPresets.shortcutTemplates, key = { it.id }) { tpl ->
                            val added = tpl.uri in existingUris
                            SheetSelectableRowCard(
                                title = tpl.name,
                                subtitle = tpl.category,
                                onClick = {
                                    onAddShortcut(tpl.copy(id = "tpl_${UUID.randomUUID().toString().take(8)}"))
                                    onShowNotice("已添加「${tpl.name}」")
                                },
                                leading = { AppIconView(tpl.packageName, tpl.name, size = 36.dp) },
                                trailing = {
                                    Text(
                                        text = if (added) "已添加" else "+ 添加",
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = MiuixTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                },
                            )
                        }
                    }
                }

                // Tab 2: Quick Web Bookmark Shortcut
                2 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassTextField(
                            state = webNameState,
                            label = "书签名称（如：GitHub、知乎热榜）",
                            useLabelAsPlaceholder = true,
                            lineLimits = TextFieldLineLimits.SingleLine,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        GlassTextField(
                            state = webUrlState,
                            label = "网址（自动补全 https://）",
                            useLabelAsPlaceholder = true,
                            lineLimits = TextFieldLineLimits.SingleLine,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        GlassDialogButton(
                            onClick = {
                                val name = webNameState.text.toString().trim()
                                val raw = webUrlState.text.toString().trim()
                                if (name.isEmpty() || raw.length < 4) {
                                    onShowNotice("请填写名称和有效网址")
                                    return@GlassDialogButton
                                }
                                val normalized = if (raw.startsWith("http://", true) || raw.startsWith("https://", true)) raw else "https://$raw"
                                onAddShortcut(
                                    AppShortcutItem(
                                        id = "",
                                        name = name,
                                        category = "网页书签",
                                        packageName = "",
                                        uri = normalized,
                                    ),
                                )
                                webNameState.setTextAndPlaceCursorAtEnd("")
                                webUrlState.setTextAndPlaceCursorAtEnd("https://")
                                onShowNotice("已添加网页捷径「$name」")
                                onDismiss()
                            },
                            role = GlassDialogButtonRole.Primary,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("添加网页捷径", style = MiuixTheme.textStyles.button, color = MiuixTheme.colorScheme.onPrimary)
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                }

                // Tab 3: Advanced Custom Scheme / Intent URI or Root Shell Command with 1-tap Test Launch
                else -> {
                    val isShell = customShortcutType == ShortcutType.SHELL
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SheetGlassTabRow(
                            tabs = listOf("URI / Intent", "Shell 命令"),
                            selectedIndex = if (isShell) 1 else 0,
                            onSelect = { idx ->
                                val nextType = if (idx == 1) ShortcutType.SHELL else ShortcutType.URI
                                customShortcutType = nextType
                                val cat = customCatState.text.toString().trim()
                                if (nextType == ShortcutType.SHELL && (cat.isEmpty() || cat == "自定义")) {
                                    customCatState.setTextAndPlaceCursorAtEnd("Shell")
                                } else if (nextType == ShortcutType.URI && cat == "Shell") {
                                    customCatState.setTextAndPlaceCursorAtEnd("自定义")
                                }
                            },
                            backdrop = backdrop,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        GlassTextField(
                            state = customNameState,
                            label = if (isShell) "捷径名称（如：开关飞行模式）" else "捷径名称",
                            useLabelAsPlaceholder = true,
                            lineLimits = TextFieldLineLimits.SingleLine,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        GlassTextField(
                            state = customCatState,
                            label = if (isShell) "分组标签（如：Shell / 系统）" else "分组标签（如：支付宝 / 微信 / 自定义）",
                            useLabelAsPlaceholder = true,
                            lineLimits = TextFieldLineLimits.SingleLine,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (!isShell) {
                            GlassTextField(
                                state = customPkgState,
                                label = "图标关联包名（可选）",
                                useLabelAsPlaceholder = true,
                                lineLimits = TextFieldLineLimits.SingleLine,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            GlassTextField(
                                state = customUriState,
                                label = "Scheme 或 intent:#Intent;... 链接",
                                useLabelAsPlaceholder = true,
                                lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = 3),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            GlassTextField(
                                state = customShellState,
                                label = "Root Shell 命令（通过 su -c 执行，10 秒超时）",
                                useLabelAsPlaceholder = true,
                                lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = 4),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            GlassDialogButton(
                                onClick = {
                                    val cName = customNameState.text.toString().trim()
                                    val cCat = customCatState.text.toString().trim()
                                    if (isShell) {
                                        val cCmd = customShellState.text.toString().trim()
                                        if (cCmd.isEmpty()) {
                                            onShowNotice("请先输入 Shell 命令")
                                        } else {
                                            onTestShortcut(
                                                AppShortcutItem(
                                                    id = "test_shell",
                                                    name = cName.ifBlank { "测试命令" },
                                                    category = cCat.ifBlank { "Shell" },
                                                    type = ShortcutType.SHELL,
                                                    shellCommand = cCmd,
                                                ),
                                            )
                                        }
                                    } else {
                                        val cUri = customUriState.text.toString().trim()
                                        val cPkg = customPkgState.text.toString().trim()
                                        if (cUri.isEmpty()) {
                                            onShowNotice("请先输入 URI")
                                        } else {
                                            onTestShortcut(
                                                AppShortcutItem("test", cName.ifBlank { "测试" }, cCat.ifBlank { "自定义" }, cPkg, cUri),
                                            )
                                        }
                                    }
                                },
                                role = GlassDialogButtonRole.Normal,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("测试启动", style = MiuixTheme.textStyles.button)
                            }
                            GlassDialogButton(
                                onClick = {
                                    val cName = customNameState.text.toString().trim()
                                    val cCat = customCatState.text.toString().trim()
                                    if (isShell) {
                                        val cCmd = customShellState.text.toString().trim()
                                        if (cName.isEmpty() || cCmd.isEmpty()) {
                                            onShowNotice("请填写名称和 Shell 命令")
                                            return@GlassDialogButton
                                        }
                                        onAddShortcut(
                                            AppShortcutItem(
                                                id = "",
                                                name = cName,
                                                category = cCat.ifBlank { "Shell" },
                                                type = ShortcutType.SHELL,
                                                shellCommand = cCmd,
                                            ),
                                        )
                                        customNameState.setTextAndPlaceCursorAtEnd("")
                                        customShellState.setTextAndPlaceCursorAtEnd("")
                                        onShowNotice("Shell 捷径已保存")
                                        onDismiss()
                                    } else {
                                        val cUri = customUriState.text.toString().trim()
                                        val cPkg = customPkgState.text.toString().trim()
                                        if (cName.isEmpty() || cUri.isEmpty()) {
                                            onShowNotice("请填写名称和 URI")
                                            return@GlassDialogButton
                                        }
                                        onAddShortcut(
                                            AppShortcutItem(
                                                id = "",
                                                name = cName,
                                                category = cCat.ifBlank { "自定义" },
                                                packageName = cPkg,
                                                uri = cUri,
                                            ),
                                        )
                                        customNameState.setTextAndPlaceCursorAtEnd("")
                                        customUriState.setTextAndPlaceCursorAtEnd("")
                                        onShowNotice("自定义捷径已保存")
                                        onDismiss()
                                    }
                                },
                                role = GlassDialogButtonRole.Primary,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("保存捷径", style = MiuixTheme.textStyles.button, color = MiuixTheme.colorScheme.onPrimary)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                }
            }
            }
        }
    }
}

/**
 * Visual Radial Pie Wheel Slot Editor Sheet (reorder, remove, or 1-tap add Builtin / App / Shortcut slots).
 */
@Composable
fun WheelEditorSheet(
    show: Boolean,
    backdrop: Backdrop?,
    slots: List<WheelSlotItem>,
    engines: List<SearchEngine>,
    allApps: List<InstalledApp>,
    shortcuts: List<AppShortcutItem>,
    onDismiss: () -> Unit,
    onAddSlot: (WheelSlotItem) -> Unit,
    onRemoveSlot: (String) -> Unit,
    onCommitSlotsOrder: (List<WheelSlotItem>) -> Unit,
    onUpdateSlotIcon: (String, String) -> Unit,
    onResetDefault: () -> Unit,
    onShowNotice: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var addTab by remember { mutableIntStateOf(0) }
    val appFilterState = rememberTextFieldState()
    var pickingSlotId by remember { mutableStateOf<String?>(null) }
    var isReorderingSlots by remember { mutableStateOf(false) }

    var isMounted by remember { mutableStateOf(false) }
    LaunchedEffect(show) {
        if (show) isMounted = true
    }
    LaunchedEffect(slots.size) {
        if (slots.size <= 1) isReorderingSlots = false
    }

    val iconPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val slotId = pickingSlotId
        if (uri != null && slotId != null) {
            scope.launch {
                val path = IconStorage.saveIconFromUri(context, uri, "wheel_$slotId")
                if (path != null) {
                    onUpdateSlotIcon(slotId, path)
                    onShowNotice("轮盘自定义图标已更新")
                }
            }
        }
    }

    GlassBottomSheet(
        show = show,
        onDismissRequest = onDismiss,
        onDismissFinished = {
            if (!show) {
                isMounted = false
                isReorderingSlots = false
                appFilterState.setTextAndPlaceCursorAtEnd("")
            }
        },
        backdrop = backdrop,
        progressiveBlur = false,
        title = "自定义扇形轮盘 (${slots.size}/8)",
    ) { _ ->
        if (!isMounted) return@GlassBottomSheet
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 600.dp)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "侧边按住滑动即弹出扇形轮盘，松手直达目标",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Text(
                    text = "恢复默认",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.primary,
                    modifier = Modifier
                        .squircleClip(8.dp)
                        .clickable {
                            onResetDefault()
                            onShowNotice("已恢复默认轮盘扇区")
                        }
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(7.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                item(key = "wheel_current_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        SmallTitle(
                            text = "当前轮盘扇区",
                            insideMargin = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                        )
                        if (slots.size > 1) {
                            ReorderModeTogglePill(
                                isReordering = isReorderingSlots,
                                onToggle = { isReorderingSlots = !isReorderingSlots },
                            )
                        }
                    }
                }

                item(key = "wheel_current_slots") {
                    SmoothReorderColumn(
                        items = slots,
                        itemKey = { it.id },
                        reorderEnabled = isReorderingSlots,
                        onReorderCommit = onCommitSlotsOrder,
                        itemSpacing = 7.dp,
                        highlightDraggingBg = false,
                        modifier = Modifier.fillMaxWidth(),
                    ) { slot, _, dragHandle ->
                        SheetSelectableRowCard(
                            title = slot.label,
                            subtitle = when (slot.type) {
                                WheelSlotType.BUILTIN -> slot.action.label
                                WheelSlotType.APP -> "应用"
                                WheelSlotType.SHORTCUT -> if (slot.isShellShortcut) "Shell 命令" else "捷径"
                                WheelSlotType.ENGINE -> "搜索引擎（搜剪贴板）"
                            },
                            leading = {
                                WheelSlotIconView(slot = slot, size = 34.dp)
                            },
                            trailing = {
                                if (isReorderingSlots) {
                                    dragHandle()
                                } else {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "换图标",
                                            style = MiuixTheme.textStyles.footnote2,
                                            color = MiuixTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .squircleClip(8.dp)
                                                .clickable {
                                                    pickingSlotId = slot.id
                                                    iconPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                                }
                                                .padding(horizontal = 6.dp, vertical = 4.dp),
                                        )
                                        IconButton(onClick = { onRemoveSlot(slot.id) }) {
                                            EvoSymbolIcon(
                                                symbol = MiuixIcons.Symbol.Delete,
                                                contentDescription = "移除",
                                                tint = MiuixTheme.colorScheme.error,
                                                size = EvoIcons.SizeRow,
                                            )
                                        }
                                    }
                                }
                            },
                        )
                    }
                }

                item(key = "wheel_add_header") {
                    SmallTitle(
                        text = if (slots.size >= 8) "轮盘已满（最多 8 个，可先删除）" else "点击添加到轮盘",
                        insideMargin = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                    )
                }

                if (slots.size < 8) {
                    item(key = "wheel_add_tabs") {
                        SheetGlassTabRow(
                            tabs = listOf("内置功能", "搜索引擎", "应用", "捷径"),
                            selectedIndex = addTab,
                            onSelect = { addTab = it },
                            backdrop = backdrop,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    item(key = "wheel_add_content") {
                        AnimatedContent(
                            targetState = addTab,
                            transitionSpec = {
                                val forward = targetState >= initialState
                                val slideSpec = folmeSpring<IntOffset>(damping = 0.92f, response = 0.31f)
                                (slideInHorizontally(animationSpec = slideSpec) { if (forward) it / 10 else -it / 10 } + fadeIn(GlassMotion.fadeIn())) togetherWith
                                    (slideOutHorizontally(animationSpec = slideSpec) { if (forward) -it / 10 else it / 10 } + fadeOut(GlassMotion.fadeOut()))
                            },
                            label = "wheelAddTab",
                        ) { tab ->
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                when (tab) {
                                    0 -> {
                                        val builtins = EdgeTriggerAction.entries.filter { it != EdgeTriggerAction.NONE }
                                        builtins.forEach { action ->
                                            SheetSelectableRowCard(
                                                title = action.label,
                                                onClick = {
                                                    onAddSlot(
                                                        WheelSlotItem(
                                                            id = "",
                                                            label = action.label.trim(),
                                                            type = WheelSlotType.BUILTIN,
                                                            action = action,
                                                        ),
                                                    )
                                                    onShowNotice("已加入轮盘：${action.label}")
                                                },
                                                leading = { BuiltinActionIconView(action = action, size = 32.dp) },
                                                trailing = {
                                                    EvoSymbolIcon(
                                                        symbol = MiuixIcons.Symbol.Add,
                                                        contentDescription = "加入轮盘",
                                                        tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                                        size = EvoIcons.SizeRow,
                                                    )
                                                },
                                            )
                                        }
                                    }

                                    1 -> {
                                        engines.forEach { eng ->
                                            SheetSelectableRowCard(
                                                title = eng.name,
                                                onClick = {
                                                    val tpl = eng.urlTemplate.trim()
                                                    val isAppEngine = tpl.startsWith("app://", ignoreCase = true)
                                                    onAddSlot(
                                                        WheelSlotItem(
                                                            id = "",
                                                            label = eng.name.trim(),
                                                            type = if (isAppEngine) WheelSlotType.APP else WheelSlotType.ENGINE,
                                                            packageName = if (isAppEngine) tpl.removePrefix("app://").trim() else "",
                                                            uri = if (isAppEngine) "" else tpl,
                                                            customIconPath = eng.customIconPath,
                                                        ),
                                                    )
                                                    onShowNotice("已加入轮盘：${eng.name}（自动搜索剪贴板）")
                                                },
                                                leading = {
                                                    AppIconView(
                                                        packageName = "",
                                                        fallbackLetter = eng.shortLabel.ifBlank { eng.name },
                                                        customIconPath = eng.customIconPath,
                                                        size = 34.dp,
                                                    )
                                                },
                                                trailing = {
                                                    EvoSymbolIcon(
                                                        symbol = MiuixIcons.Symbol.Add,
                                                        contentDescription = "加入轮盘",
                                                        tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                                        size = EvoIcons.SizeRow,
                                                    )
                                                },
                                            )
                                        }
                                    }

                                    2 -> {
                                        GlassTextField(
                                            state = appFilterState,
                                            label = "搜索应用加入轮盘…",
                                            useLabelAsPlaceholder = true,
                                            lineLimits = TextFieldLineLimits.SingleLine,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        val appFilter = appFilterState.text.toString()
                                        val matched = allApps.filter {
                                            val q = appFilter.trim()
                                            q.isEmpty() || PinyinMatcher.score(q, it.label, it.fullPinyin, it.initials, it.packageName) > 0
                                        }.take(40)
                                        matched.forEach { app ->
                                            SheetSelectableRowCard(
                                                title = app.label,
                                                onClick = {
                                                    onAddSlot(
                                                        WheelSlotItem(
                                                            id = "",
                                                            label = app.label.trim(),
                                                            type = WheelSlotType.APP,
                                                            packageName = app.packageName,
                                                        ),
                                                    )
                                                    onShowNotice("已加入轮盘：${app.label}")
                                                },
                                                leading = { AppIconView(app.packageName, app.label, size = 34.dp) },
                                                trailing = {
                                                    EvoSymbolIcon(
                                                        symbol = MiuixIcons.Symbol.Add,
                                                        contentDescription = "加入轮盘",
                                                        tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                                        size = EvoIcons.SizeRow,
                                                    )
                                                },
                                            )
                                        }
                                    }

                                    else -> {
                                        shortcuts.forEach { sc ->
                                            SheetSelectableRowCard(
                                                title = sc.name,
                                                subtitle = if (sc.isShellShortcut) "${sc.category} · Shell 命令" else sc.category,
                                                onClick = {
                                                    onAddSlot(sc.toWheelSlot())
                                                    onShowNotice("已加入轮盘：${sc.name}")
                                                },
                                                leading = {
                                                    ShortcutIconView(
                                                        shortcut = sc,
                                                        size = 34.dp,
                                                    )
                                                },
                                                trailing = {
                                                    EvoSymbolIcon(
                                                        symbol = MiuixIcons.Symbol.Add,
                                                        contentDescription = "加入轮盘",
                                                        tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                                        size = EvoIcons.SizeRow,
                                                    )
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
