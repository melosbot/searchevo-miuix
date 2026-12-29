package com.searchevo.miuix.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.searchevo.miuix.R
import com.searchevo.miuix.data.AppShortcutItem
import com.searchevo.miuix.data.AppUsageStatus
import com.searchevo.miuix.data.InstalledApp
import com.searchevo.miuix.data.UserSettings
import com.searchevo.miuix.data.WheelSlotItem
import com.searchevo.miuix.data.WheelSlotType
import com.searchevo.miuix.data.semanticKey
import com.searchevo.miuix.ui.components.panelScroll
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.VerticalDivider
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal class SearchAppMenuState {
    var selected by mutableStateOf<InstalledApp?>(null)
        private set
    var visible by mutableStateOf(false)
        private set

    fun open(app: InstalledApp) {
        selected = app
        visible = true
    }

    fun dismiss() { visible = false }

    fun finishDismiss() {
        if (!visible) selected = null
    }
}

private class MenuAction(val label: Int, val invoke: () -> Unit)

/** A single menu, not six independently elevated dialog buttons. */
@Composable
private fun AppActionGrid(actions: List<MenuAction>, onSelect: (MenuAction) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Allow five Chinese characters plus comfortable side insets in each cell.
        val scale = LocalDensity.current.fontScale
        val columns = if (scale >= 1.4f || maxWidth < (48 + 170 * scale).dp) 1 else 2
        GlassCard(Modifier.fillMaxWidth()) {
            for (row in actions.chunked(columns)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    row.forEachIndexed { index, action ->
                        if (index != 0) VerticalDivider(Modifier.height(20.dp))
                        BasicComponent(
                            modifier = Modifier.weight(1f),
                            insideMargin = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            role = Role.Button,
                            onClick = { onSelect(action) },
                        ) {
                            Text(
                                text = stringResource(action.label),
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center,
                                style = MiuixTheme.textStyles.body1,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Both search surfaces use the same app actions. Keep selection and content through the exit. */
@Composable
internal fun SearchAppMenu(
    menu: SearchAppMenuState,
    viewModel: SearchEvoViewModel,
    searchState: SearchUiState,
    settings: UserSettings,
    backdrop: Backdrop?,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onShowNotice: (String) -> Unit,
    onExternalLaunch: () -> Unit = {},
) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val ime = WindowInsets.ime
    val density = LocalDensity.current
    var restoreKeyboard by remember { mutableStateOf(false) }
    val selected = menu.selected
    BackHandler(enabled = selected != null && !menu.visible) {}
    val current = remember(selected, searchState.allAppsIncludingHidden) {
        selected?.let { app -> searchState.allAppsIncludingHidden.firstOrNull { it.packageName == app.packageName } ?: app }
    }
    val scroll = rememberScrollState()
    LaunchedEffect(menu.visible) {
        if (menu.visible) {
            restoreKeyboard = ime.getBottom(density) > 0
            keyboard?.hide()
            scroll.scrollTo(0)
        }
    }
    GlassBottomSheet(
        show = menu.visible,
        title = current?.label,
        backdrop = backdrop,
        progressiveBlur = backdrop != null,
        scrollOffset = { scroll.value.toFloat() },
        onDismissRequest = menu::dismiss,
        onDismissFinished = {
            menu.finishDismiss()
            if (!menu.visible && restoreKeyboard) keyboard?.show()
        },
    ) { innerPadding ->
        val app = current ?: return@GlassBottomSheet
        val pkg = app.packageName
        val shortcuts = remember(settings.shortcuts, pkg) {
            settings.shortcuts.asSequence().filter { it.packageName == pkg }.take(6).toList()
        }
        val actions = listOf(
            MenuAction(R.string.app_details) {
                if (viewModel.repository.openAppDetails(pkg)) onExternalLaunch()
                else onShowNotice(context.getString(R.string.app_details_unavailable, app.label))
            },
            MenuAction(R.string.app_open_freeform) {
                scope.launch {
                    val launched = viewModel.repository.launchAppInFreeform(pkg, host = activity)
                    if (launched) onExternalLaunch() else onShowNotice(context.getString(R.string.app_open_failed, app.label))
                }
            },
            MenuAction(if (app.isPinned) R.string.app_unpin else R.string.app_pin) { viewModel.togglePinApp(pkg) },
            MenuAction(if (app.isHidden) R.string.app_unhide else R.string.app_hide) { viewModel.toggleHideApp(pkg) },
            MenuAction(R.string.app_add_wheel) {
                val slot = WheelSlotItem(id = "", label = app.label.trim(), type = WheelSlotType.APP, packageName = pkg)
                when {
                    settings.wheelSlots.any { it.semanticKey() == slot.semanticKey() } ->
                        onShowNotice(context.getString(R.string.app_already_on_wheel, app.label))
                    settings.wheelSlots.size >= WheelSlotItem.MAX_WHEEL_SLOTS ->
                        onShowNotice(context.getString(R.string.wheel_limit, WheelSlotItem.MAX_WHEEL_SLOTS))
                    else -> {
                        viewModel.addWheelSlot(slot)
                        onShowNotice(context.getString(R.string.app_added_wheel, app.label))
                    }
                }
            },
            MenuAction(if (app.isFrozen) R.string.app_unfreeze else R.string.app_freeze) {
                if (app.isFrozen) {
                    viewModel.launchApp(pkg) { launched, _ ->
                        if (launched) {
                            onShowNotice(context.getString(R.string.app_unfrozen, app.label))
                            onExternalLaunch()
                        } else onShowNotice(context.getString(R.string.app_unfreeze_failed))
                    }
                } else {
                    viewModel.toggleFreezeApp(pkg, currentlyFrozen = false) { ok ->
                        onShowNotice(if (ok) context.getString(R.string.app_frozen, app.label) else context.getString(R.string.app_freeze_failed))
                    }
                }
            },
        )
        Column(
            Modifier.fillMaxWidth()
                .panelScroll(scroll)
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Bottom))
                .padding(bottom = 16.dp),
        ) {
            val usage = stringResource(
                if (searchState.appUsageStatus == AppUsageStatus.ACTIVE) R.string.app_usage_global else R.string.app_usage_local,
                app.usageCount,
            )
            BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 16.dp)) {
                val style = MiuixTheme.textStyles.footnote1
                val inline = "$pkg · $usage"
                val fits = rememberTextMeasurer().measure(inline, style, softWrap = false).size.width <= constraints.maxWidth
                Text(
                    text = if (fits) inline else "$pkg\n$usage",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    style = style,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
            AppActionGrid(actions) { action ->
                if (menu.visible) {
                    menu.dismiss()
                    action.invoke()
                }
            }
            if (shortcuts.isNotEmpty()) {
                SmallTitle(text = stringResource(R.string.app_quick_actions), insideMargin = PaddingValues(16.dp, 8.dp))
                GlassCard(Modifier.fillMaxWidth()) {
                    for (shortcut in shortcuts) {
                        BasicComponent(
                            title = shortcut.name.substringAfter(" · "),
                            role = Role.Button,
                            onClick = {
                                if (menu.visible) {
                                    menu.dismiss()
                                    onLaunchShortcut(shortcut)
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
