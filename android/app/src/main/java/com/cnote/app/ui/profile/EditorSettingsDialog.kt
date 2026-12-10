package com.cnote.app.ui.profile

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cnote.app.data.local.UserFontEntity
import com.cnote.app.data.model.AppSettingsState
import com.cnote.app.data.model.QuickFontShortcut
import com.cnote.app.data.model.StickerPresetId
import com.cnote.app.data.model.StickerStyleConfig
import com.cnote.app.ui.components.PEN_EMOJI_OPTIONS
import com.cnote.app.ui.editor.parseHexColor
import kotlin.math.roundToInt

private val STICKER_CFG_COLORS = listOf(
    "#0C4A6E", "#1B4D27", "#0E3422", "#1E40AF",
    "#5B3E2B", "#374151", "#881337", "#6D28D9", "#111827"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorSettingsSheet(
    settings: AppSettingsState,
    fonts: List<UserFontEntity>,
    onDismiss: () -> Unit,
    onImportFont: (Uri) -> Unit,
    onDeleteCustomFont: (UserFontEntity) -> Unit,
    onUpdateTitleFont: (String) -> Unit,
    onUpdateBodyFont: (String) -> Unit,
    onUpdateQuickFonts: (List<QuickFontShortcut>) -> Unit,
    onUpdateStickerShortcuts: (List<String>) -> Unit,
    onUpdateStickerDefault: (String, StickerStyleConfig) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddQuickFontDialog by remember { mutableStateOf(false) }
    var showAddStickerShortcutDialog by remember { mutableStateOf(false) }
    var editingStickerDefault by remember { mutableStateOf<StickerPresetId?>(null) }

    val fontPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportFont(uri)
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "🛠️ 编辑设置",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))

            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("🔤 字体设置") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("✨ 补充贴设置") }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (selectedTab == 0) {
                    // 1. Default Title & Body fonts
                    Text("默认字体", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FontDropdownSelector(
                            modifier = Modifier.weight(1f),
                            label = "标题字体",
                            fonts = fonts,
                            selectedCssFamily = settings.titleFontFamily,
                            onSelect = onUpdateTitleFont
                        )
                        FontDropdownSelector(
                            modifier = Modifier.weight(1f),
                            label = "正文字体",
                            fonts = fonts,
                            selectedCssFamily = settings.bodyFontFamily,
                            onSelect = onUpdateBodyFont
                        )
                    }

                    HorizontalDivider()

                    // 2. Quick Fonts (max 3 with Emoji pen icons)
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
                            TextButton(onClick = { showAddQuickFontDialog = true }) {
                                Text("➕ 添加")
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        settings.quickFonts.forEachIndexed { idx, qf ->
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(qf.emojiIcon, fontSize = 15.sp)
                                Text(qf.fontDisplayName, style = MaterialTheme.typography.labelMedium)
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

                    HorizontalDivider()

                    // 3. Imported Fonts list (no pinning, common built-ins on top)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("字库", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        OutlinedButton(
                            onClick = { fontPicker.launch(arrayOf("*/*")) },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("➕ 导入字体", fontSize = 12.sp)
                        }
                    }

                    fonts.forEach { font ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(if (font.isBuiltIn) "⭐" else "📄", fontSize = 14.sp)
                                Text(font.displayName, style = MaterialTheme.typography.bodyMedium)
                            }
                            if (!font.isBuiltIn) {
                                Text(
                                    text = "🗑️",
                                    fontSize = 15.sp,
                                    modifier = Modifier.clickable { onDeleteCustomFont(font) }
                                )
                            }
                        }
                    }
                } else {
                    // Tab 1: Sticker Settings (Req 11!)
                    // 1. Shortcuts (max 3, ➕ add, ❌ remove)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "快捷方式 (${settings.stickerShortcuts.size}/3)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (settings.stickerShortcuts.size < 3) {
                            TextButton(onClick = { showAddStickerShortcutDialog = true }) {
                                Text("➕ 添加")
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        settings.stickerShortcuts.forEach { wireId ->
                            val preset = StickerPresetId.fromWireId(wireId)
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(preset.previewBgHex))
                                    .border(1.dp, Color(preset.previewBorderHex), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(preset.emoji, fontSize = 15.sp)
                                Text(
                                    text = preset.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = parseHexColor(preset.defaultTextColor)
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

                    HorizontalDivider()

                    // 2. Default font style per sticker preset
                    Text("默认字体样式", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    StickerPresetId.entries.forEach { preset ->
                        val cfg = settings.stickerDefaults[preset.wireId] ?: preset.defaultStyle()
                        val fontDisplay = fonts.firstOrNull { it.cssFamilyName == cfg.fontFamily }?.displayName ?: cfg.fontFamily
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(preset.previewBgHex))
                                .border(1.dp, Color(preset.previewBorderHex), RoundedCornerShape(12.dp))
                                .clickable { editingStickerDefault = preset }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(preset.emoji, fontSize = 17.sp)
                                Column {
                                    Text(
                                        text = preset.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = parseHexColor(cfg.textColor)
                                    )
                                    Text(
                                        text = "$fontDisplay · ${cfg.fontSize.roundToInt()}px",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = parseHexColor(cfg.textColor).copy(alpha = 0.78f)
                                    )
                                }
                            }
                            Text("⚙️", fontSize = 16.sp)
                        }
                    }
                }
            }
        }
    }

    // Add Quick Font Dialog
    if (showAddQuickFontDialog && fonts.isNotEmpty()) {
        var pickedFont by remember { mutableStateOf(fonts.first()) }
        var pickedPen by remember { mutableStateOf(PEN_EMOJI_OPTIONS.first()) }

        AlertDialog(
            onDismissRequest = { showAddQuickFontDialog = false },
            title = { Text("➕ 添加快捷字体") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FontDropdownSelector(
                        modifier = Modifier.fillMaxWidth(),
                        label = "字体",
                        fonts = fonts,
                        selectedCssFamily = pickedFont.cssFamilyName,
                        onSelect = { css ->
                            fonts.firstOrNull { it.cssFamilyName == css }?.let { pickedFont = it }
                        }
                    )
                    Text("图标", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        PEN_EMOJI_OPTIONS.forEach { pen ->
                            val selected = pen == pickedPen
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .clickable { pickedPen = pen },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(pen, fontSize = 19.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val next = settings.quickFonts + QuickFontShortcut(
                        fontCssFamily = pickedFont.cssFamilyName,
                        fontDisplayName = pickedFont.displayName,
                        emojiIcon = pickedPen
                    )
                    onUpdateQuickFonts(next.take(3))
                    showAddQuickFontDialog = false
                }) { Text("添加") }
            },
            dismissButton = {
                TextButton(onClick = { showAddQuickFontDialog = false }) { Text("取消") }
            }
        )
    }

    // Add Sticker Shortcut Dialog
    if (showAddStickerShortcutDialog) {
        val candidates = StickerPresetId.entries.filterNot { it.wireId in settings.stickerShortcuts }
        AlertDialog(
            onDismissRequest = { showAddStickerShortcutDialog = false },
            title = { Text("➕ 添加快捷补充贴") },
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
                            Text(
                                text = preset.displayName,
                                fontWeight = FontWeight.Medium,
                                color = parseHexColor(preset.defaultTextColor)
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showAddStickerShortcutDialog = false }) { Text("取消") }
            }
        )
    }

    // Edit Default Style for a Sticker Preset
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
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
            dismissButton = {
                TextButton(onClick = { editingStickerDefault = null }) { Text("取消") }
            }
        )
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                .clickable { expanded = true }
                .padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(2.dp))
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
