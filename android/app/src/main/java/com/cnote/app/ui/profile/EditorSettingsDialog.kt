package com.cnote.app.ui.profile

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cnote.app.data.local.UserFontEntity
import com.cnote.app.data.model.AppSettingsState
import com.cnote.app.data.model.QuickFontShortcut
import com.cnote.app.data.model.StickerPresetId
import com.cnote.app.data.model.StickerStyleConfig
import com.cnote.app.ui.components.PEN_EMOJI_OPTIONS
import com.cnote.app.ui.editor.DOPAMINE_HIGHLIGHT_COLORS
import com.cnote.app.ui.editor.DOPAMINE_TEXT_COLORS
import com.cnote.app.ui.editor.parseHexColor
import kotlin.math.roundToInt

private val STICKER_CFG_COLORS = listOf(
    "#0C4A6E", "#1B4D27", "#0E3422", "#1E40AF",
    "#5B3E2B", "#374151", "#881337", "#6D28D9", "#111827"
)

private val QUICK_FONT_SIZE_OPTIONS = listOf(13, 15, 16, 19, 22)

/**
 * Vertical inline accordion content for "编辑设置":
 * 1. 默认设置 (Title font, Body font, Default paragraph indent)
 * 2. 快捷方式设置 (Quick Fonts with icon/font/size/color/bg; Quick Stickers + default styles)
 * 3. 字体管理 (Header + "+" import button, vertical font list with delete icon on custom fonts)
 */
