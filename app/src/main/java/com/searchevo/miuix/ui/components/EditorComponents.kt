package com.searchevo.miuix.ui.components

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.searchevo.miuix.R
import com.searchevo.miuix.data.AppShortcutItem
import com.searchevo.miuix.data.DefaultPresets
import com.searchevo.miuix.data.EngineTags
import com.searchevo.miuix.data.IconStorage
import com.searchevo.miuix.data.InstalledApp
import com.searchevo.miuix.data.SearchEngine
import com.searchevo.miuix.data.ShortcutType
import kotlinx.coroutines.CancellationException
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.SearchClearButton
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassScrollableTabRow
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow
import top.yukonga.miuix.kmp.glass.GlassTabRowDefaults
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.glass.GlassTextFieldDefaults
import top.yukonga.miuix.kmp.layout.DialogMotion
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollHorizontal
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.window.WindowDialog

// GlassBottomSheet owns the horizontal gutter, top inset and IME. Exclude IME here per rc07.
@Composable
internal fun Modifier.editorSheetBody(padding: PaddingValues): Modifier = fillMaxWidth()
    .padding(padding)
    .windowInsetsPadding(
        WindowInsets.systemBars.union(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
    )

@Composable
fun SheetGlassTabRow(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
) {
    if (tabs.isEmpty()) return
    val measurer = rememberTextMeasurer()
    val style = MiuixTheme.textStyles.subtitle
    val labels = remember(measurer, tabs, style) {
        tabs.map { measurer.measure(it, style, maxLines = 1).size }
    }
    BoxWithConstraints(modifier) {
        val density = LocalDensity.current
        val labelWidth = with(density) { labels.maxOf { it.width }.toDp() }
        val height = maxOf(44.dp, with(density) { labels.maxOf { it.height }.toDp() } + 14.dp)
        val tabWidth = labelWidth + GlassTabRowDefaults.TabPaddingHorizontal * 2
        val required = tabWidth * tabs.size + GlassTabRowDefaults.TabGap * (tabs.size - 1)
        when {
            maxWidth < required -> CompositionLocalProvider(LocalOverscrollFactory provides null) {
                GlassScrollableTabRow(
                    tabs = tabs,
                    selectedIndex = selectedIndex,
                    onSelect = onSelect,
                    backdrop = backdrop,
                    surfaceAlpha = if (backdrop == null) 0f else 1f,
                    height = height,
                    tabGap = 8.dp,
                    minTabWidth = (maxWidth - 8.dp * (tabs.size - 1)) / tabs.size,
                    modifier = Modifier.fillMaxWidth().overScrollHorizontal(),
                )
            }
            backdrop != null -> GlassSegmentedTabRow(
                tabs = tabs,
                selectedIndex = selectedIndex,
                onSelect = onSelect,
                backdrop = backdrop,
                height = height,
                modifier = Modifier.fillMaxWidth(),
            )
            else -> GlassSegmentedTabRow(
                tabs = tabs,
                selectedIndex = selectedIndex,
                onSelect = onSelect,
                backdrop = rememberLayerBackdrop(),
                surfaceAlpha = 0f,
                shadow = null,
                height = height,
                modifier = Modifier.fillMaxWidth(),
            )
        }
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
    SheetRowCard(title, subtitle, onClick, modifier, leading, trailing, stackActions = false)
}

@Composable
internal fun SheetRowWithActions(
    title: String,
    subtitle: String,
    onClick: (() -> Unit)? = null,
    leading: @Composable () -> Unit,
    actions: @Composable () -> Unit,
) {
    // Leave room for the thumbnail, two actions and at least a short app name.
    val textSize = MiuixTheme.textStyles.body2.fontSize
    val compact = LocalWindowInfo.current.containerDpSize.width < 144.dp + with(LocalDensity.current) { textSize.toDp() } * 12
    SheetRowCard(title, subtitle, onClick, Modifier, leading, actions, stackActions = compact)
}

@Composable
private fun SheetRowCard(
    title: String,
    subtitle: String?,
    onClick: (() -> Unit)?,
    modifier: Modifier,
    leading: (@Composable () -> Unit)?,
    trailing: (@Composable () -> Unit)?,
    stackActions: Boolean,
) {
    val content: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                leading?.invoke()
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MiuixTheme.textStyles.body1,
                        fontWeight = FontWeight.Medium,
                        maxLines = if (stackActions) 2 else 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (!stackActions) trailing?.invoke()
            }
            if (stackActions) {
                Row(Modifier.align(Alignment.End).padding(top = 6.dp)) { trailing?.invoke() }
            }
        }
    }
    if (onClick == null) {
        GlassCard(modifier = modifier.fillMaxWidth()) { content() }
    } else {
        GlassCard(modifier = modifier.fillMaxWidth(), showIndication = true, onClick = onClick) { content() }
    }
}

