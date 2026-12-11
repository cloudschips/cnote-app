package com.cnote.app.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth

/**
 * Smooth vertical snap-wheel picker for Year / Month / Day.
 */
@Composable
fun WheelDatePickerDialog(
    title: String = "选择日期",
    initialDate: LocalDate = LocalDate.now(),
    onDismiss: () -> Unit,
    onConfirmDate: (LocalDate) -> Unit
) {
    val years = remember { (1990..2050).toList() }
    val months = remember { (1..12).toList() }

    var selectedYear by remember { mutableIntStateOf(initialDate.year.coerceIn(1990, 2050)) }
    var selectedMonth by remember { mutableIntStateOf(initialDate.monthValue) }
    var selectedDay by remember { mutableIntStateOf(initialDate.dayOfMonth) }

    val maxDays = remember(selectedYear, selectedMonth) {
        YearMonth.of(selectedYear, selectedMonth).lengthOfMonth()
    }
    val days = remember(maxDays) { (1..maxDays).toList() }

    LaunchedEffect(maxDays) {
        if (selectedDay > maxDays) selectedDay = maxDays
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp),
                contentAlignment = Alignment.Center
            ) {
                // Center highlight band
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WheelNumberColumn(
                        modifier = Modifier.weight(1.2f),
                        items = years,
                        initialIndex = years.indexOf(selectedYear).coerceAtLeast(0),
                        suffix = "年",
                        onSelected = { selectedYear = it }
                    )
                    WheelNumberColumn(
                        modifier = Modifier.weight(1f),
                        items = months,
                        initialIndex = (selectedMonth - 1).coerceIn(0, 11),
                        suffix = "月",
                        onSelected = { selectedMonth = it }
                    )
                    WheelNumberColumn(
                        modifier = Modifier.weight(1f),
                        items = days,
                        initialIndex = (selectedDay - 1).coerceIn(0, days.lastIndex),
                        suffix = "日",
                        onSelected = { selectedDay = it }
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val safeDay = selectedDay.coerceAtMost(maxDays)
                onConfirmDate(LocalDate.of(selectedYear, selectedMonth, safeDay))
            }) {
                Text("确定")
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { onConfirmDate(LocalDate.now()) }) {
                    Text("今天")
                }
                TextButton(onClick = onDismiss) {
                    Text("取消")
                }
            }
        }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WheelNumberColumn(
    modifier: Modifier = Modifier,
    items: List<Int>,
    initialIndex: Int,
    suffix: String,
    onSelected: (Int) -> Unit
) {
    val itemHeightDp = 40.dp
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    val centerIndex by remember(items) {
        derivedStateOf {
            val first = listState.firstVisibleItemIndex
            val offset = listState.firstVisibleItemScrollOffset
            val idx = if (offset > 20) first + 1 else first
            idx.coerceIn(0, items.lastIndex)
        }
    }

    LaunchedEffect(centerIndex, items) {
        if (items.isNotEmpty()) {
            onSelected(items[centerIndex.coerceIn(0, items.lastIndex)])
        }
    }

    LazyColumn(
        state = listState,
        flingBehavior = flingBehavior,
        contentPadding = PaddingValues(vertical = 68.dp),
        modifier = modifier.height(176.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        items(items.size) { idx ->
            val active = idx == centerIndex
            Box(
                modifier = Modifier
                    .height(itemHeightDp)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${items[idx]}$suffix",
                    fontSize = if (active) 17.sp else 14.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                    color = if (active) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                    }
                )
            }
        }
    }
}
