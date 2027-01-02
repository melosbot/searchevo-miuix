package com.searchevo.miuix.ui.components

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.searchevo.miuix.R
import com.searchevo.miuix.data.AppShortcutItem
import com.searchevo.miuix.data.InstalledApp
import com.searchevo.miuix.data.SearchEngine
import com.searchevo.miuix.data.ShellCustomTabDirective
import com.searchevo.miuix.data.ShortcutType
import com.searchevo.miuix.data.WheelSlotItem
import com.searchevo.miuix.data.semanticKey
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical

@Composable
fun ShortcutCreatorSheet(
    show: Boolean,
    backdrop: Backdrop?,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
    onAddShortcut: (AppShortcutItem) -> Unit,
    onTestShortcut: (AppShortcutItem) -> Unit,
    onShowNotice: (String) -> Unit = {},
) {
    var modeTab by rememberSaveable { mutableIntStateOf(0) }
    val webName = rememberTextFieldState()
    val webUrl = rememberTextFieldState()
    val shellName = rememberTextFieldState()
    val shellCategory = rememberTextFieldState("Shell")
    val shellCommand = rememberTextFieldState()

    GlassBottomSheet(
        show = show,
        onDismissRequest = onDismiss,
        onDismissFinished = {
            if (!show) {
                modeTab = 0
                webName.setTextAndPlaceCursorAtEnd("")
                webUrl.setTextAndPlaceCursorAtEnd("")
                shellName.setTextAndPlaceCursorAtEnd("")
                shellCategory.setTextAndPlaceCursorAtEnd("Shell")
                shellCommand.setTextAndPlaceCursorAtEnd("")
                onDismissFinished()
            }
        },
        backdrop = backdrop,
        title = stringResource(R.string.editor_shortcut_add),
    ) { innerPadding ->
        val context = LocalContext.current
        val focus = LocalFocusManager.current
        val isShell = modeTab == 1
        val nameState = if (isShell) shellName else webName
        val name = nameState.text.toString().trim()
        val command = shellCommand.text.toString().trim()
        val url = remember(webUrl.text) {
            ShellCustomTabDirective.normalizeUrl(webUrl.text.toString())?.takeIf { !Uri.parse(it).host.isNullOrBlank() }
        }
        val invalidTarget = if (isShell) command.isEmpty() else url == null
        var attempts by remember(modeTab) { mutableIntStateOf(0) }
        var requireName by remember(modeTab) { mutableStateOf(false) }
        val missingName = requireName && name.isBlank()

        fun submit(test: Boolean) {
            if (!show) return
            requireName = !test
            if ((!test && name.isEmpty()) || invalidTarget) {
                attempts++
                return
            }
            val shortcut = if (isShell) {
                AppShortcutItem(
                    id = if (test) "test_shell" else "",
                    name = name.ifBlank { context.getString(R.string.editor_shortcut_shell_test_name) },
                    category = shellCategory.text.toString().trim().ifBlank { "Shell" },
                    type = ShortcutType.SHELL,
                    shellCommand = command,
                )
            } else {
                AppShortcutItem(
                    id = if (test) "test_web" else "",
                    name = name.ifBlank { context.getString(R.string.editor_shortcut_web_test_name) },
                    category = "网页书签",
                    uri = url.orEmpty(),
                )
            }
            if (test) {
                onTestShortcut(shortcut)
            } else {
                onAddShortcut(shortcut)
                onShowNotice(context.getString(R.string.editor_shortcut_saved, name))
            }
        }

        EditorForm(innerPadding = innerPadding, enabled = show, onDismiss = onDismiss, onConfirm = { submit(test = false) }) {
            SheetGlassTabRow(
                tabs = listOf(stringResource(R.string.editor_shortcut_web), stringResource(R.string.editor_shortcut_shell)),
                selectedIndex = modeTab,
                onSelect = {
                    focus.clearFocus()
                    modeTab = it
                },
                backdrop = backdrop,
                modifier = Modifier.fillMaxWidth(),
            )
            EditorField(
                nameState, stringResource(R.string.editor_shortcut_name),
                errorMessage = if (missingName) stringResource(R.string.editor_shortcut_name_required) else null,
                revealError = attempts,
            )
            val revealTarget = if (missingName) 0 else attempts
            if (isShell) {
                EditorField(shellCategory, stringResource(R.string.editor_shortcut_group))
                ShellCommandField(shellCommand, attempts > 0 && invalidTarget, revealTarget)
            } else {
                EditorField(
                    webUrl, stringResource(R.string.editor_shortcut_web_url),
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Done,
                    hint = stringResource(R.string.editor_shortcut_web_hint),
                    errorMessage = if (attempts > 0 && invalidTarget) stringResource(R.string.editor_shortcut_web_invalid) else null,
                    revealError = revealTarget,
                )
            }
            EditorActionButton(
                text = stringResource(if (isShell) R.string.editor_shortcut_shell_test else R.string.editor_shortcut_web_test),
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    focus.clearFocus()
                    submit(test = true)
                },
            )
        }
    }
}

