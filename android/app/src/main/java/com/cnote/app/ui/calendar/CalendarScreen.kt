package com.cnote.app.ui.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cnote.app.data.local.DiaryEntity
import com.cnote.app.data.model.TagBoxStyleId
import com.cnote.app.data.model.TagCatalog
import com.cnote.app.theme.LocalCnoteAtmosphere
import com.cnote.app.ui.components.WheelDatePickerDialog
import com.cnote.app.ui.components.seasonalCardDecoration
import com.cnote.app.ui.home.DiaryListRowContent
import com.cnote.app.util.ChineseCalendarHelper
import com.cnote.app.util.DiarySearchHelper
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun CalendarScreen(
    displayedMonth: YearMonth,
    selectedDate: LocalDate,
    monthDiaryCounts: Map<String, Int>,
    selectedDateDiaries: List<DiaryEntity>,
    allDiaries: List<DiaryEntity>,
    tagBoxStyle: TagBoxStyleId = TagBoxStyleId.TAG,
    tagBoxColorHex: String = "",
    onMonthChanged: (YearMonth) -> Unit,
    onDateSelected: (LocalDate) -> Unit,
    onCreateDiaryForDate: (LocalDate) -> Unit,
    onOpenDiaryRead: (String) -> Unit,
    onOpenDiaryEdit: (String) -> Unit,
    onDeleteDiary: (String) -> Unit
) {
    val atmosphere = LocalCnoteAtmosphere.current
    val today = remember { LocalDate.now() }
    var pendingDelete by remember { mutableStateOf<DiaryEntity?>(null) }
    var showJumpWheelPicker by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilterTags by remember { mutableStateOf<Set<String>>(emptySet()) }

    val usedTags = remember(allDiaries) {
        TagCatalog.deriveUsedTagsFromDiaries(allDiaries.map { it.tagsJson to it.updatedAt })
    }
    val validFilterTags = remember(selectedFilterTags, usedTags) {
        val available = usedTags.map { it.name }.toSet()
        selectedFilterTags.filterTo(LinkedHashSet()) { it in available }
    }
    val isSearching = searchQuery.isNotBlank() || validFilterTags.isNotEmpty()
    val searchResults = remember(allDiaries, searchQuery, validFilterTags) {
        DiarySearchHelper.filterDiaries(allDiaries, searchQuery, validFilterTags)
    }

    val weekLabels = listOf("一", "二", "三", "四", "五", "六", "日")
    val selectedBadge = remember(selectedDate) { ChineseCalendarHelper.getBadgeForDate(selectedDate) }
    val cardColor = if (atmosphere.isActive) {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
    } else {
        MaterialTheme.colorScheme.surface
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(if (atmosphere.isActive) Color.Transparent else MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Unified Calendar + Selected Date Notes Card (single cohesive feature)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .seasonalCardDecoration(
                        atmosphere = atmosphere,
                        cornerRadius = 20.dp,
                        isHeroCard = true,
                        showTopDecoration = true
                    ),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = cardColor)
            ) {
                Column(modifier = Modifier.padding(top = 12.dp, bottom = 6.dp)) {
                    // Calendar Header & Month Grid
                    Column(modifier = Modifier.padding(horizontal = 12.dp)) {
                        // Top-left clickable date + switch icon (opens wheel picker) + "今天" shortcut
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    modifier = Modifier.clickable { showJumpWheelPicker = true }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "${displayedMonth.year}年${displayedMonth.monthValue}月",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Icon(
                                            imageVector = Icons.Default.SwapHoriz,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier.clickable {
                                        onMonthChanged(YearMonth.from(today))
                                        onDateSelected(today)
                                    }
                                ) {
                                    Text(
                                        text = "今天",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onMonthChanged(displayedMonth.minusMonths(1)) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null)
                                }
                                IconButton(
                                    onClick = { onMonthChanged(displayedMonth.plusMonths(1)) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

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
                                                        .height(50.dp)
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
                                                        .height(50.dp)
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
                                                                                if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                                                else MaterialTheme.colorScheme.primary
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

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
                    )

                    // Integrated Selected Date Header + "+" Create Button
                    val formattedDate = selectedDate.format(DateTimeFormatter.ofPattern("yyyy年M月d日"))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = formattedDate,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (selectedBadge.label.isNotBlank()) {
                                Text(
                                    text = selectedBadge.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selectedBadge.isSpecial) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                        FilledTonalIconButton(
                            onClick = { onCreateDiaryForDate(selectedDate) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    // Integrated Selected Date Diary List (right inside the Calendar card!)
                    if (selectedDateDiaries.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "🍃 当日暂无记录",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        selectedDateDiaries.forEachIndexed { idx, diary ->
                            if (idx > 0) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
                                )
                            }
                            DiaryListRowContent(
                                diary = diary,
                                showDateBadge = false,
                                tagBoxStyle = tagBoxStyle,
                                tagBoxColorHex = tagBoxColorHex,
                                onReadClick = { onOpenDiaryRead(diary.id) },
                                onEditClick = { onOpenDiaryEdit(diary.id) },
                                onDeleteClick = { pendingDelete = diary }
                            )
                        }
                    }
                }
            }
        }

        // 2. Search & Tag Filter Card below the unified Calendar card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .seasonalCardDecoration(atmosphere, cornerRadius = 18.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = cardColor)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = if (isSearching) 6.dp else 12.dp)
                ) {
                    // Search Input Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            .padding(horizontal = 11.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "搜索内容或标签",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 14.sp
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { searchQuery = "" }
                            )
                        }
                    }

                    // Tag Filter Chips Row (only shown when user has tags in diaries)
                    if (usedTags.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            usedTags.forEach { tagRec ->
                                val picked = tagRec.name in validFilterTags
                                FilterChip(
                                    selected = picked,
                                    onClick = {
                                        selectedFilterTags = if (picked) {
                                            validFilterTags - tagRec.name
                                        } else {
                                            validFilterTags + tagRec.name
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = tagRec.name,
                                            fontSize = 12.sp,
                                            maxLines = 1
                                        )
                                    }
                                )
                            }
                        }
                    }

                    // Filtered Search Results (shown smoothly whenever keyword or tag filter is active)
                    AnimatedVisibility(
                        visible = isSearching,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "共 ${searchResults.size} 篇",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "清空",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.clickable {
                                        searchQuery = ""
                                        selectedFilterTags = emptySet()
                                    }
                                )
                            }

                            if (searchResults.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 18.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "🔍 无匹配记录",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                searchResults.forEachIndexed { idx, diary ->
                                    if (idx > 0) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 14.dp),
                                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
                                        )
                                    }
                                    DiaryListRowContent(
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
                    }
                }
            }
        }
    }

    if (showJumpWheelPicker) {
        WheelDatePickerDialog(
            title = "跳转日期",
            initialDate = selectedDate,
            onDismiss = { showJumpWheelPicker = false },
            onConfirmDate = { targetDate ->
                onMonthChanged(YearMonth.from(targetDate))
                onDateSelected(targetDate)
                showJumpWheelPicker = false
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
