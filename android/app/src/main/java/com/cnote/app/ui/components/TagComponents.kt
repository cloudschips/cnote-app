package com.cnote.app.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.cnote.app.data.model.TagBoxStyleId
import com.cnote.app.data.model.TagCatalog
import com.cnote.app.data.model.UsedTagRecord
import com.cnote.app.theme.LocalCnoteThemeSpec

fun resolveTagBoxAccentColor(colorHex: String, fallbackPrimary: Color): Color {
    val normalized = TagCatalog.normalizeOptionalHex(colorHex)
    if (normalized.isEmpty()) return fallbackPrimary
    return runCatching { Color(AndroidColor.parseColor(normalized)) }
        .getOrDefault(fallbackPrimary)
}

fun readableTagTextColor(base: Color, isDark: Boolean): Color {
    val lum = base.luminance()
    return if (isDark) {
        if (lum < 0.32f) lerp(base, Color.White, 0.42f) else lerp(base, Color.White, 0.16f)
    } else {
        if (lum > 0.48f) lerp(base, Color.Black, 0.34f) else base
    }
}

private fun buildTagOutlinePath(size: Size, inset: Float, rightRadius: Float): Path {
    val w = size.width
    val h = size.height
    val tipW = (h * 0.42f).coerceAtMost(w * 0.38f)
    val r = rightRadius.coerceAtMost(h * 0.35f)
    val leftX = inset
    val topY = inset
    val rightX = w - inset
    val bottomY = h - inset
    val midY = h * 0.5f

    return Path().apply {
        moveTo(tipW, topY)
        lineTo(rightX - r, topY)
        quadraticTo(rightX, topY, rightX, topY + r)
        lineTo(rightX, bottomY - r)
        quadraticTo(rightX, bottomY, rightX - r, bottomY)
        lineTo(tipW, bottomY)
        lineTo(leftX + tipW * 0.22f, midY + h * 0.12f)
        quadraticTo(leftX, midY, leftX + tipW * 0.22f, midY - h * 0.12f)
        close()
    }
}

private fun buildRibbonOutlinePath(size: Size, inset: Float, leftRadius: Float): Path {
    val w = size.width
    val h = size.height
    val notchW = (h * 0.28f).coerceAtMost(w * 0.22f)
    val r = leftRadius.coerceAtMost(h * 0.35f)
    val leftX = inset
    val topY = inset
    val rightX = w - inset
    val bottomY = h - inset
    val midY = h * 0.5f

    return Path().apply {
        moveTo(leftX + r, topY)
        lineTo(rightX, topY)
        lineTo(rightX - notchW, midY)
        lineTo(rightX, bottomY)
        lineTo(leftX + r, bottomY)
        quadraticTo(leftX, bottomY, leftX, bottomY - r)
        lineTo(leftX, topY + r)
        quadraticTo(leftX, topY, leftX + r, topY)
        close()
    }
}

private val TagSilhouetteShape = GenericShape { size, _ ->
    addPath(buildTagOutlinePath(size, inset = 0f, rightRadius = size.height * 0.22f))
}

private val RibbonSilhouetteShape = GenericShape { size, _ ->
    addPath(buildRibbonOutlinePath(size, inset = 0f, leftRadius = size.height * 0.22f))
}

/**
 * Unified single Tag Box displaying all tags separated by spaces ("旅行 美食 ...")
 * in the user's configured TagBoxStyleId and box tint color.
 */