@Composable
internal fun SheetFilterField(state: TextFieldState, label: String) {
    val focus = LocalFocusManager.current
    GlassTextField(
        state = state,
        label = label,
        useLabelAsPlaceholder = true,
        lineLimits = TextFieldLineLimits.SingleLine,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        onKeyboardAction = { focus.clearFocus() },
        insideMargin = DpSize(16.dp, 12.dp),
        modifier = Modifier.fillMaxWidth(),
        trailingIcon = if (state.text.isNotEmpty()) {
            {
                SearchClearButton(
                    onClick = { state.setTextAndPlaceCursorAtEnd("") },
                    contentDescription = stringResource(R.string.editor_clear_filter),
                    modifier = Modifier.size(44.dp),
                )
            }
        } else null,
    )
}

@Composable
internal fun SheetTextAction(
    text: String,
    onClick: () -> Unit,
    primary: Boolean = false,
) {
    TextButton(
        text = text,
        onClick = onClick,
        minWidth = 48.dp,
        minHeight = 42.dp,
        insideMargin = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        textStyle = MiuixTheme.textStyles.body2,
        colors = if (primary) ButtonDefaults.textButtonColorsPrimary() else ButtonDefaults.textButtonColors(),
    )
}

@Composable
internal fun EditorActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    role: GlassDialogButtonRole = GlassDialogButtonRole.Normal,
    enabled: Boolean = true,
) {
    GlassDialogButton(
        modifier = modifier,
        role = role,
        enabled = enabled,
        onClick = onClick,
        insideMargin = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
    ) {
        Text(text, style = MiuixTheme.textStyles.button, textAlign = TextAlign.Center)
    }
}