@Composable
fun EditorSettingsAccordionContent(
    settings: AppSettingsState,
    fonts: List<UserFontEntity>,
    onImportFont: (Uri) -> Unit,
    onDeleteCustomFont: (UserFontEntity) -> Unit,
    onUpdateTitleFont: (String) -> Unit,
    onUpdateBodyFont: (String) -> Unit,
    onUpdateDefaultIndent: (Int) -> Unit,
    onUpdateAutoFetchLocationWeather: (Boolean) -> Unit,
    onUpdateQuickFonts: (List<QuickFontShortcut>) -> Unit,
    onUpdateStickerShortcuts: (List<String>) -> Unit,
    onUpdateStickerDefault: (String, StickerStyleConfig) -> Unit,
    onShowMessage: (String) -> Unit
) {
    var expandedSub by remember { mutableStateOf<Int?>(0) } // 0 = 默认设置, 1 = 快捷方式设置, 2 = 字体管理
    var editingQuickFontIndex by remember { mutableStateOf<Int?>(null) } // -1 = add new, >=0 = edit existing
    var showAddStickerShortcutDialog by remember { mutableStateOf(false) }
    var editingStickerDefault by remember { mutableStateOf<StickerPresetId?>(null) }

    val fontPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportFont(uri)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. 默认设置
        SubAccordionBlock(
            title = "默认设置",
            expanded = expandedSub == 0,
            onToggle = { expandedSub = if (expandedSub == 0) null else 0 }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FontDropdownSelector(
                    modifier = Modifier.fillMaxWidth(),
                    label = "标题字体",
                    fonts = fonts,
                    selectedCssFamily = settings.titleFontFamily,
                    onSelect = onUpdateTitleFont
                )
                FontDropdownSelector(
                    modifier = Modifier.fillMaxWidth(),
                    label = "正文字体",
                    fonts = fonts,
                    selectedCssFamily = settings.bodyFontFamily,
                    onSelect = onUpdateBodyFont
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("默认首行缩进", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = settings.defaultIndentChars == 4,
                            onClick = { onUpdateDefaultIndent(4) },
                            label = { Text("4字符", fontSize = 12.sp) }
                        )
                        FilterChip(
                            selected = settings.defaultIndentChars == 2,
                            onClick = { onUpdateDefaultIndent(2) },
                            label = { Text("2字符", fontSize = 12.sp) }
                        )
                        FilterChip(
                            selected = settings.defaultIndentChars == 0,
                            onClick = { onUpdateDefaultIndent(0) },
                            label = { Text("无", fontSize = 12.sp) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("自动获取位置天气", style = MaterialTheme.typography.bodySmall)
                    Switch(
                        checked = settings.autoFetchLocationWeather,
                        onCheckedChange = onUpdateAutoFetchLocationWeather
                    )
                }
            }
        }

        // 2. 快捷方式设置 (快捷字体 + 快捷补充贴)
        SubAccordionBlock(
            title = "快捷方式设置",
            expanded = expandedSub == 1,
            onToggle = { expandedSub = if (expandedSub == 1) null else 1 }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // 快捷字体 (最多 3 个: 图标、字体、字号、颜色、背景)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "快捷字体 (${settings.quickFonts.size}/3)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (settings.quickFonts.size < 3) {
                        IconButton(
                            onClick = { editingQuickFontIndex = -1 },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    settings.quickFonts.forEachIndexed { idx, qf ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                .clickable { editingQuickFontIndex = idx }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(qf.emojiIcon, fontSize = 16.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${qf.fontDisplayName} · ${qf.fontSize}px",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (qf.bold) FontWeight.Bold else FontWeight.Normal,
                                fontStyle = if (qf.italic) FontStyle.Italic else FontStyle.Normal,
                                modifier = Modifier.weight(1f)
                            )
                            if (qf.bold) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f))
                                        .padding(horizontal = 4.dp, vertical = 1.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "B",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            if (qf.italic) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f))
                                        .padding(horizontal = 5.dp, vertical = 1.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "I",
                                        fontSize = 10.sp,
                                        fontStyle = FontStyle.Italic,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(modifier = Modifier.width(5.dp))
                            }
                            // Color dot & background swatch preview
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (qf.textColor.isBlank()) Color(0xFF1F2328)
                                        else parseHexColor(qf.textColor)
                                    )
                                    .border(1.dp, Color.LightGray, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(
                                        if (qf.highlightColor.isBlank()) Color.Transparent
                                        else parseHexColor(qf.highlightColor)
                                    )
                                    .border(1.dp, Color.Gray, RoundedCornerShape(3.dp))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "❌",
                                fontSize = 11.sp,
                                modifier = Modifier.clickable {
                                    val next = settings.quickFonts.toMutableList().apply { removeAt(idx) }
                                    onUpdateQuickFonts(next)
                                }
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                // 快捷补充贴 (最多 3 个) + 各补充贴默认字体
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "快捷补充贴 (${settings.stickerShortcuts.size}/3)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (settings.stickerShortcuts.size < 3) {
                        IconButton(
                            onClick = { showAddStickerShortcutDialog = true },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    settings.stickerShortcuts.forEach { wireId ->
                        val preset = StickerPresetId.fromWireId(wireId)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(preset.previewBgHex))
                                .border(1.dp, Color(preset.previewBorderHex), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(preset.emoji, fontSize = 15.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = preset.displayName,
                                style = MaterialTheme.typography.bodySmall,
                                color = parseHexColor(preset.defaultTextColor),
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "❌",
                                fontSize = 11.sp,
                                modifier = Modifier.clickable {
                                    onUpdateStickerShortcuts(settings.stickerShortcuts.filterNot { it == wireId })
                                }
                            )
                        }
                    }
                }

                Text(
                    text = "补充贴默认字体",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StickerPresetId.entries.forEach { preset ->
                        val cfg = settings.stickerDefaults[preset.wireId] ?: preset.defaultStyle()
                        val fontDisplay = fonts.firstOrNull { it.cssFamilyName == cfg.fontFamily }?.displayName ?: cfg.fontFamily
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(preset.previewBgHex))
                                .border(1.dp, Color(preset.previewBorderHex), RoundedCornerShape(10.dp))
                                .clickable { editingStickerDefault = preset }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(preset.emoji, fontSize = 15.sp)
                                Text(
                                    text = preset.displayName,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = parseHexColor(cfg.textColor)
                                )
                            }
                            Text(
                                text = "$fontDisplay · ${cfg.fontSize.roundToInt()}px",
                                style = MaterialTheme.typography.labelSmall,
                                color = parseHexColor(cfg.textColor).copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        }

        // 3. 字体管理 (Header + "+" button on right, vertical font list, delete icon at tail)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.55f))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "字体管理",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                IconButton(
                    onClick = { fontPicker.launch(arrayOf("*/*")) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(19.dp))
                }
            }

            fonts.forEach { font ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = font.displayName,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    IconButton(
                        onClick = {
                            if (font.isBuiltIn) {
                                onShowMessage("默认字体无法删除")
                            } else {
                                onDeleteCustomFont(font)
                            }
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "删除字体",
                            tint = if (font.isBuiltIn) {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.30f)
                            } else {
                                MaterialTheme.colorScheme.error
                            },
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }

    // Add or Edit Quick Font Dialog (Icon, Font, Size, Bold/Italic, Color, Background)
    editingQuickFontIndex?.let { idx ->
        val existing = if (idx in settings.quickFonts.indices) settings.quickFonts[idx] else null
        var pickedIcon by remember(idx) { mutableStateOf(existing?.emojiIcon ?: PEN_EMOJI_OPTIONS.first()) }
        var pickedFontCss by remember(idx) {
            mutableStateOf(existing?.fontCssFamily ?: fonts.firstOrNull()?.cssFamilyName ?: "CnoteHei")
        }
        var pickedSize by remember(idx) { mutableIntStateOf(existing?.fontSize ?: 16) }
        var pickedBold by remember(idx) { mutableStateOf(existing?.bold ?: false) }
        var pickedItalic by remember(idx) { mutableStateOf(existing?.italic ?: false) }
        var pickedTextColor by remember(idx) { mutableStateOf(existing?.textColor ?: "") }
        var pickedBgColor by remember(idx) { mutableStateOf(existing?.highlightColor ?: "") }

        AlertDialog(
            onDismissRequest = { editingQuickFontIndex = null },
            title = { Text(if (existing == null) "添加快捷字体" else "配置快捷字体") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("图标", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        PEN_EMOJI_OPTIONS.forEach { pen ->
                            val selected = pen == pickedIcon
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .clickable { pickedIcon = pen },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(pen, fontSize = 18.sp)
                            }
                        }
                    }

                    FontDropdownSelector(
                        modifier = Modifier.fillMaxWidth(),
                        label = "字体",
                        fonts = fonts,
                        selectedCssFamily = pickedFontCss,
                        onSelect = { pickedFontCss = it }
                    )

                    Text("字号", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        QUICK_FONT_SIZE_OPTIONS.forEach { sz ->
                            FilterChip(
                                selected = pickedSize == sz,
                                onClick = { pickedSize = sz },
                                label = { Text("${sz}px", fontSize = 11.sp) }
                            )
                        }
                    }

                    Text("样式", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = pickedBold,
                            onClick = { pickedBold = !pickedBold },
                            label = {
                                Text(
                                    text = "B 加粗",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        )
                        FilterChip(
                            selected = pickedItalic,
                            onClick = { pickedItalic = !pickedItalic },
                            label = {
                                Text(
                                    text = "I 斜体",
                                    fontSize = 12.sp,
                                    fontStyle = FontStyle.Italic
                                )
                            }
                        )
                    }

                    Text("字体颜色", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ColorDotOption(
                            hex = "",
                            isHighlight = false,
                            selected = pickedTextColor.isEmpty(),
                            onClick = { pickedTextColor = "" }
                        )
                        DOPAMINE_TEXT_COLORS.forEach { (hex, _) ->
                            ColorDotOption(
                                hex = hex,
                                isHighlight = false,
                                selected = pickedTextColor.equals(hex, true),
                                onClick = { pickedTextColor = hex }
                            )
                        }
                    }

                    Text("背景颜色", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ColorDotOption(
                            hex = "",
                            isHighlight = true,
                            selected = pickedBgColor.isEmpty(),
                            onClick = { pickedBgColor = "" }
                        )
                        DOPAMINE_HIGHLIGHT_COLORS.forEach { (hex, _) ->
                            ColorDotOption(
                                hex = hex,
                                isHighlight = true,
                                selected = pickedBgColor.equals(hex, true),
                                onClick = { pickedBgColor = hex }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val displayName = fonts.firstOrNull { it.cssFamilyName == pickedFontCss }?.displayName ?: "黑体"
                    val item = QuickFontShortcut(
                        fontCssFamily = pickedFontCss,
                        fontDisplayName = displayName,
                        emojiIcon = pickedIcon,
                        fontSize = pickedSize,
                        textColor = pickedTextColor,
                        highlightColor = pickedBgColor,
                        bold = pickedBold,
                        italic = pickedItalic
                    )
                    val list = settings.quickFonts.toMutableList()
                    if (idx in list.indices) list[idx] = item else list.add(item)
                    onUpdateQuickFonts(list.take(3))
                    editingQuickFontIndex = null
                }) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { editingQuickFontIndex = null }) { Text("取消") }
            }
        )
    }

    if (showAddStickerShortcutDialog) {
        val candidates = StickerPresetId.entries.filterNot { it.wireId in settings.stickerShortcuts }
        AlertDialog(
            onDismissRequest = { showAddStickerShortcutDialog = false },
            title = { Text("添加快捷补充贴") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    candidates.forEach { preset ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(preset.previewBgHex))
                                .border(1.dp, Color(preset.previewBorderHex), RoundedCornerShape(10.dp))
                                .clickable {
                                    onUpdateStickerShortcuts((settings.stickerShortcuts + preset.wireId).take(3))
                                    showAddStickerShortcutDialog = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(preset.emoji, fontSize = 18.sp)
                            Text(preset.displayName, fontWeight = FontWeight.Medium, color = parseHexColor(preset.defaultTextColor))
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showAddStickerShortcutDialog = false }) { Text("取消") } }
        )
    }

    editingStickerDefault?.let { preset ->
        val init = settings.stickerDefaults[preset.wireId] ?: preset.defaultStyle()
        var fontFamily by remember(preset) { mutableStateOf(init.fontFamily) }
        var bold by remember(preset) { mutableStateOf(init.fontWeight == "700") }
        var italic by remember(preset) { mutableStateOf(init.italic) }
        var fontSize by remember(preset) { mutableFloatStateOf(init.fontSize) }
        var textColor by remember(preset) { mutableStateOf(init.textColor) }

        AlertDialog(
            onDismissRequest = { editingStickerDefault = null },
            title = { Text("${preset.emoji} ${preset.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FontDropdownSelector(
                        modifier = Modifier.fillMaxWidth(),
                        label = "字体",
                        fonts = fonts,
                        selectedCssFamily = fontFamily,
                        onSelect = { fontFamily = it }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = bold, onClick = { bold = !bold }, label = { Text("加粗") })
                        FilterChip(selected = italic, onClick = { italic = !italic }, label = { Text("斜体") })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("字号", style = MaterialTheme.typography.labelMedium)
                        Text("${fontSize.roundToInt()} px", style = MaterialTheme.typography.labelMedium)
                    }
                    Slider(
                        value = fontSize,
                        onValueChange = { fontSize = it.roundToInt().toFloat() },
                        valueRange = 12f..20f,
                        steps = 7
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        STICKER_CFG_COLORS.forEach { hex ->
                            val selected = textColor.equals(hex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(hex))
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else Color.LightGray,
                                        shape = CircleShape
                                    )
                                    .clickable { textColor = hex }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateStickerDefault(
                        preset.wireId,
                        StickerStyleConfig(
                            preset = preset.wireId,
                            fontFamily = fontFamily,
                            fontWeight = if (bold) "700" else "400",
                            italic = italic,
                            fontSize = fontSize,
                            textColor = textColor
                        )
                    )
                    editingStickerDefault = null
                }) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { editingStickerDefault = null }) { Text("取消") } }
        )
    }
}

@Composable
private fun SubAccordionBlock(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Box(modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun ColorDotOption(
    hex: String,
    isHighlight: Boolean,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(
                when {
                    hex.isNotEmpty() -> parseHexColor(hex)
                    isHighlight -> Color.Transparent
                    else -> Color(0xFF1F2328)
                }
            )
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else Color.Gray,
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (hex.isEmpty() && isHighlight) {
            Text("∅", fontSize = 11.sp)
        }
    }
}

@Composable
fun FontDropdownSelector(
    modifier: Modifier = Modifier,
    label: String,
    fonts: List<UserFontEntity>,
    selectedCssFamily: String,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedName = fonts.firstOrNull { it.cssFamilyName == selectedCssFamily }?.displayName
        ?: fonts.firstOrNull()?.displayName ?: "黑体"

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surface)
                .clickable { expanded = true }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("$selectedName ▾", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            fonts.forEach { font ->
                DropdownMenuItem(
                    text = { Text(font.displayName) },
                    onClick = {
                        onSelect(font.cssFamilyName)
                        expanded = false
                    }
                )
            }
        }
    }
}
