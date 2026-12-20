package com.searchevo.miuix.ui.screens

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.searchevo.miuix.data.AppShortcutItem
import com.searchevo.miuix.data.ContactItem
import com.searchevo.miuix.data.CopyDirectMatch
import com.searchevo.miuix.data.EngineTags
import com.searchevo.miuix.data.InstalledApp
import com.searchevo.miuix.data.LocalFileItem
import com.searchevo.miuix.data.LocalSearchIndex
import com.searchevo.miuix.data.SearchEngine
import com.searchevo.miuix.data.SearchFilterTab
import com.searchevo.miuix.data.SearchSectionType
import com.searchevo.miuix.data.SmsItem
import com.searchevo.miuix.data.SuggestionFetcher
import com.searchevo.miuix.data.SuggestionSourceOption
import com.searchevo.miuix.data.SystemSettingItem
import com.searchevo.miuix.data.UserSettings
import com.searchevo.miuix.data.orderedEnabledSearchSections
import com.searchevo.miuix.data.sortedEngines
import com.searchevo.miuix.ui.SearchUiState
import com.searchevo.miuix.ui.isDirectSearchUrl
import com.searchevo.miuix.ui.components.AppIconView
import com.searchevo.miuix.ui.components.ShortcutIconView
import com.searchevo.miuix.ui.components.BrowserEntryResultRow
import com.searchevo.miuix.ui.components.ContactResultRow
import com.searchevo.miuix.ui.components.EngineItemChip
import com.searchevo.miuix.ui.components.EngineTagHintsRow
import com.searchevo.miuix.ui.components.EvoIcons
import com.searchevo.miuix.ui.components.EvoInsertArrowIcon
import com.searchevo.miuix.ui.components.EvoSymbolIcon
import com.searchevo.miuix.ui.components.GroupedCardItemContainer
import com.searchevo.miuix.ui.components.LocalFileResultRow
import com.searchevo.miuix.ui.components.SymbolBadge
import com.searchevo.miuix.ui.components.SystemSettingResultRow
import com.searchevo.miuix.ui.components.TaggedEngineResultRow
import com.searchevo.miuix.ui.submitSearch
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.glass.GlassMotion
import top.yukonga.miuix.kmp.glass.GlassScrollableTabRow
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Calculator
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Clear
import top.yukonga.miuix.kmp.icon.symbol.CollapseList
import top.yukonga.miuix.kmp.icon.symbol.Contacts
import top.yukonga.miuix.kmp.icon.symbol.Copy
import top.yukonga.miuix.kmp.icon.symbol.Cut
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.ExpandList
import top.yukonga.miuix.kmp.icon.symbol.File
import top.yukonga.miuix.kmp.icon.symbol.FreezePanes
import top.yukonga.miuix.kmp.icon.symbol.Link
import top.yukonga.miuix.kmp.icon.symbol.Messages
import top.yukonga.miuix.kmp.icon.symbol.OpenWithOtherApp
import top.yukonga.miuix.kmp.icon.symbol.Paste
import top.yukonga.miuix.kmp.icon.symbol.Pin
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.icon.symbol.Scan
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SearchScreen(
    state: SearchUiState,
    queryField: TextFieldState,
    settings: UserSettings,
    filterTabs: List<SearchFilterTab>,
    onSelectFilter: (SearchFilterTab) -> Unit,
    topPadding: Dp,
    bottomPadding: Dp,
    scrollBehavior: ScrollBehavior,
    onQueryChange: (String) -> Unit,
    onShowNotice: (String) -> Unit = {},
    onLaunchApp: (InstalledApp) -> Unit,
    onLongPressApp: (InstalledApp) -> Unit,
    onOpenAppManager: () -> Unit,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onSearchEngine: (SearchEngine, String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onLaunchCopyDirect: (CopyDirectMatch) -> Unit,
    onDialPhone: (String) -> Unit,
    onOpenContactCard: (Long) -> Unit,
    onCopyText: (String, String) -> Unit,
    onOpenQrScan: () -> Unit,
    onOpenJieba: (String) -> Unit,
    onSyncBrowser: () -> Unit,
    onClearHistory: () -> Unit,
    onRefreshContacts: () -> Unit,
    onOpenSystemSetting: (SystemSettingItem) -> Unit,
    onOpenLocalFile: (LocalFileItem) -> Unit,
    onPermissionsChanged: () -> Unit,
) {
    val context = LocalContext.current
    val sortedEngines = remember(settings.engines, settings.pinnedEngineIds, settings.engineUsageCounts) {
        settings.sortedEngines()
    }
    val enabledEngines = remember(sortedEngines) { sortedEngines.filter { it.enabled } }
    val pinnedShortcutSet = remember(settings.pinnedShortcutIds) { settings.pinnedShortcutIds.toSet() }
    val taggedPair = state.taggedEngine
    val tagHints = remember(state.query, sortedEngines) {
        EngineTags.suggest(state.query, sortedEngines)
    }
    var expandAllHomeApps by remember { mutableStateOf(false) }
    var liveSuggestions by remember { mutableStateOf<List<String>>(emptyList()) }

    LaunchedEffect(state.query, taggedPair, state.isUrlQuery, settings.suggestionSource) {
        liveSuggestions = emptyList()
        val q = state.query.trim()
        if (q.isEmpty() || q.startsWith('-') || taggedPair != null || state.isUrlQuery ||
            settings.suggestionSource == SuggestionSourceOption.OFF
        ) return@LaunchedEffect
        delay(170)
        liveSuggestions = SuggestionFetcher.fetch(q, settings.suggestionSource, limit = 5)
    }

    var hasContactsPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasSmsPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED
        )
    }
    val requiredFilePerms = remember { LocalSearchIndex.localFileReadPermissions() }
    var hasFilesPerm by remember { mutableStateOf(LocalSearchIndex.hasLocalFilePermission(context)) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val contacts = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        val sms = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED
        val files = LocalSearchIndex.hasLocalFilePermission(context)
        if (contacts != hasContactsPerm || sms != hasSmsPerm || files != hasFilesPerm) {
            hasContactsPerm = contacts
            hasSmsPerm = sms
            hasFilesPerm = files
            onPermissionsChanged()
        }
    }

    val contactsPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasContactsPerm = granted
        if (granted) onPermissionsChanged()
    }
    val smsPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasSmsPerm = granted
        if (granted) onPermissionsChanged()
    }
    val filesPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        hasFilesPerm = LocalSearchIndex.hasLocalFilePermission(context)
        onPermissionsChanged()
    }

    val cardModifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp)
        .padding(bottom = 12.dp)

    val activeFilter = state.filter
    val activeSections = remember(activeFilter, settings.sectionOrder, settings.disabledSections, settings.enableContactsSearch, settings.enableSmsSearch) {
        activeFilter.section?.let { sec ->
            if (sec in settings.orderedEnabledSearchSections()) listOf(sec) else emptyList()
        } ?: settings.orderedEnabledSearchSections()
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp)
                .scrollEndHaptic()
                .overScrollVertical(onOffsetChanged = { scrollBehavior.state.overscrollOffset = it })
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(
                top = topPadding + 4.dp,
                bottom = bottomPadding + 16.dp,
            ),
        ) {
            // === UNIFIED HYPEROS SEARCH BAR & ENGINE PILL CARD ===
            item(key = "search_input", contentType = "search_input") {
                Card(modifier = cardModifier) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        TextField(
                            state = queryField,
                            label = "全局搜索",
                            useLabelAsPlaceholder = true,
                            lineLimits = TextFieldLineLimits.SingleLine,
                            cornerRadius = 12.dp,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            onKeyboardAction = {
                                state.submitSearch(
                                    input = queryField.text.toString(),
                                    engines = sortedEngines,
                                    enterOpensFirstResult = settings.enterOpensFirstResult &&
                                        SearchSectionType.APPS !in settings.disabledSections,
                                    onLaunchApp = onLaunchApp,
                                    onOpenUrl = onOpenUrl,
                                    onSearchEngine = onSearchEngine,
                                )
                            },
                            leadingIcon = {
                                EvoSymbolIcon(
                                    symbol = MiuixIcons.Symbol.Search,
                                    contentDescription = null,
                                    tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                    size = EvoIcons.SizeAction,
                                    modifier = Modifier.padding(start = 12.dp, end = 4.dp),
                                )
                            },
                            trailingIcon = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(end = 4.dp),
                                ) {
                                    if (queryField.text.isNotEmpty()) {
                                        IconButton(
                                            onClick = { onQueryChange("") },
                                            minWidth = 34.dp,
                                            minHeight = 34.dp,
                                        ) {
                                            EvoSymbolIcon(
                                                symbol = MiuixIcons.Symbol.Clear,
                                                contentDescription = "清除",
                                                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                                size = EvoIcons.SizeRow,
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { onOpenJieba(state.query) },
                                        minWidth = 34.dp,
                                        minHeight = 34.dp,
                                    ) {
                                        EvoSymbolIcon(
                                            symbol = MiuixIcons.Symbol.Cut,
                                            contentDescription = "分词",
                                            tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                            size = EvoIcons.SizeRow,
                                        )
                                    }
                                    IconButton(
                                        onClick = onOpenQrScan,
                                        minWidth = 34.dp,
                                        minHeight = 34.dp,
                                    ) {
                                        EvoSymbolIcon(
                                            symbol = MiuixIcons.Symbol.Scan,
                                            contentDescription = "扫码",
                                            tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                            size = EvoIcons.SizeRow,
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )

                        // Quick Search Engine Bar
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(enabledEngines, key = { it.id }) { engine ->
                                EngineItemChip(
                                    engine = engine,
                                    displayMode = settings.engineDisplayMode,
                                    containerColor = MiuixTheme.colorScheme.secondaryContainer,
                                    contentColor = MiuixTheme.colorScheme.onSecondaryContainer,
                                    onClick = {
                                        val input = queryField.text.toString()
                                        val q = EngineTags.resolve(input, settings.engines)?.second ?: input.trim()
                                        val effectiveQuery = q.ifEmpty {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            val clip = clipboard?.primaryClip
                                            if (clip == null || clip.itemCount == 0) "" else {
                                                clip.getItemAt(0).coerceToText(context)?.toString()?.trim().orEmpty()
                                            }
                                        }
                                        if (effectiveQuery.isEmpty()) {
                                            onShowNotice("剪贴板为空")
                                        } else {
                                            onSearchEngine(engine, effectiveQuery)
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }

            if (filterTabs.size > 1) {
                item(key = "search_filter_tabs", contentType = "tabs") {
                    GlassScrollableTabRow(
                        tabs = filterTabs.map { it.title },
                        selectedIndex = filterTabs.indexOf(activeFilter).coerceAtLeast(0),
                        onSelect = { idx -> filterTabs.getOrNull(idx)?.let(onSelectFilter) },
                        backdrop = null,
                        surfaceAlpha = 0f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                    )
                }
            }

            // === CLASSIC -TAG ENGINE LAUNCH & AUTOCOMPLETE HINTS ===
            if (taggedPair != null) {
                item(key = "tagged_engine_launch", contentType = "card") {
                    val (engine, query) = taggedPair
                    Card(
                        modifier = cardModifier.animateItem(
                            fadeInSpec = GlassMotion.fadeIn(),
                            fadeOutSpec = GlassMotion.fadeOut(),
                            placementSpec = GlassMotion.default(),
                        ),
                    ) {
                        TaggedEngineResultRow(engine, query, onClick = { onSearchEngine(engine, query) })
                    }
                }
            } else if (tagHints.isNotEmpty()) {
                item(key = "tag_hints", contentType = "tags") {
                    EngineTagHintsRow(
                        engines = tagHints,
                        onSelect = { onQueryChange("-${it.tag} ") },
                        modifier = Modifier.padding(bottom = 12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                    )
                }
            }

            // === LIVE UTF-8 WEB SUGGESTIONS CARD (Google / Bing / Baidu) ===
            if (taggedPair == null && tagHints.isEmpty() && state.query.isNotBlank() && liveSuggestions.isNotEmpty()) {
                item(key = "live_suggestions") {
                    val defaultEngine = enabledEngines.firstOrNull()
                    Card(
                        modifier = cardModifier.animateItem(
                            fadeInSpec = GlassMotion.fadeIn(),
                            fadeOutSpec = GlassMotion.fadeOut(),
                            placementSpec = GlassMotion.default(),
                        ),
                    ) {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            liveSuggestions.forEach { sug ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (defaultEngine != null) onSearchEngine(defaultEngine, sug)
                                            else onQueryChange(sug)
                                        }
                                        .padding(horizontal = 16.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    EvoSymbolIcon(
                                        symbol = MiuixIcons.Symbol.Search,
                                        contentDescription = null,
                                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        size = EvoIcons.SizeInline,
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = sug,
                                        style = MiuixTheme.textStyles.body2,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .clickable { onQueryChange(sug) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        EvoInsertArrowIcon(
                                            tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                            size = EvoIcons.SizeInline,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // === SMART CLIPBOARD BAR ===
            if (settings.enableClipboardHint && state.query.isBlank() && state.clipboardText.isNotBlank()) {
                item(key = "clipboard_bar") {
                    val clip = state.clipboardText
                    val directMatch = state.clipboardDirectMatch?.takeIf { it.sourceText == clip }
                    val isClipUrl = clip.isDirectSearchUrl(allowBareDomain = false)
                    Card(
                        modifier = cardModifier.animateItem(
                            fadeInSpec = GlassMotion.fadeIn(),
                            fadeOutSpec = GlassMotion.fadeOut(),
                            placementSpec = GlassMotion.default(),
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onQueryChange(clip) }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SymbolBadge(symbol = MiuixIcons.Symbol.Paste, size = 34.dp, iconSize = 18.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = clip,
                                    style = MiuixTheme.textStyles.body2,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            if (directMatch != null) {
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(MiuixTheme.colorScheme.primaryContainer, CircleShape)
                                        .clickable { onLaunchCopyDirect(directMatch) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    EvoSymbolIcon(
                                        symbol = MiuixIcons.Symbol.OpenWithOtherApp,
                                        contentDescription = null,
                                        tint = MiuixTheme.colorScheme.onPrimaryContainer,
                                        size = EvoIcons.SizeInline,
                                    )
                                    Text(
                                        text = directMatch.appName,
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = MiuixTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            if (isClipUrl) onOpenUrl(clip) else onOpenJieba(clip)
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    EvoSymbolIcon(
                                        symbol = if (isClipUrl) MiuixIcons.Symbol.OpenWithOtherApp else MiuixIcons.Symbol.Cut,
                                        contentDescription = if (isClipUrl) "打开链接" else "分词",
                                        tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                        size = EvoIcons.SizeRow,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // === INSTANT CALCULATOR CARD ===
            if (state.calcResult != null) {
                item(key = "calc_result") {
                    Card(
                        modifier = cardModifier.animateItem(
                            fadeInSpec = GlassMotion.fadeIn(),
                            fadeOutSpec = GlassMotion.fadeOut(),
                            placementSpec = GlassMotion.default(),
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onCopyText("计算结果", state.calcResult) }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SymbolBadge(symbol = MiuixIcons.Symbol.Calculator, size = 34.dp, iconSize = 18.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "= ${state.calcResult}",
                                style = MiuixTheme.textStyles.title2,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .clickable { onCopyText("计算结果", state.calcResult) },
                                contentAlignment = Alignment.Center,
                            ) {
                                EvoSymbolIcon(
                                    symbol = MiuixIcons.Symbol.Copy,
                                    contentDescription = "复制计算结果",
                                    tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                    size = EvoIcons.SizeRow,
                                )
                            }
                        }
                    }
                }
            }

            // === DIRECT URL CARD ===
            if (state.isUrlQuery && state.query.isNotBlank()) {
                item(key = "url_direct") {
                    Card(
                        modifier = cardModifier.animateItem(
                            fadeInSpec = GlassMotion.fadeIn(),
                            fadeOutSpec = GlassMotion.fadeOut(),
                            placementSpec = GlassMotion.default(),
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenUrl(state.query.trim()) }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SymbolBadge(symbol = MiuixIcons.Symbol.Link, size = 34.dp, iconSize = 18.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = state.query.trim(),
                                style = MiuixTheme.textStyles.body1,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(8.dp))
                            EvoSymbolIcon(
                                symbol = MiuixIcons.Symbol.OpenWithOtherApp,
                                contentDescription = "直达网址",
                                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                size = EvoIcons.SizeRow,
                            )
                        }
                    }
                }
            }

            // === RECENT SEARCH HISTORY ===
            if (state.query.isBlank() && activeFilter == SearchFilterTab.ALL && settings.searchHistory.isNotEmpty()) {
                item(key = "history_title") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        SmallTitle(text = "最近搜索")
                        Box(
                            modifier = Modifier
                                .padding(end = 16.dp)
                                .size(32.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onClearHistory),
                            contentAlignment = Alignment.Center,
                        ) {
                            EvoSymbolIcon(
                                symbol = MiuixIcons.Symbol.Delete,
                                contentDescription = "清空历史",
                                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                size = EvoIcons.SizeRow,
                            )
                        }
                    }
                }
                item(key = "history") {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(settings.searchHistory, key = { it }) { itemText ->
                            Box(
                                modifier = Modifier
                                    .squircleClip(12.dp)
                                    .squircleBackground(MiuixTheme.colorScheme.surfaceContainer, 12.dp)
                                    .clickable { onQueryChange(itemText) }
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                            ) {
                                Text(
                                    text = itemText,
                                    style = MiuixTheme.textStyles.footnote1,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            // === DYNAMIC USER-ORDERED SEARCH SECTIONS ===
            for (section in activeSections) {
                when (section) {
                    SearchSectionType.APPS -> {
                        val cols = settings.appGridColumns.coerceIn(4, 6)
                        val isHomeGrid = state.query.isBlank() && activeFilter == SearchFilterTab.ALL
                        val displayApps = if (!isHomeGrid || expandAllHomeApps) {
                            state.apps
                        } else {
                            state.apps.take(settings.homeAppCount)
                        }

                        item(key = "apps_header") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                SmallTitle(
                                    text = if (state.query.isBlank()) "常用应用 (${state.apps.size})" else "匹配应用 (${state.apps.size})"
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier.padding(end = 16.dp),
                                ) {
                                    if (isHomeGrid && state.apps.size > settings.homeAppCount) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .clickable { expandAllHomeApps = !expandAllHomeApps },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            EvoSymbolIcon(
                                                symbol = if (expandAllHomeApps) MiuixIcons.Symbol.CollapseList else MiuixIcons.Symbol.ExpandList,
                                                contentDescription = if (expandAllHomeApps) "收起" else "展开",
                                                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                                size = EvoIcons.SizeRow,
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .clickable(onClick = onOpenAppManager),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        EvoSymbolIcon(
                                            symbol = MiuixIcons.Symbol.Tune,
                                            contentDescription = "管理应用",
                                            tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                            size = EvoIcons.SizeRow,
                                        )
                                    }
                                }
                            }
                        }

                        if (displayApps.isEmpty()) {
                            item(key = "apps_empty") {
                                Card(modifier = cardModifier) {
                                    Text(
                                        text = if (state.isLoadingApps) "正在建立应用拼音索引…" else "未找到匹配的应用",
                                        style = MiuixTheme.textStyles.body2,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        modifier = Modifier.padding(16.dp),
                                    )
                                }
                            }
                        } else if (isHomeGrid) {
                            item(key = "apps_grid") {
                                Card(
                                    modifier = cardModifier.animateItem(
                                        fadeInSpec = GlassMotion.fadeIn(),
                                        fadeOutSpec = GlassMotion.fadeOut(),
                                        placementSpec = GlassMotion.default(),
                                    ),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(14.dp),
                                    ) {
                                        displayApps.chunked(cols).forEach { rowApps ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceEvenly,
                                            ) {
                                                rowApps.forEach { app ->
                                                    Column(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clip(RoundedCornerShape(14.dp))
                                                            .combinedClickable(
                                                                onClick = { onLaunchApp(app) },
                                                                onLongClick = { onLongPressApp(app) },
                                                            )
                                                            .padding(vertical = 4.dp, horizontal = 2.dp),
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                    ) {
                                                        Box {
                                                            AppIconView(
                                                                packageName = app.packageName,
                                                                fallbackLetter = app.label,
                                                                size = if (cols >= 6) 42.dp else 48.dp,
                                                                modifier = if (app.isFrozen) Modifier.alpha(0.54f) else Modifier,
                                                            )
                                                            if (app.isPinned) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .align(Alignment.TopEnd)
                                                                        .size(16.dp)
                                                                        .clip(CircleShape)
                                                                        .background(MiuixTheme.colorScheme.secondaryContainer),
                                                                    contentAlignment = Alignment.Center,
                                                                ) {
                                                                    EvoSymbolIcon(
                                                                        symbol = MiuixIcons.Symbol.Pin,
                                                                        contentDescription = "已置顶",
                                                                        tint = MiuixTheme.colorScheme.onSecondaryContainer,
                                                                        size = EvoIcons.SizeMicro,
                                                                    )
                                                                }
                                                            }
                                                            if (app.isFrozen) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .align(Alignment.BottomEnd)
                                                                        .size(17.dp)
                                                                        .clip(CircleShape)
                                                                        .background(Color(0xD91E293B)),
                                                                    contentAlignment = Alignment.Center,
                                                                ) {
                                                                    EvoSymbolIcon(
                                                                        symbol = MiuixIcons.Symbol.FreezePanes,
                                                                        contentDescription = "已冻结",
                                                                        tint = EvoIcons.FrozenBadgeTint,
                                                                        size = EvoIcons.SizeMicro,
                                                                    )
                                                                }
                                                            }
                                                        }
                                                        Spacer(Modifier.height(6.dp))
                                                        Text(
                                                            text = app.label,
                                                            style = MiuixTheme.textStyles.footnote2,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            textAlign = TextAlign.Center,
                                                        )
                                                    }
                                                }
                                                repeat(cols - rowApps.size) {
                                                    Spacer(Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            itemsIndexed(
                                items = displayApps,
                                key = { _, app -> "app_row_${app.packageName}" },
                                contentType = { _, _ -> "app_row" },
                            ) { index, app ->
                                GroupedCardItemContainer(
                                    index = index,
                                    totalCount = displayApps.size,
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .combinedClickable(
                                                onClick = { onLaunchApp(app) },
                                                onLongClick = { onLongPressApp(app) },
                                            )
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        AppIconView(
                                            packageName = app.packageName,
                                            fallbackLetter = app.label,
                                            size = 40.dp,
                                            modifier = if (app.isFrozen) Modifier.alpha(0.54f) else Modifier,
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Text(
                                                    text = app.label,
                                                    style = MiuixTheme.textStyles.body1,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                if (app.isFrozen) {
                                                    EvoSymbolIcon(
                                                        symbol = MiuixIcons.Symbol.FreezePanes,
                                                        contentDescription = "已冻结",
                                                        tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                                        size = 13.dp,
                                                    )
                                                }
                                            }
                                            Text(
                                                text = app.packageName,
                                                style = MiuixTheme.textStyles.footnote2,
                                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        if (app.isPinned) {
                                            EvoSymbolIcon(
                                                symbol = MiuixIcons.Symbol.Pin,
                                                contentDescription = "已置顶",
                                                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                                size = EvoIcons.SizeInline,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SearchSectionType.SHORTCUTS -> {
                        val isHomeCompact = state.query.isBlank() && activeFilter == SearchFilterTab.ALL
                        val showShortcuts = if (!isHomeCompact) {
                            state.shortcuts
                        } else {
                            state.shortcuts.take(8)
                        }
                        if (showShortcuts.isNotEmpty()) {
                            item(key = "shortcuts_header") {
                                SmallTitle(text = "应用捷径与直达 URI (${state.shortcuts.size})")
                            }
                            if (isHomeCompact) {
                                // Clean 2-column compact squircle tile grid on home view!
                                item(key = "shortcuts_grid") {
                                    Card(modifier = cardModifier) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            showShortcuts.chunked(2).forEach { pair ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    pair.forEach { sc ->
                                                        Row(
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .squircleClip(14.dp)
                                                                .squircleBackground(MiuixTheme.colorScheme.surfaceContainerHigh, 14.dp)
                                                                .clickable { onLaunchShortcut(sc) }
                                                                .padding(horizontal = 10.dp, vertical = 10.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                        ) {
                                                            ShortcutIconView(
                                                                shortcut = sc,
                                                                size = 32.dp,
                                                            )
                                                            Spacer(Modifier.width(9.dp))
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(
                                                                    text = sc.name,
                                                                    style = MiuixTheme.textStyles.body2,
                                                                    fontWeight = FontWeight.Medium,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis,
                                                                )
                                                                Text(
                                                                    text = sc.category,
                                                                    style = MiuixTheme.textStyles.footnote2,
                                                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                                    maxLines = 1,
                                                                )
                                                            }
                                                        }
                                                    }
                                                    if (pair.size == 1) {
                                                        Spacer(Modifier.weight(1f))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                itemsIndexed(
                                    items = showShortcuts,
                                    key = { _, sc -> "sc_row_${sc.id}" },
                                    contentType = { _, _ -> "shortcut_row" },
                                ) { index, shortcut ->
                                    val isPinned = shortcut.id in pinnedShortcutSet
                                    GroupedCardItemContainer(
                                        index = index,
                                        totalCount = showShortcuts.size,
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onLaunchShortcut(shortcut) }
                                                .padding(horizontal = 16.dp, vertical = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            ShortcutIconView(
                                                shortcut = shortcut,
                                                size = 38.dp,
                                            )
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = shortcut.name,
                                                    style = MiuixTheme.textStyles.body1,
                                                    fontWeight = FontWeight.Medium,
                                                )
                                                Text(
                                                    text = if (isPinned) "已置顶 · ${shortcut.category}" else shortcut.category,
                                                    style = MiuixTheme.textStyles.footnote2,
                                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                )
                                            }
                                            if (isPinned) {
                                                EvoSymbolIcon(
                                                    symbol = MiuixIcons.Symbol.Pin,
                                                    contentDescription = "已置顶",
                                                    tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                                    size = EvoIcons.SizeInline,
                                                )
                                                Spacer(Modifier.width(6.dp))
                                            }
                                            EvoSymbolIcon(
                                                symbol = MiuixIcons.Symbol.ChevronForward,
                                                contentDescription = "启动",
                                                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                                size = EvoIcons.SizeInline,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SearchSectionType.BROWSER -> {
                        val showBrowserSection = activeFilter == SearchFilterTab.BROWSER ||
                            (state.query.isNotBlank() && state.browserEntries.isNotEmpty())
                        if (showBrowserSection) {
                            item(key = "browser_header") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    SmallTitle(
                                        text = if (state.query.isBlank()) "Chrome / Edge 书签与历史 (${state.totalBrowserCount})"
                                        else "匹配网页记录 (${state.browserEntries.size})"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .padding(end = 16.dp)
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .clickable(enabled = !state.isSyncingBrowser, onClick = onSyncBrowser),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        EvoSymbolIcon(
                                            symbol = MiuixIcons.Symbol.Refresh,
                                            contentDescription = "同步浏览器",
                                            tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                            size = EvoIcons.SizeRow,
                                        )
                                    }
                                }
                            }

                            if (state.totalBrowserCount == 0) {
                                item(key = "browser_empty_root") {
                                    Card(modifier = cardModifier) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            SymbolBadge(symbol = MiuixIcons.Symbol.Link)
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Root 同步 Chrome / Edge",
                                                    style = MiuixTheme.textStyles.body1,
                                                    fontWeight = FontWeight.SemiBold,
                                                )
                                                Text(
                                                    text = state.lastBrowserSyncNotice.ifBlank { "只读同步书签与历史记录" },
                                                    style = MiuixTheme.textStyles.footnote1,
                                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                )
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            TextButton(
                                                text = if (state.isSyncingBrowser) "同步中" else "立即同步",
                                                onClick = onSyncBrowser,
                                                colors = ButtonDefaults.textButtonColorsPrimary(),
                                                insideMargin = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                            )
                                        }
                                    }
                                }
                            } else if (state.browserEntries.isEmpty()) {
                                item(key = "browser_no_match") {
                                    Card(modifier = cardModifier) {
                                        Text(
                                            text = "未找到匹配的 Chrome / Edge 书签或历史记录",
                                            style = MiuixTheme.textStyles.body2,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                            modifier = Modifier.padding(16.dp),
                                        )
                                    }
                                }
                            } else {
                                item(key = "browser_card") {
                                    val displayList = if (activeFilter == SearchFilterTab.BROWSER) {
                                        state.browserEntries
                                    } else {
                                        state.browserEntries.take(8)
                                    }
                                    Card(
                                        modifier = cardModifier.animateItem(
                                            fadeInSpec = GlassMotion.fadeIn(),
                                            fadeOutSpec = GlassMotion.fadeOut(),
                                            placementSpec = GlassMotion.default(),
                                        ),
                                    ) {
                                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                            displayList.forEach { entry ->
                                                BrowserEntryResultRow(
                                                    entry = entry,
                                                    onClick = { onOpenUrl(entry.url) },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SearchSectionType.CONTACTS -> {
                        if (activeFilter == SearchFilterTab.CONTACTS || state.query.isNotBlank()) {
                            item(key = "contacts_header") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    SmallTitle(text = "完整通讯录 (${state.contacts.size})")
                                    if (hasContactsPerm) {
                                        Box(
                                            modifier = Modifier
                                                .padding(end = 16.dp)
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .clickable(onClick = onRefreshContacts),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            EvoSymbolIcon(
                                                symbol = MiuixIcons.Symbol.Refresh,
                                                contentDescription = "刷新联系人",
                                                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                                size = EvoIcons.SizeRow,
                                            )
                                        }
                                    }
                                }
                            }
                            if (!hasContactsPerm) {
                                item(key = "contacts_perm") {
                                    Card(modifier = cardModifier) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            SymbolBadge(symbol = MiuixIcons.Symbol.Contacts)
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("未授予联系人权限", style = MiuixTheme.textStyles.body1, fontWeight = FontWeight.Medium)
                                                Text(
                                                    "授权后支持拼音与号码检索",
                                                    style = MiuixTheme.textStyles.footnote1,
                                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                )
                                            }
                                            TextButton(
                                                text = "授权",
                                                onClick = { contactsPermLauncher.launch(Manifest.permission.READ_CONTACTS) },
                                                colors = ButtonDefaults.textButtonColorsPrimary(),
                                                insideMargin = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                            )
                                        }
                                    }
                                }
                            } else if (state.contacts.isEmpty()) {
                                item(key = "contacts_empty") {
                                    Card(modifier = cardModifier) {
                                        Text(
                                            text = "未找到匹配的联系人",
                                            style = MiuixTheme.textStyles.body2,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                            modifier = Modifier.padding(16.dp),
                                        )
                                    }
                                }
                            } else {
                                val displayContacts = if (activeFilter == SearchFilterTab.CONTACTS) {
                                    state.contacts
                                } else {
                                    state.contacts.take(12)
                                }
                                item(key = "contacts_card") {
                                    Card(
                                        modifier = cardModifier.animateItem(
                                            fadeInSpec = GlassMotion.fadeIn(),
                                            fadeOutSpec = GlassMotion.fadeOut(),
                                            placementSpec = GlassMotion.default(),
                                        ),
                                    ) {
                                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                            displayContacts.forEach { c ->
                                                ContactResultRow(
                                                    item = c,
                                                    onOpenCard = { onOpenContactCard(c.id) },
                                                    onDial = { onDialPhone(c.phone) },
                                                    onCopy = {
                                                        val text = c.phone.ifBlank { c.name }
                                                        onCopyText(c.name, text)
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SearchSectionType.SMS -> {
                        if (activeFilter == SearchFilterTab.SMS || state.query.isNotBlank()) {
                            item(key = "sms_header") {
                                SmallTitle(text = "短信检索 (${state.smsList.size})")
                            }
                            if (!hasSmsPerm) {
                                item(key = "sms_perm") {
                                    Card(modifier = cardModifier) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            SymbolBadge(symbol = MiuixIcons.Symbol.Messages)
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("未授予短信权限", style = MiuixTheme.textStyles.body1, fontWeight = FontWeight.Medium)
                                                Text(
                                                    "Android 17 新验证码延迟 3 小时可见",
                                                    style = MiuixTheme.textStyles.footnote1,
                                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                )
                                            }
                                            TextButton(
                                                text = "授权",
                                                onClick = { smsPermLauncher.launch(Manifest.permission.READ_SMS) },
                                                colors = ButtonDefaults.textButtonColorsPrimary(),
                                                insideMargin = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                            )
                                        }
                                    }
                                }
                            } else {
                                if (state.smsList.isNotEmpty()) {
                                    items(
                                        items = state.smsList,
                                        key = { "sms_${it.id}" },
                                        contentType = { "sms_row" },
                                    ) { sms ->
                                        Card(
                                            modifier = cardModifier.animateItem(
                                                fadeInSpec = GlassMotion.fadeIn(),
                                                fadeOutSpec = GlassMotion.fadeOut(),
                                                placementSpec = GlassMotion.default(),
                                            ),
                                        ) {
                                            SmsRow(
                                                item = sms,
                                                onCopyOtp = { otp -> onCopyText("验证码", otp) },
                                                onCopyBody = { onCopyText("短信正文", sms.body) },
                                                onJieba = { onOpenJieba(sms.body) },
                                            )
                                        }
                                    }
                                    } else if (activeFilter == SearchFilterTab.SMS) {
                                        item(key = "sms_empty") {
                                            Card(modifier = cardModifier) {
                                                Text(
                                                    text = "未找到匹配的短信记录",
                                                    style = MiuixTheme.textStyles.body2,
                                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                    modifier = Modifier.padding(16.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        SearchSectionType.SETTINGS -> {
                            val showSettings = activeFilter == SearchFilterTab.SETTINGS ||
                                (state.query.isNotBlank() && state.systemSettings.isNotEmpty())
                            if (showSettings) {
                                item(key = "settings_header") {
                                    SmallTitle(text = "系统设置 (${state.systemSettings.size})")
                                }
                                if (state.systemSettings.isEmpty()) {
                                    item(key = "settings_empty") {
                                        Card(modifier = cardModifier) {
                                            Text(
                                                text = "未找到匹配的系统设置",
                                                style = MiuixTheme.textStyles.body2,
                                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                modifier = Modifier.padding(16.dp),
                                            )
                                        }
                                    }
                                } else {
                                    val displayList = if (activeFilter == SearchFilterTab.SETTINGS) {
                                        state.systemSettings
                                    } else {
                                        state.systemSettings.take(5)
                                    }
                                    item(key = "settings_card") {
                                        Card(
                                            modifier = cardModifier.animateItem(
                                                fadeInSpec = GlassMotion.fadeIn(),
                                                fadeOutSpec = GlassMotion.fadeOut(),
                                                placementSpec = GlassMotion.default(),
                                            ),
                                        ) {
                                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                                displayList.forEach { item ->
                                                    SystemSettingResultRow(item, onClick = { onOpenSystemSetting(item) })
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        SearchSectionType.FILES -> {
                            val showFiles = activeFilter == SearchFilterTab.FILES ||
                                (state.query.isNotBlank() && state.localFiles.isNotEmpty())
                            if (showFiles) {
                                item(key = "files_header") {
                                    SmallTitle(text = "本机文件 (${state.localFiles.size})")
                                }
                                if (!hasFilesPerm && activeFilter == SearchFilterTab.FILES && state.localFiles.isEmpty()) {
                                    item(key = "files_perm") {
                                        Card(modifier = cardModifier) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                SymbolBadge(symbol = MiuixIcons.Symbol.File, size = 34.dp, iconSize = 18.dp)
                                                Spacer(Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text("授予存储/媒体权限", style = MiuixTheme.textStyles.body1, fontWeight = FontWeight.Medium)
                                                    Text(
                                                        "检索允许访问的照片、视频和音频",
                                                        style = MiuixTheme.textStyles.footnote2,
                                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                    )
                                                }
                                                TextButton(
                                                    text = "授权",
                                                    onClick = { filesPermLauncher.launch(requiredFilePerms) },
                                                    colors = ButtonDefaults.textButtonColorsPrimary(),
                                                    insideMargin = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                                )
                                            }
                                        }
                                    }
                                } else if (state.localFiles.isEmpty()) {
                                    item(key = "files_empty") {
                                        Card(modifier = cardModifier) {
                                            Text(
                                                text = "未找到匹配的本机文件",
                                                style = MiuixTheme.textStyles.body2,
                                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                modifier = Modifier.padding(16.dp),
                                            )
                                        }
                                    }
                                } else {
                                    val displayFiles = if (activeFilter == SearchFilterTab.FILES) {
                                        state.localFiles
                                    } else {
                                        state.localFiles.take(6)
                                    }
                                    item(key = "files_card") {
                                        Card(
                                            modifier = cardModifier.animateItem(
                                                fadeInSpec = GlassMotion.fadeIn(),
                                                fadeOutSpec = GlassMotion.fadeOut(),
                                                placementSpec = GlassMotion.default(),
                                            ),
                                        ) {
                                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                                displayFiles.forEach { item ->
                                                    LocalFileResultRow(item, onClick = { onOpenLocalFile(item) })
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
    }

@Composable
private fun SmsRow(
    item: SmsItem,
    onCopyOtp: (String) -> Unit,
    onCopyBody: () -> Unit,
    onJieba: () -> Unit,
) {
    val dateLabel = remember(item.timestamp) {
        SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(item.timestamp))
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCopyBody)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = item.address,
                style = MiuixTheme.textStyles.body2,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = dateLabel,
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        Text(
            text = item.body,
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!item.otpCode.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .squircleClip(10.dp)
                        .squircleBackground(MiuixTheme.colorScheme.secondaryContainer, 10.dp)
                        .clickable { onCopyOtp(item.otpCode) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    EvoSymbolIcon(
                        symbol = MiuixIcons.Symbol.Copy,
                        contentDescription = "复制验证码",
                        tint = MiuixTheme.colorScheme.onSecondaryContainer,
                        size = EvoIcons.SizeInline,
                    )
                    Text(
                        text = item.otpCode,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSecondaryContainer,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onJieba),
                contentAlignment = Alignment.Center,
            ) {
                EvoSymbolIcon(
                    symbol = MiuixIcons.Symbol.Cut,
                    contentDescription = "分词",
                    tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                    size = EvoIcons.SizeRow,
                )
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onCopyBody),
                contentAlignment = Alignment.Center,
            ) {
                EvoSymbolIcon(
                    symbol = MiuixIcons.Symbol.Copy,
                    contentDescription = "复制",
                    tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                    size = EvoIcons.SizeRow,
                )
            }
        }
    }
}
