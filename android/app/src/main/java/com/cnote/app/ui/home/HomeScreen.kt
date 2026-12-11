package com.cnote.app.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cnote.app.data.local.DiaryEntity
import com.cnote.app.data.model.TagBoxStyleId
import com.cnote.app.data.model.TagCatalog
import com.cnote.app.theme.LocalCnoteAtmosphere
import com.cnote.app.ui.components.DiaryTagBox
import com.cnote.app.ui.components.WheelDatePickerDialog
import com.cnote.app.ui.components.seasonalCardDecoration
import java.time.LocalDate
import java.time.LocalTime

private data class TimeOfDayPeriod(val icon: String, val label: String)

private fun currentTimeOfDayPeriod(): TimeOfDayPeriod {
    val hour = LocalTime.now().hour
    return when (hour) {
        in 0..5 -> TimeOfDayPeriod("🌃", "凌晨")
        in 6..10 -> TimeOfDayPeriod("🌅", "早上")
        in 11..13 -> TimeOfDayPeriod("☀️", "中午")
        in 14..17 -> TimeOfDayPeriod("🌤️", "下午")
        in 18..21 -> TimeOfDayPeriod("🌙", "晚上")
        else -> TimeOfDayPeriod("🌠", "深夜")
    }
}

@Composable
fun HomeScreen(
    totalDiaries: Int,
    totalWords: Int,
    activeDays: Int,
    recentDiaries: List<DiaryEntity>,
    tagBoxStyle: TagBoxStyleId = TagBoxStyleId.TAG,
    tagBoxColorHex: String = "",
    onCycleThemeColor: () -> Unit,
    onQuickWriteToday: () -> Unit,
    onCreateDiaryForDate: (LocalDate) -> Unit,
    onOpenDiaryRead: (String) -> Unit,
    onOpenDiaryEdit: (String) -> Unit,
    onDeleteDiary: (String) -> Unit
) {
    var pendingDelete by remember { mutableStateOf<DiaryEntity?>(null) }
    var showCreateTypeDialog by remember { mutableStateOf(false) }
    var showCreateDatePicker by remember { mutableStateOf(false) }
    var entered by remember { mutableStateOf(false) }

    val atmosphere = LocalCnoteAtmosphere.current
    val timePeriod = remember { currentTimeOfDayPeriod() }

    LaunchedEffect(Unit) { entered = true }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(if (atmosphere.isActive) Color.Transparent else MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Main Top Diary Bar: Left "日记" + time-of-day icon; Right "写" & "➕"
        item {
            AnimatedVisibility(
                visible = entered,
                enter = fadeIn() + slideInVertically { it / 6 }
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .seasonalCardDecoration(
                            atmosphere = atmosphere,
                            cornerRadius = 20.dp,
                            isHeroCard = true,
                            showTopDecoration = false
                        ),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (atmosphere.isActive) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.88f)
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "日记",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = if (atmosphere.isActive) {
                                    "${atmosphere.dayPeriod.emoji} ${atmosphere.dayPeriod.displayName}"
                                } else {
                                    "${timePeriod.icon} ${timePeriod.label}"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.80f)
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledIconButton(
                                onClick = onQuickWriteToday,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "写日记",
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            FilledTonalIconButton(
                                onClick = { showCreateTypeDialog = true },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "新建"
                                )
                            }
                        }
                    }
                }
            }
        }

        // Compact overview stats
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatChipCard(modifier = Modifier.weight(1f), emoji = "📖", label = "篇数", value = totalDiaries.toString())
                StatChipCard(modifier = Modifier.weight(1f), emoji = "📅", label = "天数", value = activeDays.toString())
                StatChipCard(
                    modifier = Modifier.weight(1f),
                    emoji = "🪶",
                    label = "字数",
                    value = if (totalWords >= 10000) String.format("%.1fw", totalWords / 10000f) else totalWords.toString()
                )
            }
        }

        if (recentDiaries.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .seasonalCardDecoration(atmosphere, cornerRadius = 18.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (atmosphere.isActive) {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.84f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "🍃 暂无日记",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(recentDiaries, key = { it.id }) { diary ->
                DiaryListCard(
                    diary = diary,
                    showDateBadge = true,
                    tagBoxStyle = tagBoxStyle,
                    tagBoxColorHex = tagBoxColorHex,
                    onReadClick = { onOpenDiaryRead(diary.id) },
                    onEditClick = { onOpenDiaryEdit(diary.id) },
                    onDeleteClick = { pendingDelete = diary }
                )
            }
        }
    }

    // Choose note type (currently Diary) -> then pick date
    if (showCreateTypeDialog) {
        AlertDialog(
            onDismissRequest = { showCreateTypeDialog = false },
            title = { Text("新建") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f))
                            .clickable {
                                showCreateTypeDialog = false
                                showCreateDatePicker = true
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("📔", fontSize = 20.sp)
                        Text(
                            text = "日记",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showCreateTypeDialog = false }) { Text("取消") }
            }
        )
    }

    if (showCreateDatePicker) {
        WheelDatePickerDialog(
            title = "选择日记日期",
            initialDate = LocalDate.now(),
            onDismiss = { showCreateDatePicker = false },
            onConfirmDate = { date ->
                showCreateDatePicker = false
                onCreateDiaryForDate(date)
            }
        )
    }

    pendingDelete?.let { diary ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("🗑️ 删除日记") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteDiary(diary.id)
                    pendingDelete = null
                }) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun StatChipCard(
    modifier: Modifier = Modifier,
    emoji: String,
    label: String,
    value: String
) {
    val atmosphere = LocalCnoteAtmosphere.current
    Card(
        modifier = modifier.seasonalCardDecoration(
            atmosphere = atmosphere,
            cornerRadius = 16.dp,
            showTopDecoration = false
        ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (atmosphere.isActive) {
                MaterialTheme.colorScheme.surface.copy(alpha = 0.84f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 11.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "$emoji $label",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Shared compact note row used by both Calendar & Home:
 * [Note Type Icon]  [Title + Weather Icon]           [Edit] [Delete]
 *                   [#Tag pills + optional Date]
 *                   [Single-line preview with ...]
 * No word count shown. Tapping card opens Read Mode; Edit icon opens Edit Mode.
 */
@Composable
fun DiaryListCard(
    diary: DiaryEntity,
    showDateBadge: Boolean = false,
    tagBoxStyle: TagBoxStyleId = TagBoxStyleId.TAG,
    tagBoxColorHex: String = "",
    onReadClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val atmosphere = LocalCnoteAtmosphere.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .seasonalCardDecoration(atmosphere, cornerRadius = 16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (atmosphere.isActive) {
                MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        )
    ) {
        DiaryListRowContent(
            diary = diary,
            showDateBadge = showDateBadge,
            tagBoxStyle = tagBoxStyle,
            tagBoxColorHex = tagBoxColorHex,
            onReadClick = onReadClick,
            onEditClick = onEditClick,
            onDeleteClick = onDeleteClick
        )
    }
}

/**
 * Embedded compact note row content shared by DiaryListCard, unified Calendar card, and Search results.
 */
@Composable
fun DiaryListRowContent(
    diary: DiaryEntity,
    showDateBadge: Boolean = false,
    tagBoxStyle: TagBoxStyleId = TagBoxStyleId.TAG,
    tagBoxColorHex: String = "",
    onReadClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val diaryTags = remember(diary.tagsJson) { TagCatalog.decodeTags(diary.tagsJson) }
    val displayTitle = diary.title.ifBlank {
        diary.plainTextPreview.lineSequence().firstOrNull()?.take(20)?.ifBlank { "无标题" } ?: "无标题"
    }
    val oneLineContent = remember(diary.plainTextPreview) {
        diary.plainTextPreview.replace('\n', ' ').trim()
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onReadClick() }
            .padding(start = 12.dp, end = 4.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Note type icon (Diary; future Discovery / Essay types will use their own icon)
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
            contentAlignment = Alignment.Center
        ) {
            Text("📔", fontSize = 17.sp)
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (diaryTags.isNotEmpty()) {
                    DiaryTagBox(
                        tags = diaryTags,
                        style = tagBoxStyle,
                        colorHex = tagBoxColorHex,
                        compact = true,
                        modifier = Modifier.widthIn(max = 108.dp)
                    )
                }
                if (diary.weatherIcon.isNotBlank()) {
                    Text(text = diary.weatherIcon, fontSize = 14.sp)
                }
            }

            if (showDateBadge) {
                Text(
                    text = diary.entryDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (oneLineContent.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = oneLineContent,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        IconButton(onClick = onEditClick, modifier = Modifier.size(36.dp)) {
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
        IconButton(onClick = onDeleteClick, modifier = Modifier.size(36.dp)) {
            Icon(
                imageVector = Icons.Default.DeleteOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