@Composable
fun WheelEditorSheet(
    show: Boolean,
    backdrop: Backdrop?,
    slots: List<WheelSlotItem>,
    engines: List<SearchEngine>,
    allApps: List<InstalledApp>,
    shortcuts: List<AppShortcutItem>,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
    onAddSlot: (WheelSlotItem) -> Unit,
    onRemoveSlot: (String) -> Unit,
    onCommitSlotsOrder: (List<WheelSlotItem>) -> Unit,
    onRequestSlotIcon: (WheelSlotItem) -> Unit,
    onAddChild: (String, WheelSlotItem) -> Unit = { _, _ -> },
    onRemoveChild: (String, String) -> Unit = { _, _ -> },
    onCommitChildrenOrder: (String, List<WheelSlotItem>) -> Unit = { _, _ -> },
    onRequestChildIcon: (String, WheelSlotItem) -> Unit = { _, _ -> },
    onResetDefault: () -> Unit,
    onShowNotice: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    var addTab by rememberSaveable { mutableIntStateOf(0) }
    val appFilter = rememberTextFieldState()
    val shortcutFilter = rememberTextFieldState()
    val childAppFilter = rememberTextFieldState()
    val childShortcutFilter = rememberTextFieldState()
    val primaryListState = rememberLazyListState()
    val childState = rememberSaveableStateHolder()
    var parentId by rememberSaveable { mutableStateOf<String?>(null) }
    val parent = parentId?.let { id -> slots.firstOrNull { it.id == id } }
    val count = parent?.children?.size ?: slots.size
    val limit = if (parent == null) WheelSlotItem.MAX_WHEEL_SLOTS else WheelSlotItem.MAX_WHEEL_CHILDREN
    var sorting by remember { mutableStateOf(false) }
    var pickingIcon by remember { mutableStateOf(false) }
    var confirming by remember { mutableStateOf(false) }
    var removal by remember { mutableStateOf<WheelSlotItem?>(null) }

    fun leaveChild() {
        parentId?.let { childState.removeState(it) }
        parentId = null
        childAppFilter.setTextAndPlaceCursorAtEnd("")
        childShortcutFilter.setTextAndPlaceCursorAtEnd("")
        sorting = false
    }

    fun requestIcon(slot: WheelSlotItem) {
        focus.clearFocus()
        pickingIcon = true
        if (parent == null) onRequestSlotIcon(slot) else onRequestChildIcon(parent.id, slot)
    }

    fun confirmChange(slot: WheelSlotItem?) {
        focus.clearFocus()
        removal = slot
        confirming = true
    }

    LaunchedEffect(show) { if (show) pickingIcon = false }
    LaunchedEffect(parentId, parent == null, count) {
        if (parentId != null && parent == null) leaveChild()
        if (parent == null && count < 2) sorting = false
    }

    GlassBottomSheet(
        show = show,
        onDismissRequest = {
            pickingIcon = false
            onDismiss()
        },
        onDismissFinished = {
            // An icon picker temporarily hides this host. Keep the same parent, tab and filters.
            if (!show && !pickingIcon) {
                leaveChild()
                confirming = false
                removal = null
                addTab = 0
                appFilter.setTextAndPlaceCursorAtEnd("")
                shortcutFilter.setTextAndPlaceCursorAtEnd("")
                primaryListState.requestScrollToItem(0)
                onDismissFinished()
            }
        },
        backdrop = backdrop,
        allowDismiss = !sorting && !confirming,
        enableNestedScroll = !sorting && !confirming,
        // The stock title overlays start/end actions; a single measured row cannot overlap them.
        headerBottomContent = {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (parent != null && !sorting) {
                    EvoGlassBackButton(
                        onBack = {
                            focus.clearFocus()
                            leaveChild()
                        },
                        contentDescription = stringResource(R.string.editor_wheel_back),
                    )
                }
                Text(
                    text = stringResource(if (parent == null) R.string.editor_wheel_title else R.string.editor_wheel_children_title),
                    style = MiuixTheme.textStyles.title4,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.editor_wheel_count, count, limit),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                if (count > 1) {
                    GlassIconButton(onClick = {
                        focus.clearFocus()
                        sorting = !sorting
                    }) {
                        ReorderModeIcon(sorting, EvoIcons.SizeGlassTopBar)
                    }
                }
            }
        },
    ) { innerPadding ->
        BackHandler(enabled = show && !confirming && (sorting || parent != null)) {
            if (sorting) sorting = false else leaveChild()
        }
        Box(Modifier.editorSheetBody(innerPadding)) {
            if (parent == null) {
                WheelSlotList(
                    parent = null,
                    slots = slots,
                    listState = primaryListState,
                    backdrop = backdrop,
                    appFilterState = appFilter,
                    shortcutFilterState = shortcutFilter,
                    addTab = addTab,
                    onSelectTab = { addTab = it },
                    sorting = sorting,
                    engines = engines,
                    allApps = allApps,
                    shortcuts = shortcuts,
                    onEditChildren = { slot ->
                        focus.clearFocus()
                        parentId = slot.id
                    },
                    onReset = { confirmChange(null) },
                    onAdd = onAddSlot,
                    onRemove = { confirmChange(it) },
                    onCommitOrder = onCommitSlotsOrder,
                    onRequestIcon = { requestIcon(it) },
                    onShowNotice = onShowNotice,
                )
            } else {
                childState.SaveableStateProvider(parent.id) {
                    WheelChildEditorContent(
                        parent = parent,
                        listState = rememberLazyListState(),
                        backdrop = backdrop,
                        appFilterState = childAppFilter,
                        shortcutFilterState = childShortcutFilter,
                        isReorderingChildren = sorting,
                        onToggleReordering = { sorting = !sorting },
                        engines = engines,
                        allApps = allApps,
                        shortcuts = shortcuts,
                        onAddChild = { child -> onAddChild(parent.id, child) },
                        onRemoveChild = { id -> parent.children.firstOrNull { it.id == id }?.let { confirmChange(it) } },
                        onCommitChildrenOrder = { order -> onCommitChildrenOrder(parent.id, order) },
                        onRequestPickChildIcon = { id -> parent.children.firstOrNull { it.id == id }?.let { requestIcon(it) } },
                        onShowNotice = onShowNotice,
                    )
                }
            }
        }
    }

    val target = removal
    val message = when {
        target == null -> stringResource(R.string.editor_wheel_reset_message)
        target.children.isNotEmpty() -> stringResource(R.string.editor_wheel_remove_with_children, target.label, target.children.size)
        else -> stringResource(R.string.editor_wheel_remove_message, target.label)
    }
    EditorConfirmationDialog(
        show = show && confirming,
        title = stringResource(
            when {
                target == null -> R.string.editor_wheel_reset_title
                parent != null -> R.string.editor_wheel_remove_child
                else -> R.string.editor_wheel_remove_slot
            },
        ),
        message = if (target != null && parent == null && slots.size == 1) {
            "$message\n${stringResource(R.string.editor_wheel_remove_last)}"
        } else message,
        confirmText = stringResource(if (target == null) R.string.editor_reset else R.string.editor_wheel_remove),
        onDismiss = { confirming = false },
        onConfirm = {
            confirming = false
            when {
                target == null -> {
                    onResetDefault()
                    onShowNotice(context.getString(R.string.editor_wheel_reset_done))
                }
                parent != null -> onRemoveChild(parent.id, target.id)
                else -> onRemoveSlot(target.id)
            }
        },
    )
}