@Composable
fun DiaryTagBox(
    tags: List<String>,
    style: TagBoxStyleId,
    colorHex: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val joined = remember(tags) { tags.map { it.trim() }.filter { it.isNotEmpty() }.joinToString("  ") }
    if (joined.isEmpty()) return

    val isDark = LocalCnoteThemeSpec.current.isDark
    val surfaceColor = MaterialTheme.colorScheme.surface
    val primaryColor = MaterialTheme.colorScheme.primary
    val baseColor = remember(colorHex, primaryColor) { resolveTagBoxAccentColor(colorHex, primaryColor) }
    val fgColor = remember(baseColor, isDark) { readableTagTextColor(baseColor, isDark) }
    val fillColor = baseColor.copy(alpha = if (isDark) 0.22f else 0.13f)
    val strokeColor = baseColor.copy(alpha = if (isDark) 0.60f else 0.46f)

    val clipShape: Shape = when (style) {
        TagBoxStyleId.TAG -> TagSilhouetteShape
        TagBoxStyleId.PILL -> RoundedCornerShape(999.dp)
        TagBoxStyleId.OUTLINE -> RoundedCornerShape(6.dp)
        TagBoxStyleId.UNDERLINE -> RoundedCornerShape(2.dp)
        TagBoxStyleId.RIBBON -> RibbonSilhouetteShape
        TagBoxStyleId.SOFT_CARD -> RoundedCornerShape(6.dp)
    }

    val startPad = when (style) {
        TagBoxStyleId.TAG -> if (compact) 14.dp else 17.dp
        TagBoxStyleId.SOFT_CARD -> if (compact) 10.dp else 12.dp
        TagBoxStyleId.UNDERLINE -> if (compact) 4.dp else 6.dp
        else -> if (compact) 8.dp else 11.dp
    }
    val endPad = when (style) {
        TagBoxStyleId.RIBBON -> if (compact) 12.dp else 15.dp
        TagBoxStyleId.UNDERLINE -> if (compact) 4.dp else 6.dp
        else -> if (compact) 8.dp else 11.dp
    }

    val clickMod = if (onClick != null) Modifier.clickable { onClick() } else Modifier
    val boxHeight = if (compact) 23.dp else 28.dp

    Row(
        modifier = modifier
            .height(boxHeight)
            .clip(clipShape)
            .drawBehind {
                val strokePx = 0.95.dp.toPx()
                when (style) {
                    TagBoxStyleId.TAG -> {
                        val path = buildTagOutlinePath(size, strokePx * 0.5f, 5.dp.toPx())
                        drawPath(path = path, color = fillColor)
                        drawPath(path = path, color = strokeColor, style = Stroke(width = strokePx))
                        val tipW = (size.height * 0.42f).coerceAtMost(size.width * 0.38f)
                        val holeCenter = Offset(x = tipW * 0.64f, y = size.height * 0.5f)
                        val holeRadius = (size.height * 0.085f).coerceIn(1.8.dp.toPx(), 2.6.dp.toPx())
                        drawCircle(color = surfaceColor, radius = holeRadius, center = holeCenter)
                        drawCircle(
                            color = strokeColor,
                            radius = holeRadius,
                            center = holeCenter,
                            style = Stroke(width = 0.85.dp.toPx())
                        )
                    }

                    TagBoxStyleId.PILL -> {
                        val r = size.height * 0.5f
                        drawRoundRect(color = fillColor, cornerRadius = CornerRadius(r, r))
                        drawRoundRect(
                            color = strokeColor,
                            topLeft = Offset(strokePx * 0.5f, strokePx * 0.5f),
                            size = Size(size.width - strokePx, size.height - strokePx),
                            cornerRadius = CornerRadius(r, r),
                            style = Stroke(width = strokePx)
                        )
                    }

                    TagBoxStyleId.OUTLINE -> {
                        val r = 6.dp.toPx()
                        drawRoundRect(
                            color = strokeColor,
                            topLeft = Offset(strokePx * 0.5f, strokePx * 0.5f),
                            size = Size(size.width - strokePx, size.height - strokePx),
                            cornerRadius = CornerRadius(r, r),
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }

                    TagBoxStyleId.UNDERLINE -> {
                        val lineH = 1.8.dp.toPx()
                        drawLine(
                            color = baseColor.copy(alpha = 0.72f),
                            start = Offset(2.dp.toPx(), size.height - lineH * 0.5f),
                            end = Offset(size.width - 2.dp.toPx(), size.height - lineH * 0.5f),
                            strokeWidth = lineH
                        )
                    }

                    TagBoxStyleId.RIBBON -> {
                        val path = buildRibbonOutlinePath(size, strokePx * 0.5f, 4.dp.toPx())
                        drawPath(path = path, color = fillColor)
                        drawPath(path = path, color = strokeColor, style = Stroke(width = strokePx))
                    }

                    TagBoxStyleId.SOFT_CARD -> {
                        val r = 6.dp.toPx()
                        drawRoundRect(color = fillColor, cornerRadius = CornerRadius(r, r))
                        val barW = 3.dp.toPx()
                        drawRect(
                            color = baseColor.copy(alpha = 0.85f),
                            topLeft = Offset.Zero,
                            size = Size(barW, size.height)
                        )
                    }
                }
            }
            .then(clickMod)
            .padding(start = startPad, end = endPad),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = joined,
            fontSize = if (compact) 11.sp else 12.sp,
            fontWeight = FontWeight.Medium,
            color = fgColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Neutral selectable chip used inside TagPickerDialog (selected strip & used-tags grid).
 */
@Composable
private fun PickerTagItemChip(
    name: String,
    accentColor: Color,
    selected: Boolean = false,
    removable: Boolean = false,
    onClick: () -> Unit
) {
    val isDark = LocalCnoteThemeSpec.current.isDark
    val fgColor = if (selected || removable) {
        readableTagTextColor(accentColor, isDark)
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val bgColor = if (selected || removable) {
        accentColor.copy(alpha = if (isDark) 0.28f else 0.16f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    val borderColor = if (selected || removable) {
        accentColor.copy(alpha = 0.72f)
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
    }

    Row(
        modifier = Modifier
            .height(28.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .border(width = if (selected) 1.2.dp else 0.8.dp, color = borderColor, shape = RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = name,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = fgColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (selected && !removable) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(13.dp)
            )
        }
        if (removable) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = null,
                tint = fgColor.copy(alpha = 0.72f),
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

/**
 * Fixed-height Tag Picker Dialog:
 * - Live Tag Box preview showing tags separated by spaces
 * - Selected tags strip (tap to remove)
 * - Text-only custom tag input (no per-tag color)
 * - Tag Box style & tint configuration (6 styles + theme/preset/custom box color)
 * - Used tags section derived strictly from saved diaries, sorted by frequency & recency,
 *   showing 2 visible rows with smooth vertical scrolling.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagPickerDialog(
    initialSelectedTags: List<String>,
    usedTags: List<UsedTagRecord>,
    currentBoxStyle: TagBoxStyleId,
    currentBoxColorHex: String,
    onSelectBoxStyle: (TagBoxStyleId) -> Unit,
    onSelectBoxColorHex: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirmTags: (List<String>) -> Unit
) {
    var selectedTags by remember(initialSelectedTags) { mutableStateOf(initialSelectedTags) }
    var nameInput by remember { mutableStateOf("") }
    var boxStyle by remember(currentBoxStyle) { mutableStateOf(currentBoxStyle) }
    var boxColorHex by remember(currentBoxColorHex) { mutableStateOf(currentBoxColorHex) }
    var showCustomColorDialog by remember { mutableStateOf(false) }

    val sortedUsedTags = remember(usedTags) { TagCatalog.sortUsedTags(usedTags) }
    val accentColor = resolveTagBoxAccentColor(boxColorHex, MaterialTheme.colorScheme.primary)

    fun addTag(rawName: String) {
        val clean = rawName.trim().take(16)
        if (clean.isEmpty()) return
        if (clean !in selectedTags) {
            selectedTags = selectedTags + clean
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(424.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                // Header + live Tag Box preview
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "标签",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    val previewList = remember(selectedTags, nameInput) {
                        val pending = nameInput.trim()
                        val list = if (pending.isNotEmpty() && pending !in selectedTags) {
                            selectedTags + pending
                        } else {
                            selectedTags
                        }
                        list.ifEmpty { listOf("标签", "预览") }
                    }
                    DiaryTagBox(
                        tags = previewList,
                        style = boxStyle,
                        colorHex = boxColorHex,
                        modifier = Modifier.widthIn(max = 190.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Fixed-height selected tags strip (tap any chip to remove)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (selectedTags.isEmpty()) {
                        Text(
                            text = "未选择标签",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            selectedTags.forEach { tagName ->
                                PickerTagItemChip(
                                    name = tagName,
                                    accentColor = accentColor,
                                    removable = true,
                                    onClick = {
                                        selectedTags = selectedTags.filterNot { it == tagName }
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Text-only custom tag input + Add button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it.take(16) },
                        placeholder = { Text("输入标签内容", fontSize = 13.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Button(
                        enabled = nameInput.trim().isNotEmpty(),
                        onClick = {
                            addTag(nameInput)
                            nameInput = ""
                        },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("添加")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Tag Box Style selector row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "样式",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TagBoxStyleId.entries.forEach { option ->
                        val isSelected = boxStyle == option
                        Box(
                            modifier = Modifier
                                .height(26.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                )
                                .border(
                                    width = if (isSelected) 1.2.dp else 0.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    boxStyle = option
                                    onSelectBoxStyle(option)
                                }
                                .padding(horizontal = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = option.displayName,
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(7.dp))

                // Tag Box Color tint selector row (theme + presets + custom HSV)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "配色",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TagCatalog.BOX_TINT_PRESETS.forEach { (hex, _) ->
                        val isChosen = boxColorHex.equals(hex, ignoreCase = true)
                        val dotColor = if (hex.isEmpty()) MaterialTheme.colorScheme.primary
                        else resolveTagBoxAccentColor(hex, MaterialTheme.colorScheme.primary)
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                                .border(
                                    width = if (isChosen) 2.2.dp else 1.dp,
                                    color = if (isChosen) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable {
                                    boxColorHex = hex
                                    onSelectBoxColorHex(hex)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isChosen) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                            } else if (hex.isEmpty()) {
                                Text("主", fontSize = 9.sp, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    val isCustomHex = boxColorHex.isNotEmpty() &&
                        TagCatalog.BOX_TINT_PRESETS.none { it.first.equals(boxColorHex, ignoreCase = true) }
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(
                                if (isCustomHex) resolveTagBoxAccentColor(boxColorHex, MaterialTheme.colorScheme.primary)
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .border(
                                width = if (isCustomHex) 2.2.dp else 1.dp,
                                color = if (isCustomHex) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                shape = CircleShape
                            )
                            .clickable { showCustomColorDialog = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = null,
                            tint = if (isCustomHex) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                Spacer(modifier = Modifier.height(7.dp))

                Text(
                    text = "用过的标签",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Fixed 2-row viewport with vertical scrolling when tags exceed 2 rows
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f))
                        .padding(horizontal = 8.dp, vertical = 7.dp)
                ) {
                    if (sortedUsedTags.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "暂无用过的标签",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                        }
                    } else {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            sortedUsedTags.forEach { rec ->
                                val isSelected = rec.name in selectedTags
                                PickerTagItemChip(
                                    name = rec.name,
                                    accentColor = accentColor,
                                    selected = isSelected,
                                    onClick = {
                                        selectedTags = if (isSelected) {
                                            selectedTags.filterNot { it == rec.name }
                                        } else {
                                            selectedTags + rec.name
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Bottom actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        enabled = selectedTags.isNotEmpty(),
                        onClick = { selectedTags = emptyList() }
                    ) {
                        Text("清空")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = onDismiss) {
                            Text("取消")
                        }
                        Button(
                            onClick = {
                                val finalTags = selectedTags.toMutableList()
                                val pendingName = nameInput.trim().take(16)
                                if (pendingName.isNotEmpty() && pendingName !in finalTags) {
                                    finalTags.add(pendingName)
                                }
                                onConfirmTags(finalTags)
                                onDismiss()
                            }
                        ) {
                            Text("确定")
                        }
                    }
                }
            }
        }
    }

    if (showCustomColorDialog) {
        TagBoxCustomColorDialog(
            initialHex = boxColorHex.ifEmpty { "#3B82F6" },
            boxStyle = boxStyle,
            onDismiss = { showCustomColorDialog = false },
            onConfirm = { hex ->
                boxColorHex = hex
                onSelectBoxColorHex(hex)
                showCustomColorDialog = false
            }
        )
    }
}

@Composable
private fun TagBoxCustomColorDialog(
    initialHex: String,
    boxStyle: TagBoxStyleId,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val initHsv = remember(initialHex) {
        val hsv = FloatArray(3)
        val colorInt = runCatching { AndroidColor.parseColor(TagCatalog.normalizeOptionalHex(initialHex).ifEmpty { "#3B82F6" }) }
            .getOrDefault(AndroidColor.parseColor("#3B82F6"))
        AndroidColor.colorToHSV(colorInt, hsv)
        hsv
    }

    var hue by remember { mutableFloatStateOf(initHsv[0]) }
    var sat by remember { mutableFloatStateOf(initHsv[1].coerceIn(0.15f, 1f)) }
    var value by remember { mutableFloatStateOf(initHsv[2].coerceIn(0.25f, 0.95f)) }

    val currentColorInt = AndroidColor.HSVToColor(floatArrayOf(hue, sat, value))
    val currentHex = String.format("#%06X", 0xFFFFFF and currentColorInt)
    val previewColor = Color(currentColorInt)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("标签框配色")
                DiaryTagBox(
                    tags = listOf("标签", "预览"),
                    style = boxStyle,
                    colorHex = currentHex
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(previewColor)
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), CircleShape)
                    )
                    Text(
                        text = currentHex,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Text("色相", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = hue,
                    onValueChange = { hue = it },
                    valueRange = 0f..360f,
                    colors = SliderDefaults.colors(thumbColor = previewColor, activeTrackColor = previewColor)
                )

                Text("饱和度", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = sat,
                    onValueChange = { sat = it },
                    valueRange = 0.15f..1f,
                    colors = SliderDefaults.colors(thumbColor = previewColor, activeTrackColor = previewColor)
                )

                Text("明度", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = value,
                    onValueChange = { value = it },
                    valueRange = 0.25f..0.95f,
                    colors = SliderDefaults.colors(thumbColor = previewColor, activeTrackColor = previewColor)
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(currentHex) }) { Text("确定") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
