package com.cnote.app.ui.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cnote.app.data.local.DiaryEntity
import com.cnote.app.ui.home.DiaryListCard
import com.cnote.app.util.ChineseCalendarHelper
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun CalendarScreen(
    displayedMonth: YearMonth,
    selectedDate: LocalDate,
    monthDiaryCounts: Map<String, Int>,
    selectedDateDiaries: List<DiaryEntity>,
    resolveMediaFile: (String?) -> File?,
    onMonthChanged: (YearMonth) -> Unit,
    onDateSelected: (LocalDate) -> Unit,
    onCreateDiaryForDate: (LocalDate) -> Unit,
    onOpenDiary: (String) -> Unit,
    onDeleteDiary: (String) -> Unit
) {
    val today = remember { LocalDate.now() }
    var pendingDelete by remember { mutableStateOf<DiaryEntity?>(null) }

    val weekLabels = listOf("一", "二", "三", "四", "五", "六", "日")
    val selectedBadge = remember(selectedDate) { ChineseCalendarHelper.getBadgeForDate(selectedDate) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = { onMonthChanged(displayedMonth.minusMonths(1)) }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "📅 ${displayedMonth.year}年${displayedMonth.monthValue}月",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (displayedMonth != YearMonth.from(today) || selectedDate != today) {
                                TextButton(onClick = {
                                    onMonthChanged(YearMonth.from(today))
                                    onDateSelected(today)
                                }) {
                                    Text("今天", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                        IconButton(onClick = { onMonthChanged(displayedMonth.plusMonths(1)) }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth()) {
                        weekLabels.forEach { day ->
                            Text(
                                text = day,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    AnimatedContent(
                        targetState = displayedMonth,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "calendarMonthAnim"
                    ) { month ->
                        val firstDayOfMonth = month.atDay(1)
                        val leadingBlankCells = firstDayOfMonth.dayOfWeek.value - 1
                        val daysInMonth = month.lengthOfMonth()
                        val totalCells = ((leadingBlankCells + daysInMonth + 6) / 7) * 7

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            for (rowStart in 0 until totalCells step 7) {
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    for (offset in 0 until 7) {
                                        val cellIndex = rowStart + offset
                                        val dayNum = cellIndex - leadingBlankCells + 1
                                        if (dayNum !in 1..daysInMonth) {
                                            Spacer(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(52.dp)
                                            )
                                        } else {
                                            val date = month.atDay(dayNum)
                                            val count = monthDiaryCounts[date.toString()] ?: 0
                                            val isSelected = date == selectedDate
                                            val isToday = date == today
                                            val badge = remember(date) {
                                                ChineseCalendarHelper.getBadgeForDate(date)
                                            }

                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(52.dp)
                                                    .padding(1.5.dp)
                                                    .clip(RoundedCornerShape(11.dp))
                                                    .background(
                                                        when {
                                                            isSelected -> MaterialTheme.colorScheme.primary
                                                            isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                                            else -> Color.Transparent
                                                        }
                                                    )
                                                    .then(
                                                        if (isToday && !isSelected) {
                                                            Modifier.border(
                                                                1.dp,
                                                                MaterialTheme.colorScheme.primary,
                                                                RoundedCornerShape(11.dp)
                                                            )
                                                        } else {
                                                            Modifier
                                                        }
                                                    )
                                                    .clickable { onDateSelected(date) },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.Center
                                                ) {
                                                    Text(
                                                        text = dayNum.toString(),
                                                        fontSize = 14.sp,
                                                        lineHeight = 15.sp,
                                                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                                        color = when {
                                                            isSelected -> MaterialTheme.colorScheme.onPrimary
                                                            isToday -> MaterialTheme.colorScheme.primary
                                                            else -> MaterialTheme.colorScheme.onSurface
                                                        }
                                                    )
                                                    if (badge.label.isNotBlank()) {
                                                        Text(
                                                            text = badge.label,
                                                            fontSize = 9.sp,
                                                            lineHeight = 10.sp,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Clip,
                                                            fontWeight = if (badge.isSpecial) FontWeight.SemiBold else FontWeight.Normal,
                                                            color = when {
                                                                isSelected -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f)
                                                                badge.isSpecial -> MaterialTheme.colorScheme.primary
                                                                else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                                                            }
                                                        )
                                                    }
                                                    if (count > 0) {
                                                        Spacer(modifier = Modifier.height(1.dp))
                                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                            repeat(minOf(count, 3)) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .size(3.5.dp)
                                                                        .clip(CircleShape)
                                                                        .background(
                                                                            if (isSelected) {
                                                                                MaterialTheme.colorScheme.onPrimary
                                                                            } else {
                                                                                MaterialTheme.colorScheme.primary
                                                                            }
                                                                        )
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
                        }
                    }
                }
            }
        }

        // Selected date header
        item {
            val formattedDate = selectedDate.format(DateTimeFormatter.ofPattern("yyyy年M月d日"))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = formattedDate,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (selectedBadge.label.isNotBlank()) {
                            Text(
                                text = selectedBadge.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selectedBadge.isSpecial) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                    Text(
                        text = "${selectedDateDiaries.size} 篇",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = { onCreateDiaryForDate(selectedDate) },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(if (selectedDate == today) "✍️ 写一篇" else "✍️ 补写")
                }
            }
        }

        if (selectedDateDiaries.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 26.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "🍃 当日暂无日记",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(selectedDateDiaries, key = { it.id }) { diary ->
                DiaryListCard(
                    diary = diary,
                    coverFile = resolveMediaFile(diary.coverImageFileName),
                    onClick = { onOpenDiary(diary.id) },
                    onDeleteClick = { pendingDelete = diary }
                )
            }
        }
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
                TextButton(onClick = { pendingDelete = null }) {
                    Text("取消")
                }
            }
        )
    }
}