@Composable
fun EditorDialogActionRow(
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    confirmText: String = stringResource(R.string.editor_save),
    onDelete: (() -> Unit)? = null,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (onDelete != null) {
            EditorDeleteAction(
                label = stringResource(R.string.editor_delete),
                message = stringResource(R.string.editor_delete_warning),
                onDelete = onDelete,
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            EditorActionButton(
                text = stringResource(R.string.editor_cancel),
                onClick = onCancel,
                enabled = enabled,
                modifier = Modifier.weight(1f),
            )
            EditorActionButton(
                text = confirmText,
                onClick = onConfirm,
                role = GlassDialogButtonRole.Primary,
                enabled = enabled,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

// A separate window keeps confirmation and Back above the sheet's Scaffold popup host.
@Composable
internal fun EditorConfirmationDialog(
    show: Boolean,
    title: String,
    message: String,
    confirmText: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    WindowDialog(
        show = show,
        title = title,
        motion = DialogMotion.Glass,
        onDismissRequest = onDismiss,
    ) {
        Column(Modifier.fillMaxWidth()) {
            Text(
                text = message,
                style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false).panelScroll(),
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                TextButton(
                    text = stringResource(R.string.editor_cancel),
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    insideMargin = PaddingValues(horizontal = 6.dp, vertical = 12.dp),
                )
                TextButton(
                    text = confirmText,
                    onClick = { if (show) onConfirm() },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(
                        color = MiuixTheme.colorScheme.error,
                        textColor = MiuixTheme.colorScheme.onError,
                    ),
                    insideMargin = PaddingValues(horizontal = 6.dp, vertical = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun EditorDeleteAction(label: String, message: String, onDelete: () -> Unit) {
    val focus = LocalFocusManager.current
    var confirming by remember { mutableStateOf(false) }
    EditorActionButton(
        text = label,
        role = GlassDialogButtonRole.Destructive,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        onClick = {
            focus.clearFocus()
            confirming = true
        },
    )
    EditorConfirmationDialog(
        show = confirming,
        title = label,
        message = message,
        confirmText = stringResource(R.string.editor_delete),
        onDismiss = { confirming = false },
        onConfirm = {
            confirming = false
            onDelete()
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditorIconPickerRow(
    packageName: String,
    fallbackLetter: String,
    customIconPath: String,
    onPickImage: () -> Unit,
    onFetchIcon: (() -> Unit)? = null,
    onClearIcon: () -> Unit,
    clearLabel: String = stringResource(R.string.editor_clear),
    useShellDefaultIcon: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (useShellDefaultIcon && customIconPath.isBlank()) {
            ShellShortcutIconView(size = 40.dp)
        } else {
            AppIconView(packageName, fallbackLetter, size = 40.dp, customIconPath = customIconPath)
        }
        FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SheetTextAction(stringResource(R.string.editor_change_icon), onPickImage)
            if (onFetchIcon != null) SheetTextAction(stringResource(R.string.editor_fetch_icon), onFetchIcon)
            if (customIconPath.isNotBlank()) SheetTextAction(clearLabel, onClearIcon)
        }
    }
}

@Composable
private fun EditorIconOptions(
    show: Boolean,
    packageName: String,
    fallbackLetter: String,
    iconPath: String,
    onIconPathChange: (String) -> Unit,
    onPickIcon: () -> Unit,
    onShowNotice: (String) -> Unit,
    url: String,
    isShortcut: Boolean,
    isShell: Boolean = false,
) {
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    var fetching by remember(show, packageName, url, iconPath, isShell) { mutableStateOf(false) }
    var failed by remember(packageName, url, iconPath, isShell) { mutableStateOf(false) }
    // Changing an input, clearing an icon or leaving the editor invalidates the in-flight result.
    LaunchedEffect(show, fetching, packageName, url, iconPath, isShell) {
        if (!show || !fetching) return@LaunchedEffect
        val path = try {
            when {
                packageName.isNotBlank() -> IconStorage.saveIconFromPackage(context, packageName, "app_$packageName")
                url.isNotBlank() && (!isShortcut || url.startsWith("http", true)) ->
                    IconStorage.fetchFaviconForUrl(context, url, fallbackLetter)
                else -> null
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
        fetching = false
        failed = path == null
        if (path != null) {
            onIconPathChange(path)
            onShowNotice(context.getString(R.string.editor_icon_fetched))
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        EditorIconPickerRow(
            packageName = packageName,
            fallbackLetter = fallbackLetter,
            customIconPath = iconPath,
            onPickImage = {
                fetching = false
                focus.clearFocus()
                onPickIcon()
            },
            onFetchIcon = if (isShell) null else {
                {
                    failed = false
                    fetching = true
                }
            },
            onClearIcon = {
                fetching = false
                onIconPathChange("")
            },
            clearLabel = stringResource(if (isShortcut) R.string.editor_shortcut_default_icon else R.string.editor_clear),
            useShellDefaultIcon = isShell,
        )
        if (fetching) EditorNote(stringResource(R.string.editor_fetching_icon))
        if (failed) {
            EditorNote(
                stringResource(if (isShortcut) R.string.editor_app_icon_unavailable else R.string.editor_icon_unavailable),
                isError = true,
            )
        }
    }
}

@Composable
internal fun EditorNote(text: String, isError: Boolean = false) {
    Text(
        text = text,
        style = MiuixTheme.textStyles.footnote1,
        color = if (isError) MiuixTheme.colorScheme.error else MiuixTheme.colorScheme.onSurfaceVariantSummary,
        modifier = Modifier.padding(horizontal = 4.dp).then(
            if (isError) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier,
        ),
    )
}

@Composable
internal fun EditorField(
    state: TextFieldState,
    label: String,
    maxLines: Int = 1,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    hint: String? = null,
    errorMessage: String? = null,
    revealError: Int = 0,
) {
    val requester = remember { BringIntoViewRequester() }
    // The floating label in rc07 has a fixed vertical offset. At large font sizes, give it its own line.
    val separateLabel = LocalDensity.current.fontScale > 1.2f
    Column(
        modifier = Modifier.fillMaxWidth().bringIntoViewRequester(requester),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (separateLabel) EditorNote(label)
        GlassTextField(
            state = state,
            label = if (separateLabel) "" else label,
            lineLimits = if (maxLines == 1) TextFieldLineLimits.SingleLine else TextFieldLineLimits.MultiLine(maxHeightInLines = maxLines),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
            modifier = Modifier.fillMaxWidth().semantics {
                if (separateLabel) contentDescription = label
                if (errorMessage != null) error(errorMessage)
            },
        )
        if (errorMessage != null) {
            EditorNote(errorMessage, isError = true)
            LaunchedEffect(revealError) {
                if (revealError > 0) requester.bringIntoView()
            }
        } else if (hint != null) {
            EditorNote(hint)
        }
    }
}

@Composable
internal fun EditorForm(
    innerPadding: PaddingValues,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val focus = LocalFocusManager.current
    Column(Modifier.editorSheetBody(innerPadding).padding(bottom = 12.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth().weight(1f, fill = false).panelScroll()
                .padding(top = 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            content()
        }
        EditorDialogActionRow(
            enabled = enabled,
            onCancel = {
                focus.clearFocus()
                onDismiss()
            },
            onConfirm = {
                focus.clearFocus()
                onConfirm()
            },
        )
    }
}

// rc07 GlassTextField doesn't provide a secure input mode. Keep its tokens and use Foundation's
// secure editor rather than just drawing bullets over a field that still permits copying.
@Composable
private fun CredentialField(
    state: TextFieldState,
    label: String,
    imeAction: ImeAction,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val colors = GlassTextFieldDefaults.textFieldColors()
    val radius = GlassTextFieldDefaults.CornerRadius
    val margin = GlassTextFieldDefaults.InsideMargin
    var focused by remember { mutableStateOf(false) }
    EditorNote(label)
    BasicSecureTextField(
        state = state,
        enabled = enabled,
        textObfuscationMode = TextObfuscationMode.Hidden,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false, imeAction = imeAction),
        textStyle = MiuixTheme.textStyles.main.copy(color = MiuixTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(colors.borderColor),
        modifier = modifier.fillMaxWidth().semantics { contentDescription = label }
            .onFocusChanged { focused = it.isFocused }
            .squircleBackground(colors.backgroundColor, radius)
            .then(if (focused) Modifier.squircleBorder(2.dp, colors.borderColor, radius) else Modifier)
            .padding(horizontal = margin.width, vertical = margin.height),
    )
}

@Composable
fun DualFieldCredentialDialog(
    show: Boolean,
    backdrop: Backdrop?,
    title: String,
    summary: String,
    firstLabel: String,
    secondLabel: String,
    firstValue: String,
    secondValue: String,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
    onSave: (String, String) -> Unit,
) {
    GlassDialog(
        show = show, onDismissRequest = onDismiss, onDismissFinished = onDismissFinished,
        backdrop = backdrop, title = title,
    ) {
        // Never serialize credential drafts into the activity's saved-state Bundle.
        val first = remember { TextFieldState(firstValue) }
        val second = remember { TextFieldState(secondValue) }
        val requester = remember { FocusRequester() }
        var attempted by remember { mutableStateOf(false) }
        val incomplete = first.text.isBlank() != second.text.isBlank()
        // Re-initialize from persisted values and clear stale errors on every explicit open.
        LaunchedEffect(show) {
            if (show) {
                first.setTextAndPlaceCursorAtEnd(firstValue)
                second.setTextAndPlaceCursorAtEnd(secondValue)
                attempted = false
                withFrameNanos { }
                requester.requestFocus()
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth().panelScroll(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = summary,
                style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            )
            CredentialField(first, firstLabel, ImeAction.Next, enabled = show, Modifier.focusRequester(requester))
            CredentialField(second, secondLabel, ImeAction.Done, enabled = show)
            if (attempted && incomplete) EditorNote(stringResource(R.string.editor_credentials_incomplete), isError = true)
            EditorDialogActionRow(
                enabled = show,
                modifier = Modifier.padding(top = 16.dp),
                onCancel = onDismiss,
                onConfirm = {
                    attempted = true
                    if (show && !incomplete) onSave(first.text.toString().trim(), second.text.toString().trim())
                },
            )
        }
    }
}

private fun String.missingWebHost(): Boolean =
    (startsWith("https://", true) || startsWith("http://", true)) && Uri.parse(this).host.isNullOrBlank()

@OptIn(ExperimentalLayoutApi::class)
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
    val adding = editingEngineId.isBlank()
    GlassBottomSheet(
        show = show,
        onDismissRequest = onDismiss,
        onDismissFinished = onDismissFinished,
        backdrop = backdrop,
        title = stringResource(if (adding) R.string.editor_engine_add else R.string.editor_engine_edit),
    ) { innerPadding ->
        var attempts by remember(editingEngineId) { mutableIntStateOf(0) }
        val existing = engines.firstOrNull { it.id == editingEngineId }
        val name = nameState.text.toString().trim()
        val url = urlState.text.toString().trim()
        val rawTag = tagState.text.toString()
        val tag = EngineTags.normalize(rawTag)
        val tagError = when {
            rawTag.isBlank() -> null
            !EngineTags.isValid(tag) -> stringResource(R.string.editor_engine_tag_invalid)
            engines.any { it.id != editingEngineId && it.tag == tag } -> stringResource(R.string.editor_engine_tag_used, tag)
            else -> null
        }
        val invalidUrl = url.isEmpty() || url.missingWebHost()
        EditorForm(
            innerPadding = innerPadding,
            enabled = show,
            onDismiss = onDismiss,
            onConfirm = {
                if (name.isEmpty() || invalidUrl || tagError != null) {
                    attempts++
                } else if (show) {
                    onSave(
                        SearchEngine(
                            id = editingEngineId,
                            name = name,
                            urlTemplate = url,
                            shortLabel = existing?.shortLabel ?: name.take(2),
                            tag = tag,
                            enabled = existing?.enabled ?: true,
                            customIconPath = iconPathDraft,
                        ),
                    )
                }
            },
        ) {
            if (adding) {
                val presets = remember(engines) {
                    DefaultPresets.defaultEngines.filter { preset ->
                        (preset.id == "google" || preset.id == "gtranslate") && engines.none { it.tag == preset.tag }
                    }
                }
                if (presets.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        presets.forEach { preset ->
                            SheetTextAction(
                                text = stringResource(R.string.editor_engine_preset, preset.name, preset.tag),
                                onClick = {
                                    nameState.setTextAndPlaceCursorAtEnd(preset.name)
                                    urlState.setTextAndPlaceCursorAtEnd(preset.urlTemplate)
                                    tagState.setTextAndPlaceCursorAtEnd(preset.tag)
                                },
                            )
                        }
                    }
                }
            }
            EditorField(
                nameState, stringResource(R.string.editor_engine_name),
                errorMessage = if (attempts > 0 && name.isEmpty()) stringResource(R.string.editor_engine_name_required) else null,
                revealError = attempts,
            )
            EditorField(
                urlState, stringResource(R.string.editor_engine_template),
                maxLines = 3,
                keyboardType = KeyboardType.Uri,
                hint = stringResource(R.string.editor_engine_template_hint),
                errorMessage = if (attempts > 0 && invalidUrl) stringResource(R.string.editor_engine_template_required) else null,
                revealError = if (name.isNotEmpty()) attempts else 0,
            )
            EditorField(
                tagState, stringResource(R.string.editor_engine_tag),
                imeAction = ImeAction.Done,
                errorMessage = tagError,
                revealError = if (name.isNotEmpty() && !invalidUrl) attempts else 0,
            )
            EditorIconOptions(
                show = show,
                packageName = "",
                fallbackLetter = name.ifBlank { stringResource(R.string.editor_engine_icon_letter) },
                iconPath = iconPathDraft,
                onIconPathChange = onIconPathChange,
                onPickIcon = onPickIcon,
                onShowNotice = onShowNotice,
                url = url,
                isShortcut = false,
            )
            if (!adding) {
                EditorDeleteAction(
                    label = stringResource(R.string.editor_engine_delete),
                    message = stringResource(R.string.editor_engine_delete_message, existing?.name ?: name),
                    onDelete = { onDelete(editingEngineId) },
                )
            }
        }
    }
}

@Composable
internal fun ShellCommandField(state: TextFieldState, showError: Boolean, revealError: Int) {
    EditorField(
        state, stringResource(R.string.editor_shortcut_shell),
        maxLines = 4,
        imeAction = ImeAction.Default,
        hint = stringResource(R.string.editor_shortcut_shell_hint),
        errorMessage = if (showError) stringResource(R.string.editor_shortcut_shell_required) else null,
        revealError = revealError,
    )
    EditorNote(stringResource(R.string.editor_shortcut_shell_help))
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
    val adding = editingShortcutId.isBlank()
    val originalName = remember(editingShortcutId) { nameState.text.toString() }
    GlassBottomSheet(
        show = show,
        onDismissRequest = onDismiss,
        onDismissFinished = onDismissFinished,
        backdrop = backdrop,
        title = stringResource(if (adding) R.string.editor_shortcut_add else R.string.editor_shortcut_edit),
    ) { innerPadding ->
        val focus = LocalFocusManager.current
        val isShell = shortcutType == ShortcutType.SHELL
        var attempts by remember(editingShortcutId, shortcutType) { mutableIntStateOf(0) }
        val name = nameState.text.toString().trim()
        val pkg = if (isShell) "" else pkgState.text.toString().trim()
        val uri = if (isShell) "" else uriState.text.toString().trim()
        val command = if (isShell) shellCommandState.text.toString().trim() else ""
        val invalidTarget = if (isShell) command.isEmpty() else uri.isEmpty() || uri.missingWebHost()
        EditorForm(
            innerPadding = innerPadding,
            enabled = show,
            onDismiss = onDismiss,
            onConfirm = {
                if (name.isEmpty() || invalidTarget) {
                    attempts++
                } else if (show) {
                    onSave(
                        AppShortcutItem(
                            id = editingShortcutId,
                            name = name,
                            category = categoryState.text.toString().trim().ifBlank { if (isShell) "Shell" else "自定义" },
                            packageName = pkg,
                            uri = uri,
                            customIconPath = iconPathDraft,
                            type = shortcutType,
                            shellCommand = command,
                        ),
                    )
                }
            },
        ) {
            SheetGlassTabRow(
                tabs = listOf(stringResource(R.string.editor_shortcut_uri_tab), stringResource(R.string.editor_shortcut_shell)),
                selectedIndex = if (isShell) 1 else 0,
                onSelect = {
                    focus.clearFocus()
                    onShortcutTypeChange(if (it == 1) ShortcutType.SHELL else ShortcutType.URI)
                },
                backdrop = backdrop,
                modifier = Modifier.fillMaxWidth(),
            )
            EditorField(
                nameState, stringResource(R.string.editor_shortcut_name),
                errorMessage = if (attempts > 0 && name.isEmpty()) stringResource(R.string.editor_shortcut_name_required) else null,
                revealError = attempts,
            )
            EditorField(categoryState, stringResource(R.string.editor_shortcut_group))
            val revealTarget = if (name.isNotEmpty()) attempts else 0
            if (isShell) {
                ShellCommandField(shellCommandState, attempts > 0 && invalidTarget, revealTarget)
            } else {
                EditorField(pkgState, stringResource(R.string.editor_shortcut_package), keyboardType = KeyboardType.Ascii)
                EditorField(
                    uriState, stringResource(R.string.editor_shortcut_uri),
                    maxLines = 3,
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Done,
                    hint = stringResource(R.string.editor_shortcut_uri_hint),
                    errorMessage = if (attempts > 0 && invalidTarget) stringResource(R.string.editor_shortcut_uri_required) else null,
                    revealError = revealTarget,
                )
            }
            EditorIconOptions(
                show = show,
                packageName = pkg,
                fallbackLetter = name.ifBlank { stringResource(R.string.editor_shortcut_icon_letter) },
                iconPath = iconPathDraft,
                onIconPathChange = onIconPathChange,
                onPickIcon = onPickIcon,
                onShowNotice = onShowNotice,
                url = uri,
                isShortcut = true,
                isShell = isShell,
            )
            if (!adding) {
                EditorDeleteAction(
                    label = stringResource(R.string.editor_shortcut_delete),
                    message = stringResource(R.string.editor_shortcut_delete_message, originalName),
                    onDelete = { onDelete(editingShortcutId) },
                )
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
    onDismissFinished: () -> Unit,
    onTogglePinApp: (String) -> Unit,
    onToggleHideApp: (String) -> Unit,
    onCommitPinnedAppsOrder: (List<String>) -> Unit,
) {
    val queryState = rememberTextFieldState()
    var sorting by remember { mutableStateOf(false) }
    GlassBottomSheet(
        show = show,
        onDismissRequest = onDismiss,
        onDismissFinished = {
            if (!show) {
                sorting = false
                queryState.setTextAndPlaceCursorAtEnd("")
                onDismissFinished()
            }
        },
        backdrop = backdrop,
        title = stringResource(R.string.editor_app_manager),
        allowDismiss = !sorting,
        enableNestedScroll = !sorting,
    ) { innerPadding ->
        val pinned = remember(allApps) { allApps.filter { it.isPinned }.sortedBy { it.pinOrder } }
        val focus = LocalFocusManager.current
        val listState = rememberLazyListState()
        val sortState = rememberLazyListState()
        val query = queryState.text.toString()
        val filtered = rememberFilteredAppsForWheelPicker(allApps, query)
        LaunchedEffect(pinned.size) { if (pinned.size < 2) sorting = false }
        LaunchedEffect(query) { listState.scrollToItem(0) }
        BackHandler(enabled = show && sorting) { sorting = false }

        Column(Modifier.editorSheetBody(innerPadding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (sorting) {
                PinnedAppsHeader(pinned.size, sorting = true) { sorting = false }
            } else {
                SheetFilterField(queryState, stringResource(R.string.editor_app_filter))
            }
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false).overScrollVertical(),
                state = if (sorting) sortState else listState,
                overscrollEffect = null,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                if (sorting) {
                    item(key = "sort", contentType = "sort") {
                        SmoothReorderColumn(
                            items = pinned,
                            itemKey = { it.packageName },
                            onReorderCommit = { order -> onCommitPinnedAppsOrder(order.map { it.packageName }) },
                            itemSpacing = 8.dp,
                            highlightDraggingBg = false,
                            modifier = Modifier.fillMaxWidth(),
                        ) { app, _, dragHandle ->
                            SheetSelectableRowCard(
                                title = app.label,
                                subtitle = app.packageName,
                                leading = { AppIconView(app.packageName, app.label, size = 40.dp) },
                                trailing = dragHandle,
                            )
                        }
                    }
                } else {
                    if (pinned.isNotEmpty() && query.isBlank()) {
                        item(key = "pinned_header", contentType = "header") {
                            PinnedAppsHeader(pinned.size, sorting = false) {
                                focus.clearFocus()
                                sorting = true
                            }
                        }
                        items(pinned, key = { "pin_${it.packageName}" }, contentType = { "pinned" }) { app ->
                            SheetSelectableRowCard(
                                title = app.label,
                                subtitle = app.packageName,
                                leading = { AppIconView(app.packageName, app.label, size = 40.dp) },
                                trailing = {
                                    SheetTextAction(stringResource(R.string.editor_app_unpin), { onTogglePinApp(app.packageName) })
                                },
                            )
                        }
                    }
                    if (filtered.isEmpty()) {
                        item(key = "empty", contentType = "empty") { EditorNote(stringResource(R.string.editor_app_empty)) }
                    } else {
                        item(key = "results", contentType = "header") {
                            SmallTitle(
                                text = stringResource(if (query.isBlank()) R.string.editor_all_apps else R.string.editor_found_apps, filtered.size),
                                insideMargin = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                            )
                        }
                        items(filtered, key = { "app_${it.packageName}" }, contentType = { "app" }) { app ->
                            SheetRowWithActions(
                                title = app.label,
                                subtitle = if (app.isHidden) stringResource(R.string.editor_app_hidden, app.packageName) else app.packageName,
                                leading = { AppIconView(app.packageName, app.label, size = 40.dp) },
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SheetTextAction(
                                        text = stringResource(if (app.isPinned) R.string.editor_app_unpin else R.string.editor_app_pin),
                                        onClick = { onTogglePinApp(app.packageName) },
                                        primary = app.isPinned,
                                    )
                                    SheetTextAction(
                                        text = stringResource(if (app.isHidden) R.string.editor_app_show else R.string.editor_app_hide),
                                        onClick = { onToggleHideApp(app.packageName) },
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

@Composable
private fun PinnedAppsHeader(count: Int, sorting: Boolean, onToggle: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        SmallTitle(
            text = stringResource(R.string.editor_pinned_apps, count),
            modifier = Modifier.weight(1f),
            insideMargin = PaddingValues(4.dp),
        )
        if (count > 1) ReorderModeButton(isReordering = sorting, onToggle = onToggle)
    }
}
