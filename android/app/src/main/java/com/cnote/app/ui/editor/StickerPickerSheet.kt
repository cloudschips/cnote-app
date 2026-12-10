package com.cnote.app.ui.editor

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cnote.app.data.local.UserFontEntity
import com.cnote.app.data.model.StickerPresetId
import com.cnote.app.data.model.StickerStyleConfig
import com.cnote.app.ui.profile.FontDropdownSelector
import kotlin.math.roundToInt

private val STICKER_INSTANCE_COLORS = listOf(
    "#0C4A6E", "#1B4D27", "#0E3422", "#1E40AF",
    "#5B3E2B", "#374151", "#881337", "#6D28D9", "#111827"
)

/**
 * Compact expandable Sticker Chooser in the editor toolbar:
 * Each row displays: [Emoji图标] : [补充贴名字] : [应用了该补充贴样式的示例文字]
 * Tap to insert immediately!
 */
@Composable
fun StickerQuickChooserPanel(
    stickerDefaults: Map<String, StickerStyleConfig>,
    onInsertSticker: (StickerStyleConfig) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StickerPresetId.entries.forEach { preset ->
                val cfg = stickerDefaults[preset.wireId] ?: preset.defaultStyle()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onInsertSticker(cfg) }
                        .padding(vertical = 4.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${preset.emoji} ${preset.displayName}：",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(preset.previewBgHex))
                            .border(
                                width = 1.2.dp,
                                color = Color(preset.previewBorderHex),
                                shape = RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = preset.sampleText,
                            fontSize = 13.sp,
                            fontWeight = if (cfg.fontWeight == "700") FontWeight.Bold else FontWeight.Normal,
                            fontStyle = if (cfg.italic) FontStyle.Italic else FontStyle.Normal,
                            color = parseHexColor(cfg.textColor),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Local sticker style editor triggered by tapping the top-left gear button on a sticker inside the text.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StickerInstanceSettingsSheet(
    initialStyle: StickerStyleConfig,
    fonts: List<UserFontEntity>,
    onDismiss: () -> Unit,
    onApply: (StickerStyleConfig) -> Unit
) {
    var preset by remember { mutableStateOf(initialStyle.presetEnum()) }
    var fontFamily by remember { mutableStateOf(initialStyle.fontFamily) }
    var bold by remember { mutableStateOf(initialStyle.fontWeight == "700") }
    var italic by remember { mutableStateOf(initialStyle.italic) }
    var fontSize by remember { mutableFloatStateOf(initialStyle.fontSize) }
    var textColor by remember { mutableStateOf(initialStyle.textColor) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "⚙️ 补充贴样式",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StickerPresetId.entries.forEach { item ->
                    val selected = item == preset
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(item.previewBgHex))
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else Color(item.previewBorderHex),
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { preset = item }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "${item.emoji} ${item.displayName}",
                            fontSize = 12.sp,
                            color = parseHexColor(item.defaultTextColor),
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("字号", style = MaterialTheme.typography.labelLarge)
                Text("${fontSize.roundToInt()} px", style = MaterialTheme.typography.bodySmall)
            }
            Slider(
                value = fontSize,
                onValueChange = { fontSize = it.roundToInt().toFloat() },
                valueRange = 12f..22f,
                steps = 9
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                STICKER_INSTANCE_COLORS.forEach { hex ->
                    val selected = textColor.equals(hex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .size(28.dp)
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

            Button(
                onClick = {
                    onApply(
                        StickerStyleConfig(
                            preset = preset.wireId,
                            fontFamily = fontFamily,
                            fontWeight = if (bold) "700" else "400",
                            italic = italic,
                            fontSize = fontSize,
                            textColor = textColor
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("应用")
            }
        }
    }
}

fun parseHexColor(hex: String, fallback: Color = Color(0xFF222428)): Color {
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrDefault(fallback)
}
