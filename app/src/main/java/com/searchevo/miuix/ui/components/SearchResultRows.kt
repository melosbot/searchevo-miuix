package com.searchevo.miuix.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.searchevo.miuix.R
import com.searchevo.miuix.data.BrowserEntry
import com.searchevo.miuix.data.ContactItem
import com.searchevo.miuix.data.CopyDirectMatch
import com.searchevo.miuix.data.LocalFileItem
import com.searchevo.miuix.data.LocalSearchIndex
import com.searchevo.miuix.data.SearchEngine
import com.searchevo.miuix.data.SystemSettingItem
import com.searchevo.miuix.ui.ClipboardHint
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Contacts
import top.yukonga.miuix.kmp.icon.symbol.Copy
import top.yukonga.miuix.kmp.icon.symbol.Cut
import top.yukonga.miuix.kmp.icon.symbol.File
import top.yukonga.miuix.kmp.icon.symbol.Link
import top.yukonga.miuix.kmp.icon.symbol.Messages
import top.yukonga.miuix.kmp.icon.symbol.OpenWithOtherApp
import top.yukonga.miuix.kmp.icon.symbol.Paste
import top.yukonga.miuix.kmp.icon.symbol.Phone
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollHorizontal

@Composable
internal fun RowScope.ClipboardHintContent(
    hint: ClipboardHint,
    onOpenUrl: (String) -> Unit,
    onLaunchCopyDirect: (CopyDirectMatch) -> Unit,
    onOpenJieba: (String) -> Unit,
    onDialPhone: (String) -> Unit,
    onComposeSms: (String) -> Unit,
    compact: Boolean = false,
) {
    val match = hint.directMatch
    val url = hint.url
    val phone = hint.phone
    val iconTint = MiuixTheme.colorScheme.onSurfaceVariantSummary
    if (phone != null && !phone.standalone) {
        // Prioritize the actual destination over the badge and potentially truncated surrounding prose.
        Column(Modifier.weight(1f)) {
            Text(text = phone.number, style = MiuixTheme.textStyles.body2, color = MiuixTheme.colorScheme.onSurface)
            Text(
                text = hint.text,
                style = MiuixTheme.textStyles.footnote1,
                color = iconTint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    } else {
        if (compact) {
            EvoSymbolIcon(MiuixIcons.Symbol.Paste, contentDescription = null, tint = iconTint, size = EvoIcons.SizeInline)
        } else {
            SymbolBadge(symbol = MiuixIcons.Symbol.Paste, size = 34.dp, iconSize = EvoIcons.SizeRow)
        }
        Spacer(Modifier.width(if (compact) 8.dp else 10.dp))
        Text(
            text = hint.text,
            modifier = Modifier.weight(1f),
            style = if (compact) MiuixTheme.textStyles.footnote1 else MiuixTheme.textStyles.body2,
            color = if (compact) iconTint else MiuixTheme.colorScheme.onSurface,
            maxLines = if (phone == null) 1 else Int.MAX_VALUE,
            overflow = TextOverflow.Ellipsis,
        )
    }
    Spacer(Modifier.width(if (compact) 4.dp else 8.dp))
    val showSegment = if (phone == null) hint.text != url else !phone.standalone && url == null
    if (match != null) {
        ClipboardActionButton(match.appName) { onLaunchCopyDirect(match) }
    } else if (showSegment) {
        IconButton(onClick = { onOpenJieba(hint.text) }) {
            EvoSymbolIcon(MiuixIcons.Symbol.Cut, stringResource(R.string.tools_segment_text), tint = iconTint, size = EvoIcons.SizeRow)
        }
    }
    if (phone != null) {
        IconButton(onClick = { onDialPhone(phone.number) }) {
            EvoSymbolIcon(MiuixIcons.Symbol.Phone, stringResource(R.string.clipboard_dial), tint = iconTint)
        }
        IconButton(onClick = { onComposeSms(phone.number) }) {
            EvoSymbolIcon(MiuixIcons.Symbol.Messages, stringResource(R.string.clipboard_compose_sms), tint = iconTint)
        }
    }
    if (url != null) {
        IconButton(onClick = { onOpenUrl(url) }) {
            EvoSymbolIcon(MiuixIcons.Symbol.Link, stringResource(R.string.clipboard_open_link), tint = iconTint, size = EvoIcons.SizeRow)
        }
    }
}

@Composable
private fun ClipboardActionButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.widthIn(max = 132.dp),
        minHeight = 40.dp,
        insideMargin = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSecondaryVariant,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun TaggedEngineResultRow(
    engine: SearchEngine,
    query: String,
    onClick: () -> Unit,
    primaryColor: Color = MiuixTheme.colorScheme.onSurface,
    accentColor: Color = MiuixTheme.colorScheme.onSurfaceVariantActions,
) {
    DirectSearchResultRow(
        title = engine.name,
        subtitle = query,
        onClick = onClick,
        primaryColor = primaryColor,
        secondaryColor = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        accentColor = accentColor,
        trailingIcon = MiuixIcons.Symbol.OpenWithOtherApp,
    ) {
        AppIconView(
            packageName = "",
            fallbackLetter = engine.shortLabel.ifBlank { engine.name },
            customIconPath = engine.customIconPath,
            size = 34.dp,
        )
    }
}

@Composable
fun EngineTagHintsRow(
    engines: List<SearchEngine>,
    onSelect: (SearchEngine) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    containerColor: Color = MiuixTheme.colorScheme.surfaceContainer,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth().overScrollHorizontal(),
        overscrollEffect = null,
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(engines, key = { it.tag }) { engine ->
            Row(
                modifier = Modifier
                    .squircleClip(12.dp)
                    .squircleBackground(containerColor, 12.dp)
                    .clickable { onSelect(engine) }
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AppIconView(
                    packageName = "",
                    fallbackLetter = engine.shortLabel.ifBlank { engine.name },
                    customIconPath = engine.customIconPath,
                    size = 18.dp,
                )
                Text(
                    text = "-${engine.tag}",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = engine.name,
                    style = MiuixTheme.textStyles.footnote1,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun SystemSettingResultRow(
    item: SystemSettingItem,
    onClick: () -> Unit,
    primaryColor: Color = MiuixTheme.colorScheme.onSurface,
    secondaryColor: Color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
) {
    DirectSearchResultRow(
        title = item.title,
        subtitle = item.subtitle,
        onClick = onClick,
        primaryColor = primaryColor,
        secondaryColor = secondaryColor,
        accentColor = secondaryColor,
        trailingIcon = MiuixIcons.Symbol.ChevronForward,
    ) {
        SymbolBadge(MiuixIcons.Symbol.Settings, size = 34.dp, iconSize = EvoIcons.SizeRow)
    }
}

@Composable
fun LocalFileResultRow(
    item: LocalFileItem,
    onClick: () -> Unit,
    primaryColor: Color = MiuixTheme.colorScheme.onSurface,
    secondaryColor: Color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
) {
    DirectSearchResultRow(
        title = item.name,
        subtitle = "${LocalSearchIndex.formatFileSize(item.sizeBytes)} · ${item.relativePath.ifBlank { item.mimeType }}",
        onClick = onClick,
        primaryColor = primaryColor,
        secondaryColor = secondaryColor,
        accentColor = MiuixTheme.colorScheme.onSurfaceVariantActions,
        trailingIcon = MiuixIcons.Symbol.OpenWithOtherApp,
    ) {
        SymbolBadge(MiuixIcons.Symbol.File, size = 34.dp, iconSize = EvoIcons.SizeRow)
    }
}

@Composable
private fun DirectSearchResultRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    primaryColor: Color,
    secondaryColor: Color,
    accentColor: Color,
    trailingIcon: VariableSymbol,
    leading: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        leading()
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MiuixTheme.textStyles.body1,
                color = primaryColor,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MiuixTheme.textStyles.footnote2,
                color = secondaryColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        EvoSymbolIcon(trailingIcon, contentDescription = null, tint = accentColor, size = EvoIcons.SizeRow)
    }
}

@Composable
fun BrowserEntryResultRow(
    entry: BrowserEntry,
    onClick: () -> Unit,
    iconSize: Dp = 32.dp,
    primaryColor: Color = MiuixTheme.colorScheme.onSurface,
    secondaryColor: Color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
    accentColor: Color = MiuixTheme.colorScheme.onSurfaceVariantActions,
    showPillBadge: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val verticalPad = if (showPillBadge) 11.dp else 10.dp
    val iconGap = if (showPillBadge) 12.dp else 10.dp
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = verticalPad),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIconView(
            packageName = entry.source.packageName,
            fallbackLetter = entry.source.label,
            size = iconSize,
        )
        Spacer(Modifier.width(iconGap))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.title,
                style = MiuixTheme.textStyles.body2,
                color = primaryColor,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (showPillBadge) "${entry.source.label} · ${entry.domain.ifBlank { entry.url }}" else "${entry.source.label} · ${entry.domain}",
                style = MiuixTheme.textStyles.footnote2,
                color = secondaryColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        if (showPillBadge) {
            Box(
                modifier = Modifier
                    .squircleBackground(
                        if (entry.isBookmark) MiuixTheme.colorScheme.tertiaryContainer else MiuixTheme.colorScheme.surfaceContainerHigh,
                        8.dp,
                    )
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text = if (entry.isBookmark) "书签" else "历史",
                    style = MiuixTheme.textStyles.footnote2,
                    color = if (entry.isBookmark) accentColor else secondaryColor,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        } else {
            Text(
                text = if (entry.isBookmark) "书签" else "历史",
                style = MiuixTheme.textStyles.footnote2,
                color = if (entry.isBookmark) accentColor else secondaryColor,
            )
        }
    }
}

@Composable
fun ContactResultRow(
    item: ContactItem,
    onOpenCard: () -> Unit,
    onDial: () -> Unit,
    onCopy: () -> Unit,
    compact: Boolean = false,
    primaryColor: Color = MiuixTheme.colorScheme.onSurface,
    secondaryColor: Color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
    accentColor: Color = MiuixTheme.colorScheme.onSurfaceVariantActions,
    chipBgColor: Color = MiuixTheme.colorScheme.surfaceContainerHigh,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = if (compact) onCopy else onOpenCard)
            .padding(horizontal = 16.dp, vertical = if (compact) 10.dp else 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (compact) {
            EvoSymbolIcon(
                symbol = MiuixIcons.Symbol.Contacts,
                contentDescription = null,
                tint = secondaryColor,
                size = EvoIcons.SizeRow,
            )
            Spacer(Modifier.width(10.dp))
        } else {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .squircleBackground(chipBgColor, 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = item.name.take(1).uppercase(),
                    style = MiuixTheme.textStyles.title4,
                    color = accentColor,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            if (compact) {
                Text(
                    text = item.name,
                    style = MiuixTheme.textStyles.body2,
                    color = primaryColor,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (item.phone.isNotBlank()) {
                    Text(
                        text = item.phone,
                        style = MiuixTheme.textStyles.footnote2,
                        color = secondaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.name,
                        style = MiuixTheme.textStyles.body1,
                        color = primaryColor,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (item.noteOrOrg.isNotBlank()) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = item.noteOrOrg,
                            style = MiuixTheme.textStyles.footnote2,
                            color = secondaryColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                val phoneLine = buildString {
                    append(item.phone.ifBlank { "无号码" })
                    if (item.extraPhones.isNotEmpty()) append(" (+${item.extraPhones.size})")
                }
                Text(
                    text = phoneLine,
                    style = MiuixTheme.textStyles.footnote1,
                    color = secondaryColor,
                )
            }
        }
        if (item.phone.isNotBlank()) {
            if (compact) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(chipBgColor)
                        .clickable(onClick = onDial),
                    contentAlignment = Alignment.Center,
                ) {
                    EvoSymbolIcon(
                        symbol = MiuixIcons.Symbol.Phone,
                        contentDescription = "拨号",
                        tint = accentColor,
                        size = EvoIcons.SizeInline,
                    )
                }
            } else {
                IconButton(onClick = onCopy) {
                    EvoSymbolIcon(
                        symbol = MiuixIcons.Symbol.Copy,
                        contentDescription = "复制",
                        tint = secondaryColor,
                        size = EvoIcons.SizeRow,
                    )
                }
                IconButton(onClick = onDial) {
                    EvoSymbolIcon(
                        symbol = MiuixIcons.Symbol.Phone,
                        contentDescription = "拨号",
                        tint = accentColor,
                        size = EvoIcons.SizeRow,
                    )
                }
            }
        }
    }
}