@Composable
fun WheelCenterPickerSheet(
    show: Boolean,
    backdrop: Backdrop?,
    currentSlot: WheelSlotItem,
    isCustom: Boolean,
    engines: List<SearchEngine>,
    allApps: List<InstalledApp>,
    shortcuts: List<AppShortcutItem>,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
    onSelectSlot: (WheelSlotItem) -> Unit,
    onResetDefault: () -> Unit,
    onShowNotice: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    var pickTab by rememberSaveable { mutableIntStateOf(0) }
    val appFilter = rememberTextFieldState()
    val shortcutFilter = rememberTextFieldState()
    val listState = rememberLazyListState()

    GlassBottomSheet(
        show = show,
        onDismissRequest = onDismiss,
        onDismissFinished = {
            if (!show) {
                pickTab = 0
                appFilter.setTextAndPlaceCursorAtEnd("")
                shortcutFilter.setTextAndPlaceCursorAtEnd("")
                listState.requestScrollToItem(0)
                onDismissFinished()
            }
        },
        backdrop = backdrop,
        title = stringResource(R.string.editor_wheel_center_title),
    ) { innerPadding ->
        val existing = remember(currentSlot) { setOf(currentSlot.semanticKey()) }
        val apps = if (pickTab == 2) {
            rememberFilteredAppsForWheelPicker(allApps, appFilter.text.toString())
        } else emptyList()
        val matches = if (pickTab == 3) {
            rememberFilteredShortcutsForWheelPicker(shortcuts, shortcutFilter.text.toString())
        } else emptyList()
        val pickDescription = stringResource(R.string.editor_wheel_center_pick)

        Box(Modifier.editorSheetBody(innerPadding)) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxWidth().overScrollVertical(),
                overscrollEffect = null,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                item(key = "center_hint", contentType = "instructions") {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            EditorNote(stringResource(R.string.editor_wheel_center_hint))
                        }
                        if (isCustom) {
                            SheetTextAction(
                                text = stringResource(R.string.editor_reset),
                                onClick = {
                                    focus.clearFocus()
                                    onResetDefault()
                                    onShowNotice(context.getString(R.string.editor_wheel_center_reset_done))
                                },
                            )
                        }
                    }
                }
                item(key = "center_current", contentType = "current") {
                    SheetSelectableRowCard(
                        title = currentSlot.label,
                        subtitle = wheelSlotTypeSubtitle(currentSlot),
                        leading = { WheelSlotIconView(slot = currentSlot, size = 40.dp) },
                        trailing = {
                            Text(
                                text = stringResource(R.string.editor_wheel_center_selected),
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        },
                    )
                }
                item(key = "center_pick_header", contentType = "header") {
                    SmallTitle(
                        text = stringResource(R.string.editor_wheel_center_pick_header),
                        insideMargin = PaddingValues(start = 4.dp, top = 12.dp, end = 4.dp, bottom = 4.dp),
                    )
                }
                wheelSlotPickerItems(
                    keyPrefix = "wheel_center",
                    backdrop = backdrop,
                    selectedTab = pickTab,
                    onSelectTab = { pickTab = it },
                    appFilterState = appFilter,
                    shortcutFilterState = shortcutFilter,
                    engines = engines,
                    filteredApps = apps,
                    filteredShortcuts = matches,
                    existingKeys = existing,
                    addActionDescription = pickDescription,
                    selectedLabelRes = R.string.editor_wheel_center_selected,
                    pickLabelRes = R.string.editor_wheel_center_pick,
                    onPickSlot = { slot, displayName ->
                        focus.clearFocus()
                        onSelectSlot(slot)
                        onShowNotice(context.getString(R.string.editor_wheel_center_updated, displayName))
                    },
                )
            }
        }
    }
}
