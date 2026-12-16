package com.searchevo.miuix.ui.components

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import com.searchevo.miuix.data.semanticKey
import com.searchevo.miuix.data.toWheelSlot
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.anim.folmeSpring
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassMotion
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog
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
                            Text(
                                text = "内置指令：evo_toast \"文案\"（-l 长显示，空串静默）、evo_customtab \"https://...\" 打开 Custom Tab；或广播 ACTION_TOAST / ACTION_OPEN_CUSTOM_TAB",
                                style = MiuixTheme.textStyles.footnote2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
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

private sealed interface WheelIconPickTarget {
    data class Slot(val slotId: String) : WheelIconPickTarget
    data class Child(val parentId: String, val childId: String) : WheelIconPickTarget
}

/**
 * Visual Radial Pie Wheel Slot Editor Sheet (reorder, remove, in-sheet Level-2 submenu editor,
 * or 1-tap add Builtin / Engine / App / Shortcut slots).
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
    onAddChild: (String, WheelSlotItem) -> Unit = { _, _ -> },
    onRemoveChild: (String, String) -> Unit = { _, _ -> },
    onCommitChildrenOrder: (String, List<WheelSlotItem>) -> Unit = { _, _ -> },
    onUpdateChildIcon: (String, String, String) -> Unit = { _, _, _ -> },
    onResetDefault: () -> Unit,
    onShowNotice: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var addTab by remember { mutableIntStateOf(0) }
    val appFilterState = rememberTextFieldState()
    val shortcutFilterState = rememberTextFieldState()
    val childAppFilterState = rememberTextFieldState()
    val childShortcutFilterState = rememberTextFieldState()
    var pickingTarget by remember { mutableStateOf<WheelIconPickTarget?>(null) }
    var isReorderingSlots by remember { mutableStateOf(false) }
    var isReorderingChildren by remember { mutableStateOf(false) }
    var editingParentId by remember { mutableStateOf<String?>(null) }
    var pendingDeleteSlot by remember { mutableStateOf<WheelSlotItem?>(null) }
    val level1ListState = rememberLazyListState()

    val editingParent = remember(slots, editingParentId) {
        editingParentId?.let { id -> slots.firstOrNull { it.id == id } }
    }
    val isAnyReordering = if (editingParent != null) isReorderingChildren else isReorderingSlots
    val level1ExistingKeys = remember(slots) { slots.mapTo(HashSet(slots.size)) { it.semanticKey() } }
    val level1FilteredApps = rememberFilteredAppsForWheelPicker(allApps, appFilterState.text.toString())
    val level1FilteredShortcuts = rememberFilteredShortcutsForWheelPicker(shortcuts, shortcutFilterState.text.toString())

    var isMounted by remember { mutableStateOf(false) }
    LaunchedEffect(show) {
        if (show) isMounted = true
    }
    LaunchedEffect(slots.size) {
        if (slots.size <= 1) isReorderingSlots = false
    }
    LaunchedEffect(editingParentId, editingParent) {
        isReorderingChildren = false
        if (editingParentId != null && editingParent == null) {
            editingParentId = null
        }
    }

    val iconPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val target = pickingTarget
        if (uri != null && target != null) {
            scope.launch {
                when (target) {
                    is WheelIconPickTarget.Slot -> {
                        val path = IconStorage.saveIconFromUri(context, uri, "wheel_${target.slotId}")
                        if (path != null) {
                            onUpdateSlotIcon(target.slotId, path)
                            onShowNotice("轮盘自定义图标已更新")
                        }
                    }
                    is WheelIconPickTarget.Child -> {
                        val path = IconStorage.saveIconFromUri(context, uri, "wheel_child_${target.childId}")
                        if (path != null) {
                            onUpdateChildIcon(target.parentId, target.childId, path)
                            onShowNotice("子项自定义图标已更新")
                        }
                    }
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
                isReorderingChildren = false
                editingParentId = null
                pickingTarget = null
                pendingDeleteSlot = null
                appFilterState.setTextAndPlaceCursorAtEnd("")
                shortcutFilterState.setTextAndPlaceCursorAtEnd("")
                childAppFilterState.setTextAndPlaceCursorAtEnd("")
                childShortcutFilterState.setTextAndPlaceCursorAtEnd("")
            }
        },
        backdrop = backdrop,
        allowDismiss = !isAnyReordering,
        enableNestedScroll = !isAnyReordering,
        progressiveBlur = false,
        title = if (editingParent != null) {
            "「${editingParent.label}」的子项 (${editingParent.children.size}/${WheelSlotItem.MAX_WHEEL_CHILDREN})"
        } else {
            "自定义扇形轮盘 (${slots.size}/${WheelSlotItem.MAX_WHEEL_SLOTS})"
        },
        startAction = if (editingParent != null) {
            {
                IconButton(
                    onClick = {
                        isReorderingChildren = false
                        editingParentId = null
                        childAppFilterState.setTextAndPlaceCursorAtEnd("")
                        childShortcutFilterState.setTextAndPlaceCursorAtEnd("")
                    },
                ) {
                    EvoSymbolIcon(
                        symbol = MiuixIcons.Symbol.Back,
                        contentDescription = "返回一级轮盘",
                        tint = MiuixTheme.colorScheme.onSurface,
                        size = EvoIcons.SizeRow,
                    )
                }
            }
        } else {
            null
        },
    ) { _ ->
        if (!isMounted) return@GlassBottomSheet
        BackHandler(enabled = show && editingParent != null && pendingDeleteSlot == null) {
            isReorderingChildren = false
            editingParentId = null
            childAppFilterState.setTextAndPlaceCursorAtEnd("")
            childShortcutFilterState.setTextAndPlaceCursorAtEnd("")
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 600.dp)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (editingParent != null) {
                val childListState = remember(editingParent.id) { LazyListState() }
                WheelChildEditorContent(
                    parent = editingParent,
                    listState = childListState,
                    backdrop = backdrop,
                    appFilterState = childAppFilterState,
                    shortcutFilterState = childShortcutFilterState,
                    isReorderingChildren = isReorderingChildren,
                    onToggleReordering = { isReorderingChildren = !isReorderingChildren },
                    engines = engines,
                    allApps = allApps,
                    shortcuts = shortcuts,
                    onAddChild = { child -> onAddChild(editingParent.id, child) },
                    onRemoveChild = { childId -> onRemoveChild(editingParent.id, childId) },
                    onCommitChildrenOrder = { order -> onCommitChildrenOrder(editingParent.id, order) },
                    onRequestPickChildIcon = { childId ->
                        pickingTarget = WheelIconPickTarget.Child(editingParent.id, childId)
                        iconPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onShowNotice = onShowNotice,
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "点击扇区可配置子项；至少 2 个子项时按住扇区展开",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.weight(1f),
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
                    state = level1ListState,
                    userScrollEnabled = !isReorderingSlots,
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    item(key = "wheel_current_header", contentType = "section_header") {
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

                    item(key = "wheel_current_slots", contentType = "reorder_list") {
                        SmoothReorderColumn(
                            items = slots,
                            itemKey = { it.id },
                            reorderEnabled = isReorderingSlots,
                            onReorderCommit = onCommitSlotsOrder,
                            itemSpacing = 7.dp,
                            highlightDraggingBg = false,
                            modifier = Modifier.fillMaxWidth(),
                        ) { slot, _, dragHandle ->
                            val typeSubtitle = wheelSlotTypeSubtitle(slot)
                            val rowSubtitle = if (slot.children.isNotEmpty()) {
                                "$typeSubtitle · 子项 ${slot.children.size}/${WheelSlotItem.MAX_WHEEL_CHILDREN}"
                            } else {
                                "$typeSubtitle · 点击配置子项"
                            }
                            SheetSelectableRowCard(
                                title = slot.label,
                                subtitle = rowSubtitle,
                                onClick = if (isReorderingSlots) null else {
                                    {
                                        isReorderingSlots = false
                                        editingParentId = slot.id
                                    }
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
                                                        pickingTarget = WheelIconPickTarget.Slot(slot.id)
                                                        iconPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                                    }
                                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                            )
                                            IconButton(
                                                onClick = {
                                                    if (slot.children.isNotEmpty()) {
                                                        pendingDeleteSlot = slot
                                                    } else {
                                                        onRemoveSlot(slot.id)
                                                    }
                                                },
                                            ) {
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

                    item(key = "wheel_add_header", contentType = "section_header") {
                        SmallTitle(
                            text = if (slots.size >= WheelSlotItem.MAX_WHEEL_SLOTS) {
                                "轮盘已满（最多 ${WheelSlotItem.MAX_WHEEL_SLOTS} 个，可先删除）"
                            } else {
                                "点击添加到轮盘"
                            },
                            insideMargin = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                        )
                    }

                    if (slots.size < WheelSlotItem.MAX_WHEEL_SLOTS) {
                        wheelSlotPickerItems(
                            keyPrefix = "wheel_l1",
                            backdrop = backdrop,
                            selectedTab = addTab,
                            onSelectTab = { addTab = it },
                            appFilterState = appFilterState,
                            shortcutFilterState = shortcutFilterState,
                            engines = engines,
                            filteredApps = level1FilteredApps,
                            filteredShortcuts = level1FilteredShortcuts,
                            existingKeys = level1ExistingKeys,
                            addActionDescription = "加入轮盘",
                            onPickSlot = { slot, displayName ->
                                onAddSlot(slot)
                                onShowNotice("已加入轮盘：$displayName")
                            },
                        )
                    }
                }
            }
        }
    }

    // Sibling WindowDialog outside GlassBottomSheet avoids stacking two MiuixPopupHost popups.
    val deleteTarget = pendingDeleteSlot
    WindowDialog(
        show = deleteTarget != null,
        title = "删除扇区？",
        summary = deleteTarget?.let { "删除「${it.label}」会同时删除 ${it.children.size} 个子项。" },
        onDismissRequest = { pendingDeleteSlot = null },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            TextButton(
                text = "取消",
                onClick = { pendingDeleteSlot = null },
                modifier = Modifier.weight(1f),
            )
            TextButton(
                text = "删除",
                colors = ButtonDefaults.textButtonColorsPrimary(),
                onClick = {
                    deleteTarget?.let { onRemoveSlot(it.id) }
                    pendingDeleteSlot = null
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}
